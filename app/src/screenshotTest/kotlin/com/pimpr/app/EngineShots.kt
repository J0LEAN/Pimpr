package com.pimpr.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.pimpr.app.data.catalog.IconPacks
import com.pimpr.app.data.catalog.ImageThemes
import com.pimpr.app.render.Fonts
import com.pimpr.app.render.Glyphs
import com.pimpr.app.render.IconRenderer
import com.pimpr.app.render.IconSubject
import com.pimpr.app.render.PreviewPainter
import com.pimpr.app.render.RenderEnv
import com.pimpr.app.render.WallpaperPainter
import com.pimpr.app.render.WidgetRenderer

/** Dimanche 22 novembre 2026, 10 h 24 (heure du rendu) : des captures stables d'un lancement à l'autre. */
const val SHOT_NOW = 1795342440000L

@Composable
private fun Sheet(draw: (Context) -> Bitmap) {
    val context = LocalContext.current
    val bitmap = remember { java.util.Locale.setDefault(java.util.Locale.FRANCE); Glyphs.init(context); draw(context) }
    Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
}

@PreviewTest @Preview(widthDp = 600, heightDp = 620) @Composable
fun IconPackSheet() = Sheet { ctx ->
    val size = 96; val cols = 12; val rowH = 112
    val sheet = Bitmap.createBitmap(cols * 100, IconPacks.all.size * rowH, Bitmap.Config.ARGB_8888)
    val c = Canvas(sheet)
    IconPacks.all.forEachIndexed { r, pack ->
        val bg = WallpaperPainter.render(pack.backdrop, sheet.width, rowH)
        c.drawBitmap(bg, 0f, (r * rowH).toFloat(), null)
        for (i in 0 until cols) {
            val subject = if (i == cols - 1) IconSubject(letter = "P", index = i) else IconSubject(glyph = IconPacks.showcase[i], index = i)
            IconRenderer.draw(ctx, c, pack, subject, i * 100f + 2f, r * rowH + 8f, size.toFloat())
        }
    }
    sheet
}

@PreviewTest @Preview(widthDp = 700, heightDp = 1400) @Composable
fun WidgetSheet() = Sheet { ctx ->
    val scale = 1.3f
    val theme = ImageThemes.themes.first()
    val designs = theme.widgets
    val colW = 460; val rowH = 232
    val cols = 3
    val rows = (designs.size + cols - 1) / cols
    val sheet = Bitmap.createBitmap(cols * colW, rows * rowH, Bitmap.Config.ARGB_8888)
    val c = Canvas(sheet)
    val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 15f; color = 0xFFFFFFFF.toInt(); typeface = Fonts.text(ctx) }
    designs.forEachIndexed { i, d ->
        val x = (i % cols) * colW; val y = (i / cols) * rowH
        c.save(); c.translate(x.toFloat(), y.toFloat())
        c.clipRect(0, 0, colW, rowH)
        WallpaperPainter.draw(c, theme.home, colW.toFloat(), colW * 2.1f)
        val w = (d.size.widthDp * scale).toInt(); val h = (d.size.heightDp * scale).toInt()
        c.translate((colW - w) / 2f, (rowH - h) / 2f)
        WidgetRenderer.draw(ctx, c, d, w.toFloat(), h.toFloat(), scale, RenderEnv(now = SHOT_NOW, demo = true))
        c.restore()
        c.drawText(d.name, x + 8f, y + 18f, label)
    }
    sheet
}

@PreviewTest @Preview(widthDp = 600, heightDp = 60) @Composable
fun PhotoPackSheet() = Sheet { ctx ->
    val packs = ImageThemes.photoPacks
    val size = 96; val cols = 12; val rowH = 112
    val sheet = Bitmap.createBitmap(cols * 100, packs.size * rowH, Bitmap.Config.ARGB_8888)
    val c = Canvas(sheet)
    packs.forEachIndexed { r, pack ->
        c.drawBitmap(WallpaperPainter.render(pack.backdrop, sheet.width, rowH), 0f, (r * rowH).toFloat(), null)
        for (i in 0 until cols) IconRenderer.draw(ctx, c, pack, IconSubject(glyph = IconPacks.showcase[i], index = i), i * 100f + 2f, r * rowH + 8f, size.toFloat())
    }
    sheet
}

/** Thèmes à kit complet : verrouillage, accueil, pack d'icônes (tuiles à logo puis icônes dessinées) et pleine page. */
@PreviewTest @Preview(widthDp = 1000, heightDp = 700) @Composable
fun KitTheme1() = Sheet { kit(it, "cerise") }

private fun kit(ctx: Context, id: String): Bitmap {
    val theme = ImageThemes.themes.first { it.id == id }
    val pack = IconPacks.get(theme.iconPack)
    val cw = 540; val ch = 1170; val gap = 24
    val sheet = Bitmap.createBitmap(2000, 1400, Bitmap.Config.ARGB_8888)
    val c = Canvas(sheet)
    c.drawColor(0xFF2A2A33.toInt())
    c.drawBitmap(PreviewPainter.lock(ctx, theme, cw, ch, SHOT_NOW), gap.toFloat(), gap.toFloat(), null)
    c.drawBitmap(PreviewPainter.home(ctx, theme, cw, ch, SHOT_NOW), (cw + gap * 2).toFloat(), gap.toFloat(), null)
    val left = (cw + gap) * 2 + gap
    c.save()
    c.translate(left.toFloat(), gap.toFloat())
    c.drawBitmap(WallpaperPainter.render(pack.backdrop, 824, ch), 0f, 0f, null)
    val glyphs = IconPacks.showcase.take(8) + ImageThemes.kitIcons.values.map { it.first() }
    glyphs.forEachIndexed { i, g -> IconRenderer.draw(ctx, c, pack, IconSubject(glyph = g, index = i), 32f + i % 4 * 196f, 24f + i / 4 * 190f, 170f) }
    c.restore()
    // Tel que le launcher le reçoit : pleine page, puis rogné en rond.
    listOf("b_instagram", "b_tiktok", "b_youtube", "b_whatsapp", "call", "photo_camera", "partly_cloudy_day", "b_gmail").forEachIndexed { i, g ->
        val full = IconRenderer.bitmap(ctx, pack, IconSubject(glyph = g, index = i), 240, fullBleed = true)
        val x = gap + 80f + i * 200f; val y = 1300f
        c.save()
        c.clipPath(android.graphics.Path().apply { addCircle(x, y, 80f, android.graphics.Path.Direction.CW) })
        c.drawBitmap(full, x - 120f, y - 120f, null)
        c.restore()
    }
    return sheet
}

/** Les fonds d'un thème : verrouillage et accueil, de jour puis de nuit. */
@PreviewTest @Preview(widthDp = 1000, heightDp = 730) @Composable
fun KitWalls1() = Sheet { walls("cerise") }

private fun walls(id: String): Bitmap {
    val theme = ImageThemes.themes.first { it.id == id }
    val w = 316; val h = 685; val gap = 16
    val sheet = Bitmap.createBitmap(2000, 1460, Bitmap.Config.ARGB_8888)
    val c = Canvas(sheet)
    c.drawColor(0xFF808080.toInt())
    theme.walls.take(3).forEachIndexed { i, wall ->
        listOf(true, false).forEachIndexed { j, lock ->
            listOf(false, true).forEachIndexed { k, night ->
                c.drawBitmap(WallpaperPainter.render(wall.spec(lock, night), w, h), gap + (i * 2 + j) * (w + gap).toFloat(), gap + k * (h + gap).toFloat(), null)
            }
        }
    }
    return sheet
}
