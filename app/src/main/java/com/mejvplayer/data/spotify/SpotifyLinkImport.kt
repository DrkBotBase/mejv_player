package com.mejvplayer.data.spotify

import com.mejvplayer.data.PrismLibrary
import com.mejvplayer.data.imports.MatchStatus
import com.mejvplayer.data.imports.TrackMatcher
import com.mejvplayer.data.imports.TrackToMatch
import com.mejvplayer.data.innertube.SearchFilter
import com.mejvplayer.data.innertube.YouTubeMusic
import com.mejvplayer.data.model.Song
import com.mejvplayer.data.model.SongItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlin.coroutines.coroutineContext

/**
 * Import a Spotify playlist from a link, with no account: MEJV's own API reads the playlist's
 * metadata (never its audio) and each song is looked up on YouTube Music with [TrackMatcher].
 */
class SpotifyLinkImport(
    private val http: OkHttpClient,
    private val ytm: YouTubeMusic,
    private val library: PrismLibrary,
) {
    @Serializable
    data class Playlist(
        val type: String = "playlist",
        val id: String? = null,
        val title: String? = null,
        val owner: String? = null,
        val thumbnail: String? = null,
        val url: String = "",
        val trackCount: Int = 0,
        /** Spotify's embed sends at most 100 songs, so a 100-song answer may be short. */
        val mayBeTruncated: Boolean = false,
        val tracks: List<LinkedTrack> = emptyList(),
    )

    @Serializable
    data class LinkedTrack(
        val position: Int = 0,
        val title: String? = null,
        val artist: String? = null,
        val album: String? = null,
        val durationMs: Long = 0,
        val thumbnail: String? = null,
        val url: String? = null,
        val id: String? = null,
    )

    @Serializable
    private data class Answer(val status: Boolean = false, val data: Playlist? = null, val error: String? = null)

    data class Progress(val done: Int, val total: Int)

    /** What one import did: the playlist made (when any song was found) and what needs attention. */
    data class Result(
        val playlistId: String?,
        val name: String,
        val matched: Int,
        val total: Int,
        val unsure: List<String>,
        val missing: List<String>,
        val mayBeTruncated: Boolean,
    )

    /** The playlist behind [link], read by MEJV's API. */
    suspend fun read(link: String): Playlist = withContext(Dispatchers.IO) {
        val url = API.toHttpUrl().newBuilder().addQueryParameter("url", normalize(link)).build()
        val request = Request.Builder().url(url).header("Accept", "application/json").build()
        http.newCall(request).execute().use { response ->
            val text = response.body.string()
            if (!response.isSuccessful) {
                val message = runCatching { json.decodeFromString(Answer.serializer(), text).error }.getOrNull()
                throw IllegalStateException(message ?: "HTTP ${response.code}")
            }
            parsePlaylist(text)
        }
    }

    /**
     * Reads [link] and saves its songs as a new playlist. [onProgress] gets each song looked up.
     * Only sure matches are saved; the rest come back in the result to show.
     */
    suspend fun import(link: String, onProgress: (Progress) -> Unit = {}): Result {
        val playlist = read(link)
        val matcher = TrackMatcher { query ->
            ytm.search(query, SearchFilter.SONGS).items.filterIsInstance<SongItem>().map { it.song }
        }
        val unique = playlist.tracks
            .filter { !it.title.isNullOrBlank() }
            .distinctBy { "${it.title}|${it.artist}|${it.durationMs}" }

        val songs = ArrayList<Song>()
        val unsure = ArrayList<String>()
        val missing = ArrayList<String>()
        onProgress(Progress(0, unique.size))

        unique.forEachIndexed { index, track ->
            coroutineContext.ensureActive()
            val title = track.title!!.trim()
            val found = runCatching {
                matcher.match(TrackToMatch(title, track.artist.orEmpty(), track.album, track.durationMs))
            }.getOrNull()

            when (found?.status) {
                MatchStatus.SURE -> found.song?.let { song -> if (songs.none { it.id == song.id }) songs += song }
                MatchStatus.REVIEW -> unsure += title
                else -> missing += title
            }

            onProgress(Progress(index + 1, unique.size))
            if (index + 1 < unique.size) delay(MATCH_GAP_MS)
        }

        val name = playlist.title?.trim()?.takeIf { it.isNotEmpty() } ?: "Spotify"
        val id = if (songs.isEmpty()) null else withContext(Dispatchers.IO) {
            library.create(name, songs, "Importada de Spotify")
        }
        return Result(id, name, songs.size, unique.size, unsure, missing, playlist.mayBeTruncated)
    }

    companion object {
        /** MEJV's read-only route (bot/mejv: routes/api.js). */
        const val API = "https://mejv.pro/api/player/spotify/playlist"

        /** A pause between searches, so YouTube Music isn't hammered by a long playlist. */
        const val MATCH_GAP_MS = 350L

        private val json = Json { ignoreUnknownKeys = true }

        /** The playlist in [text] (the API's answer); throws with its message when there is none. */
        internal fun parsePlaylist(text: String): Playlist {
            val answer = runCatching { json.decodeFromString(Answer.serializer(), text) }
                .getOrElse { throw IllegalStateException("Respuesta no válida del servicio") }
            return answer.data ?: throw IllegalStateException(answer.error ?: "El servicio no devolvió la playlist")
        }

        /** Whether [text] looks like a Spotify link the import accepts. */
        fun isLink(text: String): Boolean {
            val t = text.trim()
            return t.startsWith("spotify:") ||
                Regex("^(https?://)?(open\\.)?spotify\\.com/", RegexOption.IGNORE_CASE).containsMatchIn(t) ||
                Regex("^https?://spotify\\.link/", RegexOption.IGNORE_CASE).containsMatchIn(t)
        }

        /** `spotify:playlist:ID` (as the Spotify app shares it) as the address the API reads. */
        fun normalize(text: String): String {
            val t = text.trim()
            val m = Regex("^spotify:(playlist|album|track):([A-Za-z0-9]+)$").find(t) ?: return t
            return "https://open.spotify.com/${m.groupValues[1]}/${m.groupValues[2]}"
        }
    }
}
