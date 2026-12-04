package com.fuwanime.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.fuwanime.R
import com.fuwanime.data.local.AppSettings
import com.fuwanime.data.local.ThemeMode
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme

/** Exact Shiroko-inspired Dark Cyan tokens from DESIGN.md. */
object ShirokaPalette {
    val MainBackground = Color(0xFF0B1020)
    val SecondaryBackground = Color(0xFF10182A)
    val CardBackground = Color(0xFF151F35)
    val ElevatedSurface = Color(0xFF1B2942)
    val PrimaryCyan = Color(0xFF55C8FF)
    val SecondaryCyan = Color(0xFF80E5FF)
    val PrimaryText = Color(0xFFF2F7FF)
    val SecondaryText = Color(0xFF94A9C7)
    val MutedText = Color(0xFF62738E)
    val Error = Color(0xFFFF647C)
    val Success = Color(0xFF63DDAA)
}

internal val BlueSeed = ShirokaPalette.PrimaryCyan

internal val DarkScheme = dynamicColorScheme(
    seedColor = BlueSeed,
    isDark = true,
    style = PaletteStyle.TonalSpot,
).toShirokaDark()

internal val LightScheme = dynamicColorScheme(
    seedColor = BlueSeed,
    isDark = false,
    style = PaletteStyle.TonalSpot,
)

/** Enforces exact DESIGN.md surface, cyan accent, text, and status roles. */
internal fun ColorScheme.toShirokaDark() = copy(
    primary = ShirokaPalette.PrimaryCyan,
    onPrimary = Color(0xFF061523),
    primaryContainer = Color(0xFF153752),
    onPrimaryContainer = ShirokaPalette.SecondaryCyan,
    secondary = ShirokaPalette.SecondaryCyan,
    onSecondary = Color(0xFF061523),
    secondaryContainer = Color(0xFF17324A),
    onSecondaryContainer = ShirokaPalette.SecondaryCyan,
    tertiary = ShirokaPalette.Success,
    onTertiary = Color(0xFF062018),
    tertiaryContainer = Color(0xFF123A32),
    onTertiaryContainer = ShirokaPalette.Success,
    background = ShirokaPalette.MainBackground,
    onBackground = ShirokaPalette.PrimaryText,
    surface = ShirokaPalette.MainBackground,
    onSurface = ShirokaPalette.PrimaryText,
    surfaceDim = Color(0xFF080C18),
    surfaceBright = Color(0xFF243554),
    surfaceContainerLowest = Color(0xFF080C18),
    surfaceContainerLow = ShirokaPalette.SecondaryBackground,
    surfaceContainer = ShirokaPalette.CardBackground,
    surfaceContainerHigh = ShirokaPalette.ElevatedSurface,
    surfaceContainerHighest = Color(0xFF223352),
    surfaceVariant = ShirokaPalette.CardBackground,
    onSurfaceVariant = ShirokaPalette.SecondaryText,
    outline = ShirokaPalette.MutedText,
    outlineVariant = Color(0xFF24334F),
    error = ShirokaPalette.Error,
    onError = Color(0xFF2B050E),
    errorContainer = Color(0xFF471622),
    onErrorContainer = ShirokaPalette.Error,
)

private fun ColorScheme.toAmoled() = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF060B16),
    surfaceContainer = Color(0xFF0C1426),
    surfaceContainerHigh = ShirokaPalette.SecondaryBackground,
    surfaceContainerHighest = ShirokaPalette.CardBackground,
)

val PlusJakarta = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

private val AppTypography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = PlusJakarta),
        displayMedium = displayMedium.copy(fontFamily = PlusJakarta),
        displaySmall = displaySmall.copy(fontFamily = PlusJakarta, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.03).em),
        headlineLarge = headlineLarge.copy(fontFamily = PlusJakarta, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em),
        headlineMedium = headlineMedium.copy(fontFamily = PlusJakarta, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em),
        headlineSmall = headlineSmall.copy(fontFamily = PlusJakarta, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.02).em),
        titleLarge = titleLarge.copy(fontFamily = PlusJakarta, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontFamily = PlusJakarta, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
        titleSmall = titleSmall.copy(fontFamily = PlusJakarta, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
        bodyLarge = bodyLarge.copy(fontFamily = PlusJakarta, fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = bodyMedium.copy(fontFamily = PlusJakarta, fontSize = 13.sp, lineHeight = 19.sp),
        bodySmall = bodySmall.copy(fontFamily = PlusJakarta, fontSize = 12.sp, lineHeight = 17.sp),
        labelLarge = labelLarge.copy(fontFamily = PlusJakarta, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
        labelMedium = labelMedium.copy(fontFamily = PlusJakarta, fontSize = 12.sp),
        labelSmall = TextStyle(fontFamily = PlusJakarta, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.sp),
    )
}

/** DESIGN.md: rounded corners between 14dp and 22dp for cards/surfaces. */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

val LocalFuwaDark = compositionLocalOf { true }

@Composable
fun FuwaTheme(settings: AppSettings = AppSettings(), content: @Composable () -> Unit) {
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val context = LocalContext.current
    val base = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkScheme
        else -> LightScheme
    }
    val scheme = if (dark && settings.amoledBlack) base.toAmoled() else base

    CompositionLocalProvider(LocalFuwaDark provides dark) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = AppShapes, content = content)
    }
}
