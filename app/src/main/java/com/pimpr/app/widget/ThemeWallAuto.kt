package com.pimpr.app.widget

import android.content.Context
import com.pimpr.app.data.ThemeWallMode
import com.pimpr.app.data.catalog.Themes
import com.pimpr.app.model.Place
import com.pimpr.app.model.Theme
import com.pimpr.app.model.WallpaperSpec
import com.pimpr.app.render.Glyphs
import com.pimpr.app.render.WallpaperPainter
import com.pimpr.app.services
import com.pimpr.app.ui.library.WallpaperTarget
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Change tout seul les fonds d'un thème : version de nuit le soir, fond différent chaque jour, ou les deux. */
object ThemeWallAuto {
    /** Le fond du jour change tôt le matin, pour ne pas bouger au milieu de la soirée. */
    private const val CHANGE_HOUR = 5
    private const val RETRY_MS = 30 * 60_000L

    /** Ce qui doit être affiché : quel fond du thème, et s'il fait nuit. */
    data class Slot(val index: Int, val night: Boolean)

    private fun day(now: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(now).atZone(zone).minusHours(CHANGE_HOUR.toLong()).toLocalDate()

    fun slot(mode: ThemeWallMode, count: Int, now: Long, zone: ZoneId, place: Place?): Slot {
        // Le fond choisi est celui du jour du choix ; les suivants s'enchaînent dans l'ordre.
        val shift = if (mode.daily) day(now, zone).toEpochDay() - mode.since else 0L
        return Slot(Math.floorMod(mode.index + shift, count.toLong()).toInt(), mode.night && DayNight.isNight(now, zone, place))
    }

    /** Prochain instant où le fond doit changer, ou null si rien n'est automatique. */
    fun nextChange(mode: ThemeWallMode, now: Long, zone: ZoneId, place: Place?): Long? {
        val morning = if (mode.daily) day(now, zone).plusDays(1).atTime(CHANGE_HOUR, 0).atZone(zone).toInstant().toEpochMilli() else null
        val sun = if (mode.night) DayNight.nextSwitch(now, zone, place) else null
        return listOfNotNull(morning, sun).minOrNull()
    }

    fun today(now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): Long = day(now, zone).toEpochDay()

    private fun current(context: Context): Triple<Theme, ThemeWallMode, Slot>? {
        val prefs = context.services.prefs
        val mode = prefs.themeWalls.value ?: return null
        val theme = Themes.get(mode.theme) ?: return null
        return Triple(theme, mode, slot(mode, theme.walls.size, System.currentTimeMillis(), ZoneId.systemDefault(), prefs.defaultPlace.value))
    }

    /** Le fond du thème à poser en ce moment : celui du changement automatique s'il est en route pour ce thème. */
    fun specNow(context: Context, theme: Theme, lock: Boolean): WallpaperSpec {
        val slot = current(context)?.takeIf { it.first.id == theme.id }?.third ?: return if (lock) theme.lock else theme.home
        return theme.walls[slot.index].spec(lock, slot.night)
    }

    @Volatile private var failedAt = 0L

    /** Pose le fond du moment s'il n'est pas déjà en place (ou si `force`). */
    @Synchronized
    fun apply(context: Context, force: Boolean = false): Boolean {
        val prefs = context.services.prefs
        val (theme, _, slot) = current(context) ?: return false
        val key = "${theme.id}:${slot.index}:${slot.night}"
        val now = System.currentTimeMillis()
        if (!force && (prefs.lastThemeWall == key || now - failedAt in 0 until RETRY_MS)) return true
        Glyphs.init(context)
        val ok = runCatching {
            Wallpapers.set(context, WallpaperTarget.BOTH) { lock, w, h -> WallpaperPainter.render(theme.walls[slot.index].spec(lock, slot.night), w, h) }
        }.isSuccess
        if (ok) prefs.lastThemeWall = key
        failedAt = if (ok) 0L else now
        return ok
    }

    /** Enregistre le réglage (null = tout arrêter). Les fonds du thème et le fond du jour du catalogue ne tournent jamais ensemble. */
    fun set(context: Context, mode: ThemeWallMode?) {
        val prefs = context.services.prefs
        prefs.setThemeWalls(mode?.takeIf { it.night || it.daily })
        prefs.lastThemeWall = ""
        if (prefs.themeWalls.value != null && prefs.wallRotation.value != null) prefs.setWallRotation(null)
        WallRotation.ensure(context)
        Schedules.ensure(context)
    }

    /** L'utilisateur vient de poser un autre fond : plus rien ne doit le remplacer. Vrai si quelque chose tournait. */
    fun stopAll(context: Context): Boolean {
        val prefs = context.services.prefs
        if (prefs.themeWalls.value == null && prefs.wallRotation.value == null) return false
        prefs.setWallRotation(null)
        set(context, null)
        return true
    }
}
