package com.eyadmkv.mawja.core.playback

import androidx.media3.common.MimeTypes
import com.eyadmkv.mawja.core.model.BroadcastStations
import com.eyadmkv.mawja.core.model.Station
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the player is handed for one of the broadcaster's stations.
 *
 * 1.0.8 played none of them: the station table holds the broadcaster's own web page, and the app
 * copied the artwork across but not the rendition, so the player was given a web page labelled as
 * HLS. These assertions pin the two halves of that: the rendition replaces the page, and the item
 * says it is HLS.
 */
class BroadcastPlaybackTest {

    @Test
    fun `a broadcaster's row holds the page, so its playback must not be the page`() {
        val station = BroadcastStations.station("nma-general-program")!!

        assertTrue(
            "the broadcaster's row is expected to hold the page",
            station.streamUrl.startsWith("https://www.maspero.eg/"),
        )
        assertNotEquals(station.streamUrl, station.broadcastPlayback(RENDITION, artworkUrl = null).url)
        assertEquals(RENDITION, station.broadcastPlayback(RENDITION, artworkUrl = null).url)
    }

    @Test
    fun `a broadcast's playback is HLS, because a rendition is a playlist`() {
        val playback = BroadcastStations.station("nma-voice-of-arabs")!!
            .broadcastPlayback(RENDITION, artworkUrl = null)

        assertEquals(MimeTypes.APPLICATION_M3U8, playback.mimeType)
        assertEquals("application/x-mpegURL", playback.mimeType)
    }

    @Test
    fun `the live frame is the artwork and the station's mark is the fallback`() {
        val station = BroadcastStations.station("nma-middle-east")!!

        assertEquals(FRAME, station.broadcastPlayback(RENDITION, artworkUrl = FRAME).artworkUrl)
        assertEquals(station.logoUrl, station.broadcastPlayback(RENDITION, artworkUrl = null).artworkUrl)
    }

    @Test
    fun `the station itself is left alone, so nothing can store a signed url`() {
        val station = BroadcastStations.station("nma-culture-and-drama")!!

        station.broadcastPlayback(RENDITION, artworkUrl = FRAME)

        assertEquals("https://www.maspero.eg/stream/12", station.streamUrl)
        assertTrue(station.streamUrl.startsWith("https://www.maspero.eg/"))
    }

    @Test
    fun `every station the broadcaster ships resolves to audio`() {
        val stations = BroadcastStations.stations()

        assertEquals(4, stations.size)
        for (station in stations) {
            assertTrue(
                "${station.id} has no live video to resolve",
                BroadcastStations.videoId(station.id) != null,
            )
            assertEquals(RENDITION, station.broadcastPlayback(RENDITION, null).url)
        }
    }

    @Test
    fun `an ordinary station is not given a rendition`() {
        val ordinary = Station(id = "radio-browser-1", name = "نجوم إف إم", streamUrl = "https://example.net/live.mp3")

        assertNull(BroadcastStations.videoId(ordinary.id))
        assertEquals(false, BroadcastStations.isBroadcast(ordinary.id))
    }

    private companion object {
        /** The shape of the audio rendition the broadcaster's master names, December 2026. */
        const val RENDITION =
            "https://live.eu-north-1b.cf.dmcdn.net/sec2(token)/dm/010/3/x8n6dt3/s/live-aac-128.m3u8"

        const val FRAME = "https://s1.dmcdn.net/v/V9o9d1h7kWHjtuGlJ/x720"
    }
}
