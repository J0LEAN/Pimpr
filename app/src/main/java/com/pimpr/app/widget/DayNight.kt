package com.pimpr.app.widget

import com.pimpr.app.model.Place
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/** Quand il fait jour : du lever au coucher du soleil si une ville est connue, sinon de 8 h à 20 h. */
object DayNight {
    const val MORNING = 8
    const val EVENING = 20

    private fun rad(d: Double) = d * PI / 180

    /** Lever et coucher du soleil, à quelques minutes près ; null les jours où il ne se lève ou ne se couche pas. */
    fun sun(day: LocalDate, place: Place): Pair<Long, Long>? {
        val n = ceil(day.toEpochDay() - 10957.5 + 0.0008)
        val noon = n - place.lon / 360
        val m = (357.5291 + 0.98560028 * noon).mod(360.0)
        val center = 1.9148 * sin(rad(m)) + 0.02 * sin(rad(2 * m)) + 0.0003 * sin(rad(3 * m))
        val lambda = (m + center + 180 + 102.9372).mod(360.0)
        val transit = noon + 0.0053 * sin(rad(m)) - 0.0069 * sin(rad(2 * lambda))
        val decl = asin(sin(rad(lambda)) * sin(rad(23.44)))
        val cosH = (sin(rad(-0.833)) - sin(rad(place.lat)) * sin(decl)) / (cos(rad(place.lat)) * cos(decl))
        if (cosH !in -1.0..1.0) return null
        val half = acos(cosH) / (2 * PI)
        // Le jour 0 de ce calcul est le 1er janvier 2000 à midi, temps universel.
        fun ms(d: Double) = ((d + 10957.5) * 86_400_000).toLong()
        return ms(transit - half) to ms(transit + half)
    }

    private fun bounds(day: LocalDate, zone: ZoneId, place: Place?): Pair<Long, Long> {
        fun at(hour: Int) = day.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
        return place?.let { sun(day, it) } ?: (at(MORNING) to at(EVENING))
    }

    // Trois jours : si le téléphone est réglé sur un fuseau loin de la ville, le jour solaire déborde de la date locale.
    private fun around(now: Long, zone: ZoneId, place: Place?): List<Pair<Long, Long>> {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return (-1L..2L).map { bounds(today.plusDays(it), zone, place) }
    }

    fun isNight(now: Long, zone: ZoneId, place: Place?): Boolean = around(now, zone, place).none { (rise, set) -> now in rise until set }

    /** Prochain passage du jour à la nuit, ou de la nuit au jour. */
    fun nextSwitch(now: Long, zone: ZoneId, place: Place?): Long =
        around(now, zone, place).flatMap { listOf(it.first, it.second) }.filter { it > now }.min()
}
