package com.leoy.moncoach

import com.leoy.moncoach.data.Besoin
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Conseils
import com.leoy.moncoach.data.Entrepot
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Gamification
import com.leoy.moncoach.data.ModeSeance
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.RegistreProfils
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.SerieFaite
import com.leoy.moncoach.data.Stats
import com.leoy.moncoach.data.TrancheAge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v3.0 : profils multiples isolés, migration v2, mode Junior/Ado, mode sans matériel, gamification. */
class ProfilsV3Test {

    /** Entrepôt en mémoire pour tester le registre sans Android. */
    private class FauxEntrepot : Entrepot {
        val map = mutableMapOf<String, String>()
        override fun lire(cle: String): String? = map[cle]
        override fun ecrire(cle: String, valeur: String) { map[cle] = valeur }
        override fun supprimer(cle: String) { map.remove(cle) }
    }

    private fun profilTest(
        prenom: String, age: Int?, poids: Double? = 70.0,
        equipement: Equipement = Equipement.SALLE, niveau: Niveau = Niveau.INTERMEDIAIRE,
        objectif: Objectif = Objectif.MASSE, jours: Int = 3
    ) = Profil(objectif, niveau, equipement, jours, age, poids, prenom = prenom)

    private fun seance(date: Long, exo: String, poids: Double) =
        SeanceFaite(date, "Full Body A", 1800, listOf(SerieFaite(exo, 10, poids)))

    // ---------- Migration v2 -> v3 ----------

    @Test
    fun migrationV2ProfilUniqueEtHistoriquePreserves() {
        val r = RegistreProfils(FauxEntrepot())
        val legacy = Profil(Objectif.FORCE, Niveau.AVANCE, Equipement.HALTERES, 4, 42, 88.0)
        val histLegacy = listOf(
            seance(1_700_000_000_000L, "squat-barre", 100.0),
            seance(1_700_100_000_000L, "dev-couche-barre", 80.0)
        )
        val premier = r.migrer(legacy, histLegacy)
        assertNotNull(premier)
        assertEquals("profil-1", premier!!.id)
        assertEquals("Moi", premier.prenom)
        // Réglages intacts
        assertEquals(Objectif.FORCE, premier.objectif)
        assertEquals(Niveau.AVANCE, premier.niveau)
        assertEquals(Equipement.HALTERES, premier.equipement)
        assertEquals(4, premier.joursParSemaine)
        assertEquals(42, premier.age)
        assertEquals(88.0, premier.poidsKg!!, 0.001)
        // Historique rattaché au nouveau profil, complet
        assertEquals(1, r.profils().size)
        assertEquals(premier.id, r.idActif())
        val hist = r.historique(premier.id)
        assertEquals(2, hist.size)
        assertEquals(100.0, Stats.records(hist)["squat-barre"]!!, 0.001)
        // Une seconde migration ne fait rien (profils v3 déjà là)
        val avant = r.profils()
        r.migrer(Profil(Objectif.PERTE, Niveau.DEBUTANT, Equipement.CORPS, 2, 30, 60.0), emptyList())
        assertEquals(avant, r.profils())
    }

    // ---------- Isolation entre profils ----------

    @Test
    fun isolationHistoriquesEtRecordsEntreProfils() {
        val r = RegistreProfils(FauxEntrepot())
        val papa = r.sauverProfil(profilTest("Papa", 40, 85.0))
        val enfant = r.sauverProfil(profilTest("Enfant", 10, 35.0))
        assertTrue(papa.id != enfant.id)
        assertEquals(2, r.profils().size)

        r.ajouterSeance(papa.id, seance(System.currentTimeMillis(), "squat-barre", 120.0))
        r.ajouterSeance(papa.id, seance(System.currentTimeMillis(), "dev-couche-barre", 90.0))
        r.ajouterSeance(enfant.id, seance(System.currentTimeMillis(), "pompes-genoux", 0.0))

        val histPapa = r.historique(papa.id)
        val histEnfant = r.historique(enfant.id)
        assertEquals(2, histPapa.size)
        assertEquals(1, histEnfant.size)
        assertEquals(120.0, Stats.records(histPapa)["squat-barre"]!!, 0.001)
        assertFalse("L'enfant ne doit pas voir les records de l'adulte",
            Stats.records(histEnfant).containsKey("squat-barre"))
        assertEquals(1, Gamification.etoiles(histEnfant))

        // Effacer l'historique de l'un ne touche pas l'autre
        r.effacerHistorique(enfant.id)
        assertTrue(r.historique(enfant.id).isEmpty())
        assertEquals(2, r.historique(papa.id).size)

        // Suppression : jamais le dernier profil
        assertTrue(r.supprimerProfil(enfant.id))
        assertFalse(r.supprimerProfil(papa.id))
        assertEquals(1, r.profils().size)
    }

