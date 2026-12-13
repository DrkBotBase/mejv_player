package com.mejvplayer

import com.mejvplayer.data.spotify.SpotifyLinkImport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Spotify link import's link handling and its reading of MEJV's API answer. */
class SpotifyLinkImportTest {
    @Test fun takesTheLinksTheApiCanRead() {
        assertTrue(SpotifyLinkImport.isLink("https://open.spotify.com/playlist/1pPJFqq1aWCdW7ee351f9D?si=x"))
        assertTrue(SpotifyLinkImport.isLink("open.spotify.com/playlist/1pPJFqq1aWCdW7ee351f9D"))
        assertTrue(SpotifyLinkImport.isLink("https://spotify.link/abc"))
        assertTrue(SpotifyLinkImport.isLink("spotify:playlist:1pPJFqq1aWCdW7ee351f9D"))
        assertFalse(SpotifyLinkImport.isLink("https://music.youtube.com/playlist?list=PL123"))
        assertFalse(SpotifyLinkImport.isLink(""))
    }

    @Test fun turnsTheAppSRUriIntoAnAddress() {
        assertEquals(
            "https://open.spotify.com/playlist/1pPJFqq1aWCdW7ee351f9D",
            SpotifyLinkImport.normalize("spotify:playlist:1pPJFqq1aWCdW7ee351f9D"),
        )
        // Any other link is passed on as typed.
        assertEquals(
            "https://open.spotify.com/playlist/abc?si=x",
            SpotifyLinkImport.normalize("https://open.spotify.com/playlist/abc?si=x"),
        )
    }

    @Test fun readsTheApiAnswer() {
        val playlist = SpotifyLinkImport.parsePlaylist(
            """
            {"status":true,"data":{
              "type":"playlist","id":"abc","title":"Mis pistas","owner":"mejv_",
              "trackCount":2,"mayBeTruncated":true,
              "tracks":[
                {"position":1,"title":"Menergy","artist":"Patrick Cowley","album":"Menergy","durationMs":521000,"id":"t1"},
                {"position":2,"title":"Loop","artist":"Jerri","durationMs":138000,"id":"t2"}
              ]}}
            """.trimIndent()
        )
        assertEquals("Mis pistas", playlist.title)
        assertEquals("mejv_", playlist.owner)
        assertEquals(2, playlist.tracks.size)
        assertEquals(521000L, playlist.tracks[0].durationMs)
        assertEquals("Loop", playlist.tracks[1].title)
        assertTrue(playlist.mayBeTruncated)
    }

    @Test fun explainsAnApiError() {
        val error = assertThrows(IllegalStateException::class.java) {
            SpotifyLinkImport.parsePlaylist("""{"status":false,"error":"Ese enlace no es de Spotify."}""")
        }
        assertEquals("Ese enlace no es de Spotify.", error.message)
    }
}
