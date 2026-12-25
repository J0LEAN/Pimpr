package com.pimpr.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.pimpr.app.data.AppGlyphs
import com.pimpr.app.data.catalog.Themes
import com.pimpr.app.launcher.HomeActions
import com.pimpr.app.launcher.HomeRules
import com.pimpr.app.launcher.HomeScreen
import com.pimpr.app.launcher.LaunchApp
import com.pimpr.app.launcher.LaunchApps
import com.pimpr.app.launcher.RescueScreen
import com.pimpr.app.model.WallpaperSpec
import com.pimpr.app.render.Glyphs
import com.pimpr.app.ui.components.LocalFixedNow
import com.pimpr.app.ui.theme.PimprTheme
import java.util.Locale

private val phoneApps = listOf(
    "com.android.dialer" to "Téléphone", "com.android.messaging" to "Messages", "com.android.chrome" to "Chrome", "com.android.camera" to "Appareil photo",
    "com.instagram.android" to "Instagram", "com.zhiliaoapp.musically" to "TikTok", "com.whatsapp" to "WhatsApp", "com.google.android.youtube" to "YouTube",
    "com.spotify.music" to "Spotify", "com.netflix.mediaclient" to "Netflix", "com.google.android.apps.maps" to "Maps", "com.google.android.gm" to "Gmail",
    "com.google.android.apps.photos" to "Photos", "com.android.calendar" to "Agenda", "com.android.settings" to "Paramètres", "com.android.calculator2" to "Calculatrice",
    "com.android.deskclock" to "Horloge", "com.acme.yoga" to "Yoga du matin", "com.vinted" to "Vinted", "com.android.vending" to "Play Store",
).map { (pkg, label) -> LaunchApp(pkg, pkg, label, AppGlyphs.launcherGlyph(pkg, label, system = pkg.startsWith("com.android"))) }

@Composable
private fun Launcher(drawer: Boolean = false, phoneWallpaper: Boolean = false, wall: WallpaperSpec? = null) {
    val context = LocalContext.current
    remember { Locale.setDefault(Locale.FRANCE); Glyphs.init(context); 0 }
    val theme = Themes.featured
    val widgets = theme.widgets.take(3)
    val dock = phoneApps.take(4).map { it.key }
    val layout = HomeRules.starter(widgets, LaunchApps.byInterest(phoneApps.drop(4)), dock)
    CompositionLocalProvider(LocalFixedNow provides SHOT_NOW) {
        PimprTheme(false) {
            HomeScreen(theme, phoneApps.sortedBy { LaunchApps.fold(it.label) }, { null }, layout, widgets, phoneWallpaper, 0, HomeActions(), initialDrawer = drawer, wall = wall)
        }
    }
}

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun LauncherHome() = Launcher()

@PreviewTest @Preview(widthDp = 360, heightDp = 640) @Composable
fun LauncherHomeSmall() = Launcher()

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun LauncherDrawer() = Launcher(drawer = true)

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun LauncherRescue() = PimprTheme(false) { RescueScreen("java.lang.IllegalStateException: exemple", {}, {}, {}) }

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun LauncherNight() = Launcher(wall = Themes.featured.walls[0].homeNight)

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun LauncherSatin() = Launcher(wall = Themes.featured.walls[2].home)

@PreviewTest @Preview(widthDp = 412, heightDp = 915) @Composable
fun LauncherSatinNight() = Launcher(wall = Themes.featured.walls[2].homeNight)
