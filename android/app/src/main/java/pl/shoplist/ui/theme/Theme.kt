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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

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
    )
}

val LocalAppTheme = staticCompositionLocalOf { AppTheme.DARK }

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
fun warningAccentColor(appTheme: AppTheme = LocalAppTheme.current): Color =
    when (appTheme) {
        AppTheme.LIGHT -> Color(0xFFB45309)
        AppTheme.HIGH_CONTRAST -> Color(0xFFFFE600)
        AppTheme.DARK, AppTheme.AMOLED -> Color(0xFFFFC857)
    }

@Composable
fun ShopListTheme(
    appTheme: AppTheme = AppTheme.DARK,
    content: @Composable () -> Unit
) {
    val colorScheme = when (appTheme) {
        AppTheme.DARK -> DarkPalette
        AppTheme.LIGHT -> LightPalette
        AppTheme.AMOLED -> AmoledPalette
        AppTheme.HIGH_CONTRAST -> HighContrastPalette
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.surface.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = appTheme.isLight
                controller.isAppearanceLightNavigationBars = appTheme.isLight
            }
        }
    }

    CompositionLocalProvider(LocalAppTheme provides appTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ShopListTypography,
            content = content
        )
    }
}