    @Test
    fun modeDuJourPersisteParProfil() {
        val r = RegistreProfils(FauxEntrepot())
        val a = r.sauverProfil(profilTest("A", 35))
        val b = r.sauverProfil(profilTest("B", 11, 38.0))
        assertNull(r.modeDuJour(a.id))
        r.sauverModeDuJour(a.id, ModeSeance.SANS_MATERIEL)
        assertEquals(ModeSeance.SANS_MATERIEL, r.modeDuJour(a.id))
        assertNull("Le mode du jour est propre à chaque profil", r.modeDuJour(b.id))
        r.sauverModeDuJour(a.id, ModeSeance.SALLE)
        assertEquals(ModeSeance.SALLE, r.modeDuJour(a.id))
    }

    // ---------- Tranches d'âge ----------

    @Test
    fun tranchesAgeSelonProfil() {
        assertEquals(TrancheAge.JUNIOR, profilTest("x", 8).trancheAge())
        assertEquals(TrancheAge.JUNIOR, profilTest("x", 13).trancheAge())
        assertEquals(TrancheAge.ADO, profilTest("x", 14).trancheAge())
        assertEquals(TrancheAge.ADO, profilTest("x", 17).trancheAge())
        assertEquals(TrancheAge.ADULTE, profilTest("x", 18).trancheAge())
        assertEquals(TrancheAge.ADULTE, profilTest("x", 45).trancheAge())
    }

    // ---------- Mode Junior ----------

    @Test
    fun programmeJuniorAucunExerciceInterdit() {
        for (jours in 2..5) {
            val junior = profilTest("Junior", 10, 38.0, jours = jours)
            val prog = Programme.generer(junior)
            assertEquals(jours, prog.size)
            for (jour in prog) {
                assertTrue(jour.exercices.isNotEmpty())
                for (plan in jour.exercices) {
                    val exo = Bibliotheque.parId(plan.exerciceId)
                    assertFalse("Junior ne doit jamais avoir ${exo.id} (barre lourde)", exo.juniorInterdit)
                    assertTrue("Séries junior 2-3 pour ${exo.id}", plan.series in 2..3)
                    assertTrue("Reps junior 8-15 pour ${exo.id}", plan.repsCible in 8..15)
                    assertTrue("Repos junior généreux pour ${exo.id}", plan.reposSec >= 60)
                }
            }
        }
        // Les interdits sont bien les composés barre/machine attendus
        for (id in listOf("squat-barre", "dev-couche-barre", "rowing-barre", "dev-militaire-barre", "presse-jambes")) {
            assertTrue("$id doit être marqué juniorInterdit", Bibliotheque.parId(id).juniorInterdit)
        }
    }

    @Test
    fun chargesJuniorPlafonneesEtJamaisDeBarre() {
        val junior = profilTest("Junior", 11, 40.0) // PC 40 kg -> plafond 4 kg
        for (e in Bibliotheque.exercices) {
            val c = Conseils.chargeSuggeree(e, junior)
            if (e.besoin == Besoin.SALLE || e.juniorInterdit) {
                assertNull("Aucune charge chiffrée junior pour ${e.id} (barre/machine)", c)
            }
            if (c != null) {
                assertTrue("Charge junior ≤ plafond 10 % PC pour ${e.id} : $c", c <= maxOf(2.5, 40.0 * 0.10))
                assertEquals("Multiple de 2,5 pour ${e.id}", 0.0, c % 2.5, 0.001)
            }
        }
        // Un adulte du même poids aurait des charges bien supérieures
        val adulte = profilTest("Adulte", 30, 40.0)
        val squatJunior = Conseils.chargeSuggeree(Bibliotheque.parId("goblet-squat"), junior)
        val squatAdulte = Conseils.chargeSuggeree(Bibliotheque.parId("goblet-squat"), adulte)
        assertNotNull(squatJunior); assertNotNull(squatAdulte)
        assertTrue(squatJunior!! < squatAdulte!!)
    }

