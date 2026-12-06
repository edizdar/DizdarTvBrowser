package com.eroldizdar.dizdartvbrowser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {

    @Test
    fun normalizeInputToUrl_handlesUrlsDomainsAndQueries() {
        assertEquals("https://www.google.com", StreamSniffer.normalizeInputToUrl("   "))
        assertEquals("https://eroldizdar.tr", StreamSniffer.normalizeInputToUrl("https://eroldizdar.tr"))
        assertEquals("http://example.com", StreamSniffer.normalizeInputToUrl("http://example.com"))
        assertEquals("https://youtube.com", StreamSniffer.normalizeInputToUrl("youtube.com"))
        assertTrue(StreamSniffer.normalizeInputToUrl("android tv browser").startsWith("https://www.google.com/search?q="))
    }

    @Test
    fun adBlocker_detectsKnownAdDomains() {
        assertTrue(StreamSniffer.isBlockedAdUrl("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js"))
        assertTrue(StreamSniffer.isBlockedAdUrl("https://cdn.popads.net/pop.js"))
        assertFalse(StreamSniffer.isBlockedAdUrl("https://www.eroldizdar.tr"))
    }

    @Test
    fun streamClassifier_identifiesMediaStreamsAndIgnoresAssets() {
        assertEquals("HLS (M3U8)", StreamSniffer.classifyStreamUrl("https://cdn.example.com/live/master.m3u8?token=abc"))
        assertEquals("IPTV (M3U)", StreamSniffer.classifyStreamUrl("https://example.com/playlist.m3u"))
        assertEquals("MP4 Video", StreamSniffer.classifyStreamUrl("https://cdn.example.com/movie.mp4"))
        assertNull(StreamSniffer.classifyStreamUrl("https://cdn.example.com/app.js"))
        assertNull(StreamSniffer.classifyStreamUrl("https://cdn.example.com/logo.png"))
    }

    @Test
    fun parseM3uContent_extractsChannelsAndGroups() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1 group-title="News",TRT World
            https://example.com/trtworld.m3u8
            #EXTINF:-1 group-title="Sports",Sports HD
            https://example.com/sports.m3u8
        """.trimIndent()

        val channels = StreamSniffer.parseM3uContent(m3u)
        assertEquals(2, channels.size)
        assertEquals("TRT World", channels[0].name)
        assertEquals("News", channels[0].group)
        assertEquals("https://example.com/trtworld.m3u8", channels[0].url)
        assertEquals("Sports HD", channels[1].name)
        assertEquals("Sports", channels[1].group)
    }

    @Test
    fun updateChecker_comparesSemanticVersionsCorrectly() {
        assertTrue(UpdateChecker.isNewerVersion("1.0.1", "1.0.0"))
        assertTrue(UpdateChecker.isNewerVersion("v1.1.0", "1.0.9"))
        assertTrue(UpdateChecker.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(UpdateChecker.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(UpdateChecker.isNewerVersion("0.9.9", "1.0.0"))
    }
}
