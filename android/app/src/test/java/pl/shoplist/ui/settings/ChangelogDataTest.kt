package pl.shoplist.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.shoplist.BuildConfig

class ChangelogDataTest {

    @Test
    fun `latest changelog entry matches current app version`() {
        val latest = AppChangelog.latest
        assertEquals("v${BuildConfig.VERSION_NAME}", latest.version)
        assertTrue(latest.notes.isNotBlank())
    }
}
