package pl.shoplist.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppThemeTest {

    @Test
    fun `five themes are available including custom theme`() {
        assertEquals(5, AppTheme.entries.size)
        assertFalse(AppTheme.DARK.isLight)
        assertTrue(AppTheme.LIGHT.isLight)
        assertFalse(AppTheme.AMOLED.isLight)
        assertFalse(AppTheme.HIGH_CONTRAST.isLight)

        assertEquals(Color(0xFF000000), AppTheme.AMOLED.previewBackground)
        assertEquals(Color(0xFF000000), AppTheme.HIGH_CONTRAST.previewBackground)
    }

    @Test
    fun `buildCustomColorScheme chooses readable contrasting on-colors`() {
        val lightCustom = CustomThemeColors(
            backgroundArgb = 0xFFFFFFFFL,
            surfaceArgb = 0xFFF0F2F5L,
            primaryArgb = 0xFFFFE600L, // bright yellow accent -> needs dark onPrimary
            textArgb = 0xFF14171CL,
            secondaryArgb = 0xFF1D5FD6L // dark blue -> needs white onSecondary
        )
        val scheme = buildCustomColorScheme(lightCustom)

        assertEquals(Color(0xFFFFFFFF), scheme.background)
        assertEquals(Color(0xFF14171C), scheme.onBackground)
        assertTrue(scheme.onPrimary.luminance() < 0.1f)
        assertTrue(scheme.onSecondary.luminance() > 0.9f)
    }

    @Test
    fun `contrastRatio detects low vs high contrast pairs`() {
        assertTrue(contrastRatio(Color.Black, Color.White) > 20f)
        assertTrue(contrastRatio(Color(0xFF222222), Color(0xFF2B2B2B)) < 1.5f)
    }
}
