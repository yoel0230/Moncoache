package com.leoy.moncoach.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Utilitaires calendaires basés sur `java.time` (API >= 26) :
 * - Résiste aux changements d'heure (DST) grâce à `LocalDate.toEpochDay()`.
 * - Calcule toujours le lundi de la semaine via `previousOrSame(DayOfWeek.MONDAY)`,
 *   indépendamment du premier jour de semaine de la Locale (évite le bug du dimanche
 *   au Canada/US).
 */
object Dates {

    fun jourEpochLocal(
        millis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toEpochDay()

    fun debutSemaineLundiMillis(
        maintenantMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val date = Instant.ofEpochMilli(maintenantMillis).atZone(zone).toLocalDate()
        val lundi = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return lundi.atStartOfDay(zone).toInstant().toEpochMilli()
    }

    fun cleSemaineLundi(
        millis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val date = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
    }
}
