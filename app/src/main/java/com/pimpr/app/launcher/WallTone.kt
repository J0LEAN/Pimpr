package com.pimpr.app.launcher

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.pimpr.app.model.Theme
import com.pimpr.app.model.WallpaperSpec
import com.pimpr.app.render.Glyphs
import com.pimpr.app.render.WallpaperPainter
import com.pimpr.app.ui.components.RenderDispatcher
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.pow
import kotlin.math.sqrt

/** Faut-il écrire en clair par-dessus le fond : pour les noms d'applis, puis en haut et en bas de l'écran. */
data class WallTone(val lightText: Boolean, val lightStatus: Boolean = lightText, val lightNavigation: Boolean = lightText) {
    companion object {
        /** Luminance relative (0 = noir, 1 = blanc), telle que l'œil la perçoit pour juger un contraste. */
        fun luminance(color: Int): Float {
            fun ch(shift: Int): Float {
                val v = (color shr shift and 0xFF) / 255f
                return if (v <= 0.04045f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)
            }
            return 0.2126f * ch(16) + 0.7152f * ch(8) + 0.0722f * ch(0)
        }

        /** Vrai si le blanc se lit mieux que [ink] sur un fond de cette luminance. */
        fun prefersLight(background: Float, ink: Int): Boolean = background < sqrt(1.05f * (luminance(ink) + 0.05f)) - 0.05f

        /** Mesure le fond tel qu'il est affiché, nuit comprise, sur une réduction. */
        fun of(spec: WallpaperSpec, ink: Int): WallTone {
            val w = 54
            val h = 117
            val small: Bitmap = WallpaperPainter.render(spec, w, h)
            val pixels = IntArray(w * h).also { small.getPixels(it, 0, w, 0, 0, w, h) }
            small.recycle()
            fun light(from: Float, to: Float): Boolean {
                val range = (h * from).toInt() * w until (h * to).toInt() * w
                return prefersLight(range.sumOf { luminance(pixels[it]).toDouble() }.toFloat() / range.count(), ink)
            }
            return WallTone(light(0.05f, 0.88f), light(0f, 0.05f), light(0.95f, 1f))
        }

        fun of(colors: WallpaperColors?, ink: Int): WallTone {
            // Fond inconnu : un texte clair ombré se lit presque partout.
            if (colors == null || Build.VERSION.SDK_INT < 27) return WallTone(true)
            if (Build.VERSION.SDK_INT >= 31 && colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0) return WallTone(false)
            return WallTone(prefersLight(luminance(colors.primaryColor.toArgb()), ink))
        }
    }
}

private val measured = ConcurrentHashMap<WallpaperSpec, WallTone>()

/** Le ton du fond du thème ; celui prévu par le thème en attendant la mesure. */
@Composable
fun rememberThemeTone(theme: Theme, spec: WallpaperSpec): WallTone {
    if (LocalInspectionMode.current) return remember(theme, spec) { WallTone.of(spec, theme.ink) }
    val context = LocalContext.current
    var tone by remember { mutableStateOf(measured[spec] ?: WallTone(theme.lightText)) }
    LaunchedEffect(theme, spec) {
        tone = measured[spec] ?: withContext(RenderDispatcher) {
            runCatching { Glyphs.init(context); WallTone.of(spec, theme.ink) }.getOrNull()?.also { measured[spec] = it }
        } ?: tone
    }
    return tone
}

/** Le ton du fond du téléphone, suivi quand l'utilisateur en change. */
@Composable
fun rememberPhoneTone(ink: Int): WallTone {
    val context = LocalContext.current
    var tone by remember { mutableStateOf(WallTone(true)) }
    if (Build.VERSION.SDK_INT >= 27 && !LocalInspectionMode.current) {
        // Chaque changement relance la lecture et annule la précédente : un ancien ton n'écrase jamais le nouveau.
        var change by remember { mutableIntStateOf(0) }
        DisposableEffect(Unit) {
            val manager = WallpaperManager.getInstance(context)
            val listener = WallpaperManager.OnColorsChangedListener { _, which -> if (which and WallpaperManager.FLAG_SYSTEM != 0) change++ }
            runCatching { manager.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper())) }
            onDispose { runCatching { manager.removeOnColorsChangedListener(listener) } }
        }
        LaunchedEffect(ink, change) { tone = withContext(RenderDispatcher) { WallTone.of(phoneColors(context), ink) } }
    }
    return tone
}

private fun phoneColors(context: Context): WallpaperColors? =
    if (Build.VERSION.SDK_INT < 27) null else runCatching { WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
