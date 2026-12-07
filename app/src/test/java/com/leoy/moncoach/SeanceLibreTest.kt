package com.leoy.moncoach

import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Entrepot
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.RegistreProfils
import com.leoy.moncoach.data.SeanceEnCours
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.SerieFaite
import com.leoy.moncoach.ui.EtatSeance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v4.4 : séance libre et ajout d'un exercice en cours de séance. */
class SeanceLibreTest {

    private class FauxEntrepot : Entrepot {
        val map = mutableMapOf<String, String>()
        override fun lire(cle: String): String? = map[cle]
        override fun ecrire(cle: String, valeur: String) { map[cle] = valeur }
        override fun supprimer(cle: String) { map.remove(cle) }
    }

    private val profil = Profil(Objectif.MASSE, Niveau.INTERMEDIAIRE, Equipement.SALLE, 4, 30, 75.0, id = "profil-1", prenom = "Moi")
    private val programme = Programme.generer(profil)

    // ---------- Données (JVM pur) ----------

    @Test
    fun jourParNomRetrouveLaSeanceLibreVide() {
        val libre = Programme.jourParNom(programme, Programme.NOM_SEANCE_LIBRE)
        assertNotNull(libre)
        assertTrue(libre!!.exercices.isEmpty())
        assertEquals(Programme.NOM_SEANCE_LIBRE, libre.nom)
    }

    @Test
    fun planAjoutDonneUnPlanUtilisable() {
        val e = Bibliotheque.exercices.first { !it.aDuree && Bibliotheque.parGroupeDisponibles(it.groupe, profil).contains(it) }
        val plan = Programme.planAjout(e, profil, emptyList())
        assertEquals(e.id, plan.exerciceId)
        assertTrue(plan.series >= 1)
        assertNull(plan.dureeCibleSec)
    }

    @Test
    fun planAjoutPourUnExerciceADureeSuitLeModeDuree() {
        val e = Bibliotheque.exercices.first { it.aDuree }
        assertNotNull(Programme.planAjout(e, profil, emptyList()).dureeCibleSec)
    }

    @Test
    fun rotationIgnoreLesSeancesLibresEtComprendLExpress() {
        val jour1 = programme[1].nom
        val histExpress = listOf(
            SeanceFaite(2_000L, jour1 + " — Express 30 min", 1800, emptyList()),
            SeanceFaite(3_000L, Programme.NOM_SEANCE_LIBRE, 1800, emptyList())
        )
        // Dernière séance « suivie » = jour 1 (Express) ; la séance libre, plus récente, est ignorée.
        assertEquals(2, Programme.indexJourSuggere(profil, histExpress))
    }

    @Test
    fun instantaneAvecAjoutsFaitLAllerRetour() {
        val r = RegistreProfils(FauxEntrepot())
        val p = r.sauverProfil(profil.copy(id = ""))
        val snap = SeanceEnCours(
            nomJour = Programme.NOM_SEANCE_LIBRE, debutMillis = 0L, majMillis = 1_000L,
            indexExo = 1, indexSerie = 0,
            logs = listOf(SerieFaite("pompes", 12, 0.0)),
            ajouts = listOf("pompes", "squat-poids-corps")
        )
        r.sauverEnCours(p.id, snap)
        assertEquals(snap, r.enCours(p.id, maintenantMillis = 2_000L))
    }

    @Test
    fun ancienInstantaneSansChampAjoutsEstRelu() {
        val e = FauxEntrepot()
        val r = RegistreProfils(e)
        val p = r.sauverProfil(profil.copy(id = ""))
        val snap = SeanceEnCours("Haut du corps A", 0L, 1_000L, 0, 1, listOf(SerieFaite("pompes", 10, 0.0)))
        r.sauverEnCours(p.id, snap)
        val cle = RegistreProfils.cleEnCours(p.id)
        // Format v4.3 : 9 champs, sans « ajouts ».
        e.map[cle] = e.map[cle]!!.substringBeforeLast("|")
        assertEquals(snap, r.enCours(p.id, maintenantMillis = 2_000L))
    }

    // ---------- État de séance (état Compose) ----------

    private fun planPompes() = Programme.planAjout(Bibliotheque.parId("pompes"), profil, emptyList())

    @Test
    fun ajouterALaSeanceLibreVideEnchaineSurLExercice() {
        val etat = EtatSeance(JourProgramme(Programme.NOM_SEANCE_LIBRE, emptyList()), debutMillis = 0L)
        val plan = planPompes()
        etat.ajouterExercice(plan)
        assertEquals(1, etat.plans.size)
        assertEquals(0, etat.indexExo)
        assertEquals(plan.repsCible, etat.reps)
    }

    @Test
    fun ajouterApresLaFinReprendSurLeNouvelExercice() {
        val jour = programme.first()
        val etat = EtatSeance(jour, debutMillis = 0L)
        etat.indexExo = etat.plans.size // écran de fin
        etat.ajouterExercice(planPompes())
        assertEquals(jour.exercices.size + 1, etat.plans.size)
        assertEquals(jour.exercices.size, etat.indexExo)
        assertEquals(0, etat.indexSerie)
    }

    @Test
    fun ajouterEnCoursDeRouteNeBougePasLExerciceCourant() {
        val jour = programme.first()
        val etat = EtatSeance(jour, debutMillis = 0L)
        etat.indexExo = 1
        etat.ajouterExercice(planPompes())
        assertEquals(1, etat.indexExo)
        assertEquals("pompes", etat.plans.last().exerciceId)
    }

    @Test
    fun seanceLibreAvecAjoutsEstRestauree() {
        val etat = EtatSeance(JourProgramme(Programme.NOM_SEANCE_LIBRE, emptyList()), debutMillis = 0L)
        etat.ajouterExercice(planPompes())
        etat.logs.add(SerieFaite("pompes", 12, 0.0))
        etat.ajouterExercice(Programme.planAjout(Bibliotheque.parId("squat-poids-corps"), profil, emptyList()))

        val snap = etat.instantane(maintenantMillis = 1_000L)
        assertEquals(listOf("pompes", "squat-poids-corps"), snap.ajouts)

        val libre = Programme.jourParNom(programme, Programme.NOM_SEANCE_LIBRE)!!
        val restaure = EtatSeance.restaurer(libre, snap, profil, 5_000L)!!
        assertEquals(listOf("pompes", "squat-poids-corps"), restaure.plans.map { it.exerciceId })
        assertEquals(etat.logs.toList(), restaure.logs.toList())
    }

    @Test
    fun ajoutInconnuDansLInstantaneEstRejete() {
        val libre = JourProgramme(Programme.NOM_SEANCE_LIBRE, emptyList())
        val snap = SeanceEnCours(Programme.NOM_SEANCE_LIBRE, 0L, 1_000L, 0, 0, emptyList(), ajouts = listOf("exercice-disparu"))
        assertNull(EtatSeance.restaurer(libre, snap, profil, 2_000L))
    }
}
