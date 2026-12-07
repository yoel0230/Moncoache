package com.leoy.moncoach

import com.leoy.moncoach.data.Autocollant
import com.leoy.moncoach.data.Autocollants
import com.leoy.moncoach.data.Besoin
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Durees
import com.leoy.moncoach.data.Entrepot
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.NiveauAutocollant
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.RegistreProfils
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.SerieFaite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v3.1 : timer d'exercice, vélo stationnaire / barre fixe, autocollants junior. */
class TimerAutocollantsTest {

    private class FauxEntrepot : Entrepot {
        val map = mutableMapOf<String, String>()
        override fun lire(cle: String): String? = map[cle]
        override fun ecrire(cle: String, valeur: String) { map[cle] = valeur }
        override fun supprimer(cle: String) { map.remove(cle) }
    }

    private fun profil(
        age: Int?, equipement: Equipement = Equipement.HALTERES,
        niveau: Niveau = Niveau.DEBUTANT, objectif: Objectif = Objectif.FORME,
        velo: Boolean = false, barre: Boolean = false, jours: Int = 3
    ) = Profil(objectif, niveau, equipement, jours, age, 60.0,
        prenom = "Test", veloStationnaire = velo, barreFixe = barre)

    // ---------- Timer : durées cibles ----------

    @Test
    fun dureesCiblesPlancheEtSuspensionSelonAgeEtNiveau() {
        val planche = Bibliotheque.parId("planche")
        val suspension = Bibliotheque.parId("suspension-barre")
        assertEquals(20, Durees.dureeCibleSec(planche, profil(10))!!)
        assertEquals(30, Durees.dureeCibleSec(planche, profil(16))!!)
        assertEquals(30, Durees.dureeCibleSec(planche, profil(35, niveau = Niveau.DEBUTANT))!!)
        assertEquals(45, Durees.dureeCibleSec(planche, profil(35, niveau = Niveau.INTERMEDIAIRE))!!)
        assertEquals(60, Durees.dureeCibleSec(planche, profil(35, niveau = Niveau.AVANCE))!!)
        assertEquals(15, Durees.dureeCibleSec(suspension, profil(9))!!)
        assertEquals(20, Durees.dureeCibleSec(suspension, profil(15))!!)
        assertEquals(60, Durees.dureeCibleSec(suspension, profil(40, niveau = Niveau.AVANCE))!!)
    }

    @Test
    fun dureesVeloEtExerciceClassiqueSansDuree() {
        val endurance = Bibliotheque.parId("velo-endurance")
        assertEquals(300, Durees.dureeCibleSec(endurance, profil(11, velo = true))!!)   // junior : 5 min jeu
        assertEquals(600, Durees.dureeCibleSec(endurance, profil(30, velo = true))!!)   // adulte débutant : 10 min
        assertEquals(1200, Durees.dureeCibleSec(endurance, profil(30, objectif = Objectif.PERTE, velo = true))!!)
        // Un exercice à reps n'a pas de durée cible : chrono libre, pas de compte à rebours.
        assertNull(Durees.dureeCibleSec(Bibliotheque.parId("pompes"), profil(30)))
        assertNull(Durees.dureeCibleSec(Bibliotheque.parId("squat-barre"), profil(30, equipement = Equipement.SALLE)))
    }

    @Test
    fun phasesIntervallesVelo() {
        val intervalles = Bibliotheque.parId("velo-intervalles")
        val adulte = profil(30, velo = true) // 6 cycles de 90 s = 540 s
        assertEquals(540, Durees.dureeCibleSec(intervalles, adulte)!!)
        val debut = Durees.phaseIntervalles(intervalles, adulte, 10)!!
        assertTrue(debut.effort); assertEquals(20, debut.restantesDansPhase); assertEquals(1, debut.cycle)
        val recup = Durees.phaseIntervalles(intervalles, adulte, 45)!!
        assertFalse(recup.effort); assertEquals(45, recup.restantesDansPhase); assertEquals(1, recup.cycle)
        val cycle2 = Durees.phaseIntervalles(intervalles, adulte, 95)!!
        assertTrue(cycle2.effort); assertEquals(2, cycle2.cycle); assertEquals(6, cycle2.cyclesTotal)
        assertEquals(360, Durees.dureeCibleSec(intervalles, profil(10, velo = true))!!) // junior : 4 cycles
        assertNull(Durees.phaseIntervalles(Bibliotheque.parId("velo-endurance"), adulte, 10))
    }

