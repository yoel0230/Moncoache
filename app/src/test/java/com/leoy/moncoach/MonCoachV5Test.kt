package com.leoy.moncoach

import com.leoy.moncoach.data.Anatomie
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.CheckInJour
import com.leoy.moncoach.data.Dates
import com.leoy.moncoach.data.EnergieJour
import com.leoy.moncoach.data.Entrepot
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Groupe
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.Moteur
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.RegistreProfils
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.SerieFaite
import com.leoy.moncoach.data.StyleMentor
import com.leoy.moncoach.data.Tribu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class MonCoachV5Test {

    private class FauxEntrepot : Entrepot {
        val map = mutableMapOf<String, String>()
        override fun lire(cle: String): String? = map[cle]
        override fun ecrire(cle: String, valeur: String) { map[cle] = valeur }
        override fun supprimer(cle: String) { map.remove(cle) }
    }

    private fun profilAdulte(style: StyleMentor = StyleMentor.BIENVEILLANT) = Profil(
        objectif = Objectif.MASSE,
        niveau = Niveau.INTERMEDIAIRE,
        equipement = Equipement.SALLE,
        joursParSemaine = 4,
        age = 30,
        poidsKg = 80.0,
        id = "p-adulte",
        prenom = "Léo",
        debutCycleMillis = System.currentTimeMillis(),
        styleMentor = style
    )

    private fun profilJunior() = Profil(
        objectif = Objectif.FORME,
        niveau = Niveau.DEBUTANT,
        equipement = Equipement.SALLE,
        joursParSemaine = 3,
        age = 10,
        poidsKg = 35.0,
        id = "p-junior",
        prenom = "Noah"
    )

    @Test
    fun datesDimancheCanadaEtChangementHeure() {
        val toronto = ZoneId.of("America/Toronto")
        // Dimanche 6 décembre 2026 à 20h -> lundi doit être le 30 novembre 2026 (jamais le 7 déc.)
        val dimanche = ZonedDateTime.of(2026, 12, 6, 20, 0, 0, 0, toronto).toInstant().toEpochMilli()
        val lundi = Dates.debutSemaineLundiMillis(dimanche, toronto)
        val lundiAttendu = ZonedDateTime.of(2026, 11, 30, 0, 0, 0, 0, toronto).toInstant().toEpochMilli()
        assertEquals(lundiAttendu, lundi)

        // Passage à l'heure d'été (8 mars 2026, journée de 23h) : 2 jours consécutifs restent consécutifs
        val samediAvantDst = ZonedDateTime.of(2026, 3, 7, 18, 0, 0, 0, toronto).toInstant().toEpochMilli()
        val dimancheDst = ZonedDateTime.of(2026, 3, 8, 18, 0, 0, 0, toronto).toInstant().toEpochMilli()
        assertEquals(1L, Dates.jourEpochLocal(dimancheDst, toronto) - Dates.jourEpochLocal(samediAvantDst, toronto))
    }

    @Test
    fun styleMentorPersisteEtCompatibiliteV4() {
        val e = FauxEntrepot()
        val r = RegistreProfils(e)
        val p = r.sauverProfil(profilAdulte(StyleMentor.SCIENTIFIQUE).copy(limites = setOf("dos")))
        val relu = r.profils().single { it.id == p.id }
        assertEquals(StyleMentor.SCIENTIFIQUE, relu.styleMentor)
        assertEquals(setOf("dos"), relu.limites)

        // Ligne v4 sans styleMentor -> repli BIENVEILLANT
        e.ecrire(RegistreProfils.CLE_PROFILS, "p-v4|Test|MASSE|DEBUTANT|SALLE|3|25|70.0|0|0|false|false|||0")
        assertEquals(StyleMentor.BIENVEILLANT, r.profils().single().styleMentor)
    }

    @Test
    fun moteurProgressionDureeEtRotationIsolations() {
        val p = profilAdulte()
        val planche = Bibliotheque.parId("planche") // base adulte intermédiaire = 45s
        val maintenant = System.currentTimeMillis()
        val hist = listOf(
            SeanceFaite(
                dateMillis = maintenant - 86_400_000L,
                nomJour = "Full Body",
                dureeSec = 1500,
                series = listOf(SerieFaite("planche", 45, 0.0), SerieFaite("planche", 45, 0.0), SerieFaite("planche", 45, 0.0))
            )
        )
        val cible = Moteur.cible(planche, p, hist, maintenant)
        assertEquals(55, cible.repsCible)
        assertTrue(cible.explication.contains("+10 s"))

        // Garde Junior : plafond 45 s
        val junior = profilJunior()
        val histJ = listOf(
            SeanceFaite(
                dateMillis = maintenant - 86_400_000L,
                nomJour = "Full Body",
                dureeSec = 1200,
                series = listOf(SerieFaite("planche", 45, 0.0), SerieFaite("planche", 45, 0.0))
            )
        )
        val cibleJ = Moteur.cible(planche, junior, histJ, maintenant)
        assertTrue(cibleJ.repsCible <= 45)

        // Rotation des isolations après 6 semaines
        val pSem0 = p.copy(debutCycleMillis = maintenant)
        val pSem6 = p.copy(debutCycleMillis = maintenant - 42L * 86_400_000L)
        assertEquals(0, Moteur.semainesDepuisDebut(pSem0, hist, maintenant))
        assertEquals(6, Moteur.semainesDepuisDebut(pSem6, hist, maintenant))
    }

    @Test
    fun mentorAdapteSeanceDisquesEchauffementEtBilan() {
        val p = profilAdulte(StyleMentor.ENERGIQUE)
        val prog = Programme.generer(p)
        val jour = prog.first()

        val (adapte, note) = Mentor.adapterSeance(
            jour,
            CheckInJour(energie = EnergieJour.FATIGUE, dureeDispoMin = 25, geneZone = "epaules"),
            p,
            Equipement.SALLE
        )
        assertTrue(note.isNotBlank())
        assertTrue(adapte.nom.contains("25 min"))
        assertTrue(adapte.exercices.none { Bibliotheque.heurteLimite(Bibliotheque.parId(it.exerciceId), setOf("epaules")) })

        // Disques 67.5 kg sur barre 20 kg -> (67.5 - 20)/2 = 23.75 -> [20, 2.5, 1.25]
        assertEquals(listOf(20.0, 2.5, 1.25), Mentor.calculerDisquesParCote(67.5, 20.0))
        assertTrue(Mentor.calculerDisquesParCote(20.0, 20.0).isEmpty())

        // Rampe d'échauffement 100 kg barre -> 40 / 60 / 80 kg
        val rampe = Mentor.rampeEchauffement(100.0, estBarre = true)
        assertEquals(listOf(5 to 40.0, 3 to 60.0, 2 to 80.0), rampe)

        // Bilan fin de séance : PR + plateau
        val avant = listOf(
            SeanceFaite(1_000L, "Push", 1800, listOf(SerieFaite("dev-couche-barre", 10, 60.0), SerieFaite("curl-halteres", 10, 14.0))),
            SeanceFaite(2_000L, "Push", 1800, listOf(SerieFaite("curl-halteres", 10, 14.0)))
        )
        val faite = SeanceFaite(3_000L, "Push", 1800, listOf(SerieFaite("dev-couche-barre", 10, 65.0), SerieFaite("curl-halteres", 10, 14.0)))
        val bilan = Mentor.analyserFinSeance(faite, avant, p)
        assertTrue(bilan.records.any { it.exerciceId == "dev-couche-barre" && it.nouveauKg == 65.0 })
        assertTrue(bilan.plateaux.any { it.exerciceId == "curl-halteres" })

        // Junior : jamais de PR chiffré
        val bilanJ = Mentor.analyserFinSeance(faite, avant, profilJunior())
        assertTrue(bilanJ.records.isEmpty())
    }

    @Test
    fun anatomieFraicheurVolumeEquilibreEtQueteTribu() {
        val maintenant = System.currentTimeMillis()
        val debutSemaine = Dates.debutSemaineLundiMillis(maintenant)
        val hist = listOf(
            SeanceFaite(
                dateMillis = maxOf(debutSemaine + 1000L, maintenant - 6 * 3_600_000L),
                nomJour = "Push",
                dureeSec = 2400,
                series = listOf(
                    SerieFaite("dev-couche-barre", 10, 60.0),
                    SerieFaite("dev-couche-barre", 10, 60.0),
                    SerieFaite("dev-couche-barre", 10, 60.0),
                    SerieFaite("dev-couche-barre", 10, 60.0)
                )
            )
        )
        val fraicheur = Anatomie.fraicheurParGroupe(hist, maintenant)
        assertTrue((fraicheur[Groupe.PECTORAUX] ?: 100) < 85)
        assertEquals(100, fraicheur[Groupe.JAMBES])

        val vol = Anatomie.volumeEffectifSemaine(hist, maintenant)
        assertEquals(4.0, vol[Groupe.PECTORAUX]!!, 0.01)
        assertEquals(2.0, vol[Groupe.BRAS]!!, 0.01) // contribution secondaire 0.5 x 4

        val eq = Anatomie.equilibrePostural(hist, maintenant)
        assertEquals("Déficit de tirage", eq.statut)

        val quete = Tribu.queteSemaine(listOf(profilAdulte() to hist, profilJunior() to hist), maintenant)
        assertEquals(2, quete.faitesSemaine)
        assertEquals(7, quete.objectifSemaine)
        assertNotNull(quete.rang)
        assertFalse(quete.message.isBlank())
    }
}
