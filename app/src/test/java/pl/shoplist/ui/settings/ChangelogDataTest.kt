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

    @Test
    fun `recentEntries returns last 3 releases ordered newest first`() {
        val recent = AppChangelog.recentEntries(3)
        assertEquals(3, recent.size)
        assertEquals("v0.2.12", recent[0].version)
        assertEquals("v0.2.11", recent[1].version)
        assertEquals("v0.2.10", recent[2].version)
    }
}
