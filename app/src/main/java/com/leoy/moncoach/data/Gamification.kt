package com.leoy.moncoach.data

/**
 * Gamification JUNIOR (v3.0) — la motivation des enfants passe par les étoiles
 * et les badges, jamais par la comparaison des charges.
 *
 * - 1 étoile par séance terminée.
 * - Badges : Première séance (1), En forme (3 séances), Athlète (7 séances),
 *   Semaine complète (objectif hebdomadaire du profil atteint cette semaine),
 *   Régulier (des séances dans au moins 3 semaines différentes).
 * - Niveau selon les étoiles : Apprenti (0-2) → Explorateur (3-6) →
 *   Athlète (7-14) → Champion (15 et +).
 */
object Gamification {

    data class Badge(val nom: String, val description: String, val obtenu: Boolean)

    fun etoiles(hist: List<SeanceFaite>): Int = hist.size

    fun niveauJunior(etoiles: Int): String = when {
        etoiles >= 15 -> "Champion"
        etoiles >= 7 -> "Athlète"
        etoiles >= 3 -> "Explorateur"
        else -> "Apprenti"
    }

    /** Prochain niveau et étoiles restantes pour l'atteindre (null si Champion). */
    fun prochainNiveau(etoiles: Int): Pair<String, Int>? = when {
        etoiles < 3 -> "Explorateur" to (3 - etoiles)
        etoiles < 7 -> "Athlète" to (7 - etoiles)
        etoiles < 15 -> "Champion" to (15 - etoiles)
        else -> null
    }

    /** Nombre de semaines (lundi-dimanche) distinctes contenant au moins une séance. */
    fun semainesDistinctes(hist: List<SeanceFaite>): Int {
        val cal = java.util.Calendar.getInstance()
        val semaines = hist.map { s ->
            cal.timeInMillis = s.dateMillis
            cal.set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.MONDAY)
            cal.set(java.util.Calendar.HOUR_OF_DAY, 0); cal.set(java.util.Calendar.MINUTE, 0)
            cal.set(java.util.Calendar.SECOND, 0); cal.set(java.util.Calendar.MILLISECOND, 0)
            cal.timeInMillis / (7L * 86_400_000L)
        }.toSet()
        return semaines.size
    }

    fun badges(hist: List<SeanceFaite>, joursParSemaine: Int): List<Badge> {
        val n = hist.size
        val semaineComplete = joursParSemaine > 0 && Stats.seancesCetteSemaine(hist) >= joursParSemaine
        val regulier = semainesDistinctes(hist) >= 3
        return listOf(
            Badge("Première séance", "Terminer 1 séance", n >= 1),
            Badge("En forme", "Terminer 3 séances", n >= 3),
            Badge("Athlète", "Terminer 7 séances", n >= 7),
            Badge("Semaine complète", "Atteindre l'objectif de la semaine", semaineComplete),
            Badge("Régulier", "S'entraîner pendant 3 semaines différentes", regulier)
        )
    }
}
