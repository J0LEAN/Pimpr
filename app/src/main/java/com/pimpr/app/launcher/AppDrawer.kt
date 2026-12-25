package com.pimpr.app.launcher

import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.pimpr.app.model.IconPack
import com.pimpr.app.model.Theme
import com.pimpr.app.ui.components.PimprIcon
import com.pimpr.app.ui.components.RenderDispatcher
import com.pimpr.app.ui.components.RoundIconButton
import kotlinx.coroutines.withContext

private val DRAWER_ICON = 60.dp

/** Toutes les applis du téléphone, habillées par le thème, avec une recherche. */
@Composable
fun AppDrawer(
    state: DrawerState, theme: Theme, pack: IconPack, apps: List<LaunchApp>, originalIcon: (LaunchApp) -> Drawable?, onOptions: () -> Unit,
    onLaunch: (LaunchApp, Bundle?) -> Unit, onLongClick: (LaunchApp) -> Unit,
) {
    val card = theme.style?.second
    val paper = card?.background?.colors?.firstOrNull()?.let { Color(it) } ?: MaterialTheme.colorScheme.background
    val ink = card?.let { Color(it.text) } ?: MaterialTheme.colorScheme.onBackground
    var query by remember { mutableStateOf("") }
    val found = remember(apps, query) { LaunchApps.search(apps, query) }

    val context = LocalContext.current
    val iconPx = with(LocalDensity.current) { DRAWER_ICON.roundToPx() }
    LaunchedEffect(apps, pack, iconPx) {
        // Toutes les icônes sont prêtes avant le premier défilement, une par une pour ne pas gêner l'accueil.
        apps.forEach { app -> withContext(RenderDispatcher) { runCatching { AppIcons.render(context, app, pack, iconPx, originalIcon) } } }
    }
    val list = rememberLazyGridState()
    LaunchedEffect(state.isShown) {
        // Refermé : la prochaine ouverture repart du début, sans recherche en cours.
        if (!state.isShown) { query = ""; list.scrollToItem(0) }
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    LaunchedEffect(state.isOpening) { if (!state.isOpening) { keyboard?.hide(); focus.clearFocus() } }

    Column(
        Modifier.fillMaxSize()
            // Fermé, le tiroir reste prêt mais n'est ni affiché ni touchable : l'ouvrir ne construit rien.
            .layout { measurable, constraints ->
                val content = measurable.measure(constraints)
                layout(content.width, content.height) {
                    if (state.isShown) content.placeWithLayer(0, 0) {
                        translationY = (1f - state.progress) * content.height
                        val corner = 28.dp * ((1f - state.progress) * 8f).coerceAtMost(1f)
                        shape = RoundedCornerShape(topStart = corner, topEnd = corner)
                        clip = state.progress < 1f
                    }
                }
            }
            .background(paper)
            .draggable(
                rememberDraggableState(state::dragBy), Orientation.Vertical,
                onDragStarted = { state.grab() }, onDragStopped = { state.release(it) },
            )
            .systemBarsPadding().imePadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(50)).background(ink.copy(alpha = 0.09f)).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PimprIcon("search", tint = ink.copy(alpha = 0.75f), size = 20.dp)
                BasicTextField(
                    query, { query = it }, Modifier.weight(1f).padding(start = 10.dp), singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = ink), cursorBrush = SolidColor(ink),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { if (query.isNotBlank()) found.firstOrNull()?.let { onLaunch(it, null) } }),
                    decorationBox = { field ->
                        Box { if (query.isEmpty()) Text("Chercher une appli", style = MaterialTheme.typography.bodyLarge, color = ink.copy(alpha = 0.7f)); field() }
                    },
                )
            }
            RoundIconButton("settings", "Options de l'écran d'accueil", onOptions, Modifier.padding(start = 6.dp), tint = ink, container = Color.Transparent)
            RoundIconButton("expand_more", "Fermer", state::close, tint = ink, container = Color.Transparent)
        }
        if (found.isEmpty() && query.isNotBlank()) {
            Text("Aucune appli ne correspond à « ${query.trim()} ».", Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge, color = ink)
        }
        LazyVerticalGrid(
            GridCells.Adaptive(84.dp), Modifier.fillMaxSize().nestedScroll(state.nestedScroll), list,
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 24.dp),
        ) {
            items(found, key = { it.key }, contentType = { "app" }) { app ->
                AppCell(app, pack, originalIcon, DRAWER_ICON, ink, shadow = false, modifier = Modifier.height(100.dp), onClick = { onLaunch(app, it) }, onLongClick = { onLongClick(app) })
            }
        }
    }
}
