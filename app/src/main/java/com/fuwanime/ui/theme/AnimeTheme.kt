package com.fuwanime.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import com.fuwanime.util.loadBitmap
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Preserves Shiroka's dark cyan surface identity on detail screens while subtly tinting
 * secondary accents from the title's poster artwork when dark mode is active.
 */
@Composable
fun AnimeTheme(seed: Color?, content: @Composable () -> Unit) {
    if (seed == null) {
        content()
        return
    }
    val dark = LocalFuwaDark.current
    val scheme = remember(seed, dark) {
        if (dark) {
            // Keep DESIGN.md dark navy surfaces & primary cyan readable; blend poster hue only into tertiary/containers.
            val tinted = dynamicColorScheme(seedColor = seed, isDark = true, style = PaletteStyle.TonalSpot)
            DarkScheme.copy(
                tertiary = tinted.primary,
                tertiaryContainer = tinted.primaryContainer,
                onTertiaryContainer = tinted.onPrimaryContainer,
            )
        } else {
            dynamicColorScheme(seedColor = seed, isDark = false, style = PaletteStyle.TonalSpot)
        }
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content,
    )
}

@Composable
fun rememberAnimeSeed(imageUrl: String?): State<Color?> {
    val context = LocalContext.current
    return produceState<Color?>(null, imageUrl) {
        value = if (imageUrl.isNullOrBlank()) {
            null
        } else {
            loadBitmap(context, imageUrl, 64)?.let { bitmap ->
                val palette = withContext(Dispatchers.Default) { Palette.from(bitmap).generate() }
                val rgb = palette.vibrantSwatch?.rgb ?: palette.darkVibrantSwatch?.rgb ?: palette.dominantSwatch?.rgb
                rgb?.let { Color(it) }
            }
        }
    }
}
