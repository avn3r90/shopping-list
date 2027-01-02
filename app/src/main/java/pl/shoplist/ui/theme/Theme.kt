package pl.shoplist.ui.theme

import android.app.Activity
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import pl.shoplist.data.local.SessionConfig
import kotlin.math.max
import kotlin.math.min

enum class AppTheme(
    val label: String,
    val description: String,
    val isLight: Boolean,
    val previewBackground: Color,
    val previewSurface: Color,
    val previewAccent: Color
) {
    DARK(
        label = "Ciemny",
        description = "Stonowany grafitowy interfejs na co dzień",
        isLight = false,
        previewBackground = Color(0xFF121316),
        previewSurface = Color(0xFF1E2028),
        previewAccent = Color(0xFF6EA8FE)
    ),
    LIGHT(
        label = "Jasny",
        description = "Czytelny jasny motyw na dzień",
        isLight = true,
        previewBackground = Color(0xFFF5F7FA),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFF1D5FD6)
    ),
    AMOLED(
        label = "AMOLED",
        description = "Oparty o czystą czerń #000000 dla ekranów OLED",
        isLight = false,
        previewBackground = Color(0xFF000000),
        previewSurface = Color(0xFF101014),
        previewAccent = Color(0xFF38BDF8)
    ),
    HIGH_CONTRAST(
        label = "Wysoki kontrast",
        description = "Maksymalna czytelność: czerń, biel i wyraźne akcenty",
        isLight = false,
        previewBackground = Color(0xFF000000),
        previewSurface = Color(0xFF000000),
        previewAccent = Color(0xFFFFE600)
    ),
    PAPER(
        label = "Kartka papieru",
        description = "Kremowy notes w linie z niebieskim atramentem",
        isLight = true,
        previewBackground = Color(0xFFFAF3E0),
        previewSurface = Color(0xFFFFFDF7),
        previewAccent = Color(0xFF1D4ED8)
    ),
    CUSTOM(
        label = "Własny",
        description = "Twoja własna paleta kolorów z kreatora",
        isLight = false,
        previewBackground = Color(0xFF161822),
        previewSurface = Color(0xFF232636),
        previewAccent = Color(0xFF10B981)
    )
}

data class CustomThemeColors(
    val backgroundArgb: Long = 0xFF161822L,
    val surfaceArgb: Long = 0xFF232636L,
    val primaryArgb: Long = 0xFF10B981L,
    val textArgb: Long = 0xFFECEDF0L,
    val secondaryArgb: Long = 0xFF38BDF8L
)

val LocalAppTheme = staticCompositionLocalOf { AppTheme.DARK }
val LocalCustomThemeColors = staticCompositionLocalOf { CustomThemeColors() }

private val DarkPalette: ColorScheme = darkColorScheme(
    primary = Color(0xFF6EA8FE),
    onPrimary = Color(0xFF08254F),
    primaryContainer = Color(0xFF1D3B6C),
    onPrimaryContainer = Color(0xFFD8E7FF),
    secondary = Color(0xFF8AB4D8),
    onSecondary = Color(0xFF102A42),
    secondaryContainer = Color(0xFF263B50),
    onSecondaryContainer = Color(0xFFE3ECF5),
    background = Color(0xFF121316),
    onBackground = Color(0xFFECEDF0),
    surface = Color(0xFF181A1F),
    onSurface = Color(0xFFECEDF0),
    surfaceVariant = Color(0xFF22252D),
    onSurfaceVariant = Color(0xFFA7ADB9),
    outline = Color(0xFF393E4A),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF3E0007),
    errorContainer = Color(0xFF5C1E22),
    onErrorContainer = Color(0xFFFFDAD9)
)

private val LightPalette: ColorScheme = lightColorScheme(
    primary = Color(0xFF1D5FD6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF0A2866),
    secondary = Color(0xFF435B78),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE3EAF4),
    onSecondaryContainer = Color(0xFF1A293B),
    background = Color(0xFFF5F7FA),
    onBackground = Color(0xFF14171C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14171C),
    surfaceVariant = Color(0xFFE9EDF4),
    onSurfaceVariant = Color(0xFF4D5666),
    outline = Color(0xFFC3CBD8),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE5E5),
    onErrorContainer = Color(0xFF690005)
)

private val AmoledPalette: ColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF002436),
    primaryContainer = Color(0xFF0B3A52),
    onPrimaryContainer = Color(0xFFCFF0FF),
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF062535),
    secondaryContainer = Color(0xFF102430),
    onSecondaryContainer = Color(0xFFE0F4FF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF111216),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF282B33),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF3E0007),
    errorContainer = Color(0xFF4B1418),
    onErrorContainer = Color(0xFFFFDAD9)
)

