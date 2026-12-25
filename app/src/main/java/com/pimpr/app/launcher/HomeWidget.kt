package com.pimpr.app.launcher

import android.annotation.SuppressLint
import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.pimpr.app.model.WidgetDesign
import com.pimpr.app.services
import com.pimpr.app.ui.components.RenderDispatcher
import com.pimpr.app.widget.Schedules
import com.pimpr.app.widget.WidgetUpdater
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Un widget Pimpr posé dans le lanceur. C'est exactement celui que recevrait un autre écran d'accueil :
 * mêmes dessins, mêmes zones tactiles. Il ne se redessine que lorsqu'il est visible.
 */
@Composable
fun HomeWidget(design: WidgetDesign, widthDp: Int, heightDp: Int, onLongPress: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val services = context.services
    val refresh by services.launcher.refresh.collectAsStateWithLifecycle()
    val weather by services.weather.version.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val longPress by rememberUpdatedState(onLongPress)
    var views by remember { mutableStateOf<RemoteViews?>(null) }

    LaunchedEffect(design, widthDp, heightDp, refresh, weather) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                views = withContext(RenderDispatcher) {
                    runCatching { WidgetUpdater.build(context, services, design, fakeId(design), widthDp, heightDp) }.getOrNull()
                } ?: views
                val now = System.currentTimeMillis()
                val next = Schedules.nextUpdate(design, now) ?: awaitCancellation()
                delay((next - now).coerceAtLeast(500L) + 50L)
            }
        }
    }
    AndroidView(
        factory = { WidgetFrame(it) { longPress() } },
        modifier = modifier,
        update = { frame -> frame.show(views) },
    )
}

/** Numéro négatif : jamais celui d'un vrai widget Android. */
private fun fakeId(design: WidgetDesign): Int = -1 - (design.id.hashCode() and 0xFFFFFF)

/** Cadre qui reconnaît l'appui long même quand le widget réagit déjà au toucher. */
@SuppressLint("ViewConstructor")
private class WidgetFrame(context: Context, private val onLongPress: () -> Unit) : FrameLayout(context) {
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var shown: RemoteViews? = null
    private var held = false
    private var downX = 0f
    private var downY = 0f
    private val hold = Runnable {
        held = true
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        onLongPress()
    }

    fun show(views: RemoteViews?) {
        if (views == null || views === shown) return
        // Même mise en page : on remplace seulement l'image, sans reconstruire les vues à chaque minute.
        val child = getChildAt(0)
        val sameLayout = child != null && shown?.layoutId == views.layoutId
        if (sameLayout && runCatching { views.reapply(context, child) }.isSuccess) { shown = views; return }
        val content = runCatching { views.apply(context, this) }.getOrNull() ?: return
        shown = views
        removeAllViews()
        addView(content)
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                held = false
                downX = event.x; downY = event.y
                postDelayed(hold, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> if (abs(event.x - downX) > slop || abs(event.y - downY) > slop) removeCallbacks(hold)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> removeCallbacks(hold)
        }
        if (held && event.actionMasked == MotionEvent.ACTION_UP) {
            // L'appui long a déjà servi : le widget ne doit pas s'ouvrir en plus.
            val cancel = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
            super.dispatchTouchEvent(cancel)
            cancel.recycle()
            return true
        }
        super.dispatchTouchEvent(event)
        return true
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(hold)
        super.onDetachedFromWindow()
    }
}
