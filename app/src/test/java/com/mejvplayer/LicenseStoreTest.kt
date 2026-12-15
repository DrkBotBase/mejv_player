package com.mejvplayer

import com.mejvplayer.data.license.LicenseStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64

/** The licence tokens: only the server's signature, for this device, and unexpired. */
class LicenseStoreTest {
    private val pair: KeyPair = KeyPairGenerator.getInstance("EC")
        .apply { initialize(ECGenParameterSpec("secp256r1")) }
        .generateKeyPair()
    private val publicKey = Base64.getEncoder().encodeToString(pair.public.encoded)
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val device = "a".repeat(64)
    private val now = 1_000_000L
    private val valid = """{"v":1,"k":"trial","d":"$device","e":2000}"""

    private fun token(claims: String): String {
        val body = encoder.encodeToString(claims.toByteArray())
        val signature = Signature.getInstance("SHA256withECDSA").run {
            initSign(pair.private)
            update(body.toByteArray())
            sign()
        }
        return "$body.${encoder.encodeToString(signature)}"
    }

    @Test fun readsATokenMadeForThisDevice() {
        val claims = LicenseStore.verify(token(valid), publicKey, device, now)
        assertNotNull(claims)
        assertEquals("trial", claims!!.k)
    }

    @Test fun refusesAnotherDevice() {
        assertNull(LicenseStore.verify(token(valid), publicKey, "b".repeat(64), now))
    }

    @Test fun refusesAnExpiredToken() {
        assertNull(LicenseStore.verify(token(valid), publicKey, device, 3_000_000))
    }

    @Test fun canReadAnExpiredOneForTheGrace() {
        assertNotNull(LicenseStore.verify(token(valid), publicKey, device, 3_000_000, allowExpired = true))
    }

    @Test fun refusesAnEditedToken() {
        val signature = token(valid).substringAfter('.')
        val edited = encoder.encodeToString("""{"v":1,"k":"pro","d":"$device","e":9999999999}""".toByteArray())
        assertNull(LicenseStore.verify("$edited.$signature", publicKey, device, now))
    }

    @Test fun normalizesAKey() {
        assertEquals("ABCDE12345", LicenseStore.normalize("abcde-12345"))
    }

    @Test fun countsTheDaysLeft() {
        val day = 86_400L
        assertEquals(7, LicenseStore.daysLeft(7 * day, 0))
        assertEquals(1, LicenseStore.daysLeft(day, 0))
        assertEquals(0, LicenseStore.daysLeft(0, 0))
    }
}
