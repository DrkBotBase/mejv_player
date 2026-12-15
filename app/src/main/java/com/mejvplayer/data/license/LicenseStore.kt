package com.mejvplayer.data.license

import android.content.Context
import android.media.MediaDrm
import android.provider.Settings
import com.mejvplayer.BuildConfig
import com.mejvplayer.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.UUID
import kotlin.math.max

/** Where the licence server is, and the key its tokens are signed with (public: it only verifies). */
object LicenseConfig {
    const val API = "https://mejv.pro/api/license"
    const val PUBLIC_KEY = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEpg8QR2+1yXxo/6AxjOisVMqmBUF/6mhIr/PTtO+32Woh/4kb6mMN2dmqwfrXLGJBkUy1anEwhQgSe0VDbaEHYA=="

    /** Where a licence is bought (the $5 one-time unlock): the shop page, so the gateway can change without the app. */
    const val BUY_URL = "https://mejv.pro/shop"

    /** Where the account/order questions go when a key has to be restored. */
    const val HELP_URL = "https://mejv.pro/player"

    /** Days the app keeps working without a server after a licence token expires. */
    const val OFFLINE_GRACE_DAYS = 30
}

/** What the app may do right now. */
sealed interface LicenseState {
    data object Loading : LicenseState
    /** Unlocked by a key; [devices] of [maxDevices] are in use (0 when it isn't known). */
    data class Pro(val devices: Int = 0, val maxDevices: Int = 0) : LicenseState
    data class Trial(val daysLeft: Int, val expiresAt: Long) : LicenseState
    /** No trial left (or none could start): the app waits for a key. */
    data class Locked(val trialOver: Boolean, val offline: Boolean) : LicenseState
}

/** What a signed token says. The server makes them; the app only reads them. */
@Serializable
internal data class Claims(
    val v: Int = 0,
    /** "trial" or "pro". */
    val k: String = "",
    /** The device hash it is for. */
    val d: String = "",
    /** Expiry, in epoch seconds. */
    val e: Long = 0,
    /** The licence, for a pro token. */
    val l: String? = null,
)

/**
 * The unlock: a 7-day trial kept by MEJV's server, and a one-time licence key bound to this
 * device. Tokens are signed by the server and checked here with its public key, so the app
 * works offline and the answer can't be edited into a longer one.
 *
 * What it can't do: stop a rebuilt APK (the source is GPL) or a factory reset (a new device
 * hash). It stops a reinstall from starting the trial again, which is the point.
 */
class LicenseStore(private val context: Context, private val http: OkHttpClient) {
    private val prefs = context.getSharedPreferences("license", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    /** A hash of this device, made once and kept; the same after a reinstall. */
    val deviceHash: String by lazy {
        prefs.getString("device_hash", null) ?: makeDeviceHash().also {
            prefs.edit().putString("device_hash", it).apply()
        }
    }

    private val _state = MutableStateFlow<LicenseState>(LicenseState.Loading)
    val state: StateFlow<LicenseState> = _state.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private fun makeDeviceHash(): String {
        val material = runCatching {
            val drm = MediaDrm(UUID.fromString(WIDEVINE))
            try { drm.getPropertyByteArray(MediaDrm.PROPERTY_DEVICE_UNIQUE_ID) } finally { drm.release() }
        }.getOrNull()
            ?: Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)?.toByteArray()
            ?: UUID.randomUUID().toString().toByteArray()

        val digest = MessageDigest.getInstance("SHA-256")
        digest.update("mejv-license-v1".toByteArray())
        return digest.digest(material).joinToString("") { "%02x".format(it) }
    }

    /** The clock the licence checks use: it never goes back, so moving the phone's clock back buys nothing. */
    private fun now(): Long {
        val seen = prefs.getLong("last_seen", 0)
        val wall = System.currentTimeMillis()
        val effective = max(wall, seen)
        if (effective > seen) prefs.edit().putLong("last_seen", effective).apply()
        return effective
    }

    /** Checks the saved tokens; if there are none (or the trial ran out) asks the server. */
    suspend fun refresh() {
        val now = now()
        val pro = readSaved("pro_token", now)
        if (pro != null) {
            _state.value = LicenseState.Pro(prefs.getInt("pro_devices", 0), prefs.getInt("pro_max", 0))
            // Renewed only near its end (or already in the offline grace), not on every start.
            if (pro.e * 1000 - now < 7 * DAY_MS) renewQuietly()
            return
        }

        val trial = readSaved("trial_token", now)
        if (trial != null) {
            _state.value = LicenseState.Trial(daysLeft(trial.e, now), trial.e * 1000)
            return
        }

        // Nothing valid on the phone: ask for the trial (it starts once per device).
        val answer = runCatching { post("/trial", """{"deviceHash":"$deviceHash","appVersion":"${BuildConfig.VERSION_NAME}"}""") }.getOrNull()
        val token = answer?.token
        if (token != null) {
            save("trial_token", token)
            val claims = verify(token, LicenseConfig.PUBLIC_KEY, deviceHash, now)
            _state.value = if (answer?.state == "expired" || claims == null || claims.e * 1000 <= now) {
                LicenseState.Locked(trialOver = true, offline = false)
            } else {
                LicenseState.Trial(daysLeft(claims.e, now), claims.e * 1000)
            }
        } else {
            // No server and nothing saved: can't start the trial yet (needs one connection).
            _state.value = LicenseState.Locked(trialOver = false, offline = true)
        }
    }