private val HighContrastPalette: ColorScheme = darkColorScheme(
    primary = Color(0xFFFFE600),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFFFFE600),
    onPrimaryContainer = Color(0xFF000000),
    secondary = Color(0xFF00F0FF),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF003B40),
    onSecondaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF0D0D0D),
    onSurfaceVariant = Color(0xFFF2F2F2),
    outline = Color(0xFFFFFFFF),
    error = Color(0xFFFF5252),
    onError = Color(0xFF000000),
    errorContainer = Color(0xFF7F0000),
    onErrorContainer = Color(0xFFFFFFFF)
)

fun presetThemeColors(theme: AppTheme): CustomThemeColors = when (theme) {
    AppTheme.DARK -> CustomThemeColors(
        backgroundArgb = 0xFF121316L,
        surfaceArgb = 0xFF22252DL,
        primaryArgb = 0xFF6EA8FEL,
        textArgb = 0xFFECEDF0L,
        secondaryArgb = 0xFF8AB4D8L
    )
    AppTheme.LIGHT -> CustomThemeColors(
        backgroundArgb = 0xFFF5F7FAL,
        surfaceArgb = 0xFFE9EDF4L,
        primaryArgb = 0xFF1D5FD6L,
        textArgb = 0xFF14171CL,
        secondaryArgb = 0xFF435B78L
    )
    AppTheme.PAPER -> CustomThemeColors(
        backgroundArgb = 0xFFFAF3E0L,
        surfaceArgb = 0xFFF3EBD3L,
        primaryArgb = 0xFF1D4ED8L,
        textArgb = 0xFF1E293BL,
        secondaryArgb = 0xFF64748BL
    )
    AppTheme.AMOLED -> CustomThemeColors(
        backgroundArgb = 0xFF000000L,
        surfaceArgb = 0xFF111216L,
        primaryArgb = 0xFF38BDF8L,
        textArgb = 0xFFF3F4F6L,
        secondaryArgb = 0xFF7DD3FCL
    )
    AppTheme.HIGH_CONTRAST -> CustomThemeColors(
        backgroundArgb = 0xFF000000L,
        surfaceArgb = 0xFF0D0D0DL,
        primaryArgb = 0xFFFFE600L,
        textArgb = 0xFFFFFFFFL,
        secondaryArgb = 0xFF00F0FFL
    )
    AppTheme.CUSTOM -> CustomThemeColors()
}

fun contrastingOnColor(background: Color): Color =
    if (background.luminance() > 0.42f) Color(0xFF111318) else Color(0xFFFFFFFF)

