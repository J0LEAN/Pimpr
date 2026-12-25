package com.pimpr.app.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.util.LruCache
import com.pimpr.app.model.IconPack
import com.pimpr.app.render.Glyphs
import com.pimpr.app.render.IconRenderer
import com.pimpr.app.render.IconSubject

/** Les icônes du lanceur, habillées une fois puis gardées en mémoire. */
object AppIcons {
    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 1024 / 6).toInt().coerceAtMost(48 * 1024)) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    private fun key(app: LaunchApp, pack: IconPack, size: Int) = "${pack.id}|${app.key}|${app.version}|$size"

    fun cached(app: LaunchApp, pack: IconPack, size: Int): Bitmap? = cache.get(key(app, pack, size))

    /** À appeler hors du thread principal. */
    fun render(context: Context, app: LaunchApp, pack: IconPack, size: Int, originalIcon: (LaunchApp) -> Drawable?): Bitmap {
        cached(app, pack, size)?.let { return it }
        Glyphs.init(context)
        val glyph = app.glyph?.takeIf { pack.hasDrawn(it) || Glyphs.has(it) }
        val subject = IconSubject(glyph, app.label, if (glyph == null) originalIcon(app) else null, app.tint)
        return IconRenderer.bitmap(context, pack, subject, size).also { it.prepareToDraw(); cache.put(key(app, pack, size), it) }
    }
}
