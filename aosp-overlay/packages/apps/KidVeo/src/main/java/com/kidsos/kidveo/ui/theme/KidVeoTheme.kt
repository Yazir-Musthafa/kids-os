package com.kidsos.kidveo.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kidsos.kidveo.R

val FredokaFont = FontFamily(Font(R.font.fredoka, FontWeight.Normal), Font(R.font.fredoka, FontWeight.Bold))
val NunitoFont = FontFamily(Font(R.font.nunito, FontWeight.Normal), Font(R.font.nunito, FontWeight.SemiBold), Font(R.font.nunito, FontWeight.Bold))

data class KidVeoExtendedColors(
    val youtubeRed: Color,
    val chipDefaultBg: Color,
    val chipSelectedBg: Color,
    val chipSelectedText: Color,
    val actionPillBg: Color,
    val subtleDivider: Color,
    val durationScrim: Color,
    val safeMint: Color,
    val safeMintContainer: Color,
    val skyBlue: Color,
    val skyBlueContainer: Color,
    val warmSun: Color
)

private val LightExtended = KidVeoExtendedColors(
    youtubeRed = Color(0xFFFF0033),
    chipDefaultBg = Color(0xFFF0F3F8),
    chipSelectedBg = Color(0xFF1B2432),
    chipSelectedText = Color(0xFFFFFFFF),
    actionPillBg = Color(0xFFF1F5FB),
    subtleDivider = Color(0xFFE6ECF5),
    durationScrim = Color(0xCC0D131F),
    safeMint = Color(0xFF2EB88A),
    safeMintContainer = Color(0xFFC8F7E5),
    skyBlue = Color(0xFF2B9AF3),
    skyBlueContainer = Color(0xFFD4EEFF),
    warmSun = Color(0xFFF7B731)
)

private val DarkExtended = KidVeoExtendedColors(
    youtubeRed = Color(0xFFFF3358),
    chipDefaultBg = Color(0xFF232C3F),
    chipSelectedBg = Color(0xFFF1F5FF),
    chipSelectedText = Color(0xFF0E1629),
    actionPillBg = Color(0xFF1E2A44),
    subtleDivider = Color(0xFF273452),
    durationScrim = Color(0xCC070B14),
    safeMint = Color(0xFF6DE3B8),
    safeMintContainer = Color(0xFF0C523B),
    skyBlue = Color(0xFF79C6FF),
    skyBlueContainer = Color(0xFF0A4A7A),
    warmSun = Color(0xFFFFD466)
)

val LocalKidVeoColors = staticCompositionLocalOf { LightExtended }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2B9AF3),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD4EEFF),
    onPrimaryContainer = Color(0xFF003457),
    secondary = Color(0xFF2EB88A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC8F7E5),
    onSecondaryContainer = Color(0xFF003826),
    tertiary = Color(0xFFF7B731),
    onTertiary = Color(0xFF3E2900),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF3F7FC),
    onSurfaceVariant = Color(0xFF546274),
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = Color(0xFFF1F5FB),
    surfaceContainerHigh = Color(0xFFE8EFF9),
    error = Color(0xFFFF3B5C),
    onError = Color(0xFFFFFFFF)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF79C6FF),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF0A4A7A),
    onPrimaryContainer = Color(0xFFD4EEFF),
    secondary = Color(0xFF6DE3B8),
    onSecondary = Color(0xFF003826),
    secondaryContainer = Color(0xFF0C523B),
    onSecondaryContainer = Color(0xFFC8F7E5),
    tertiary = Color(0xFFFFD466),
    onTertiary = Color(0xFF3E2900),
    background = Color(0xFF0F1118),
    onBackground = Color(0xFFF1F5FF),
    surface = Color(0xFF0F1118),
    onSurface = Color(0xFFF1F5FF),
    surfaceVariant = Color(0xFF1A2233),
    onSurfaceVariant = Color(0xFFB3C0D9),
    surfaceContainerLow = Color(0xFF151C2C),
    surfaceContainer = Color(0xFF1B2438),
    surfaceContainerHigh = Color(0xFF232F47),
    error = Color(0xFFFF6B81),
    onError = Color(0xFF5A000A)
)

private val KidVeoTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FredokaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FredokaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = NunitoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = NunitoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = NunitoFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = NunitoFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = NunitoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = NunitoFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = NunitoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

fun parseColorHex(hex: String, fallback: Color = Color(0xFF2B9AF3)): Color {
    return try {
        Color(AndroidColor.parseColor(hex))
    } catch (_: IllegalArgumentException) {
        fallback
    }
}

@Composable
fun KidVeoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extended = if (darkTheme) DarkExtended else LightExtended
    CompositionLocalProvider(LocalKidVeoColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KidVeoTypography,
            content = content
        )
    }
}