    @Test
    fun planProgrammePourExercicesADuree() {
        // Le plan d'un exercice à durée porte la durée cible (le Coach fera un compte à rebours).
        val planche = Programme.planPour(Bibliotheque.parId("planche"), profil(30))
        assertEquals(30, planche.dureeCibleSec)
        assertEquals(30, planche.repsCible)
        assertNull(planche.chargeSuggereeKg)
        // Vélo : un seul bloc, durée totale.
        val velo = Programme.planPour(Bibliotheque.parId("velo-endurance"), profil(10, velo = true))
        assertEquals(1, velo.series)
        assertEquals(300, velo.dureeCibleSec)
        // Dans un programme généré, tout plan d'exercice à durée est cohérent.
        val prog = Programme.generer(profil(30, equipement = Equipement.SALLE, barre = true), Equipement.SALLE)
        for (plan in prog.flatMap { it.exercices }) {
            if (Bibliotheque.parId(plan.exerciceId).aDuree) {
                assertNotNull(plan.dureeCibleSec)
                assertEquals(plan.dureeCibleSec, plan.repsCible)
            }
        }
        // Échauffement vélo : seulement si le vélo est disponible
        assertNull(Programme.echauffementVelo(profil(30), Equipement.CORPS))
        val ech = Programme.echauffementVelo(profil(30, velo = true), Equipement.CORPS)
        assertNotNull(ech)
        assertEquals(300, ech!!.dureeCibleSec)
        assertEquals(180, Programme.echauffementVelo(profil(10, velo = true), Equipement.CORPS)!!.dureeCibleSec)
    }

    // ---------- Équipements : vélo et barre fixe ----------

    @Test
    fun disponibiliteVeloEtBarreFixe() {
        val tractions = Bibliotheque.parId("tractions")
        val velo = Bibliotheque.parId("velo-endurance")
        // Salle complète : tout inclus, sans rien cocher
        val salle = profil(30, equipement = Equipement.SALLE)
        assertTrue(tractions.disponible(Equipement.SALLE, salle))
        assertTrue(velo.disponible(Equipement.SALLE, salle))
        // Haltères sans barre cochée : pas de tractions
        val halteres = profil(30)
        assertFalse(tractions.disponible(Equipement.HALTERES, halteres))
        assertFalse(velo.disponible(Equipement.HALTERES, halteres))
        // Haltères + barre fixe à la maison : tractions OK, même un jour sans matériel
        val halteresBarre = profil(30, barre = true)
        assertTrue(tractions.disponible(Equipement.HALTERES, halteresBarre))
        assertTrue(tractions.disponible(Equipement.CORPS, halteresBarre))
        assertFalse(velo.disponible(Equipement.CORPS, halteresBarre))
        // Sans matériel + vélo maison : vélo OK
        val maisonVelo = profil(30, equipement = Equipement.CORPS, velo = true)
        assertTrue(velo.disponible(Equipement.CORPS, maisonVelo))
    }

    @Test
    fun programmeAvecBarreFixeIntegreLesExercicesBarre() {
        val avecBarre = profil(32, barre = true)
        val ids = Programme.generer(avecBarre).flatMap { j -> j.exercices.map { it.exerciceId } }
        assertTrue(
            "Un profil équipé d'une barre fixe doit recevoir des exercices de barre dans son programme",
            ids.any { Bibliotheque.parId(it).besoin == Besoin.BARRE_FIXE }
        )
        val sansBarre = profil(32)
        val idsSans = Programme.generer(sansBarre).flatMap { j -> j.exercices.map { it.exerciceId } }
        assertTrue(idsSans.none { Bibliotheque.parId(it).besoin == Besoin.BARRE_FIXE })
    }

