package com.pimpr.app.launcher

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Position du tiroir, de 0 (fermé) à 1 (ouvert). Il suit le doigt, puis finit seul sa course à la
 * vitesse du geste ; on peut le rattraper en plein mouvement.
 */
class DrawerState(open: Boolean, private val scope: CoroutineScope?, private val onSettle: (Boolean) -> Unit = {}) {
    var progress by mutableFloatStateOf(if (open) 1f else 0f)
        private set

    /** Vrai s'il est ouvert ou en train de s'ouvrir. */
    var isOpening by mutableStateOf(open)
        private set

    val isShown by derivedStateOf { progress > 0f }

    /** Hauteur de l'écran en pixels, donnée par la mise en page. */
    var height = 1f

    private var motion: Job? = null

    fun grab() { motion?.cancel() }

    fun dragBy(dy: Float) { progress = (progress - dy / height).coerceIn(0f, 1f) }

    /** [velocity] en pixels par seconde, positive vers le bas. */
    fun release(velocity: Float) = settle(target(isOpening, progress, velocity / height), velocity)

    fun close() { if (isShown) settle(false, 0f) }

    private fun settle(open: Boolean, velocity: Float) {
        motion?.cancel()
        isOpening = open
        onSettle(open)
        motion = scope?.launch {
            animate(progress, if (open) 1f else 0f, -velocity / height, spring(Spring.DampingRatioNoBouncy, 500f, 0.0005f)) { value, _ ->
                progress = value.coerceIn(0f, 1f)
            }
        }
    }

    /** Dans la liste : tirer vers le bas une fois en haut referme le tiroir, sans lever le doigt. */
    val nestedScroll = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || progress >= 1f || available.y >= 0f) return Offset.Zero
            grab()
            val before = progress
            dragBy(available.y)
            return Offset(0f, (before - progress) * height)
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
            grab()
            dragBy(available.y)
            return Offset(0f, available.y)
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (progress >= 1f) return Velocity.Zero
            release(available.y)
            return available
        }
    }

    companion object {
        /** Un geste vif (en écrans par seconde) décide seul ; sinon, un sixième de l'écran suffit à changer d'état. */
        fun target(wasOpen: Boolean, progress: Float, velocity: Float): Boolean =
            if (velocity < -0.4f) true else if (velocity > 0.4f) false else progress > (if (wasOpen) 0.85f else 0.15f)
    }
}

@Composable
fun rememberDrawerState(open: Boolean): DrawerState {
    val scope = rememberCoroutineScope()
    var saved by rememberSaveable { mutableStateOf(open) }
    return remember { DrawerState(saved, scope) { saved = it } }
}
