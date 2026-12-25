package com.pimpr.app.launcher

import android.app.ActivityOptions
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.pimpr.app.data.catalog.IconPacks
import com.pimpr.app.model.IconPack
import com.pimpr.app.model.Theme
import com.pimpr.app.model.WallpaperSpec
import com.pimpr.app.model.WidgetDesign
import com.pimpr.app.render.WallpaperPainter
import com.pimpr.app.ui.components.DuskButton
import com.pimpr.app.ui.components.PimprIcon
import com.pimpr.app.ui.components.RenderDispatcher
import com.pimpr.app.ui.components.SoftButton
import com.pimpr.app.ui.components.WidgetView
import com.pimpr.app.ui.components.rememberRendered
import com.pimpr.app.ui.components.tickingNow
import com.pimpr.app.widget.ThemeWallAuto
import kotlinx.coroutines.withContext

class HomeActions(
    val onLaunch: (LaunchApp, Bundle?) -> Unit = { _, _ -> },
    val onInfo: (LaunchApp) -> Unit = {},
    val onUninstall: (LaunchApp) -> Unit = {},
    val isRemovable: (LaunchApp) -> Boolean = { false },
    val onEdit: ((HomeLayout) -> HomeLayout) -> Unit = {},
    val onOpenPimpr: () -> Unit = {},
    val onPhoneWallpaper: (Boolean) -> Unit = {},
    val onReset: () -> Unit = {},
    val onLeave: () -> Unit = {},
    /** Ton des icônes de la barre du haut et des boutons du bas. */
    val onBars: (WallTone) -> Unit = {},
    val hasLog: () -> Boolean = { false },
    val onShareLog: () -> Unit = {},
)

/** Ce que montre la feuille du bas après un appui long. */
private sealed interface Menu {
    data class App(val app: LaunchApp, val item: HomeItem?) : Menu
    data class Widget(val item: HomeItem, val design: WidgetDesign) : Menu
    data object Home : Menu
}

