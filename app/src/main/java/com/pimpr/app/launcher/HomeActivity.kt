package com.pimpr.app.launcher

import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.pimpr.app.MainActivity
import com.pimpr.app.data.catalog.Themes
import com.pimpr.app.services
import com.pimpr.app.ui.theme.PimprTheme
import com.pimpr.app.widget.Schedules
import com.pimpr.app.widget.ThemeWallAuto
import com.pimpr.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/** L'écran d'accueil du téléphone quand l'utilisateur a choisi Pimpr comme lanceur. */
class HomeActivity : ComponentActivity() {
    private val apps by lazy { LaunchApps(this) }
    private var list by mutableStateOf<List<LaunchApp>?>(null)
    private var homePresses by mutableIntStateOf(0)
    private var watcher: LauncherApps.Callback? = null
    private var loading: Job? = null
    private var refreshedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val theme = Themes.featured
        val bars = if (theme.lightText) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)

        if (services.crashes.isLooping(System.currentTimeMillis())) {
            setContent {
                PimprTheme {
                    RescueScreen(
                        report = services.crashes.read(),
                        onLeave = { leave() }, onRetry = { services.crashes.forgive(); recreate() }, onShare = { shareLog() },
                    )
                }
            }
            return
        }

        reload()
        watcher = runCatching { apps.watch(::reload) }.getOrNull()
        val actions = HomeActions(
            onLaunch = { app, options -> if (!apps.start(app, options)) toast("${app.label} ne peut pas s'ouvrir") },
            onInfo = { if (!apps.showInfo(it)) toast("Fiche introuvable") },
            onUninstall = { if (!apps.uninstall(it)) toast("Cette appli ne peut pas être désinstallée") },
            isRemovable = apps::isRemovable,
            onEdit = services.launcher::edit,
            onOpenPimpr = { startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
            onPhoneWallpaper = services.launcher::setPhoneWallpaper,
            onReset = { services.launcher.setLayout(null) },
            onLeave = { leave() },
            onBars = { tone ->
                WindowCompat.getInsetsController(window, window.decorView).run {
                    isAppearanceLightStatusBars = !tone.lightStatus
                    isAppearanceLightNavigationBars = !tone.lightNavigation
                }
            },
            hasLog = { services.crashes.read().isNotEmpty() },
            onShareLog = { shareLog() },
        )
        val originalIcon = apps::originalIcon
        setContent {
            val layout by services.launcher.layout.collectAsStateWithLifecycle()
            val designs by services.store.designs.collectAsStateWithLifecycle()
            val phoneWall by services.launcher.phoneWallpaper.collectAsStateWithLifecycle()
            val loaded = list
            LaunchedEffect(layout == null, loaded == null) { if (layout == null && loaded != null) firstLayout(loaded) }
            PimprTheme {
                HomeScreen(
                    theme = theme, apps = loaded.orEmpty(), originalIcon = originalIcon, layout = layout ?: HomeLayout(), designs = designs,
                    phoneWallpaper = phoneWall, homePresses = homePresses, actions = actions,
                )
            }
        }
    }

    /** Bouton d'accueil pressé alors qu'on y est déjà : on revient à la première page. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        homePresses++
    }

    override fun onStart() {
        super.onStart()
        val now = System.currentTimeMillis()
        if (now - refreshedAt in 0 until REFRESH_MS) return
        refreshedAt = now
        lifecycleScope.launch(Dispatchers.Default) {
            if (services.weather.refresh(null) != null) WidgetUpdater.updateAll(applicationContext)
            Schedules.ensure(applicationContext)
            ThemeWallAuto.apply(applicationContext)
        }
    }

    override fun onDestroy() {
        watcher?.let { runCatching { apps.unwatch(it) } }
        super.onDestroy()
    }

    /** Relit les applis. Une mise à jour envoie plusieurs signaux : on attend qu'ils soient tous passés. */
    private fun reload() {
        loading?.cancel()
        loading = lifecycleScope.launch {
            if (list != null) delay(400)
            list = withContext(Dispatchers.IO) { apps.load() }
        }
    }

    private suspend fun firstLayout(all: List<LaunchApp>) = withContext(Dispatchers.IO) {
        // En recomposant l'accueil, on reprend les widgets déjà créés pour lui au lieu d'en refaire.
        val widgets = Themes.featured.widgets.take(3).map { d ->
            services.store.designs.value.firstOrNull { it.copy(id = d.id, updatedAt = d.updatedAt) == d } ?: services.store.save(d.copy(id = UUID.randomUUID().toString()))
        }
        val dock = apps.defaultDock(all)
        services.launcher.setLayout(HomeRules.starter(widgets, LaunchApps.byInterest(all.filter { it.key !in dock && it.pkg != packageName }), dock))
    }

    private fun leave() {
        if (!HomeRole.openChooser(this)) toast("Ouvre Réglages > Applis > Applis par défaut > Écran d'accueil")
    }

    private fun shareLog() {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, "Bugs du lanceur Pimpr").putExtra(Intent.EXTRA_TEXT, services.crashes.read())
        runCatching { startActivity(Intent.createChooser(send, "Partager le journal des bugs")) }
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private companion object { const val REFRESH_MS = 15 * 60_000L }
}
