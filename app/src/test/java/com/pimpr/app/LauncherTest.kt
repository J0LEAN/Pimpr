package com.pimpr.app

import com.pimpr.app.data.AppGlyphs
import com.pimpr.app.launcher.CrashLog
import com.pimpr.app.launcher.DrawerState
import com.pimpr.app.launcher.HomeItem
import com.pimpr.app.launcher.HomeRules
import com.pimpr.app.launcher.LaunchApp
import com.pimpr.app.launcher.LaunchApps
import com.pimpr.app.launcher.WallTone
import com.pimpr.app.model.ClockContent
import com.pimpr.app.model.WidgetDesign
import com.pimpr.app.model.WidgetSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class LauncherTest {
    private fun app(label: String, glyph: String? = null) = LaunchApp("k-$label", "p.$label", label, glyph)
    private val items = listOf("a", "b", "c", "d").map { HomeItem(it, app = it) }

    @Test fun `les applis comblent la place a cote des petits widgets`() {
        val list = listOf(HomeItem("clock"), HomeItem("photo")) + items + HomeItem("quote")
        val placed = HomeRules.arrange(list, 4, 5) { when (it.id) { "clock" -> 4 to 2; "photo", "quote" -> 2 to 2; else -> 1 to 1 } }.associateBy { it.item.id }
        assertEquals(0 to 2, placed.getValue("photo").let { it.col to it.row })
        assertEquals(2 to 2, placed.getValue("a").let { it.col to it.row })
        assertEquals(3 to 3, placed.getValue("d").let { it.col to it.row })
        // Il ne reste qu'une ligne : le dernier widget passe à la page suivante.
        assertEquals(1, placed.getValue("quote").page)
    }

    @Test fun `rien ne se chevauche et un widget trop grand est reduit`() {
        val list = (0 until 40).map { HomeItem("$it") }
        val placed = HomeRules.arrange(list, 4, 3) { if (it.id.toInt() % 5 == 0) 4 to 4 else if (it.id.toInt() % 3 == 0) 2 to 2 else 1 to 1 }
        val cells = placed.flatMap { p -> (0 until p.rows).flatMap { y -> (0 until p.cols).map { x -> Triple(p.page, p.row + y, p.col + x) } } }
        assertEquals(cells.size, cells.toSet().size)
        assertTrue(cells.all { it.second in 0..2 && it.third in 0..3 })
    }

    @Test fun `deplacer met a la place visee ou a la fin`() {
        assertEquals(listOf("b", "c", "a", "d"), HomeRules.move(items, "a", "c").map { it.id })
        assertEquals(listOf("d", "a", "b", "c"), HomeRules.move(items, "d", "a").map { it.id })
        assertEquals(listOf("a", "c", "d", "b"), HomeRules.move(items, "b", null).map { it.id })
        assertEquals(items, HomeRules.move(items, "disparu", "a"))
    }

    @Test fun `le premier accueil garde quatre applis par petit widget`() {
        val widgets = listOf(WidgetDesign("w", "w", WidgetSize.WIDE, content = ClockContent()), WidgetDesign("s", "s", WidgetSize.SMALL, content = ClockContent()))
        val layout = HomeRules.starter(widgets, (1..6).map { app("$it") }, listOf("dock"))
        assertEquals(listOf("w-w", "w-s", "a-k-1", "a-k-2", "a-k-3", "a-k-4", "a-k-5", "a-k-6"), layout.items.map { it.id })
    }

    @Test fun `la recherche ignore les accents et met les debuts de mot en tete`() {
        val apps = listOf(app("Téléphone"), app("Photos"), app("Mes photos"), app("Météo"))
        assertEquals(listOf("Photos", "Mes photos"), LaunchApps.search(apps, "photo").map { it.label })
        assertEquals(listOf("Téléphone"), LaunchApps.search(apps, "tele").map { it.label })
        assertEquals(apps, LaunchApps.search(apps, " "))
    }

    @Test fun `une appli inconnue garde son logo, un outil du telephone prend le dessin`() {
        assertNull(AppGlyphs.launcherGlyph("com.acme.carnet", "Car net", system = false))
        assertEquals("photo_camera", AppGlyphs.launcherGlyph("com.sec.android.app.camera", "Appareil photo", system = true))
        assertEquals("b_whatsapp", AppGlyphs.launcherGlyph("com.whatsapp", "WhatsApp", system = false))
    }

    @Test fun `le texte est clair sur un fond sombre et fonce sur un fond clair`() {
        val ink = 0xFF62181B.toInt()
        assertTrue(WallTone.prefersLight(WallTone.luminance(0xFF4E1514.toInt()), ink))
        assertTrue(WallTone.prefersLight(WallTone.luminance(0xFF5A5148.toInt()), ink))
        assertFalse(WallTone.prefersLight(WallTone.luminance(0xFFDDCEC6.toInt()), ink))
    }

    @Test fun `un geste vif decide du tiroir, un geste lent doit parcourir un sixieme de l ecran`() {
        assertTrue(DrawerState.target(false, 0.1f, -1f))
        assertFalse(DrawerState.target(true, 0.9f, 1f))
        assertTrue(DrawerState.target(false, 0.2f, 0f))
        assertFalse(DrawerState.target(false, 0.1f, 0.1f))
        assertFalse(DrawerState.target(true, 0.8f, 0f))
        assertTrue(DrawerState.target(true, 0.95f, 0f))
    }

    @Test fun `le tiroir suit le doigt sans depasser`() {
        val drawer = DrawerState(open = false, scope = null).apply { height = 1000f }
        drawer.dragBy(-250f)
        assertEquals(0.25f, drawer.progress, 0.001f)
        drawer.dragBy(-5000f)
        assertEquals(1f, drawer.progress, 0f)
    }

    @Test fun `trois plantages en une minute declenchent l'ecran de secours`() {
        val log = CrashLog(Files.createTempDirectory("crash").toFile())
        log.record(IllegalStateException("un"), 1_000L)
        log.record(IllegalStateException("deux"), 2_000L)
        assertFalse(log.isLooping(3_000L))
        log.record(IllegalStateException("trois"), 3_000L)
        assertTrue(log.isLooping(4_000L))
        assertFalse(log.isLooping(90_000L))
        assertTrue("trois" in log.read())
        log.forgive()
        assertFalse(log.isLooping(4_000L))
    }
}
