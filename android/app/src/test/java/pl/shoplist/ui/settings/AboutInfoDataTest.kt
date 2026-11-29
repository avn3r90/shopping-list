package pl.shoplist.ui.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AboutInfoDataTest {

    @Test
    fun `license highlights and library groups contain complete non-empty entries`() {
        assertTrue(AppAboutInfo.LICENSE_NAME.contains("GPLv3"))
        assertTrue(AppAboutInfo.licenseHighlights.size >= 4)
        assertTrue(AppAboutInfo.licenseHighlights.all { it.title.isNotBlank() && it.description.isNotBlank() })

        assertTrue(AppAboutInfo.libraryGroups.size >= 4)
        val allLibs = AppAboutInfo.libraryGroups.flatMap { it.items }
        assertTrue(allLibs.any { it.name.contains("Room") })
        assertTrue(allLibs.any { it.name.contains("Jetpack Compose") })
        assertTrue(allLibs.any { it.name.contains("jsoup") && it.license == "MIT" })
        assertTrue(allLibs.any { it.name.contains("Go") })
        assertTrue(allLibs.any { it.name.contains("Caddy") })
        assertFalse(allLibs.any { it.name.isBlank() || it.version.isBlank() || it.license.isBlank() || it.purpose.isBlank() })
    }
}
