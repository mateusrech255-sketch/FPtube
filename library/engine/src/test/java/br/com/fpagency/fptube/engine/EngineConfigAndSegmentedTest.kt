package br.com.fpagency.fptube.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.security.MessageDigest

class EngineConfigAndSegmentedTest {

    @Test
    fun `parseAndValidateRulesJson accepts valid schema and verifies sha256`() {
        val schema = 1
        val version = "2026.11.22-1"
        val desktopUa = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/143.0.0.0"
        val mobileUa = "Mozilla/5.0 (Linux; Android 15; Pixel) Chrome/130.0.0.0 Mobile"
        val pipedHost = "https://pipedapi.kavin.rocks"
        val innerTubeVer = "19.09.37"
        val minSize = 2_097_152L
        val chunkSize = 4_194_304L
        val maxConns = 6

        val payload = "$schema|$version|$desktopUa|$mobileUa|$pipedHost|$innerTubeVer|$minSize|$chunkSize|$maxConns"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(payload.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

        val json = """
            {
              "schemaVersion": $schema,
              "rulesVersion": "$version",
              "desktopUserAgent": "$desktopUa",
              "mobileUserAgent": "$mobileUa",
              "pipedFallbackHost": "$pipedHost",
              "innerTubeAndroidVersion": "$innerTubeVer",
              "segmentedMinSizeBytes": $minSize,
              "segmentedChunkSizeBytes": $chunkSize,
              "segmentedMaxConnections": $maxConns,
              "configSha256": "$digest"
            }
        """.trimIndent()

        val parsed = EngineConfigUpdater.parseAndValidateRulesJson(json)
        assertNotNull(parsed)
        assertEquals(version, parsed?.rulesVersion)
        assertEquals(6, parsed?.segmentedMaxConnections)
        assertEquals(pipedHost, parsed?.pipedFallbackHost)
    }

    @Test
    fun `parseAndValidateRulesJson rejects insecure piped host or tampered sha256`() {
        val httpJson = """
            {
              "schemaVersion": 1,
              "rulesVersion": "2026.11.22",
              "pipedFallbackHost": "http://pipedapi.kavin.rocks"
            }
        """.trimIndent()
        assertNull(EngineConfigUpdater.parseAndValidateRulesJson(httpJson))

        val ssrfJson = """
            {
              "schemaVersion": 1,
              "rulesVersion": "2026.11.22",
              "pipedFallbackHost": "https://127.0.0.1/internal"
            }
        """.trimIndent()
        assertNull(EngineConfigUpdater.parseAndValidateRulesJson(ssrfJson))

        val badHashJson = """
            {
              "schemaVersion": 1,
              "rulesVersion": "2026.11.22",
              "configSha256": "0000000000000000000000000000000000000000000000000000000000000000"
            }
        """.trimIndent()
        assertNull(EngineConfigUpdater.parseAndValidateRulesJson(badHashJson))

        val wrongSchemaJson = """
            {
              "schemaVersion": 99,
              "rulesVersion": "2026.11.22"
            }
        """.trimIndent()
        assertNull(EngineConfigUpdater.parseAndValidateRulesJson(wrongSchemaJson))
    }

    @Test
    fun `SegmentedDownloader buildSegmentPlan adapts chunk sizes cleanly`() {
        assertNull(SegmentedDownloader.buildSegmentPlan(1024L * 1024L, 2L * 1024L * 1024L, 4L * 1024L * 1024L, 6))

        val mediumPlan = SegmentedDownloader.buildSegmentPlan(
            totalBytes = 12L * 1024L * 1024L,
            minSizeBytes = 2L * 1024L * 1024L,
            preferredChunkSize = 4L * 1024L * 1024L,
            maxConnections = 6
        )
        assertNotNull(mediumPlan)
        assertEquals(6, mediumPlan?.totalChunks)
        assertEquals(6, mediumPlan?.workerCount)

        val largePlan = SegmentedDownloader.buildSegmentPlan(
            totalBytes = 100L * 1024L * 1024L,
            minSizeBytes = 2L * 1024L * 1024L,
            preferredChunkSize = 4L * 1024L * 1024L,
            maxConnections = 6
        )
        assertNotNull(largePlan)
        assertEquals(25, largePlan?.totalChunks)
        assertEquals(6, largePlan?.workerCount)
    }

    @Test
    fun `SegmentedDownloader parses Content-Range and speed limits`() {
        assertEquals(1234567L, SegmentedDownloader.parseContentRangeTotal("bytes 0-0/1234567"))
        assertNull(SegmentedDownloader.parseContentRangeTotal("bytes */*"))
        assertEquals(0L, SegmentedDownloader.parseSpeedLimitBytesPerSec("Ilimitado"))
        assertEquals(125_000L, SegmentedDownloader.parseSpeedLimitBytesPerSec("1 Mbps"))
        assertEquals(62_500L, SegmentedDownloader.parseSpeedLimitBytesPerSec("500 Kbps"))
    }

    @Test
    fun `SegmentedDownloader stripRangeParam removes range query cleanly in any position`() {
        assertEquals(
            "https://rr1.googlevideo.com/videoplayback?expire=123&clen=999",
            SegmentedDownloader.stripRangeParam("https://rr1.googlevideo.com/videoplayback?range=0-100&expire=123&clen=999")
        )
        assertEquals(
            "https://rr1.googlevideo.com/videoplayback?expire=123&clen=999",
            SegmentedDownloader.stripRangeParam("https://rr1.googlevideo.com/videoplayback?expire=123&range=0-100&clen=999")
        )
        assertEquals(
            "https://rr1.googlevideo.com/videoplayback?expire=123",
            SegmentedDownloader.stripRangeParam("https://rr1.googlevideo.com/videoplayback?expire=123&range=0-100")
        )
    }

    @Test
    fun `TikTokExtractor parseTikWmJson omits watermark-free streams when allowWatermarkRemoval is false`() {
        val sampleJson = """
            {
              "code": 0,
              "data": {
                "id": "7123456",
                "title": "Sample",
                "duration": 15,
                "hdplay": "http://cdn.example.com/hd_nowm.mp4",
                "play": "http://cdn.example.com/sd_nowm.mp4",
                "wmplay": "http://cdn.example.com/wm.mp4",
                "music": "http://cdn.example.com/audio.mp3"
              }
            }
        """.trimIndent()

        val playEdition = TikTokExtractor.parseTikWmJson(
            "https://www.tiktok.com/@user/video/7123456",
            sampleJson,
            allowWatermarkRemoval = false
        )
        assertNotNull(playEdition)
        val playFormatIds = playEdition!!.consolidatedFormats.map { it.formatId }
        assertEquals(listOf("tiktok_wm", "tiktok_audio"), playFormatIds)
        assertEquals("https://cdn.example.com/wm.mp4", playEdition.mediaUrl)

        val fossEdition = TikTokExtractor.parseTikWmJson(
            "https://www.tiktok.com/@user/video/7123456",
            sampleJson,
            allowWatermarkRemoval = true
        )
        assertNotNull(fossEdition)
        val fossFormatIds = fossEdition!!.consolidatedFormats.map { it.formatId }
        assertEquals(listOf("tiktok_hd_nowm", "tiktok_sd_nowm", "tiktok_wm", "tiktok_audio"), fossFormatIds)
        assertEquals("https://cdn.example.com/hd_nowm.mp4", fossEdition.mediaUrl)
    }
}
