package com.leoy.moncoach

import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Groupe
import com.leoy.moncoach.data.Moteur
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.SerieFaite
import com.leoy.moncoach.data.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** v4.3.2 : un id inconnu relu du stockage ne doit jamais être pris pour un autre exercice. */
class ExerciceInconnuTest {

    private val profil = Profil(Objectif.MASSE, Niveau.INTERMEDIAIRE, Equipement.SALLE, 4, 30, 75.0)

    private fun seance(vararg series: SerieFaite) =
        SeanceFaite(1_000L, "Jour", 1800, series.toList())

    @Test
    fun parIdOuNullDistingueConnuEtInconnu() {
        assertNotNull(Bibliotheque.parIdOuNull("squat-barre"))
        assertNull(Bibliotheque.parIdOuNull("exercice-disparu"))
    }

    @Test
    fun nomOuInconnuNeRenvoiePasLePremierExercice() {
        val premier = Bibliotheque.exercices.first()
        assertEquals("Exercice retiré", Bibliotheque.nomOuInconnu("exercice-disparu"))
        assertNotEquals(premier.nom, Bibliotheque.nomOuInconnu("exercice-disparu"))
        assertEquals(Bibliotheque.parId("squat-barre").nom, Bibliotheque.nomOuInconnu("squat-barre"))
    }

    @Test
    fun scoresParGroupeIgnoreLesIdsInconnus() {
        val hist = listOf(seance(SerieFaite("squat-barre", 5, 100.0), SerieFaite("exercice-disparu", 5, 50.0)))
        val scores = Stats.scoresParGroupe(hist)
        assertEquals(setOf(Groupe.JAMBES), scores.keys)
        assertEquals(100.0, scores[Groupe.JAMBES]!!, 0.001)
    }

    @Test
    fun doubleEchecIgnoreLesIdsInconnusSansPlanter() {
        val faible = SerieFaite("exercice-disparu", 1, 10.0)
        val hist = listOf(
            SeanceFaite(2_000L, "Jour", 1800, listOf(faible)),
            SeanceFaite(1_000L, "Jour", 1800, listOf(faible))
        )
        assertEquals(0, Moteur.nbDoublesEchecs(profil, hist))
    }
}
