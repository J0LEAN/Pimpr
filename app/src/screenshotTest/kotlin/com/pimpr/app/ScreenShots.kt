package com.pimpr.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.pimpr.app.data.AppEntry
import com.pimpr.app.data.AppGlyphs
import com.pimpr.app.data.ThemeMode
import com.pimpr.app.data.catalog.IconPacks
import com.pimpr.app.data.catalog.Themes
import com.pimpr.app.model.WidgetType
import com.pimpr.app.render.Glyphs
import com.pimpr.app.ui.DockItems
import com.pimpr.app.ui.Templates
import com.pimpr.app.ui.components.Dock
import com.pimpr.app.ui.components.LocalFixedNow
import com.pimpr.app.ui.defaultDesign
import com.pimpr.app.ui.icons.IconMode
import com.pimpr.app.ui.icons.IconPackDetailScreen
import com.pimpr.app.ui.icons.IconPacksScreen
import com.pimpr.app.ui.icons.IconScope
import com.pimpr.app.ui.library.InstallSteps
import com.pimpr.app.ui.library.LibraryScreen
import com.pimpr.app.ui.library.ThemeDetailScreen
import com.pimpr.app.ui.settings.SettingsScreen
import com.pimpr.app.ui.studio.EditorActions
import com.pimpr.app.ui.studio.EditorScreen
import com.pimpr.app.ui.studio.EditorTab
import com.pimpr.app.ui.studio.StudioScreen
import com.pimpr.app.ui.theme.PimprTheme
import com.pimpr.app.widget.ConfigScreen
import java.util.Locale

@Composable
private fun Shot(dark: Boolean = false, tab: String? = null, content: @Composable () -> Unit) {
    val context = LocalContext.current
    remember { Locale.setDefault(Locale.FRANCE); Glyphs.init(context); 0 }
    CompositionLocalProvider(LocalFixedNow provides SHOT_NOW) {
        PimprTheme(dark) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                content()
                if (tab != null) Dock(DockItems, tab, {}, Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp))
            }
        }
    }
}

private val W get() = Themes.all[0].widgets

private val sampleApps = listOf(
    "com.android.camera" to "Appareil photo", "com.android.calendar" to "Agenda", "com.android.chrome" to "Chrome",
    "com.google.android.gm" to "Gmail", "com.instagram.android" to "Instagram", "com.google.android.apps.maps" to "Maps",
    "com.android.messaging" to "Messages", "com.spotify.music" to "Spotify", "com.acme.yoga" to "Yoga du matin",
).map { (pkg, label) -> AppEntry(pkg, label, null, AppGlyphs.glyphFor(pkg, label)) }

private val drawnPkgs = sampleApps.filter { IconPacks.get("t-cerise").hasDrawn(it.glyph) }.map { it.pkg }.toSet()

private val myDesigns get() = listOf(
    W[0].copy(id = "a"), W[1].copy(id = "b"), W[2].copy(id = "c"), W[8].copy(id = "d"),
)

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun Library() = Shot(tab = "library") { LibraryScreen(Themes.all, emptySet(), {}, suggestions = Themes.popularTags) }

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun LibrarySearch() = Shot(tab = "library") { LibraryScreen(Themes.all, emptySet(), {}, query = "rouge", search = Themes::search, suggestions = Themes.popularTags) }

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun EditorQuote() = Shot { EditorScreen(defaultDesign(WidgetType.QUOTE).copy(id = "x"), {}, EditorActions()) }

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun LibraryDark() = Shot(dark = true, tab = "library") { LibraryScreen(Themes.all, setOf("x"), {}, suggestions = Themes.popularTags) }

@PreviewTest @Preview(widthDp = 412, heightDp = 1420) @Composable
fun ThemeDetail() = Shot {
    val t = Themes.all[0]
    ThemeDetailScreen(t, IconPacks.get(t.iconPack), true, {}, {}, {}, {}, {}, {}, {}, {})
}

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun IconPacksList() = Shot(tab = "icons") { IconPacksScreen(IconPacks.all, {}) }

@PreviewTest @Preview(widthDp = 412, heightDp = 1250) @Composable
fun IconPackDetail() = Shot {
    IconPackDetailScreen(IconPacks.get("t-cerise"), sampleApps, drawnPkgs, IconMode.WIDGET, null, {}, {}, { _, _ -> }, {}, {}, {}, {}, scope = IconScope.DRAWN)
}

@PreviewTest @Preview(widthDp = 412, heightDp = 1420) @Composable
fun IconPackAllApps() = Shot {
    IconPackDetailScreen(IconPacks.get("t-cerise"), sampleApps, drawnPkgs + "com.instagram.android", IconMode.WIDGET, null, {}, {}, { _, _ -> }, {}, {}, {}, {}, scope = IconScope.ALL)
}

@PreviewTest @Preview(widthDp = 412, heightDp = 760) @Composable
fun InstallSheet() = Shot {
    val t = Themes.all[0]
    Box(Modifier.background(MaterialTheme.colorScheme.surface).padding(top = 24.dp)) {
        InstallSteps(t, IconPacks.get(t.iconPack), t.widgets.take(3), 0, false, true, false, {}, {}, {})
    }
}

@PreviewTest @Preview(widthDp = 412, heightDp = 1300) @Composable
fun Studio() = Shot(tab = "studio") { StudioScreen(myDesigns, Templates, true, {}, {}, {}, {}, {}, {}, {}) }

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun StudioDark() = Shot(dark = true, tab = "studio") { StudioScreen(emptyList(), Templates, false, {}, {}, {}, {}, {}, {}, {}) }

