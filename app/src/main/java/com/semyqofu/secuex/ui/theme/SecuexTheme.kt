package com.semyqofu.secuex.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun mintLightScheme() = lightColorScheme(
    primary = Color(0xFF006B54),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF8EF7D4),
    onPrimaryContainer = Color(0xFF002117),
    secondary = Color(0xFF4B635A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE9DD),
    onSecondaryContainer = Color(0xFF072019),
    tertiary = Color(0xFF426278),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC7E7FF),
    onTertiaryContainer = Color(0xFF001E2E),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surface = Color(0xFFF5FBF7),
    onSurface = Color(0xFF171D1A),
    onSurfaceVariant = Color(0xFF3F4944),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF5F1),
    surfaceContainer = Color(0xFFE9EFEB),
    surfaceContainerHigh = Color(0xFFE4EAE6),
    surfaceContainerHighest = Color(0xFFDEE4E0),
    outline = Color(0xFF6F7974),
    outlineVariant = Color(0xFFBFC9C3)
)

private fun mintDarkScheme() = darkColorScheme(
    primary = Color(0xFF72DAB9),
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF00513F),
    onPrimaryContainer = Color(0xFF8EF7D4),
    secondary = Color(0xFFB2CCC1),
    onSecondary = Color(0xFF1D352D),
    secondaryContainer = Color(0xFF344B43),
    onSecondaryContainer = Color(0xFFCDE9DD),
    tertiary = Color(0xFFA9CBE3),
    onTertiary = Color(0xFF0F3448),
    tertiaryContainer = Color(0xFF294A5F),
    onTertiaryContainer = Color(0xFFC7E7FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surface = Color(0xFF0E1512),
    onSurface = Color(0xFFDEE4E0),
    onSurfaceVariant = Color(0xFFBFC9C3),
    surfaceContainerLowest = Color(0xFF090F0D),
    surfaceContainerLow = Color(0xFF171D1A),
    surfaceContainer = Color(0xFF1B211E),
    surfaceContainerHigh = Color(0xFF252B28),
    surfaceContainerHighest = Color(0xFF303633),
    outline = Color(0xFF89938E),
    outlineVariant = Color(0xFF3F4944)
)

private fun indigoLightScheme() = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE2DFFF),
    onPrimaryContainer = Color(0xFF120066),
    secondary = Color(0xFF5D5B72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE3DFFA),
    onSecondaryContainer = Color(0xFF1A192C),
    tertiary = Color(0xFF7A5369),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD8EC),
    onTertiaryContainer = Color(0xFF2F1124),
    surface = Color(0xFFFCF8FF),
    onSurface = Color(0xFF1B1B22),
    onSurfaceVariant = Color(0xFF464652),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F2FA),
    surfaceContainer = Color(0xFFEFEBF5),
    surfaceContainerHigh = Color(0xFFE9E6EF),
    surfaceContainerHighest = Color(0xFFE3E0EA),
    outline = Color(0xFF777682),
    outlineVariant = Color(0xFFC7C5D3)
)

private fun indigoDarkScheme() = darkColorScheme(
    primary = Color(0xFFC3C0FF),
    onPrimary = Color(0xFF22138C),
    primaryContainer = Color(0xFF3830B8),
    onPrimaryContainer = Color(0xFFE2DFFF),
    secondary = Color(0xFFC7C3DC),
    onSecondary = Color(0xFF2F2E42),
    secondaryContainer = Color(0xFF454459),
    onSecondaryContainer = Color(0xFFE3DFFA),
    tertiary = Color(0xFFEBB8D2),
    onTertiary = Color(0xFF47253A),
    tertiaryContainer = Color(0xFF603C51),
    onTertiaryContainer = Color(0xFFFFD8EC),
    surface = Color(0xFF131319),
    onSurface = Color(0xFFE4E1EA),
    onSurfaceVariant = Color(0xFFC7C5D3),
    surfaceContainerLowest = Color(0xFF0E0D14),
    surfaceContainerLow = Color(0xFF1B1B22),
    surfaceContainer = Color(0xFF1F1F27),
    surfaceContainerHigh = Color(0xFF2A2932),
    surfaceContainerHighest = Color(0xFF35343D),
    outline = Color(0xFF91909D),
    outlineVariant = Color(0xFF464652)
)

private fun coralLightScheme() = lightColorScheme(
    primary = Color(0xFFB32843),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9DE),
    onPrimaryContainer = Color(0xFF400010),
    secondary = Color(0xFF75565B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD9DE),
    onSecondaryContainer = Color(0xFF2B1519),
    tertiary = Color(0xFF7A5733),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCBD),
    onTertiaryContainer = Color(0xFF2C1600),
    surface = Color(0xFFFFF8F7),
    onSurface = Color(0xFF22191B),
    onSurfaceVariant = Color(0xFF524345),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF0F1),
    surfaceContainer = Color(0xFFFAEAEB),
    surfaceContainerHigh = Color(0xFFF4E4E5),
    surfaceContainerHighest = Color(0xFFEFDFDF),
    outline = Color(0xFF847375),
    outlineVariant = Color(0xFFD6C2C4)
)

