package com.pimpr.app.ui

import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pimpr.app.Services
import com.pimpr.app.data.SoundKind
import com.pimpr.app.data.ThemeSounds
import com.pimpr.app.data.ThemeWallMode
import com.pimpr.app.model.Theme
import com.pimpr.app.model.WidgetDesign
import com.pimpr.app.model.withStyleOf
import com.pimpr.app.ui.library.ThemeExtras
import com.pimpr.app.ui.library.ThemeExtrasActions
import com.pimpr.app.ui.library.ThemeExtrasState
import com.pimpr.app.ui.library.WallpaperTarget
import com.pimpr.app.widget.Schedules
import com.pimpr.app.widget.ThemeWallAuto
import com.pimpr.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId

/** Relie les réglages poussés d'un thème au téléphone : fonds automatiques, sons, style des widgets. */
@Composable
fun ThemeExtrasRoute(services: Services, theme: Theme, onPlaceWall: (index: Int, target: WallpaperTarget) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    val mode by services.prefs.themeWalls.collectAsStateWithLifecycle()
    val place by services.prefs.defaultPlace.collectAsStateWithLifecycle()
    val designs by services.store.designs.collectAsStateWithLifecycle()
    val undressed by services.prefs.undressed.collectAsStateWithLifecycle()
    val mine = mode?.takeIf { it.theme == theme.id }

    var picked by remember { mutableStateOf<Int?>(null) }
    // Les sons et l'autorisation peuvent changer dans les réglages du téléphone : on relit à chaque retour.
    var checks by remember { mutableIntStateOf(0) }
    var wanted by rememberSaveable { mutableStateOf<SoundKind?>(null) }
    var player by remember { mutableStateOf<Pair<SoundKind, MediaPlayer>?>(null) }

    fun stop() { player?.second?.release(); player = null }

    fun play(kind: SoundKind) {
        val same = player?.first == kind
        stop()
        if (same) return
        val media = runCatching { MediaPlayer.create(context, ThemeSounds.rawId(context, theme, kind)) }.getOrNull() ?: return toast("Ce son ne peut pas être lu")
        media.setOnCompletionListener { if (player?.second === media) stop() }
        media.start()
        player = kind to media
    }

    fun install(kind: SoundKind) = scope.launch {
        val ok = withContext(Dispatchers.IO) { ThemeSounds.install(context, theme, kind) }
        checks++
        toast(if (ok) "${kind.label} ${theme.name} en service" else "Ce téléphone refuse le changement de son")
    }

    fun askPermission() {
        runCatching { context.startActivity(ThemeSounds.permissionIntent(context)) }.onFailure { toast("Ouvre les réglages du téléphone et autorise Pimpr à modifier les paramètres système") }
    }

    LifecycleResumeEffect(Unit) {
        checks++
        wanted?.let { kind ->
            wanted = null
            if (ThemeSounds.allowed(context)) install(kind)
        }
        onPauseOrDispose { stop() }
    }
    DisposableEffect(Unit) { onDispose { stop() } }

    fun automate(next: ThemeWallMode) {
        val on = next.night || next.daily
        ThemeWallAuto.set(context, next)
        if (on) scope.launch {
            val ok = withContext(Dispatchers.Default) { ThemeWallAuto.apply(context, force = true) }
            toast(if (ok) "Fond d'écran appliqué. Il changera tout seul." else "Impossible de changer le fond d'écran sur ce téléphone")
        } else toast("Le fond actuel reste en place")
    }

    fun base() = mine ?: ThemeWallMode(theme.id, since = ThemeWallAuto.today())
    // Changer un réglage repart du fond affiché, pas de celui choisi il y a dix jours.
    fun shown() = mine?.let { ThemeWallAuto.slot(it, theme.walls.size, System.currentTimeMillis(), ZoneId.systemDefault(), place).index } ?: 0
    fun rebased() = base().copy(index = shown(), since = ThemeWallAuto.today())

    val soundsOn = remember(checks) { if (theme.sounds) ThemeSounds.active(context, theme) else emptySet() }
    val replaced = remember(checks) { ThemeSounds.replaced(context) }
    val state = ThemeExtrasState(
        walls = mine, wallIndex = shown(), city = place?.name,
        soundsSupported = ThemeSounds.supported, soundsAllowed = remember(checks) { ThemeSounds.allowed(context) },
        soundsOn = soundsOn, soundsToRestore = replaced.isNotEmpty(),
        playing = player?.first, designs = designs, undressed = undressed.map { it.id }.toSet(),
    )

    fun redraw(changed: List<WidgetDesign>) = scope.launch(Dispatchers.Default) {
        changed.forEach { WidgetUpdater.updateDesign(context, it.id) }
        Schedules.ensure(context)
    }

    val actions = ThemeExtrasActions(
        onNight = { automate(rebased().copy(night = it)) },
        onDaily = { automate(rebased().copy(daily = it)) },
        onWall = { i -> if (mine != null) automate(mine.copy(index = i, since = ThemeWallAuto.today())) else picked = i },
        onPlay = ::play,
        onSound = { kind ->
            stop()
            if (ThemeSounds.allowed(context)) install(kind) else { wanted = kind; askPermission() }
        },
        onAllowSounds = ::askPermission,
        onRestoreSounds = {
            if (!ThemeSounds.allowed(context)) askPermission() else scope.launch {
                val ok = withContext(Dispatchers.IO) { replaced.map { ThemeSounds.restore(context, it) }.all { it } }
                checks++
                toast(if (ok) "Tes sons d'avant sont de retour" else "Ce téléphone refuse le changement de son")
            }
        },
        onDress = { changed ->
            // On garde la toute première version : « Annuler » rend le widget comme il était avant le thème.
            val known = undressed.map { it.id }.toSet()
            services.prefs.setUndressed(undressed + designs.filter { d -> d.id !in known && changed.any { it.id == d.id } })
            changed.forEach { services.store.save(it) }
            redraw(changed)
            toast(if (changed.size == 1) "Widget habillé en ${theme.name}" else "${changed.size} widgets habillés en ${theme.name}")
        },
        onUndress = {
            val back = undressed.mapNotNull { old -> services.store.get(old.id)?.withStyleOf(old) }
            back.forEach { services.store.save(it) }
            services.prefs.setUndressed(emptyList())
            redraw(back)
            toast("Tes widgets ont retrouvé leur style d'avant")
        },
    )
    ThemeExtras(theme, state, actions)

    picked?.let { i ->
        com.pimpr.app.ui.walls.TargetSheet("Où poser « ${theme.walls[i].name} » ?", { picked = null; onPlaceWall(i, it) }, { picked = null })
    }
}
