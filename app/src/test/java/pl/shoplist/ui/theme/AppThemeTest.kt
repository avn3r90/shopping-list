package pl.shoplist.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.shoplist.data.local.SessionConfig

class AppThemeTest {

    @Test
    fun `six themes are available including paper and custom theme`() {
        assertEquals(6, AppTheme.entries.size)
        assertFalse(AppTheme.DARK.isLight)
        assertTrue(AppTheme.LIGHT.isLight)
        assertFalse(AppTheme.AMOLED.isLight)
        assertFalse(AppTheme.HIGH_CONTRAST.isLight)
        assertTrue(AppTheme.PAPER.isLight)

        assertEquals(Color(0xFF000000), AppTheme.AMOLED.previewBackground)
        assertEquals(Color(0xFF000000), AppTheme.HIGH_CONTRAST.previewBackground)
        assertEquals(Color(0xFFFAF3E0), AppTheme.PAPER.previewBackground)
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

    @Test
    fun `fontScaleForPt clamps to 12-24pt range and scales relative to 16pt`() {
        assertEquals(1.0f, fontScaleForPt(SessionConfig.DEFAULT_FONT_SIZE_PT), 0.0001f)
        assertEquals(0.75f, fontScaleForPt(12), 0.0001f)
        assertEquals(1.5f, fontScaleForPt(24), 0.0001f)
        assertEquals(17f / 16f, fontScaleForPt(17), 0.0001f)
        assertEquals(SessionConfig.MIN_FONT_SIZE_PT, SessionConfig.clampFontSizePt(5))
        assertEquals(SessionConfig.MAX_FONT_SIZE_PT, SessionConfig.clampFontSizePt(40))
        assertEquals(SessionConfig.MIN_ITEM_FONT_SIZE_PT, SessionConfig.clampItemFontSizePt(5))
        assertEquals(SessionConfig.MAX_ITEM_FONT_SIZE_PT, SessionConfig.clampItemFontSizePt(40))
        assertEquals(SessionConfig.MIN_QUANTITY_FONT_SIZE_PT, SessionConfig.clampQuantityFontSizePt(5))
        assertEquals(SessionConfig.MAX_QUANTITY_FONT_SIZE_PT, SessionConfig.clampQuantityFontSizePt(40))
    }

    @Test
    fun `authorNickColor assigns distinct colors to current user and other users`() {
        val primary = Color(0xFF4ADE80) // matches first dark palette color
        val others = listOf("u2", "u3", "u4")

        val myColor = authorNickColor("u1", "u1", primary, isLightBackground = false, otherAuthorIds = others)
        assertEquals(primary, myColor)

        val otherColors = others.map { id ->
            authorNickColor(id, "u1", primary, isLightBackground = false, otherAuthorIds = others)
        }
        assertEquals(3, otherColors.distinct().size)
        assertFalse(primary in otherColors)
    }
}