@PreviewTest @Preview(widthDp = 412, heightDp = 1150) @Composable
fun EditorClockContent() = Shot { EditorScreen(defaultDesign(WidgetType.CLOCK).copy(id = "x"), {}, EditorActions()) }

@PreviewTest @Preview(widthDp = 412, heightDp = 1000) @Composable
fun EditorClockStyle() = Shot { EditorScreen(W[0], {}, EditorActions(), initialTab = EditorTab.STYLE) }

@PreviewTest @Preview(widthDp = 412, heightDp = 1000) @Composable
fun EditorShape() = Shot { EditorScreen(W[2].copy(borderWidth = 2f), {}, EditorActions(), initialTab = EditorTab.SHAPE) }

@PreviewTest @Preview(widthDp = 412, heightDp = 1000) @Composable
fun EditorBackground() = Shot { EditorScreen(defaultDesign(WidgetType.WEATHER).copy(id = "x"), {}, EditorActions(), initialTab = EditorTab.BACKGROUND) }

@PreviewTest @Preview(widthDp = 412, heightDp = 1150) @Composable
fun EditorPhotoDark() = Shot(dark = true) { EditorScreen(defaultDesign(WidgetType.PHOTO).copy(id = "x"), {}, EditorActions()) }

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun EditorLargeWeather() = Shot {
    val d = W.first { it.name.startsWith("Prévisions") }.copy(size = com.pimpr.app.model.WidgetSize.LARGE)
    EditorScreen(d, {}, EditorActions())
}

@PreviewTest @Preview(widthDp = 412, heightDp = 1000) @Composable
fun Settings() = Shot(tab = "settings") { SettingsScreen(ThemeMode.SYSTEM, {}, "Lyon", {}, false, {}, "1.0.0") }

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun WidgetChooser() = Shot { ConfigScreen(myDesigns.take(2), Templates, {}, {}, {}) }

/** Les RemoteViews réellement envoyées au launcher, gonflées comme il le ferait. */
@PreviewTest @Preview(widthDp = 380, heightDp = 420) @Composable
fun HomeScreenRemoteViews() = Shot {
    val context = LocalContext.current
    androidx.compose.foundation.layout.Column(Modifier.padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
        listOf(W[0], W[2]).forEach { d ->
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { ctx ->
                    val host = android.widget.FrameLayout(ctx)
                    val views = com.pimpr.app.widget.WidgetUpdater.buildViews(ctx, d, d.size.widthDp, d.size.heightDp) { com.pimpr.app.render.RenderEnv(now = SHOT_NOW, demo = true) }
                    host.addView(views.apply(ctx, host))
                    host
                },
                modifier = Modifier.size(d.size.widthDp.dp, d.size.heightDp.dp),
            )
        }
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { ctx -> android.view.LayoutInflater.from(ctx).inflate(R.layout.widget_empty, null) },
            modifier = Modifier.size(160.dp, 80.dp),
        )
    }
}

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun Wallpapers() = Shot(tab = "walls") { com.pimpr.app.ui.walls.WallpapersScreen(com.pimpr.app.ui.walls.wallsOf(Themes.all), { _, _ -> }, {}, {}) }

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun WallMaker() = Shot {
    val backdrops = com.pimpr.app.ui.walls.PlainBackdrops + Themes.all.map { it.home }
    com.pimpr.app.ui.walls.WallMakerScreen(
        com.pimpr.app.render.WallDesign(backdrop = backdrops[1], photos = listOf("res:th_cerise_w1", "res:th_cerise_w3"), text = "Nous deux", textColor = 0xFF7A2E3A.toInt()),
        backdrops, {}, {}, {}, {},
    )
}

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun EditorCountdown() = Shot { EditorScreen(defaultDesign(WidgetType.COUNTDOWN).copy(id = "x"), {}, EditorActions()) }

@PreviewTest @Preview(widthDp = 412, heightDp = 1100) @Composable
fun EditorNote() = Shot { EditorScreen(defaultDesign(WidgetType.NOTE).copy(id = "x"), {}, EditorActions()) }

private val extrasState get() = com.pimpr.app.ui.library.ThemeExtrasState(
    walls = com.pimpr.app.data.ThemeWallMode("cerise", night = true, daily = true), city = "Lyon", soundsAllowed = false,
    soundsOn = setOf(com.pimpr.app.data.SoundKind.RING), soundsToRestore = true, playing = com.pimpr.app.data.SoundKind.NOTIFICATION, undressed = setOf("x"),
)

@PreviewTest @Preview(widthDp = 412, heightDp = 1000) @Composable
fun ThemeExtrasShot() = Shot {
    androidx.compose.foundation.layout.Column { com.pimpr.app.ui.library.ThemeExtras(Themes.all[0], extrasState, com.pimpr.app.ui.library.ThemeExtrasActions()) }
}

@PreviewTest @Preview(widthDp = 412, heightDp = 1500) @Composable
fun DressWidgets() = Shot {
    val mine = listOf(WidgetType.CLOCK, WidgetType.WEATHER, WidgetType.NOTE, WidgetType.COUNTDOWN, WidgetType.MUSIC).mapIndexed { i, t -> defaultDesign(t).copy(id = "$i") }
    Box(Modifier.background(MaterialTheme.colorScheme.surface).padding(top = 20.dp)) { com.pimpr.app.ui.library.DressSheet(Themes.all[0], Themes.all[0].style!!, mine) {} }
}