    @Test
    fun juniorSansMaterielQueDuPoidsDuCorpsSur() {
        val junior = profilTest("Junior", 8, 32.0)
        val prog = Programme.generer(junior, Equipement.CORPS)
        for (jour in prog) for (plan in jour.exercices) {
            val exo = Bibliotheque.parId(plan.exerciceId)
            assertEquals("Sans matériel = poids du corps uniquement", Besoin.CORPS, exo.besoin)
            assertFalse(exo.juniorInterdit)
            assertNull("Aucune charge en sans matériel junior", plan.chargeSuggereeKg)
        }
    }

    // ---------- Mode Ado ----------

    @Test
    fun chargesAdoReduitesParRapportAdulte() {
        val ado = profilTest("Ado", 15, 60.0, niveau = Niveau.DEBUTANT)
        val adulte = profilTest("Adulte", 30, 60.0, niveau = Niveau.DEBUTANT)
        val squat = Bibliotheque.parId("squat-barre")
        val cAdo = Conseils.chargeSuggeree(squat, ado)!!
        val cAdulte = Conseils.chargeSuggeree(squat, adulte)!!
        // Adulte débutant 60 kg : 40 % PC = 24 -> 25 kg ; ado : ×0,6 = 14,4 -> 15 kg
        assertEquals(25.0, cAdulte, 0.001)
        assertEquals(15.0, cAdo, 0.001)
        assertTrue(cAdo < cAdulte)
        // La barre reste accessible à un ado (pas d'exclusion junior)
        val progAdo = Programme.generer(profilTest("Ado", 16, 60.0))
        assertTrue(progAdo.flatMap { it.exercices }.isNotEmpty())
    }

    // ---------- Mode séance : salle / sans matériel ----------

    @Test
    fun programmeSansMaterielQueDuPoidsDuCorps() {
        val adulte = profilTest("Adulte", 32, 80.0)
        val prog = Programme.generer(adulte, Equipement.CORPS)
        assertEquals(adulte.joursParSemaine, prog.size)
        for (jour in prog) {
            assertTrue(jour.exercices.isNotEmpty())
            for (plan in jour.exercices) {
                assertEquals(Besoin.CORPS, Bibliotheque.parId(plan.exerciceId).besoin)
            }
        }
    }

    @Test
    fun programmeSalleContientDuMaterielEtResteDistinct() {
        val adulte = profilTest("Adulte", 32, 80.0)
        val progSalle = Programme.generer(adulte) // défaut = équipement du profil (SALLE)
        val avecMateriel = progSalle.flatMap { it.exercices }
            .count { Bibliotheque.parId(it.exerciceId).besoin != Besoin.CORPS }
        assertTrue("Le programme salle doit utiliser le matériel", avecMateriel > 0)
        // Le programme par défaut n'est pas détruit par le mode sans matériel :
        // régénérer sans argument redonne le programme salle.
        Programme.generer(adulte, Equipement.CORPS)
        assertEquals(progSalle, Programme.generer(adulte))
        // Équipement effectif selon le mode
        assertEquals(Equipement.SALLE, adulte.equipementPour(ModeSeance.SALLE))
        assertEquals(Equipement.CORPS, adulte.equipementPour(ModeSeance.SANS_MATERIEL))
    }

    // ---------- Gamification ----------

    @Test
    fun gamificationEtoilesBadgesNiveaux() {
        val maintenant = System.currentTimeMillis()
        val hist3 = (0 until 3).map { seance(maintenant - it * 86_400_000L, "pompes", 0.0) }
        assertEquals(3, Gamification.etoiles(hist3))
        assertEquals("Explorateur", Gamification.niveauJunior(3))
        assertEquals("Apprenti", Gamification.niveauJunior(0))
        assertEquals("Athlète", Gamification.niveauJunior(7))
        assertEquals("Champion", Gamification.niveauJunior(15))
        val badges = Gamification.badges(hist3, 3)
        assertTrue(badges.first { it.nom == "Première séance" }.obtenu)
        assertTrue(badges.first { it.nom == "En forme" }.obtenu)
        assertFalse(badges.first { it.nom == "Athlète" }.obtenu)
        // « Semaine complète » suit exactement le compteur hebdo de Stats (dépend du jour de run)
        val attenduSemaine = Stats.seancesCetteSemaine(hist3) >= 3
        assertEquals(attenduSemaine, badges.first { it.nom == "Semaine complète" }.obtenu)
        assertFalse(badges.first { it.nom == "Régulier" }.obtenu)
    }
}