    @Test
    fun juniorBarreFixeAucunInterditEtProgressionsOk() {
        val junior = profil(11, equipement = Equipement.SALLE, barre = true)
        // La suspension et la traction négative sont des progressions junior OK
        assertFalse(Bibliotheque.parId("suspension-barre").juniorInterdit)
        assertFalse(Bibliotheque.parId("traction-negative").juniorInterdit)
        assertFalse(Bibliotheque.parId("velo-endurance").juniorInterdit)
        for (jours in 2..5) {
            val prog = Programme.generer(junior.copy(joursParSemaine = jours))
            for (jour in prog) for (plan in jour.exercices) {
                assertFalse("Junior : aucun interdit via les nouveaux exercices (${plan.exerciceId})",
                    Bibliotheque.parId(plan.exerciceId).juniorInterdit)
            }
        }
        // Junior + vélo : durées courtes
        assertEquals(300, Durees.dureeCibleSec(Bibliotheque.parId("velo-endurance"), junior)!!)
    }

    @Test
    fun nouveauxExercicesPresentsEtSansDoublonTractions() {
        val ids = Bibliotheque.exercices.map { it.id }
        assertEquals("Aucun id en double", ids.size, ids.distinct().size)
        for (id in listOf("velo-endurance", "velo-intervalles", "chin-up", "suspension-barre",
            "releve-jambes-suspendu", "traction-negative", "tractions")) {
            assertTrue("Exercice manquant : $id", ids.contains(id))
        }
        assertEquals(Besoin.BARRE_FIXE, Bibliotheque.parId("tractions").besoin)
        assertEquals(Besoin.VELO_STATIONNAIRE, Bibliotheque.parId("velo-endurance").besoin)
        assertTrue(Bibliotheque.parId("velo-intervalles").intervalles)
        assertTrue(Bibliotheque.parId("planche").aDuree)
    }

    // ---------- Autocollants ----------

    @Test
    fun autocollantDebloquePuisMonteDeNiveauAuxSeuils() {
        var collection: Map<String, Autocollant> = emptyMap()
        fun gagner(): Autocollant {
            val (nouvelle, gagne) = Autocollants.enregistrer(collection, "pompes", 1000L)
            collection = nouvelle
            return gagne
        }
        assertEquals(NiveauAutocollant.BRONZE, NiveauAutocollant.pour(gagner().compteur)) // 1×
        assertEquals(NiveauAutocollant.BRONZE, NiveauAutocollant.pour(gagner().compteur)) // 2×
        assertEquals(NiveauAutocollant.ARGENT, NiveauAutocollant.pour(gagner().compteur)) // 3×
        gagner() // 4×
        assertEquals(NiveauAutocollant.OR, NiveauAutocollant.pour(gagner().compteur))     // 5×
        repeat(4) { gagner() }                                                            // 9×
        assertEquals(NiveauAutocollant.LEGENDE, NiveauAutocollant.pour(gagner().compteur)) // 10×
        assertEquals(10, collection.getValue("pompes").compteur)
        assertEquals(1000L, collection.getValue("pompes").dernierGainMillis)
        assertNull(NiveauAutocollant.pour(0))
        assertEquals(3, NiveauAutocollant.prochainSeuil(1))
        assertNull(NiveauAutocollant.prochainSeuil(10))
    }

    @Test
    fun autocollantsJuniorEtAdoMaisPasAdulte() {
        assertTrue(Autocollants.concerne(profil(8)))
        assertTrue(Autocollants.concerne(profil(13)))
        assertTrue(Autocollants.concerne(profil(16))) // extension Ado
        assertFalse(Autocollants.concerne(profil(18)))
        assertFalse(Autocollants.concerne(profil(35)))
    }

    @Test
    fun autocollantsIsolesParProfilEtPersistes() {
        val r = RegistreProfils(FauxEntrepot())
        val enfant1 = r.sauverProfil(profil(9).copy(prenom = "Enfant1"))
        val enfant2 = r.sauverProfil(profil(11).copy(prenom = "Enfant2"))
        val (col1, _) = Autocollants.enregistrer(emptyMap(), "pompes-genoux", 500L)
        r.sauverAutocollants(enfant1.id, col1)
        assertEquals(1, r.autocollants(enfant1.id).getValue("pompes-genoux").compteur)
        assertTrue("L'album du 2e enfant doit être vide", r.autocollants(enfant2.id).isEmpty())
        // La suppression d'un profil emporte son album, pas celui de l'autre
        val (col2, _) = Autocollants.enregistrer(emptyMap(), "crunch", 600L)
        r.sauverAutocollants(enfant2.id, col2)
        assertTrue(r.supprimerProfil(enfant1.id))
        assertTrue(r.autocollants(enfant1.id).isEmpty())
        assertEquals(1, r.autocollants(enfant2.id).size)
    }