private fun coralDarkScheme() = darkColorScheme(
    primary = Color(0xFFFFB2BD),
    onPrimary = Color(0xFF67001E),
    primaryContainer = Color(0xFF91082D),
    onPrimaryContainer = Color(0xFFFFD9DE),
    secondary = Color(0xFFE5BDC2),
    onSecondary = Color(0xFF43292E),
    secondaryContainer = Color(0xFF5B3F44),
    onSecondaryContainer = Color(0xFFFFD9DE),
    tertiary = Color(0xFFECBE92),
    onTertiary = Color(0xFF462A09),
    tertiaryContainer = Color(0xFF60401E),
    onTertiaryContainer = Color(0xFFFFDCBD),
    surface = Color(0xFF191112),
    onSurface = Color(0xFFEFDFDF),
    onSurfaceVariant = Color(0xFFD6C2C4),
    surfaceContainerLowest = Color(0xFF140C0D),
    surfaceContainerLow = Color(0xFF22191B),
    surfaceContainer = Color(0xFF261D1F),
    surfaceContainerHigh = Color(0xFF312829),
    surfaceContainerHighest = Color(0xFF3D3234),
    outline = Color(0xFF9F8C8E),
    outlineVariant = Color(0xFF524345)
)

private fun amberLightScheme() = lightColorScheme(
    primary = Color(0xFF8B5000),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDCBC),
    onPrimaryContainer = Color(0xFF2D1600),
    secondary = Color(0xFF725A42),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFEDDBF),
    onSecondaryContainer = Color(0xFF291806),
    tertiary = Color(0xFF58633A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDCE8B5),
    onTertiaryContainer = Color(0xFF161F01),
    surface = Color(0xFFFFF8F4),
    onSurface = Color(0xFF211A14),
    onSurfaceVariant = Color(0xFF50453A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF1E7),
    surfaceContainer = Color(0xFFF9ECE2),
    surfaceContainerHigh = Color(0xFFF3E6DC),
    surfaceContainerHighest = Color(0xFFEDE0D7),
    outline = Color(0xFF837568),
    outlineVariant = Color(0xFFD4C4B6)
)

private fun amberDarkScheme() = darkColorScheme(
    primary = Color(0xFFFFB870),
    onPrimary = Color(0xFF4A2800),
    primaryContainer = Color(0xFF6A3C00),
    onPrimaryContainer = Color(0xFFFFDCBC),
    secondary = Color(0xFFE1C1A4),
    onSecondary = Color(0xFF402C18),
    secondaryContainer = Color(0xFF59422C),
    onSecondaryContainer = Color(0xFFFEDDBF),
    tertiary = Color(0xFFC0CC9B),
    onTertiary = Color(0xFF2B3410),
    tertiaryContainer = Color(0xFF414B25),
    onTertiaryContainer = Color(0xFFDCE8B5),
    surface = Color(0xFF19120C),
    onSurface = Color(0xFFEDE0D7),
    onSurfaceVariant = Color(0xFFD4C4B6),
    surfaceContainerLowest = Color(0xFF130D08),
    surfaceContainerLow = Color(0xFF211A14),
    surfaceContainer = Color(0xFF261E17),
    surfaceContainerHigh = Color(0xFF312821),
    surfaceContainerHighest = Color(0xFF3C332B),
    outline = Color(0xFF9C8E81),
    outlineVariant = Color(0xFF50453A)
)

val SecuexExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
    largeIncreased = RoundedCornerShape(24.dp),
    extraLargeIncreased = RoundedCornerShape(32.dp),
    extraExtraLarge = RoundedCornerShape(44.dp)
)

val SecuexExpressiveTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SecuexTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    accentPreset: AccentPreset = AccentPreset.MATRIX_MINT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> when (accentPreset) {
            AccentPreset.MATRIX_MINT -> if (isDark) mintDarkScheme() else mintLightScheme()
            AccentPreset.EXPRESSIVE_INDIGO -> if (isDark) indigoDarkScheme() else indigoLightScheme()
            AccentPreset.CORAL_PULSE -> if (isDark) coralDarkScheme() else coralLightScheme()
            AccentPreset.AMBER_SUN -> if (isDark) amberDarkScheme() else amberLightScheme()
        }
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = SecuexExpressiveShapes,
        typography = SecuexExpressiveTypography,
        content = content
    )
}