fun contrastRatio(first: Color, second: Color): Float {
    val l1 = first.luminance()
    val l2 = second.luminance()
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

fun buildCustomColorScheme(custom: CustomThemeColors): ColorScheme {
    val bg = Color(custom.backgroundArgb)
    val card = Color(custom.surfaceArgb)
    val primary = Color(custom.primaryArgb)
    val text = Color(custom.textArgb)
    val secondary = Color(custom.secondaryArgb)
    val isLight = bg.luminance() > 0.5f

    val surface = lerp(bg, card, 0.42f)
    val onSurfaceVariant = lerp(text, card, 0.30f)
    val primaryContainer = lerp(card, primary, 0.28f)
    val secondaryContainer = lerp(card, secondary, 0.26f)
    val outline = lerp(card, text, 0.28f)

    val error = if (isLight) Color(0xFFC62828) else Color(0xFFFF6B6B)
    val onError = if (isLight) Color(0xFFFFFFFF) else Color(0xFF3E0007)
    val errorContainer = if (isLight) Color(0xFFFFE5E5) else Color(0xFF5C1E22)
    val onErrorContainer = if (isLight) Color(0xFF690005) else Color(0xFFFFDAD9)

    return if (isLight) {
        lightColorScheme(
            primary = primary,
            onPrimary = contrastingOnColor(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = contrastingOnColor(primaryContainer),
            secondary = secondary,
            onSecondary = contrastingOnColor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = contrastingOnColor(secondaryContainer),
            background = bg,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = card,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer
        )
    } else {
        darkColorScheme(
            primary = primary,
            onPrimary = contrastingOnColor(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = contrastingOnColor(primaryContainer),
            secondary = secondary,
            onSecondary = contrastingOnColor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = contrastingOnColor(secondaryContainer),
            background = bg,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = card,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer
        )
    }
}

private val ShopListTypography = Typography(
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun warningAccentColor(appTheme: AppTheme = LocalAppTheme.current): Color {
    val customColors = LocalCustomThemeColors.current
    return when (appTheme) {
        AppTheme.LIGHT, AppTheme.PAPER -> Color(0xFFB45309)
        AppTheme.HIGH_CONTRAST -> Color(0xFFFFE600)
        AppTheme.DARK, AppTheme.AMOLED -> Color(0xFFFFC857)
        AppTheme.CUSTOM -> {
            if (Color(customColors.backgroundArgb).luminance() > 0.5f) {
                Color(0xFFB45309)
            } else {
                Color(0xFFFFC857)
            }
        }
    }
}

fun fontScaleForPt(fontSizePt: Int): Float =
    SessionConfig.clampFontSizePt(fontSizePt) / SessionConfig.DEFAULT_FONT_SIZE_PT.toFloat()

private val DarkOtherAuthorPalette = listOf(
    Color(0xFF4ADE80),
    Color(0xFFFF8A65),
    Color(0xFFFBBF24),
    Color(0xFFC084FC),
    Color(0xFF2DD4BF),
    Color(0xFFF472B6),
    Color(0xFFA3E635),
    Color(0xFFFB7185)
)

private val LightOtherAuthorPalette = listOf(
    Color(0xFF15803D),
    Color(0xFFC2410C),
    Color(0xFFB45309),
    Color(0xFF7E22CE),
    Color(0xFF0F766E),
    Color(0xFFBE185D),
    Color(0xFF4D7C0F),
    Color(0xFFBE123C)
)

private fun colorSquaredDistance(a: Color, b: Color): Float {
    val dr = a.red - b.red
    val dg = a.green - b.green
    val db = a.blue - b.blue
    return dr * dr + dg * dg + db * db
}

/**
 * Returns a distinct readable color for [authorId].
 * Current user gets [primaryColor]; other users get distinct palette colors
 * that never collide with [primaryColor] or each other (when listed in [otherAuthorIds]).
 */
fun authorNickColor(
    authorId: String,
    currentUserId: String,
    primaryColor: Color,
    isLightBackground: Boolean,
    otherAuthorIds: List<String> = emptyList()
): Color {
    if (authorId == currentUserId) return primaryColor

    val basePalette = if (isLightBackground) LightOtherAuthorPalette else DarkOtherAuthorPalette
    val distinctPalette = basePalette
        .filter { colorSquaredDistance(it, primaryColor) >= 0.14f }
        .ifEmpty { basePalette }

    val idx = otherAuthorIds.indexOf(authorId)
    val chosenIdx = if (idx >= 0) {
        idx % distinctPalette.size
    } else {
        (authorId.hashCode() and 0x7fffffff) % distinctPalette.size
    }
    return distinctPalette[chosenIdx]
}

private val PaperPalette: ColorScheme = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF64748B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDE4CE),
    onSecondaryContainer = Color(0xFF334155),
    background = Color(0xFFFAF3E0),
    onBackground = Color(0xFF1E293B),
    surface = Color(0xFFFFFDF7),
    onSurface = Color(0xFF1E293B),
    surfaceVariant = Color(0xFFF3EBD3),
    onSurfaceVariant = Color(0xFF57534E),
    outline = Color(0xFFD6C7A3),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

@Composable
fun ShopListTheme(
    appTheme: AppTheme = AppTheme.DARK,
    customColors: CustomThemeColors = CustomThemeColors(),
    fontSizePt: Int = SessionConfig.DEFAULT_FONT_SIZE_PT,
    content: @Composable () -> Unit
) {
    val colorScheme = when (appTheme) {
        AppTheme.DARK -> DarkPalette
        AppTheme.LIGHT -> LightPalette
        AppTheme.AMOLED -> AmoledPalette
        AppTheme.HIGH_CONTRAST -> HighContrastPalette
        AppTheme.PAPER -> PaperPalette
        AppTheme.CUSTOM -> buildCustomColorScheme(customColors)
    }
    val useLightSystemBars = if (appTheme == AppTheme.CUSTOM) {
        Color(customColors.backgroundArgb).luminance() > 0.5f
    } else {
        appTheme.isLight
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.surface.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = useLightSystemBars
                controller.isAppearanceLightNavigationBars = useLightSystemBars
            }
        }
    }

    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * fontScaleForPt(fontSizePt)
    )

    CompositionLocalProvider(
        LocalAppTheme provides appTheme,
        LocalCustomThemeColors provides customColors,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ShopListTypography,
            content = content
        )
    }
}
