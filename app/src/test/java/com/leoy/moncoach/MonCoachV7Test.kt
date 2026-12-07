package com.leoy.moncoach

import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Entrepot
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.ExercicePlan
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.RegistreProfils
import com.leoy.moncoach.data.SauvegardeJson
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.SerieFaite
import com.leoy.moncoach.data.Stats
import com.leoy.moncoach.data.StyleMentor
import com.leoy.moncoach.data.Tribu
import com.leoy.moncoach.ui.CarteSouvenirBitmap
import com.leoy.moncoach.ui.EtatSeance
import com.leoy.moncoach.ui.EtatSeanceGroupe
import com.leoy.moncoach.ui.fmtDisqueKg
import com.leoy.moncoach.ui.fmtTonnageCompact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MonCoachV7Test {

    private class FauxEntrepot : Entrepot {
        val map = mutableMapOf<String, String>()
        override fun lire(cle: String): String? = map[cle]
        override fun ecrire(cle: String, valeur: String) { map[cle] = valeur }
        override fun supprimer(cle: String) { map.remove(cle) }
    }

    private fun profilAdulte(debutCycle: Long = System.currentTimeMillis()) = Profil(
        objectif = Objectif.MASSE,
        niveau = Niveau.INTERMEDIAIRE,
        equipement = Equipement.SALLE,
        joursParSemaine = 4,
        age = 32,
        poidsKg = 78.0,
        id = "p-leo",
        prenom = "Léo",
        debutCycleMillis = debutCycle,
        styleMentor = StyleMentor.SCIENTIFIQUE
    )

    private fun profilJunior() = Profil(
        objectif = Objectif.FORME,
        niveau = Niveau.DEBUTANT,
        equipement = Equipement.CORPS,
        joursParSemaine = 3,
        age = 11,
        poidsKg = 38.0,
        id = "p-chloe",
        prenom = "Chloé"
    )

    @Test
    fun boussoleCycleEtMemoireEpisodique() {
        val t = 1_750_000_000_000L
        val p1 = profilAdulte(debutCycle = t)
        val c1 = Mentor.etatCycle(p1, emptyList(), t + 2 * 86_400_000L)
        assertEquals(0, c1.semaineIndex)
        assertFalse(c1.enDecharge)
        assertTrue(c1.phaseCourt.contains("1/4"))

        val c4 = Mentor.etatCycle(p1, emptyList(), t + 22 * 86_400_000L)
        assertEquals(3, c4.semaineIndex)
        assertTrue(c4.enDecharge)

        val hist = listOf(
            SeanceFaite(t - 30 * 86_400_000L, "Push", 1800, listOf(SerieFaite("dev-couche-barre", 10, 50.0))),
            SeanceFaite(t - 15 * 86_400_000L, "Push", 1800, listOf(SerieFaite("dev-couche-barre", 10, 55.0))),
            SeanceFaite(t - 2 * 86_400_000L, "Push", 1800, listOf(SerieFaite("dev-couche-barre", 10, 62.5)))
        )
        val mem = Mentor.memoireEpisodique(Bibliotheque.parId("dev-couche-barre"), p1, hist)
        assertNotNull(mem)
        assertTrue(mem!!.contains("50 kg"))
        assertTrue(mem.contains("+25 %"))

        // Junior : mémoire axée sur la maîtrise, jamais de pression sur la charge
        val histJ = listOf(
            SeanceFaite(t - 10 * 86_400_000L, "Jeu", 900, listOf(SerieFaite("pompes-genoux", 8, 0.0))),
            SeanceFaite(t - 5 * 86_400_000L, "Jeu", 900, listOf(SerieFaite("pompes-genoux", 9, 0.0))),
            SeanceFaite(t - 1 * 86_400_000L, "Jeu", 900, listOf(SerieFaite("pompes-genoux", 10, 0.0)))
        )
        val memJ = Mentor.memoireEpisodique(Bibliotheque.parId("pompes-genoux"), profilJunior(), histJ)
        assertNotNull(memJ)
        assertTrue(memJ!!.contains("Capitaine"))
    }

    @Test
    fun ghostPacerAdulteEtJamaisJunior() {
        val adulte = profilAdulte()
        val exo = Bibliotheque.parId("dev-couche-barre")
        val plan = ExercicePlan(exo.id, 3, 10, "10 reps", 90, 62.5, repsMax = 12)
        val hist = listOf(
            SeanceFaite(1_000L, "Push", 1800, listOf(SerieFaite(exo.id, 10, 60.0))) // 1RM = 80 kg
        )
        val prec = listOf(SerieFaite(exo.id, 12, 60.0), SerieFaite(exo.id, 12, 60.0))

        // Record direct : 62.5 kg x 10 -> 1RM = 83.3 kg > 80 kg
        val enjeuPr = Mentor.enjeuGhostPacer(exo, plan, 62.5, 10, prec, adulte, hist)
        assertNotNull(enjeuPr)
        assertTrue(enjeuPr!!.estRecordDirect)

        // Déblocage double progression sans record 1RM
        val histPlusHaut = listOf(
            SeanceFaite(1_000L, "Push", 1800, listOf(SerieFaite(exo.id, 10, 70.0))) // 1RM = 93.3 kg
        )
        val enjeuProg = Mentor.enjeuGhostPacer(exo, plan, 60.0, 12, prec, adulte, histPlusHaut)
        assertNotNull(enjeuProg)
        assertTrue(enjeuProg!!.debloqueProgression)

        // Junior : toujours null
        assertNull(Mentor.enjeuGhostPacer(Bibliotheque.parId("pompes-genoux"), plan, 0.0, 12, emptyList(), profilJunior(), emptyList()))
    }

    @Test
    fun posteOccupePermuterEtRestaurationInstantane() {
        val p = profilAdulte()
        val jour = Programme.generer(p).first()
        val etat = EtatSeance(jour, debutMillis = 1_000L)
        val id0 = etat.plans[0].exerciceId
        val id1 = etat.plans[1].exerciceId

        assertTrue(etat.permuterAvecSuivant())
        assertEquals(id1, etat.plans[0].exerciceId)
        assertEquals(id0, etat.plans[1].exerciceId)

        // Survit à la sauvegarde / restauration d'instantané
        etat.logs.add(SerieFaite(id1, 10, 40.0))
        etat.indexSerie = 1
        assertFalse("Interdit de permuter au milieu d'un exercice commencé", etat.permuterAvecSuivant())

        val snap = etat.instantane(2_000L)
        val restaure = EtatSeance.restaurer(jour, snap, p, 5_000L)
        assertNotNull(restaure)
        assertEquals(id1, restaure!!.plans[0].exerciceId)
        assertEquals(id0, restaure.plans[1].exerciceId)
    }

    @Test
    fun routinesFavoritesContratPreventionForceRelativeEtJsonV7() {
        val r = RegistreProfils(FauxEntrepot())
        val p1 = r.sauverProfil(profilAdulte())
        val p2 = r.sauverProfil(profilJunior())

        val routine = r.ajouterRoutineFavorite(p1.id, "Spécial Bras", listOf("curl-halteres", "extension-halteres"))
        assertEquals(1, r.routinesFavorites(p1.id).size)
        assertEquals("Spécial Bras", routine.nom)

        r.definirIntentionPrevention(p1.id, "face-pull")
        assertEquals("face-pull", r.intentionPrevention(p1.id))

        val jourBase = JourProgramme("Push", listOf(ExercicePlan("dev-couche-barre", 3, 10, "10 reps", 90, 60.0)))
        val jourPrev = Mentor.appliquerIntentionPrevention(jourBase, r.intentionPrevention(p1.id), p1, Equipement.SALLE)
        assertEquals(2, jourPrev.exercices.size)
        assertEquals("face-pull", jourPrev.exercices.last().exerciceId)

        // Barème haltères (2 x 30 kg x 10 = 80 kg 1RM / 78 kg = 1.03x PC -> Confirmé, plus Débutant !)
        val histHalteres = listOf(
            SeanceFaite(1_000L, "Push", 1800, listOf(SerieFaite("dev-couche-halteres", 10, 30.0), SerieFaite("goblet-squat", 10, 24.0)))
        )
        val paliers = Stats.scoreForceRelatif(histHalteres, 78.0)
        assertEquals("Confirmé", paliers.first { it.exerciceId == "dev-couche-halteres" }.niveauLabel)
        assertEquals("Confirmé", paliers.first { it.exerciceId == "goblet-squat" }.niveauLabel)

        // Finisher Duo équitable (Adulte 45 s vs Junior 20 s) + Bonus Quête Tribu
        val defi = Mentor.defiFinisherDuo(p1, p2)
        assertEquals(45, defi.dureeASec)
        assertEquals(20, defi.dureeBSec)
        val maintenant = System.currentTimeMillis()
        r.enregistrerBonusCoopDuo(maintenant)
        assertEquals(1, r.bonusCoopSemaine(maintenant))
        val quete = Tribu.queteSemaine(listOf(p1 to emptyList(), p2 to emptyList()), maintenant, r.bonusCoopSemaine(maintenant))
        assertEquals(1, quete.faitesSemaine)

        // Export / Import JSON v7 + rétrocompatibilité JSON v6
        val jsonV7 = SauvegardeJson.exporter(r)
        val r2 = RegistreProfils(FauxEntrepot())
        assertTrue(SauvegardeJson.importer(r2, jsonV7).isSuccess)
        assertEquals("Spécial Bras", r2.routinesFavorites(p1.id).single().nom)
        assertEquals("face-pull", r2.intentionPrevention(p1.id))

        val jsonV6 = jsonV7.replace("\"version\": 7", "\"version\": 6")
        val r3 = RegistreProfils(FauxEntrepot())
        assertTrue(SauvegardeJson.importer(r3, jsonV6).isSuccess)
    }

    @Test
    fun formatteursEtCarteSouvenirBitmapHorsLigne() {
        assertEquals("1,25", fmtDisqueKg(1.25))
        assertEquals("2,5", fmtDisqueKg(2.5))
        assertEquals("20", fmtDisqueKg(20.0))
        assertEquals("21\u00A0t", fmtTonnageCompact(21_015.0))
        assertEquals("2 430\u00A0kg", fmtTonnageCompact(2_430.0))

        val p = profilAdulte()
        val seance = SeanceFaite(
            System.currentTimeMillis(),
            "Push",
            2700,
            listOf(SerieFaite("dev-couche-barre", 10, 65.0), SerieFaite("dev-incline-halteres", 10, 24.0))
        )
        val bilan = Mentor.analyserFinSeance(seance, emptyList(), p)
        val bmp = CarteSouvenirBitmap.generer(seance, p, bilan, emptyList())
        assertEquals(900, bmp.width)
        assertEquals(1120, bmp.height)

        val j = profilJunior()
        val seanceJ = SeanceFaite(System.currentTimeMillis(), "Mission Junior", 1200, listOf(SerieFaite("pompes-genoux", 10, 0.0)))
        val bmpJ = CarteSouvenirBitmap.generer(seanceJ, j, Mentor.analyserFinSeance(seanceJ, emptyList(), j), emptyList())
        assertEquals(900, bmpJ.width)
    }

    @Test
    fun seanceTrioParentEtDeuxEnfantsRotationEtFinisher() {
        val papa = profilAdulte().copy(id = "p-papa", prenom = "Papa", age = 38)
        val ado = profilAdulte().copy(id = "p-ado", prenom = "Lucas", age = 15, poidsKg = 56.0)
        val junior = profilJunior().copy(id = "p-jun", prenom = "Chloé", age = 10)

        val jourPapa = Programme.generer(papa).first()
        val jourAdo = Programme.generer(ado).first()
        val jourJunior = Programme.generer(junior).first()
        assertTrue(jourJunior.exercices.all { Bibliotheque.juniorSafe(Bibliotheque.parId(it.exerciceId)) })

        val trio = EtatSeanceGroupe(
            listOf(
                papa to EtatSeance(jourPapa),
                ado to EtatSeance(jourAdo),
                junior to EtatSeance(jourJunior)
            )
        )
        assertTrue(trio.estTrio)
        assertEquals("TRIO", trio.labelMode)
        assertEquals("p-papa", trio.profilCourant.id)

        // Ronde à 3 : Papa -> Lucas -> Chloé -> Papa
        trio.basculerSuivant()
        assertEquals("p-ado", trio.profilCourant.id)
        trio.basculerSuivant()
        assertEquals("p-jun", trio.profilCourant.id)
        trio.basculerSuivant()
        assertEquals("p-papa", trio.profilCourant.id)

        // Sélection directe d'un enfant en 1 tap
        trio.choisirParticipant(2)
        assertEquals("p-jun", trio.profilCourant.id)

        // Chloé termine sa séance plus courte -> passe automatiquement à Papa, et Chloé sort de la ronde
        assertFalse(trio.marquerTermine("p-jun"))
        assertEquals("p-papa", trio.profilCourant.id)
        trio.basculerSuivant()
        assertEquals("p-ado", trio.profilCourant.id)
        trio.basculerSuivant()
        assertEquals("p-papa", trio.profilCourant.id)

        assertFalse(trio.marquerTermine("p-papa"))
        assertEquals("p-ado", trio.profilCourant.id)
        assertTrue(trio.marquerTermine("p-ado"))
        assertTrue(trio.tousTermines())

        // Finisher Synchro Trio : 45 s Adulte, 30 s Ado, 20 s Junior + 2 Bonus d'Unité
        val finisher = Mentor.defiFinisherGroupe(listOf(papa, ado, junior))
        assertEquals(3, finisher.participants.size)
        assertEquals(listOf(45, 30, 20), finisher.participants.map { it.dureeSec })
        assertEquals(2, finisher.bonusUnite)

        val r = RegistreProfils(FauxEntrepot())
        val maintenant = System.currentTimeMillis()
        r.enregistrerBonusCoopDuo(maintenant, points = finisher.bonusUnite)
        assertEquals(2, r.bonusCoopSemaine(maintenant))
    }
}
