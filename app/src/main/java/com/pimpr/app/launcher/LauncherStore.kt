package com.pimpr.app.launcher

import android.content.Context
import com.pimpr.app.data.PimprJson
import com.pimpr.app.model.WidgetDesign
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** Réglages du lanceur, à part de ceux de l'appli. */
class LauncherStore(context: Context) {
    private val sp = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    private val layoutState = MutableStateFlow(
        sp.getString("layout", null)?.let { runCatching { PimprJson.decodeFromString(HomeLayout.serializer(), it) }.getOrNull() },
    )

    /** null tant que le premier accueil n'a pas été composé. */
    val layout: StateFlow<HomeLayout?> = layoutState

    @Synchronized
    fun setLayout(layout: HomeLayout?) {
        sp.edit().putString("layout", layout?.let { PimprJson.encodeToString(HomeLayout.serializer(), it) }).apply()
        layoutState.value = layout
    }

    @Synchronized
    fun edit(change: (HomeLayout) -> HomeLayout) = setLayout(change(layoutState.value ?: HomeLayout()))

    fun addWidget(design: WidgetDesign) = edit { l -> l.copy(items = l.items + HomeItem("w-${design.id}-${System.nanoTime()}", design = design.id)) }

    fun addApp(key: String) = edit { l -> if (l.items.any { it.app == key }) l else l.copy(items = l.items + HomeItem("a-$key", app = key)) }

    private val phoneWallState = MutableStateFlow(sp.getBoolean("phoneWall", false))

    /** Vrai : le lanceur laisse voir le fond du téléphone. Faux : il montre celui du thème, sans toucher au téléphone. */
    val phoneWallpaper: StateFlow<Boolean> = phoneWallState
    fun setPhoneWallpaper(on: Boolean) { sp.edit().putBoolean("phoneWall", on).apply(); phoneWallState.value = on }

    var introSeen: Boolean
        get() = sp.getBoolean("introSeen", false)
        set(value) = sp.edit().putBoolean("introSeen", value).apply()

    private val refreshState = MutableStateFlow(0)

    /** Augmente quand les widgets de l'accueil doivent se redessiner (bouton de musique, météo…). */
    val refresh: StateFlow<Int> = refreshState
    fun refreshWidgets() = refreshState.update { it + 1 }
}
