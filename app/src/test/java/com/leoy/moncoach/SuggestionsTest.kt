package com.leoy.moncoach

import com.leoy.moncoach.data.AnimationPattern
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Conseils
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.MigrationProfil
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionsTest {

    private fun profil(age: Int?, niveau: Niveau = Niveau.INTERMEDIAIRE, poids: Double? = 80.0) =
        Profil(Objectif.MASSE, niveau, Equipement.SALLE, 3, age, poids)

    /** Plans des exercices composés seulement, pour comparer les ajustements d'âge. */
    private fun plansComposes(p: Profil) = Programme.generer(p)
        .flatMap { it.exercices }
        .filter { Bibliotheque.parId(it.exerciceId).compose }

    @Test
    fun chaqueExerciceAUneAnimationEtPatronsConnus() {
        val connus = AnimationPattern.values().toSet()
        for (e in Bibliotheque.exercices) {
            assertNotNull("Aucun patron pour ${e.id}", e.animationPattern)
            assertTrue(e.animationPattern in connus)
        }
        // Au moins 10 patrons distincts réellement utilisés
        assertTrue(Bibliotheque.exercices.map { it.animationPattern }.distinct().size >= 10)
    }

    @Test
    fun ajustementAge50a59ReduitSeriesComposeEtAllongeRepos() {
        val base = plansComposes(profil(30))
        val ajuste = plansComposes(profil(55))
        assertEquals(base.size, ajuste.size)
        for ((b, a) in base.zip(ajuste)) {
            assertEquals(b.exerciceId, a.exerciceId)
            assertEquals("Séries composé 50-59 pour ${b.exerciceId}", b.series - 1, a.series)
            assertEquals("Repos +30 s pour ${b.exerciceId}", b.reposSec + 30, a.reposSec)
        }
    }

    @Test
    fun ajustementAge60PlusPlusFortEtRepsPlafonnees() {
        val base = plansComposes(profil(30))
        val ajuste = plansComposes(profil(65))
        for ((b, a) in base.zip(ajuste)) {
            assertEquals(b.series - 2, a.series)
            assertEquals(b.reposSec + 45, a.reposSec)
            assertTrue("Reps plafonnées à 8 (objectif masse)", a.repsCible <= 8)
        }
        // 40-49 ans : volume inchangé, repos +15 s
        val quarante = plansComposes(profil(45))
        for ((b, q) in base.zip(quarante)) {
            assertEquals(b.series, q.series)
            assertEquals(b.reposSec + 15, q.reposSec)
        }
    }

    @Test
    fun chargeSuggereeCoherente() {
        val squat = Bibliotheque.parId("squat-barre")
        val debutant = Conseils.chargeSuggeree(squat, profil(30, Niveau.DEBUTANT))!!
        val avance = Conseils.chargeSuggeree(squat, profil(30, Niveau.AVANCE))!!
        assertTrue(debutant > 0)
        assertTrue("Avancé > débutant", avance > debutant)
        assertEquals("Multiple de 2,5 kg", 0.0, debutant % 2.5, 0.001)
        assertEquals("Multiple de 2,5 kg", 0.0, avance % 2.5, 0.001)
        // Repère débutant : squat ~40 % du poids corporel (80 kg -> 32 -> arrondi 32,5)
        assertEquals(32.5, debutant, 0.001)
        // Poids du corps : aucune charge suggérée
        assertNull(Conseils.chargeSuggeree(Bibliotheque.parId("pompes"), profil(30)))
        // Le plan du programme porte la charge suggérée
        val planSquat = Programme.generer(profil(30)).flatMap { it.exercices }
            .firstOrNull { it.exerciceId == "squat-barre" }
        if (planSquat != null) assertEquals(
            Conseils.chargeSuggeree(squat, profil(30))!!, planSquat.chargeSuggereeKg!!, 0.001
        )
    }

    @Test
    fun migrationProfilSansAgePoidsDoitEtreComplete() {
        val v1 = Profil(Objectif.FORME, Niveau.DEBUTANT, Equipement.SALLE, 3) // comme sauvé en v1
        assertTrue(MigrationProfil.doitCompleter(v1))
        assertFalse(v1.estComplet())
        val v11 = v1.copy(age = 42, poidsKg = 75.0)
        assertFalse(MigrationProfil.doitCompleter(v11))
        assertTrue(v11.estComplet())
        assertFalse(MigrationProfil.doitCompleter(null))
    }
}
