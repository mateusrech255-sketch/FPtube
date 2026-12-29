package br.com.fpagency.fptube.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun testIsRemoteVersionNewerNumericAndSemver() {
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0.1", "1.0.2"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0.2", "1.0.10"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0.1", "1.1.0"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0.1", "2.0.0"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0.1-debug", "1.0.2"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0.1", "v1.0.2"))

        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0.1", "1.0.1"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0.1", "1.0.0"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0.1", "0.9.9"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.1", "1.1.0"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0.1-debug", "1.0.1"))

        // Pre-releases never force stable users to update
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0.1", "1.0.2-beta1"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0.1", "1.0.2-rc1"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0.1", "2.0.0-alpha"))
    }

    @Test
    fun testExtractLatestFromGitHubRollingApkRelease() {
        val rollingJson = """
            [
              {
                "tag_name": "FPtube-APK",
                "name": "FPtube APK",
                "draft": false,
                "prerelease": false,
                "assets": [
                  { "name": "fptube-v1.0.2.apk" },
                  { "name": "app-play-release.apk" }
                ]
              }
            ]
        """.trimIndent()

        val result = AppUpdateChecker.extractLatestFromGitHubReleasesJson(rollingJson)
        assertNotNull(result)
        assertEquals("1.0.2", result?.version)
        assertEquals(AppUpdateChecker.OFFICIAL_UPDATE_URL, result?.updateUrl)
    }

    @Test
    fun testExtractLatestFromGitHubMultiReleaseSkipsDraftAndPreRelease() {
        val multiJson = """
            [
              { "tag_name": "v1.0.0", "draft": false, "prerelease": false, "assets": [] },
              { "tag_name": "v9.9.9", "draft": true, "prerelease": false, "assets": [] },
              { "tag_name": "v2.0.0-beta", "draft": false, "prerelease": true, "assets": [] },
              { "tag_name": "v1.0.3", "draft": false, "prerelease": false, "assets": [] }
            ]
        """.trimIndent()

        val result = AppUpdateChecker.extractLatestFromGitHubReleasesJson(multiJson)
        assertNotNull(result)
        assertEquals("1.0.3", result?.version)
        assertEquals(AppUpdateChecker.OFFICIAL_UPDATE_URL, result?.updateUrl)
    }

    @Test
    fun testExtractLatestFromOfficialPagePayloadAndUrlSanitization() {
        val manifestJson = """
            {
              "latestVersion": "1.0.4",
              "updateUrl": "https://fpagency.com.br/fptube"
            }
        """.trimIndent()
        val manifestResult = AppUpdateChecker.extractLatestFromOfficialPagePayload(manifestJson)
        assertNotNull(manifestResult)
        assertEquals("1.0.4", manifestResult?.version)
        assertEquals("https://fpagency.com.br/fptube", manifestResult?.updateUrl)

        val htmlPayload = """
            <html>
              <head><script src="jquery-3.7.1.min.js"></script></head>
              <body>
                <p>Versão de biblioteca 9.8.7 não deve ser capturada</p>
                <a href="/downloads/fptube-v1.0.5.apk">Baixar</a>
              </body>
            </html>
        """.trimIndent()
        val htmlResult = AppUpdateChecker.extractLatestFromOfficialPagePayload(htmlPayload)
        assertNotNull(htmlResult)
        assertEquals("1.0.5", htmlResult?.version)
        assertEquals(AppUpdateChecker.OFFICIAL_UPDATE_URL, htmlResult?.updateUrl)

        val htmlNoMarker = "<html><body><script src=\"jquery-3.7.1.min.js\"></script></body></html>"
        assertNull(AppUpdateChecker.extractLatestFromOfficialPagePayload(htmlNoMarker))

        assertEquals(
            AppUpdateChecker.OFFICIAL_UPDATE_URL,
            AppUpdateChecker.sanitizeUpdateUrl("http://fpagency.com.br/fptube")
        )
        assertEquals(
            AppUpdateChecker.OFFICIAL_UPDATE_URL,
            AppUpdateChecker.sanitizeUpdateUrl("https://evil.example.com/apk")
        )
        assertEquals(
            "https://github.com/mateusrech255-sketch/FPtube/releases/latest",
            AppUpdateChecker.sanitizeUpdateUrl("https://github.com/mateusrech255-sketch/FPtube/releases/latest")
        )
    }
}
