package com.pimpr.app.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pimpr.app.data.SoundKind
import com.pimpr.app.data.ThemeWallMode
import com.pimpr.app.model.Theme
import com.pimpr.app.model.ThemeStyle
import com.pimpr.app.model.WidgetDesign
import com.pimpr.app.model.dressed
import com.pimpr.app.ui.components.PimprIcon
import com.pimpr.app.ui.components.RoundIconButton
import com.pimpr.app.ui.components.SectionTitle
import com.pimpr.app.ui.components.SoftButton
import com.pimpr.app.ui.components.SwitchRow
import com.pimpr.app.ui.components.WallpaperBox
import com.pimpr.app.ui.components.WidgetView

/** Ce que l'écran du thème sait des réglages en cours. */
data class ThemeExtrasState(
    /** Changement automatique en route pour ce thème, ou null. */
    val walls: ThemeWallMode? = null,
    /** Le fond affiché en ce moment, quand le changement est automatique. */
    val wallIndex: Int = 0,
    /** Ville qui donne le lever et le coucher du soleil, ou null. */
    val city: String? = null,
    val soundsSupported: Boolean = true,
    val soundsAllowed: Boolean = true,
    /** Sons du thème en service sur le téléphone. */
    val soundsOn: Set<SoundKind> = emptySet(),
    /** Sons d'avant Pimpr que l'on peut remettre. */
    val soundsToRestore: Boolean = false,
    /** Son en cours d'écoute. */
    val playing: SoundKind? = null,
    /** Les widgets de l'utilisateur, et ceux que l'on peut rendre à leur ancien style. */
    val designs: List<WidgetDesign> = emptyList(),
    val undressed: Set<String> = emptySet(),
)

class ThemeExtrasActions(
    val onNight: (Boolean) -> Unit = {},
    val onDaily: (Boolean) -> Unit = {},
    val onWall: (Int) -> Unit = {},
    val onPlay: (SoundKind) -> Unit = {},
    val onSound: (SoundKind) -> Unit = {},
    val onAllowSounds: () -> Unit = {},
    val onRestoreSounds: () -> Unit = {},
    val onDress: (List<WidgetDesign>) -> Unit = {},
    val onUndress: () -> Unit = {},
)

/** Les réglages poussés d'un thème : fonds qui changent, sons, et style du thème sur ses propres widgets. */
@Composable
fun ThemeExtras(theme: Theme, state: ThemeExtrasState, actions: ThemeExtrasActions) {
    WallExtras(theme, state, actions)
    if (theme.sounds) SoundExtras(theme, state, actions)
    else if (state.soundsToRestore) {
        // Le thème n'a plus de sons, mais le téléphone en utilise encore un de Pimpr.
        Spacer(Modifier.height(28.dp))
        SectionTitle("Sons", action = "Remettre les miens", onAction = actions.onRestoreSounds)
        Hint("Ton téléphone utilise encore un son de Pimpr.")
    }
    theme.style?.let { WidgetExtras(theme, it, state, actions) }
}

@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun Panel(content: @Composable () -> Unit) {
    Column(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surface).padding(vertical = 10.dp),
    ) { content() }
}

// ---------------------------------------------------------------- Fonds

@Composable
private fun WallExtras(theme: Theme, state: ThemeExtrasState, actions: ThemeExtrasActions) {
    val scheme = MaterialTheme.colorScheme
    Spacer(Modifier.height(28.dp))
    SectionTitle("Fonds qui changent")
    Hint(if (theme.walls.size > 1) "Touche un fond pour le poser. À gauche le jour, à droite la nuit." else "À gauche le jour, à droite la nuit.")
    Row(
        Modifier.padding(top = 12.dp).fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        theme.walls.forEachIndexed { i, wall ->
            val current = state.walls != null && state.wallIndex == i
            Column(
                Modifier.clip(RoundedCornerShape(24.dp)).background(scheme.surface)
                    .border(2.dp, if (current) scheme.primary else scheme.surface, RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button) { actions.onWall(i) }.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(wall.lock, wall.lockNight).forEach { spec ->
                        WallpaperBox(spec, Modifier.width(62.dp).height(132.dp).clip(RoundedCornerShape(16.dp)))
                    }
                }
                Text(wall.name, Modifier.padding(top = 8.dp, bottom = 2.dp), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
            }
        }
    }
    Panel {
        SwitchRow(
            "Version nuit le soir", state.walls?.night == true, actions.onNight,
            hint = if (state.city != null) "Du coucher au lever du soleil à ${state.city}" else "De 20 h à 8 h. Choisis ta ville dans Réglages pour suivre le soleil.",
        )
        if (theme.walls.size > 1) SwitchRow(
            "Un fond différent chaque jour", state.walls?.daily == true, actions.onDaily,
            hint = "Les ${theme.walls.size} fonds du thème, à tour de rôle",
        )
    }
}

