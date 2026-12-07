package com.leoy.moncoach

import com.leoy.moncoach.data.Autocollant
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Entrepot
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.Moteur
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Pesee
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.RegistreProfils
import com.leoy.moncoach.data.SauvegardeJson
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.SerieFaite
import com.leoy.moncoach.data.Stats
import com.leoy.moncoach.data.StyleMentor
import com.leoy.moncoach.ui.EtatSeance
import com.leoy.moncoach.ui.EtatSeanceDuo
import com.leoy.moncoach.ui.nettoyerExplicationPastille
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MonCoachV6Test {

    private class FauxEntrepot : Entrepot {
        val map = mutableMapOf<String, String>()
        override fun lire(cle: String): String? = map[cle]
        override fun ecrire(cle: String, valeur: String) { map[cle] = valeur }
        override fun supprimer(cle: String) { map.remove(cle) }
    }

    private fun profil(id: String = "p1", prenom: String = "Léo", age: Int = 30, poids: Double = 80.0) = Profil(
        objectif = Objectif.MASSE,
        niveau = Niveau.INTERMEDIAIRE,
        equipement = Equipement.SALLE,
        joursParSemaine = 4,
        age = age,
        poidsKg = poids,
        id = id,
        prenom = prenom,
        debutCycleMillis = System.currentTimeMillis(),
        styleMentor = StyleMentor.SCIENTIFIQUE
    )

    @Test
    fun repriseBioMentorEtRoutineMobilite() {
        val p = profil()
        val prog = Programme.generer(p)
        val premier = prog.first()

        assertNotNull(Programme.jourParNom(prog, "${premier.nom} · Express 25 min", p))
        assertNotNull(Programme.jourParNom(prog, "${premier.nom} · Dense 35 min", p))
        val mob = Programme.jourParNom(prog, Programme.NOM_ROUTINE_MOBILITE, p)
        assertNotNull(mob)
        assertEquals(5, mob!!.exercices.size)
        assertTrue(mob.exercices.all { it.dureeCibleSec == 45 })

        val junior = profil(id = "pj", prenom = "Noah", age = 10, poids = 35.0)
        val mobJ = Programme.routineMobilite(junior)
        assertTrue(mobJ.exercices.all { Bibliotheque.juniorSafe(Bibliotheque.parId(it.exerciceId)) })
    }

    @Test
    fun predictionReactiveFinExerciceEtNettoyagePastille() {
        val p = profil()
        val dev = Bibliotheque.parId("dev-couche-halteres")
        val series = listOf(
            SerieFaite(dev.id, 10, 60.0),
            SerieFaite(dev.id, 10, 60.0),
            SerieFaite(dev.id, 10, 60.0)
        )
        val cibleOk = Mentor.predireProchaineSeance(dev, series, Moteur.RESSENTI_OK, p, emptyList())
        val cibleFacile = Mentor.predireProchaineSeance(dev, series, Moteur.RESSENTI_FACILE, p, emptyList())
        val cibleDur = Mentor.predireProchaineSeance(dev, series, Moteur.RESSENTI_DUR, p, emptyList())

        assertTrue(cibleFacile.chargeKg!! > cibleOk.chargeKg!!)
        assertTrue(cibleDur.chargeKg!! < cibleOk.chargeKg!!)
        assertTrue(cibleDur.series <= cibleOk.series)

        assertEquals("tu as validé 3×10 à 60 kg.", nettoyerExplicationPastille("+2,5 kg : tu as validé 3×10 à 60 kg."))
        assertEquals("tu avais signalé « trop dur ».", nettoyerExplicationPastille("Une série de moins : tu avais signalé « trop dur »."))
    }

    @Test
    fun seanceDuoEtAjoutExercice() {
        val pA = profil("pA", "Papa", 40, 82.0)
        val pB = profil("pB", "Léo", 11, 38.0)
        val jourA = Programme.generer(pA).first()
        val jourB = Programme.generer(pB).first()
        val duo = EtatSeanceDuo(pA, EtatSeance(jourA), pB, EtatSeance(jourB))

        assertEquals(pA.id, duo.profilCourant.id)
        duo.basculer()
        assertEquals(pB.id, duo.profilCourant.id)

        val tailleAvant = duo.etatA.plans.size
        duo.etatA.ajouterExercice(Bibliotheque.parId("crunch"), pA)
        assertEquals(tailleAvant + 1, duo.etatA.plans.size)
    }

    @Test
    fun peseesForceRelativeEtSauvegardeJsonComplete() {
        val e = FauxEntrepot()
        val r = RegistreProfils(e)
        val p1 = r.sauverProfil(profil("", "Léo", 30, 80.0))
        val p2 = r.sauverProfil(profil("", "Emma", 11, 36.0))
        r.definirActif(p1.id)
        r.definirCoachVocal(true)

        val t = 1_700_000_000_000L
        r.ajouterSeance(
            p1.id,
            SeanceFaite(
                dateMillis = t,
                nomJour = "Haut du corps",
                dureeSec = 2400,
                series = listOf(SerieFaite("squat-barre", 5, 100.0)),
                dureesParExercice = mapOf("squat-barre" to 320),
                ressentis = mapOf("squat-barre" to "OK")
            )
        )
        r.ajouterPesee(p1.id, Pesee(t, 80.0))
        r.sauverAutocollants(p2.id, mapOf("pompes-genoux" to Autocollant("pompes-genoux", 3, t)))

        // Force relative : 100 kg x 5 reps -> 1RM = 116.67 kg / 80 kg = 1.46x PC (Athlète)
        val paliers = Stats.scoreForceRelatif(r.historique(p1.id), 80.0)
        assertEquals(1, paliers.size)
        assertEquals("Athlète", paliers.first().niveauLabel)
        assertEquals(1.458, paliers.first().ratioPC, 0.01)

        // Export -> Import dans un entrepôt vierge
        val json = SauvegardeJson.exporter(r)
        val r2 = RegistreProfils(FauxEntrepot())
        val res = SauvegardeJson.importer(r2, json)
        assertTrue(res.isSuccess)
        assertEquals(2, res.getOrNull())
        assertTrue(r2.coachVocalActif())
        assertEquals(p1.id, r2.idActif())
        assertEquals(1, r2.historique(p1.id).size)
        assertEquals(80.0, r2.pesees(p1.id).single().poidsKg, 0.01)
        assertEquals(3, r2.autocollants(p2.id)["pompes-genoux"]?.compteur)
        assertEquals(StyleMentor.SCIENTIFIQUE, r2.profils().first { it.id == p1.id }.styleMentor)

        // Suppression profil nettoie ses pesées
        assertTrue(r2.supprimerProfil(p2.id))
        assertTrue(r2.pesees(p2.id).isEmpty())

        // JSON invalide échoue proprement
        assertFalse(SauvegardeJson.importer(r2, "{invalide}").isSuccess)
    }
}