    /** The key was bought: binds this device and unlocks the app. */
    suspend fun activate(input: String): Result<Unit> = runCatching {
        val key = normalize(input)
        require(key.length >= 20) { context.getString(R.string.pro_error_key) }
        val answer = post(
            "/activate",
            """{"key":"$key","deviceHash":"$deviceHash","deviceName":${quote(android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL)}}"""
        )
        val token = answer.token ?: error(context.getString(R.string.pro_error_server))
        verify(token, LicenseConfig.PUBLIC_KEY, deviceHash, now()) ?: error(context.getString(R.string.pro_error_key))
        prefs.edit().putString("license_key", key).putString("pro_token", token)
            .putInt("pro_devices", answer.devices).putInt("pro_max", answer.maxDevices).apply()
        _state.value = LicenseState.Pro(answer.devices, answer.maxDevices)
        _message.value = null
    }.onFailure { _message.value = it.message ?: "No se pudo activar la clave" }

    /** Frees this device's place, for moving the licence to another phone. */
    suspend fun deactivate(): Result<Unit> = runCatching {
        val key = prefs.getString("license_key", null) ?: error(context.getString(R.string.pro_error_no_license))
        post("/deactivate", """{"key":"$key","deviceHash":"$deviceHash"}""")
        prefs.edit().remove("pro_token").remove("license_key").remove("pro_devices").remove("pro_max").apply()
        _state.value = LicenseState.Locked(trialOver = true, offline = false)
    }.onFailure { _message.value = it.message ?: "No se pudo desactivar" }

    /** Asks the server to email the key of a purchase again. */
    suspend fun restore(email: String, orderId: String): Result<Unit> = runCatching {
        post("/restore", """{"email":${quote(email.trim())},"orderId":${quote(orderId.trim())}}""")
        _message.value = context.getString(R.string.pro_restore_sent)
    }.onFailure { _message.value = it.message ?: "No se pudo restaurar la compra" }

    /** Renews a pro token before it expires, quietly (a failure just leaves the saved one). */
    private suspend fun renewQuietly() {
        val key = prefs.getString("license_key", null) ?: return
        val answer = runCatching { post("/check", """{"key":"$key","deviceHash":"$deviceHash"}""") }.getOrNull() ?: return
        answer.token?.let { save("pro_token", it) }
        if (answer.maxDevices > 0) {
            prefs.edit().putInt("pro_devices", answer.devices).putInt("pro_max", answer.maxDevices).apply()
            (_state.value as? LicenseState.Pro)?.let { _state.value = it.copy(devices = answer.devices, maxDevices = answer.maxDevices) }
        }
    }

    private fun readSaved(name: String, now: Long): Claims? {
        val token = prefs.getString(name, null) ?: return null
        val claims = verify(token, LicenseConfig.PUBLIC_KEY, deviceHash, now, allowExpired = true) ?: return null
        val grace = if (claims.k == "pro") LicenseConfig.OFFLINE_GRACE_DAYS * DAY_MS else 0
        return claims.takeIf { it.e * 1000 + grace > now }
    }

    private fun save(name: String, token: String) = prefs.edit().putString(name, token).apply()

    private suspend fun post(path: String, body: String): Answer = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(LicenseConfig.API + path)
            .post(body.toRequestBody("application/json".toMediaType()))
            .header("Accept", "application/json")
            .build()
        http.newCall(request).execute().use { response ->
            val text = response.body.string()
            val answer = runCatching { json.decodeFromString<Answer>(text) }
                .getOrElse { throw IllegalStateException(context.getString(R.string.pro_error_server)) }
            if (!response.isSuccessful) throw IllegalStateException(answer.error ?: "HTTP ${response.code}")
            answer
        }
    }

    @Serializable
    private data class Answer(
        val status: Boolean = false,
        val data: Payload? = null,
        val error: String? = null,
    ) {
        val token get() = data?.token
        val state get() = data?.state
        val devices get() = data?.devices ?: 0
        val maxDevices get() = data?.maxDevices ?: 0
    }

    @Serializable
    private data class Payload(
        val token: String? = null,
        val state: String? = null,
        val daysLeft: Int = 0,
        val devices: Int = 0,
        val maxDevices: Int = 0,
        val expiresAt: String? = null,
    )

    companion object {
        private const val WIDEVINE = "edef8ba9-79d6-4ace-a3c8-27dcd51d21ed"
        private const val DAY_MS = 24 * 60 * 60 * 1000L

        /** Days left, rounded up (0 when it's over). */
        fun daysLeft(expiresAtSeconds: Long, nowMs: Long): Int =
            max(0, ((expiresAtSeconds * 1000 - nowMs + DAY_MS - 1) / DAY_MS).toInt())

        fun normalize(value: String) = value.uppercase().replace(Regex("[^A-Z0-9]"), "")

        private fun quote(value: String) = Json.encodeToString(String.serializer(), value)

        /**
         * The claims of [token], or null unless its signature is this server's, it is for
         * [deviceHash] and it hasn't expired at [nowMs]. Pure, so it can be tested.
         */
        internal fun verify(token: String, publicKeyBase64: String, deviceHash: String, nowMs: Long, allowExpired: Boolean = false): Claims? = runCatching {
            val parts = token.split('.')
            if (parts.size != 2) return null
            val decoder = java.util.Base64.getUrlDecoder()
            val key = KeyFactory.getInstance("EC")
                .generatePublic(X509EncodedKeySpec(java.util.Base64.getDecoder().decode(publicKeyBase64)))
            val signature = Signature.getInstance("SHA256withECDSA")
            signature.initVerify(key)
            signature.update(parts[0].toByteArray())
            if (!signature.verify(decoder.decode(parts[1]))) return null
            val claims = Json { ignoreUnknownKeys = true }
                .decodeFromString<Claims>(String(decoder.decode(parts[0])))
            claims.takeIf { it.d == deviceHash && (allowExpired || it.e * 1000 > nowMs) }
        }.getOrNull()
    }
}
