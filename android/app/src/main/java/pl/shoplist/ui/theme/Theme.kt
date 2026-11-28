package pl.shoplist.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val EmeraldPrimary = Color(0xFF5CE0A8)
val EmeraldOnPrimary = Color(0xFF003824)
val EmeraldContainer = Color(0xFF154F38)
val EmeraldOnContainer = Color(0xFFA7F7CF)

val TealSecondary = Color(0xFF9ACBB8)
val TealOnSecondary = Color(0xFF103629)
val TealContainer = Color(0xFF234A3D)

val DarkBackground = Color(0xFF0F1412)
val DarkSurface = Color(0xFF151C19)
val DarkSurfaceVariant = Color(0xFF1E2723)
val DarkSurfaceElevated = Color(0xFF232E29)
val DarkOutline = Color(0xFF3A4741)

val TextPrimary = Color(0xFFE9F0EC)
val TextSecondary = Color(0xFFA4B3AC)
val ErrorRed = Color(0xFFFF6B6B)
val ErrorContainer = Color(0xFF5C1E22)
val AmberWarning = Color(0xFFFFC857)

private val ShopListDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = TealSecondary,
    onSecondary = TealOnSecondary,
    secondaryContainer = TealContainer,
    onSecondaryContainer = TextPrimary,
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = DarkOutline,
    error = ErrorRed,
    onError = Color(0xFF3E0007),
    errorContainer = ErrorContainer,
    onErrorContainer = Color(0xFFFFDAD9)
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
fun ShopListTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ShopListDarkColorScheme,
        typography = ShopListTypography,
        content = content
    )
}