@Composable
fun HomeScreen(
    theme: Theme, apps: List<LaunchApp>, originalIcon: (LaunchApp) -> Drawable?, layout: HomeLayout, designs: List<WidgetDesign>,
    phoneWallpaper: Boolean, homePresses: Int, actions: HomeActions, initialDrawer: Boolean = false,
    /** Fond imposé (captures d'écran) ; null = celui du moment. */
    wall: WallpaperSpec? = null,
) {
    val pack = remember(theme) { IconPacks.get(theme.iconPack) }
    val byKey = remember(apps) { apps.associateBy { it.key } }
    val byDesign = remember(designs) { designs.associateBy { it.id } }
    // Une appli désinstallée ou un widget supprimé disparaît de l'accueil sans perdre sa place s'il revient.
    val items = remember(layout, byKey, byDesign) { layout.items.filter { it.app in byKey || it.design in byDesign } }
    val drawer = rememberDrawerState(initialDrawer)
    var menu by remember { mutableStateOf<Menu?>(null) }
    var moving by remember { mutableStateOf<String?>(null) }

    BackHandler { if (drawer.isShown) drawer.close() else moving = null }

    Box(
        Modifier.fillMaxSize()
            .onSizeChanged { drawer.height = it.height.toFloat() }
            .draggable(
                rememberDraggableState(drawer::dragBy), Orientation.Vertical, enabled = moving == null,
                onDragStarted = { drawer.grab() }, onDragStopped = { drawer.release(it) },
            )
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { menu = Menu.Home }) {
                    moving?.let { id -> actions.onEdit { l -> l.copy(items = HomeRules.move(l.items, id, null)) } }
                    moving = null
                }
            },
    ) {
        val tone = if (phoneWallpaper) rememberPhoneTone(theme.ink) else {
            val spec = wall ?: currentWall(theme)
            ThemeWallpaper(theme, spec)
            rememberThemeTone(theme, spec)
        }
        val ink = if (tone.lightText) Color.White else Color(theme.ink)
        // Le tiroir ouvert couvre l'écran de papier clair ou foncé : l'heure et la batterie suivent son ton.
        val drawerUp by remember { derivedStateOf { drawer.progress > 0.5f } }
        val drawerTone = remember(theme) { WallTone(theme.style?.second?.let { WallTone.luminance(it.text) > 0.4f } ?: false) }
        val bars = if (drawerUp) drawerTone else tone
        LaunchedEffect(bars) { actions.onBars(bars) }

        BoxWithConstraints(
            // L'accueil s'efface pendant que le tiroir monte ; seul le dessin change, rien n'est recalculé.
            Modifier.fillMaxSize().graphicsLayer { alpha = (1f - drawer.progress * 1.6f).coerceIn(0f, 1f) }.systemBarsPadding(),
        ) {
            val cols = if (maxWidth < 560.dp) 4 else 6
            val cell = (maxWidth - EDGE * 2) / cols
            val dockHeight = min(cell, 104.dp)
            val gridHeight = maxHeight - dockHeight - PAGER_FOOT
            val rows = (gridHeight / (cell * 1.12f)).toInt().coerceIn(3, 8)
            val rowHeight = min(gridHeight / rows, cell * 1.35f)
            val icon = min(min(cell * 0.68f, rowHeight - 24.dp), 72.dp)

            val placed = remember(items, byDesign, cols, rows) {
                HomeRules.arrange(items, cols, rows) { item -> byDesign[item.design]?.let { it.size.cols to it.size.rows } ?: (1 to 1) }
            }
            val pages = (placed.maxOfOrNull { it.page } ?: 0) + 1
            val pager = rememberPagerState { pages }
            LaunchedEffect(homePresses) {
                if (homePresses > 0) {
                    drawer.close(); menu = null; moving = null
                    pager.animateScrollToPage(0)
                }
            }

            /** En déplacement, toucher un élément choisit la destination au lieu de l'ouvrir. */
            fun dropOn(item: HomeItem): Boolean {
                val id = moving ?: return false
                actions.onEdit { l -> l.copy(items = HomeRules.move(l.items, id, item.id)) }
                moving = null
                return true
            }

            Column(Modifier.fillMaxSize()) {
                HorizontalPager(pager, Modifier.fillMaxWidth().height(gridHeight), contentPadding = PaddingValues(horizontal = EDGE), pageSpacing = EDGE * 2, beyondViewportPageCount = 1) { page ->
                    Box(Modifier.fillMaxSize()) {
                        placed.filter { it.page == page }.forEach { p ->
                            val place = Modifier.offset(cell * p.col, rowHeight * p.row).size(cell * p.cols, rowHeight * p.rows)
                                .then(if (moving == p.item.id) Modifier.clip(RoundedCornerShape(22.dp)).background(ink.copy(alpha = 0.18f)) else Modifier)
                            val app = byKey[p.item.app]
                            val design = byDesign[p.item.design]
                            if (app != null) {
                                AppCell(
                                    app, pack, originalIcon, icon, ink, halo = true, modifier = place,
                                    onClick = { options -> if (!dropOn(p.item)) actions.onLaunch(app, options) },
                                    onLongClick = { menu = Menu.App(app, p.item) },
                                )
                            } else if (design != null) {
                                WidgetCell(
                                    design, cell * p.cols - 12.dp, rowHeight * p.rows - 12.dp, place.padding(6.dp),
                                    blocked = moving != null, onBlockedTap = { dropOn(p.item) }, onLongPress = { menu = Menu.Widget(p.item, design) },
                                )
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().height(PAGER_FOOT), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    if (pages > 1) repeat(pages) { i ->
                        Box(Modifier.padding(4.dp).size(if (i == pager.currentPage) 8.dp else 6.dp).clip(CircleShape).background(ink.copy(alpha = if (i == pager.currentPage) 0.9f else 0.35f)))
                    }
                }
                Row(
                    Modifier.fillMaxWidth().height(dockHeight).padding(horizontal = EDGE, vertical = 4.dp).clip(RoundedCornerShape(30.dp))
                        .background(Color.White.copy(alpha = if (tone.lightText) 0.22f else 0.36f)),
                    horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
                ) {
                    layout.dock.mapNotNull { byKey[it] }.forEach { app ->
                        AppCell(
                            app, pack, originalIcon, min(icon, dockHeight - 22.dp), ink, halo = false, label = false, modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = { options -> if (moving == null) actions.onLaunch(app, options) }, onLongClick = { menu = Menu.App(app, null) },
                        )
                    }
                }
            }
        }

        if (moving != null) {
            Row(
                Modifier.align(Alignment.TopCenter).systemBarsPadding().padding(12.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surface).padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Touche sa nouvelle place", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                SoftButton("Annuler", { moving = null })
            }
        }

        // Le tiroir se construit juste après l'accueil, pour ne pas retarder le premier affichage.
        val inspection = LocalInspectionMode.current
        var drawerReady by remember { mutableStateOf(inspection || drawer.isShown) }
        LaunchedEffect(apps.isEmpty()) { if (apps.isNotEmpty()) { repeat(3) { withFrameNanos { } }; drawerReady = true } }
        if (drawerReady) AppDrawer(
            drawer, theme, pack, apps, originalIcon, onOptions = { menu = Menu.Home },
            onLaunch = actions.onLaunch, onLongClick = { app -> menu = Menu.App(app, layout.items.firstOrNull { it.app == app.key }) },
        )
    }

    menu?.let { current ->
        HomeMenu(current, layout, phoneWallpaper, actions, onMove = { drawer.close(); moving = it }, onHome = { menu = Menu.Home }, onDismiss = { menu = null })
    }
}

private val EDGE = 10.dp
private val PAGER_FOOT = 22.dp

/** Le fond du thème à cet instant : il peut changer le soir ou chaque jour. */
@Composable
private fun currentWall(theme: Theme): WallpaperSpec {
    val context = LocalContext.current
    val minute = tickingNow() / 60_000L
    return remember(theme, minute) { if (context.applicationContext is com.pimpr.app.PimprApp) ThemeWallAuto.specNow(context, theme, lock = false) else theme.home }
}

@Composable
private fun ThemeWallpaper(theme: Theme, spec: WallpaperSpec) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(theme.home.colors.last()))) {
        val image = rememberRendered(spec, constraints.maxWidth, constraints.maxHeight) { WallpaperPainter.render(spec, constraints.maxWidth, constraints.maxHeight) }
        if (image != null) Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
private fun WidgetCell(design: WidgetDesign, width: Dp, height: Dp, modifier: Modifier, blocked: Boolean, onBlockedTap: () -> Unit, onLongPress: () -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        // Les captures d'écran n'ont pas de services : elles montrent l'aperçu, dessiné par le même moteur.
        if (LocalInspectionMode.current) WidgetView(design)
        else HomeWidget(design, width.value.toInt(), height.value.toInt(), onLongPress, Modifier.fillMaxSize())
        if (blocked) Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null, onClick = onBlockedTap))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppCell(
    app: LaunchApp, pack: IconPack, originalIcon: (LaunchApp) -> Drawable?, icon: Dp, ink: Color, halo: Boolean, modifier: Modifier,
    onClick: (Bundle?) -> Unit, onLongClick: () -> Unit, label: Boolean = true,
) {
    val view = LocalView.current
    // Simple repère, lu seulement au moment d'ouvrir l'appli : rien ne se recalcule pendant le défilement.
    val spot = remember { arrayOfNulls<LayoutCoordinates>(1) }
    Column(
        modifier
            .combinedClickable(
                interactionSource = null, indication = ripple(bounded = false, radius = icon * 0.72f), role = Role.Button, onLongClickLabel = "Options", onLongClick = onLongClick,
                onClick = {
                    // L'appli s'ouvre depuis son icône.
                    val options = runCatching {
                        val bounds = spot[0]!!.boundsInRoot()
                        ActivityOptions.makeClipRevealAnimation(view, bounds.left.toInt(), bounds.top.toInt(), bounds.width.toInt(), bounds.height.toInt()).toBundle()
                    }.getOrNull()
                    onClick(options)
                },
            )
            .semantics(mergeDescendants = true) { if (!label) contentDescription = app.label },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        AppIcon(app, pack, originalIcon, Modifier.size(icon).onPlaced { spot[0] = it })
        if (label) {
            Text(
                app.label, Modifier.padding(top = 3.dp, start = 2.dp, end = 2.dp), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                // Un halo du ton opposé détache le nom des détails du fond.
                style = MaterialTheme.typography.labelSmall.let {
                    if (!halo) it else it.copy(shadow = if (ink == Color.White) Shadow(Color.Black.copy(alpha = 0.6f), blurRadius = 6f) else Shadow(Color.White.copy(alpha = 0.7f), blurRadius = 8f))
                },
            )
        }
    }
}

