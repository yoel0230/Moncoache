package com.leoy.moncoach.data

import kotlin.math.ceil

/**
 * v4.4 — Fonctions pures du minuteur de repos en arrière-plan.
 * Quand l'écran s'éteint ou qu'on change d'app pendant un repos, le compte à
 * rebours de l'écran n'est plus fiable : on garde l'HEURE DE FIN (horloge murale)
 * et on recalcule le temps restant au retour, au lieu de se fier à un compteur.
 */
object Repos {
    /** Secondes restantes jusqu'à [finMillis], arrondies au supérieur, jamais négatives. */
    fun secondesRestantes(finMillis: Long, maintenantMillis: Long): Int =
        ceil(maxOf(0L, finMillis - maintenantMillis) / 1000.0).toInt()

    /** Texte de la notification de fin de repos. */
    fun message(nomExercice: String, serieEnCours: Int, totalSeries: Int): String =
        "Prochaine série : $nomExercice ($serieEnCours/$totalSeries)"
}
