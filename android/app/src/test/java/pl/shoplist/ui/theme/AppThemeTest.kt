package pl.shoplist.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppThemeTest {

    @Test
    fun `four themes are available with expected light and black properties`() {
        assertEquals(4, AppTheme.entries.size)
        assertFalse(AppTheme.DARK.isLight)
        assertTrue(AppTheme.LIGHT.isLight)
        assertFalse(AppTheme.AMOLED.isLight)
        assertFalse(AppTheme.HIGH_CONTRAST.isLight)

        assertEquals(Color(0xFF000000), AppTheme.AMOLED.previewBackground)
        assertEquals(Color(0xFF000000), AppTheme.HIGH_CONTRAST.previewBackground)
    }
}