@Composable
private fun AppIcon(app: LaunchApp, pack: IconPack, originalIcon: (LaunchApp) -> Drawable?, modifier: Modifier) {
    val context = LocalContext.current
    BoxWithConstraints(modifier) {
        val size = with(LocalDensity.current) { maxWidth.roundToPx() }.coerceAtLeast(1)
        val image by produceState(AppIcons.cached(app, pack, size), app, pack, size) {
            if (value == null || AppIcons.cached(app, pack, size) == null) {
                value = withContext(RenderDispatcher) { runCatching { AppIcons.render(context, app, pack, size, originalIcon) }.getOrNull() } ?: value
            } else value = AppIcons.cached(app, pack, size)
        }
        val shown = if (LocalInspectionMode.current) remember(app) { AppIcons.render(context, app, pack, size, originalIcon) } else image
        if (shown != null) Image(remember(shown) { shown.asImageBitmap() }, null, Modifier.fillMaxSize())
    }
}

// ---------------------------------------------------------------- Menus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeMenu(menu: Menu, layout: HomeLayout, phoneWallpaper: Boolean, actions: HomeActions, onMove: (String) -> Unit, onHome: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            @Composable
            fun Entry(icon: String, title: String, hint: String? = null, onClick: () -> Unit) = Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button) { onDismiss(); onClick() }.padding(horizontal = 8.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                PimprIcon(icon, tint = MaterialTheme.colorScheme.onSurface)
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            @Composable
            fun ItemEntries(item: HomeItem) {
                Entry("swap_horiz", "Déplacer") { onMove(item.id) }
                Entry("delete", "Retirer de l'accueil") { actions.onEdit { l -> l.copy(items = l.items.filter { it.id != item.id }) } }
            }

            Text(
                when (menu) { is Menu.App -> menu.app.label; is Menu.Widget -> menu.design.name; Menu.Home -> "Écran d'accueil Pimpr" },
                Modifier.padding(start = 8.dp, bottom = 8.dp), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface,
            )
            // Sur une page pleine, il n'y a pas d'endroit vide où appuyer : ces options restent à portée d'ici.
            @Composable
            fun HomeEntry() = Entry("settings", "Options de l'écran d'accueil", onClick = onHome)

            when (menu) {
                is Menu.App -> {
                    val key = menu.app.key
                    if (menu.item != null) ItemEntries(menu.item)
                    else Entry("add_to_home_screen", "Ajouter à l'accueil") { actions.onEdit { l -> l.copy(items = l.items + HomeItem("a-$key", app = key)) } }
                    if (key in layout.dock) Entry("close", "Retirer de la barre du bas") { actions.onEdit { l -> l.copy(dock = l.dock - key) } }
                    else if (layout.dock.size < HomeRules.DOCK_MAX) Entry("push_pin", "Mettre dans la barre du bas") { actions.onEdit { l -> l.copy(dock = l.dock + key) } }
                    Entry("info", "Infos sur l'appli") { actions.onInfo(menu.app) }
                    if (remember(key) { actions.isRemovable(menu.app) }) Entry("delete", "Désinstaller l'appli") { actions.onUninstall(menu.app) }
                    HomeEntry()
                }
                is Menu.Widget -> {
                    ItemEntries(menu.item)
                    HomeEntry()
                }
                Menu.Home -> {
                    Entry("palette", "Ouvrir Pimpr", "Thèmes, widgets et réglages", actions.onOpenPimpr)
                    if (phoneWallpaper) Entry("wallpaper", "Montrer le fond du thème") { actions.onPhoneWallpaper(false) }
                    else Entry("wallpaper", "Montrer le fond du téléphone") { actions.onPhoneWallpaper(true) }
                    Entry("restart_alt", "Refaire l'accueil de départ", "Remet les widgets et les applis proposés au début", actions.onReset)
                    if (remember { actions.hasLog() }) Entry("share", "Partager le journal des bugs", "Le détail des plantages, à envoyer dans la discussion du projet", actions.onShareLog)
                    Entry("undo", "Revenir à mon ancien écran d'accueil", "Ouvre le réglage du téléphone : choisis l'ancien dans la liste", actions.onLeave)
                }
            }
        }
    }
}

/** Montré à la place de l'accueil quand le lanceur vient de planter plusieurs fois de suite. */
@Composable
fun RescueScreen(report: String, onLeave: () -> Unit, onRetry: () -> Unit, onShare: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Le lanceur Pimpr a un souci", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Text(
            "Il s'est arrêté plusieurs fois de suite. Tu peux reprendre ton ancien écran d'accueil tout de suite : rien n'est perdu.",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DuskButton("Reprendre mon ancien accueil", onLeave, Modifier.fillMaxWidth())
        SoftButton("Partager le journal des bugs", onShare, Modifier.fillMaxWidth())
        SoftButton("Réessayer", onRetry, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Text(report.take(1_500), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