    @Test
    fun albumCompletDonneLeTropheeCollection() {
        val junior = profil(10, equipement = Equipement.CORPS)
        val album = Autocollants.album(junior)
        assertTrue(album.isNotEmpty())
        // Album junior : aucun exercice interdit, que du faisable
        assertTrue(album.none { it.juniorInterdit })
        assertFalse(Autocollants.collectionComplete(emptyMap(), junior))
        val presque = album.drop(1).associate { it.id to Autocollant(it.id, 1, 0L) }
        assertFalse("Il en manque un : pas de trophée", Autocollants.collectionComplete(presque, junior))
        val complet = album.associate { it.id to Autocollant(it.id, 1, 0L) }
        assertTrue(Autocollants.collectionComplete(complet, junior))
        assertEquals(album.size, Autocollants.nbGagnes(complet, junior))
    }

    @Test
    fun albumEnfantUniquementPoidsDuCorpsPompesEtBarreFixe() {
        val juniorSalle = profil(10, equipement = Equipement.SALLE, velo = true, barre = true)
        val album = Autocollants.album(juniorSalle)
        assertTrue(album.isNotEmpty())
        assertTrue(
            "Seuls poids du corps et barre fixe doivent figurer dans l'album",
            album.all { it.besoin == Besoin.CORPS || it.besoin == Besoin.BARRE_FIXE }
        )
        val ids = album.map { it.id }.toSet()
        assertTrue("pompes" in ids)
        assertTrue("pompes-genoux" in ids)
        assertTrue("tractions" in ids)
        assertTrue("suspension-barre" in ids)
        assertFalse("dev-couche-halteres" in ids)
        assertFalse("velo-endurance" in ids)

        assertTrue(com.leoy.moncoach.data.CelebrationCoach.requise(juniorSalle, true, "pompes"))
        assertTrue(com.leoy.moncoach.data.CelebrationCoach.requise(juniorSalle, true, "tractions"))
        assertFalse(com.leoy.moncoach.data.CelebrationCoach.requise(juniorSalle, true, "dev-couche-halteres"))

        val mixte = mapOf(
            "pompes" to Autocollant("pompes", 1, 100L),
            "dev-couche-halteres" to Autocollant("dev-couche-halteres", 2, 100L)
        )
        assertEquals(1, Autocollants.nbGagnes(mixte, juniorSalle))
    }

    // ---------- Durées par exercice dans l'historique ----------

    @Test
    fun dureesParExercicePersistentDansHistorique() {
        val r = RegistreProfils(FauxEntrepot())
        val p = r.sauverProfil(profil(30))
        val seance = SeanceFaite(
            System.currentTimeMillis(), "Full Body A", 1500,
            listOf(SerieFaite("planche", 30, 0.0), SerieFaite("pompes", 12, 0.0)),
            dureesParExercice = mapOf("planche" to 95, "pompes" to 240)
        )
        r.ajouterSeance(p.id, seance)
        val relue = r.historique(p.id).single()
        assertEquals(95, relue.dureesParExercice["planche"])
        assertEquals(240, relue.dureesParExercice["pompes"])
        // Une séance d'avant la v3.1 (sans durées) se relit avec une map vide
        val ancienne = SeanceFaite(System.currentTimeMillis(), "Full Body B", 900, listOf(SerieFaite("crunch", 15, 0.0)))
        r.ajouterSeance(p.id, ancienne)
        assertEquals(2, r.historique(p.id).size)
        assertTrue(r.historique(p.id).first { it.nomJour == "Full Body B" }.dureesParExercice.isEmpty())
    }

    // ---------- Profils v3.0 avec équipements v3.1 : aller-retour sérialisation ----------

    @Test
    fun profilEquipementsMaisonPersistent() {
        val r = RegistreProfils(FauxEntrepot())
        val sauve = r.sauverProfil(profil(28, velo = true, barre = true))
        val relu = r.profils().single { it.id == sauve.id }
        assertTrue(relu.veloStationnaire)
        assertTrue(relu.barreFixe)
        val sans = r.sauverProfil(profil(28))
        val reluSans = r.profils().single { it.id == sans.id }
        assertFalse(reluSans.veloStationnaire)
        assertFalse(reluSans.barreFixe)
    }
}
