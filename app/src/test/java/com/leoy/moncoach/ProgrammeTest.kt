package com.leoy.moncoach

import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgrammeTest {
    @Test
    fun bibliothequeAuMoins30Exercices() {
        assertTrue(Bibliotheque.exercices.size >= 30)
    }

    @Test
    fun filtrageEquipementStrict() {
        for (e in Bibliotheque.compatibles(Equipement.CORPS)) {
            assertTrue(e.compatible(Equipement.CORPS))
        }
    }

    @Test
    fun programmeSelonJours() {
        for (jours in 2..5) {
            val p = Profil(Objectif.MASSE, Niveau.INTERMEDIAIRE, Equipement.SALLE, jours)
            val prog = Programme.generer(p)
            assertEquals(jours, prog.size)
            for (jour in prog) {
                assertTrue(jour.exercices.isNotEmpty())
                // Aucun doublon d'exercice dans un même jour
                assertEquals(jour.exercices.size, jour.exercices.map { it.exerciceId }.distinct().size)
                // Tous les exercices respectent l'équipement
                for (plan in jour.exercices) {
                    assertTrue(Bibliotheque.parId(plan.exerciceId).compatible(Equipement.SALLE))
                }
            }
        }
    }

    @Test
    fun programmePoidsDuCorpsNeContientQueDuCorps() {
        val p = Profil(Objectif.PERTE, Niveau.DEBUTANT, Equipement.CORPS, 3)
        for (jour in Programme.generer(p)) {
            assertTrue(jour.exercices.isNotEmpty())
            for (plan in jour.exercices) {
                assertTrue(Bibliotheque.parId(plan.exerciceId).compatible(Equipement.CORPS))
            }
        }
    }
}
