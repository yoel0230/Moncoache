package com.leoy.moncoach

import com.leoy.moncoach.data.AffichageCoach
import com.leoy.moncoach.data.CelebrationCoach
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.ExercicePlan
import com.leoy.moncoach.data.ModeTimer
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v3.1.1 — GARDE-FOUS des deux bugs constatés par l'utilisateur sur la v3.1.0 :
 *
 * 1. « Je n'ai pas de chrono ni de GIF pour le premier exercice » : la décision
 *    d'affichage de l'en-tête du Coach (AffichageCoach.entete) doit exiger GIF
 *    + timer pour TOUTES les combinaisons profil × type d'exercice × position
 *    dans la séance — premier exercice inclus, profil Junior inclus.
 *
 * 2. « Quand je termine un exercice je n'ai pas d'animation pour les enfants » :
 *    la décision de célébration (CelebrationCoach.requise) doit être vraie pour
 *    Junior/Ado quand un exercice est terminé, fausse pour un adulte et fausse
 *    tant que l'exercice n'est pas terminé.
 */
class CoachAffichageTest {

    private fun profil(age: Int?) = Profil(
        Objectif.FORME, Niveau.DEBUTANT, Equipement.SALLE, 3,
        age, 60.0, prenom = "Test"
    )

    private fun plan(duree: Int?) = ExercicePlan(
        exerciceId = if (duree != null) "planche" else "squat-poids-corps",
        series = 2, repsCible = duree ?: 10,
        repsLabel = if (duree != null) "Tenir $duree s" else "10 reps",
        reposSec = 60, dureeCibleSec = duree
    )

    @Test
    fun enteteCoachGifEtTimerToujoursVisibles() {
        val profils = listOf(
            "junior" to profil(8),
            "junior2" to profil(11),
            "ado" to profil(16),
            "adulte" to profil(35),
            "adulteAgeInconnu" to profil(null)
        )
        val plans = listOf(
            "reps" to plan(null),
            "duree" to plan(30)
        )
        val positions = listOf(0, 1, 3) // premier exercice inclus
        for ((nomProfil, p) in profils) {
            for ((nomPlan, pl) in plans) {
                for (index in positions) {
                    val d = AffichageCoach.entete(p, pl, index)
                    assertTrue(
                        "GIF invisible pour $nomProfil / $nomPlan / index $index",
                        d.afficherGif
                    )
                    assertTrue(
                        "Timer invisible pour $nomProfil / $nomPlan / index $index",
                        d.afficherTimer
                    )
                    assertEquals(
                        "Mauvais mode de timer pour $nomProfil / $nomPlan / index $index",
                        if (pl.dureeCibleSec != null) ModeTimer.COMPTE_A_REBOURS else ModeTimer.CHRONO,
                        d.modeTimer
                    )
                }
            }
        }
    }

    @Test
    fun celebrationRequiseJuniorAdoSeulementEtExerciceTermine() {
        // Junior / Ado + exercice terminé → célébration REQUISE
        assertTrue(CelebrationCoach.requise(profil(8), exerciceTermine = true))
        assertTrue(CelebrationCoach.requise(profil(11), exerciceTermine = true))
        assertTrue(CelebrationCoach.requise(profil(14), exerciceTermine = true))
        assertTrue(CelebrationCoach.requise(profil(17), exerciceTermine = true))
        // Adulte → jamais d'autocollant, donc jamais de célébration
        assertFalse(CelebrationCoach.requise(profil(18), exerciceTermine = true))
        assertFalse(CelebrationCoach.requise(profil(35), exerciceTermine = true))
        assertFalse(CelebrationCoach.requise(profil(null), exerciceTermine = true))
        // Exercice pas encore terminé → pas de célébration, même pour un enfant
        assertFalse(CelebrationCoach.requise(profil(8), exerciceTermine = false))
        assertFalse(CelebrationCoach.requise(profil(16), exerciceTermine = false))
        assertFalse(CelebrationCoach.requise(profil(35), exerciceTermine = false))
    }
}