// ---------------------------------------------------------------- Sons

@Composable
private fun SoundExtras(theme: Theme, state: ThemeExtrasState, actions: ThemeExtrasActions) {
    val scheme = MaterialTheme.colorScheme
    Spacer(Modifier.height(28.dp))
    SectionTitle("Sons", action = if (state.soundsToRestore) "Remettre les miens" else null, onAction = actions.onRestoreSounds)
    Hint(if (state.soundsSupported) "Assortis à ${theme.name}. Écoute, puis choisis." else "Tu peux les écouter ici. Les choisir demande Android 10 ou plus.")
    Panel {
        SoundKind.entries.forEach { kind ->
            val on = kind in state.soundsOn
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                val playing = state.playing == kind
                RoundIconButton(
                    if (playing) "pause" else "play_arrow", if (playing) "Arrêter" else "Écouter : ${kind.label}", { actions.onPlay(kind) },
                    filled = true, container = scheme.surfaceVariant,
                )
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(kind.label, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                    if (on || kind == SoundKind.ALARM) Text(
                        if (on) "En service" else "Pour les alarmes réglées sur le son par défaut",
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                    )
                }
                if (on) Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { PimprIcon("check_circle", tint = scheme.primary, filled = true) }
                else if (state.soundsSupported) SoftButton("Choisir", { actions.onSound(kind) })
            }
        }
        if (state.soundsSupported && !state.soundsAllowed) Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Android demande une autorisation pour changer les sons du téléphone.",
                Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
            )
            SoftButton("Autoriser", actions.onAllowSounds)
        }
    }
}

// ---------------------------------------------------------------- Widgets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetExtras(theme: Theme, style: ThemeStyle, state: ThemeExtrasState, actions: ThemeExtrasActions) {
    val scheme = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    Spacer(Modifier.height(28.dp))
    SectionTitle("Tes widgets en ${theme.name}", action = if (state.undressed.isNotEmpty()) "Annuler" else null, onAction = actions.onUndress)
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(scheme.surface).clickable(role = Role.Button) { open = true }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(scheme.primary), contentAlignment = Alignment.Center) { PimprIcon("format_paint", tint = scheme.onPrimary) }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text("Habiller mes widgets", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            Text("Police, couleurs et matière du thème sur ceux que tu as déjà", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        PimprIcon("chevron_right", tint = scheme.onSurfaceVariant)
    }
    if (open) ModalBottomSheet(onDismissRequest = { open = false }, containerColor = scheme.surface) {
        DressSheet(theme, style, state.designs, onDress = actions.onDress)
    }
}

/** Les widgets enregistrés, avant et après, à habiller un par un ou tous ensemble. */
@Composable
fun DressSheet(theme: Theme, style: ThemeStyle, designs: List<WidgetDesign>, onDress: (List<WidgetDesign>) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // Une carte sur deux prend la seconde matière du thème, selon l'identifiant pour que l'aperçu ne bouge pas.
    val after = remember(designs, style) { designs.map { it to it.dressed(style, second = it.id.hashCode() and 1 == 1) } }
    val todo = after.filter { (old, new) -> old != new }.map { it.second }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Habiller en ${theme.name}", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
        Text(
            if (designs.isEmpty()) "Tu n'as pas encore de widget enregistré. Crée-en un dans l'Atelier, puis reviens ici."
            else "À gauche maintenant, à droite avec le thème. Les textes, les photos et les formes ne changent pas.",
            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
        )
        if (todo.size > 1) SoftButton("Habiller les ${todo.size} widgets", { onDress(todo) }, icon = "format_paint")
        after.forEach { (old, new) ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(scheme.surfaceVariant).padding(12.dp)) {
                WallpaperBox(theme.home, Modifier.fillMaxWidth().height(128.dp).clip(RoundedCornerShape(18.dp))) {
                    Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(old, new).forEachIndexed { i, d ->
                            Box(Modifier.weight(1f).semantics { contentDescription = if (i == 0) "Maintenant" else "Avec le thème" }, contentAlignment = Alignment.Center) {
                                WidgetView(d, if (d.size.ratio > 1.2f) Modifier.fillMaxWidth() else Modifier.height(108.dp))
                            }
                        }
                    }
                }
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(old.name, Modifier.weight(1f).padding(horizontal = 6.dp), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (old == new) Text("Déjà au style", Modifier.padding(horizontal = 6.dp, vertical = 12.dp), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                    else Text(
                        "Habiller",
                        Modifier.clip(RoundedCornerShape(50)).background(scheme.primary).clickable(role = Role.Button) { onDress(listOf(new)) }.padding(horizontal = 16.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.labelLarge, color = scheme.onPrimary,
                    )
                }
            }
        }
    }
}
