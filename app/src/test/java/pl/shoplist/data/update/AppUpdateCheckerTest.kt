package pl.shoplist.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun `isNewerVersion compares semantic versions accurately`() {
        assertTrue(GitHubReleaseParser.isNewerVersion("0.1.7", "0.1.6"))
        assertTrue(GitHubReleaseParser.isNewerVersion("v0.2.0", "0.1.9"))
        assertTrue(GitHubReleaseParser.isNewerVersion("1.0.0", "0.9.9"))
        assertFalse(GitHubReleaseParser.isNewerVersion("0.1.6", "0.1.6"))
        assertFalse(GitHubReleaseParser.isNewerVersion("0.1.5", "0.1.6"))
    }

    @Test
    fun `parseLatestRelease prefers apk asset url over html page`() {
        val json = """
            {
              "tag_name": "v0.1.7",
              "draft": false,
              "prerelease": false,
              "html_url": "https://github.com/avn3r90/shopping-list/releases/tag/v0.1.7",
              "body": "- Poprawki wydajności",
              "assets": [
                {
                  "name": "shoplist-v0.1.7.apk",
                  "browser_download_url": "https://github.com/avn3r90/shopping-list/releases/download/v0.1.7/shoplist-v0.1.7.apk"
                }
              ]
            }
        """.trimIndent()

        val update = GitHubReleaseParser.parseLatestRelease(json, "0.1.6")
        assertNotNull(update)
        assertEquals("0.1.7", update!!.versionName)
        assertEquals(
            "https://github.com/avn3r90/shopping-list/releases/download/v0.1.7/shoplist-v0.1.7.apk",
            update.downloadUrl
        )
        assertEquals("- Poprawki wydajności", update.releaseNotes)
    }

    @Test
    fun `parseLatestRelease falls back to html_url and skips drafts or older versions`() {
        val noAssetJson = """
            {
              "tag_name": "v0.1.7",
              "draft": false,
              "prerelease": false,
              "html_url": "https://github.com/avn3r90/shopping-list/releases/tag/v0.1.7",
              "assets": []
            }
        """.trimIndent()
        val fallback = GitHubReleaseParser.parseLatestRelease(noAssetJson, "0.1.6")
        assertNotNull(fallback)
        assertEquals("https://github.com/avn3r90/shopping-list/releases/tag/v0.1.7", fallback!!.downloadUrl)

        val draftJson = """
            {
              "tag_name": "v0.2.0",
              "draft": true,
              "html_url": "https://github.com/avn3r90/shopping-list/releases/tag/v0.2.0"
            }
        """.trimIndent()
        assertNull(GitHubReleaseParser.parseLatestRelease(draftJson, "0.1.6"))

        val sameVersionJson = """
            {
              "tag_name": "v0.1.6",
              "html_url": "https://github.com/avn3r90/shopping-list/releases/tag/v0.1.6"
            }
        """.trimIndent()
        assertNull(GitHubReleaseParser.parseLatestRelease(sameVersionJson, "0.1.6"))
    }

    @Test
    fun `isTrustedGitHubUrl rejects untrusted or non-https urls`() {
        assertTrue(GitHubReleaseParser.isTrustedGitHubUrl("https://github.com/avn3r90/shopping-list/releases"))
        assertTrue(GitHubReleaseParser.isTrustedGitHubUrl("https://objects.githubusercontent.com/file.apk"))
        assertFalse(GitHubReleaseParser.isTrustedGitHubUrl("http://github.com/avn3r90/shopping-list"))
        assertFalse(GitHubReleaseParser.isTrustedGitHubUrl("https://evil-github.com/file.apk"))
    }

    @Test
    fun `parseReleasesList prefers newest release with apk asset over newer release without apk`() {
        val json = """
            [
              {
                "tag_name": "v0.2.13",
                "draft": false,
                "prerelease": false,
                "html_url": "https://github.com/avn3r90/shopping-list/releases/tag/v0.2.13",
                "assets": []
              },
              {
                "tag_name": "v0.2.12",
                "draft": false,
                "prerelease": false,
                "html_url": "https://github.com/avn3r90/shopping-list/releases/tag/v0.2.12",
                "assets": [
                  {
                    "name": "shoplist-v0.2.12.apk",
                    "browser_download_url": "https://github.com/avn3r90/shopping-list/releases/download/v0.2.12/shoplist-v0.2.12.apk"
                  }
                ]
              }
            ]
        """.trimIndent()

        val update = GitHubReleaseParser.parseReleasesList(json, "0.2.11")
        assertNotNull(update)
        assertEquals("0.2.12", update!!.versionName)
        assertTrue(update.downloadUrl.endsWith(".apk"))
    }
}
