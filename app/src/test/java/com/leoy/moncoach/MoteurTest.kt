package com.leoy.moncoach

import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Entrepot
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Moteur
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.RegistreProfils
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.SerieFaite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v4.0 — jeux de cas du moteur intelligent + migration de schéma v4. */
class MoteurTest {

    private fun profil(age: Int = 30, poids: Double = 80.0, objectif: Objectif = Objectif.MASSE) = Profil(
        objectif = objectif, niveau = Niveau.INTERMEDIAIRE, equipement = Equipement.SALLE,
        joursParSemaine = 3, age = age, poidsKg = poids, id = "profil-1", prenom = "Test",
        debutCycleMillis = System.currentTimeMillis() // cycle semaine 1 : pas de décharge calendaire
    )

    private var compteurDate = 0L
    private fun seance(exoId: String, series: List<Pair<Int, Double>>, ressenti: String? = null): SeanceFaite {
        compteurDate += 86_400_000L
        return SeanceFaite(
            // Dates RÉCENTES (derniers jours) : sinon le moteur déclenche à juste
            // titre une décharge anticipée pour séances manquées.
            dateMillis = System.currentTimeMillis() - 3 * 86_400_000L + compteurDate,
            nomJour = "Test", dureeSec = 1800,
            series = series.map { SerieFaite(exoId, it.first, it.second) },
            ressentis = if (ressenti != null) mapOf(exoId to ressenti) else emptyMap()
        )
    }

    private val squat = Bibliotheque.parId("squat-barre")       // bas du corps, composé
    private val curl = Bibliotheque.parId("curl-halteres")      // haut du corps, isolation

    @Test
    fun unRMEpleyCorrect() {
        assertEquals(40.0 * (1 + 10.0 / 30.0), Moteur.unRM(40.0, 10), 0.001)
        assertEquals(0.0, Moteur.unRM(0.0, 10), 0.001)
    }

    @Test
    fun progressionHautDeFourchetteBasDuCorps() {
        // Masse : fourchette 8-12. Dernière séance : 3x12 à 60 kg -> +5 kg (bas du corps)
        val hist = listOf(seance(squat.id, listOf(12 to 60.0, 12 to 60.0, 12 to 60.0)))
        val c = Moteur.cible(squat, profil(), hist)
        assertEquals(65.0, c.chargeKg!!, 0.001)
        assertTrue(c.explication.contains("+5"))
    }

    @Test
    fun progressionHautDeFourchetteHautDuCorps() {
        // 30 kg : +2,5 kg = +8,3 % — sous le plafond de +10 % (à 15 kg, +2,5 kg
        // ferait +16 % : le plafond de sécurité prime, voir plafondDixPourCent).
        val hist = listOf(seance(curl.id, listOf(12 to 30.0, 12 to 30.0, 12 to 30.0)))
        val c = Moteur.cible(curl, profil(), hist)
        assertEquals(32.5, c.chargeKg!!, 0.001)
    }

    @Test
    fun plafondDixPourCentJamaisDepasse() {
        // 12 reps à 22,5 kg : +2,5 kg = +11 % -> plafonné à +10 % arrondi palier = 22,5 (on garde)
        val hist = listOf(seance(curl.id, listOf(12 to 22.5, 12 to 22.5, 12 to 22.5)))
        val c = Moteur.cible(curl, profil(), hist)
        assertTrue("charge ${c.chargeKg} dépasse +10 %", c.chargeKg!! <= 22.5 * 1.10 + 0.001)
    }

    @Test
    fun echecSimpleMaintien() {
        val hist = listOf(seance(squat.id, listOf(5 to 60.0, 5 to 60.0, 4 to 60.0)))
        val c = Moteur.cible(squat, profil(), hist)
        assertEquals(60.0, c.chargeKg!!, 0.001)
        assertTrue(c.explication.contains("garde la même charge"))
    }

    @Test
    fun doubleEchecBaisse() {
        val hist = listOf(
            seance(squat.id, listOf(5 to 60.0, 5 to 60.0, 5 to 60.0)),
            seance(squat.id, listOf(4 to 60.0, 4 to 60.0, 4 to 60.0))
        )
        val c = Moteur.cible(squat, profil(), hist)
        assertTrue("double échec doit baisser : ${c.chargeKg}", c.chargeKg!! < 60.0)
        assertTrue(c.explication.contains("Deux fois"))
    }

    @Test
    fun ressentiTropFacileAjoute() {
        val hist = listOf(seance(curl.id, listOf(10 to 30.0, 10 to 30.0, 10 to 30.0), ressenti = Moteur.RESSENTI_FACILE))
        val c = Moteur.cible(curl, profil(), hist)
        assertTrue(c.chargeKg!! > 30.0)
        assertTrue(c.explication.contains("trop facile"))
    }

    @Test
    fun ressentiTropDurReduitChargeEtSeries() {
        val p = profil()
        val hist = listOf(seance(squat.id, listOf(10 to 60.0, 10 to 60.0, 10 to 60.0), ressenti = Moteur.RESSENTI_DUR))
        val sansRessenti = Moteur.cible(squat, p, listOf(seance(squat.id, listOf(10 to 60.0, 10 to 60.0, 10 to 60.0))))
        val c = Moteur.cible(squat, p, hist)
        assertTrue(c.chargeKg!! < 60.0)
        assertTrue(c.series <= sansRessenti.series)
        assertTrue(c.explication.contains("trop dur"))
    }

    @Test
    fun premiereSeanceSansHistoriqueRepliPoidsDuCorps() {
        val c = Moteur.cible(squat, profil(), emptyList())
        assertNotNull(c.chargeKg) // % du poids du corps via Conseils (Programme.planPour)
        assertTrue(c.explication.contains("Première fois"))
    }

    @Test
    fun dechargeSemaine4() {
        val ilYA = System.currentTimeMillis() - 21L * 86_400_000L // semaine 4 du cycle (index 3)
        val p = profil().copy(debutCycleMillis = ilYA)
        val hist = listOf(seance(squat.id, listOf(10 to 60.0, 10 to 60.0, 10 to 60.0, 10 to 60.0)))
        assertTrue(Moteur.estSemaineDecharge(p, hist))
        val c = Moteur.cible(squat, p, hist)
        assertTrue(c.explication.contains("décharge"))
    }

    @Test
    fun dechargeAnticipeeSiSeancesManquees() {
        val p = profil() // attend 3 séances/sem, historique vide la semaine passée
        assertTrue(Moteur.seancesManqueesSemainePrecedente(p, emptyList()) >= 2)
    }

    @Test
    fun juniorJamaisAuDelaDuPlafond() {
        val enfant = profil(age = 10, poids = 35.0)
        val goblet = Bibliotheque.parId("goblet-squat")
        // Même avec un historique « parfait » à une charge énorme, le plafond junior s'applique.
        val hist = listOf(seance(goblet.id, listOf(15 to 20.0, 15 to 20.0, 15 to 20.0)))
        val c = Moteur.cible(goblet, enfant, hist)
        val plafond = com.leoy.moncoach.data.Conseils.chargeSuggeree(goblet, enfant)
        if (plafond != null && c.chargeKg != null) {
            assertTrue("junior ${c.chargeKg} > plafond $plafond", c.chargeKg!! <= plafond + 0.001)
        }
        assertTrue(c.series in 2..3)
    }

    @Test
    fun programmeSansMaterielCentPourCentPoidsDuCorps() {
        val p = profil()
        val prog = Programme.generer(p, Equipement.CORPS)
        assertTrue(prog.all { j -> j.exercices.all { Bibliotheque.parId(it.exerciceId).besoin.name == "CORPS" } })
    }

    @Test
    fun exclusionsEtLimitesRespectees() {
        val p = profil().copy(exercicesExclus = setOf("squat-barre"), limites = setOf("epaules"))
        val prog = Programme.generer(p, Equipement.SALLE)
        val ids = prog.flatMap { j -> j.exercices.map { it.exerciceId } }
        assertTrue("squat-barre" !in ids)
        assertTrue(ids.none { Bibliotheque.parId(it).animationPattern.name == "PUSH_VERTICAL" })
    }

    @Test
    fun seanceExpressReduitLeVolume() {
        val p = profil()
        val jour = Programme.generer(p, Equipement.SALLE).first()
        val express = Programme.versionExpress(jour)
        assertTrue(express.exercices.sumOf { it.series } < jour.exercices.sumOf { it.series })
        assertTrue(express.exercices.all { Bibliotheque.parId(it.exerciceId).compose || it == express.exercices.last() })
    }

    private class FauxEntrepot : Entrepot {
        val map = mutableMapOf<String, String>()
        override fun lire(cle: String): String? = map[cle]
        override fun ecrire(cle: String, valeur: String) { map[cle] = valeur }
        override fun supprimer(cle: String) { map.remove(cle) }
    }

    @Test
    fun migrationV4RelitLesLignesV3() {
        // Ligne profil au format v3.1 (12 champs, sans exclusions/limites/cycle)
        val e = FauxEntrepot()
        e.ecrire(
            RegistreProfils.CLE_PROFILS,
            "profil-1|Moi|MASSE|INTERMEDIAIRE|SALLE|3|30|80.0|0|0|true|false"
        )
        // Séance au format v3.1 (5 champs, sans ressentis)
        e.ecrire(RegistreProfils.cleHistorique("profil-1"), "1700000000000|Full Body A|1800|squat-barre;10;60.0|squat-barre=120")
        val r = RegistreProfils(e)
        val profils = r.profils()
        assertEquals(1, profils.size)
        assertEquals(30, profils[0].age)
        assertTrue(profils[0].exercicesExclus.isEmpty())
        assertTrue(profils[0].limites.isEmpty())
        assertEquals(0L, profils[0].debutCycleMillis)
        val hist = r.historique("profil-1")
        assertEquals(1, hist.size)
        assertEquals(60.0, hist[0].series[0].poidsKg, 0.001)
        assertTrue(hist[0].ressentis.isEmpty())
        // Et un aller-retour v4 complet (exclusions + limites + ressentis persistent)
        val maj = profils[0].copy(exercicesExclus = setOf("burpees"), limites = setOf("genoux"), debutCycleMillis = 123L)
        r.sauverProfil(maj)
        r.ajouterSeance("profil-1", SeanceFaite(1700100000000L, "Test", 900,
            listOf(SerieFaite("squat-barre", 10, 60.0)), ressentis = mapOf("squat-barre" to "DUR")))
        val relu = r.profils()[0]
        assertEquals(setOf("burpees"), relu.exercicesExclus)
        assertEquals(setOf("genoux"), relu.limites)
        assertEquals(123L, relu.debutCycleMillis)
        assertEquals("DUR", r.historique("profil-1").first { it.dateMillis == 1700100000000L }.ressentis["squat-barre"])
        assertEquals(4, RegistreProfils.VERSION_SCHEMA)
    }

    @Test
    fun aucunComposeBarreLourdNePasseJuniorSafeEtLimitesBiomecaniques() {
        val juniorSalle = profil(age = 10, poids = 35.0, objectif = Objectif.FORCE)
        assertTrue(Bibliotheque.parId("souleve-roumain-barre").juniorInterdit)
        assertTrue(Bibliotheque.parId("good-morning").juniorInterdit)
        assertTrue(Bibliotheque.parId("hip-thrust").juniorInterdit)
        val prog = Programme.generer(juniorSalle, Equipement.SALLE)
        val ids = prog.flatMap { j -> j.exercices.map { it.exerciceId } }
        assertTrue(ids.none { Bibliotheque.parId(it).juniorInterdit })

        // Limites poignets vs planche avant-bras, et dos vs pont fessier au sol
        assertTrue(!Bibliotheque.heurteLimite(Bibliotheque.parId("planche"), setOf("poignets")))
        assertTrue(Bibliotheque.heurteLimite(Bibliotheque.parId("pompes-diamant"), setOf("poignets")))
        assertTrue(!Bibliotheque.heurteLimite(Bibliotheque.parId("pont-fessier"), setOf("dos")))
        assertTrue(Bibliotheque.heurteLimite(Bibliotheque.parId("souleve-roumain-barre"), setOf("dos")))
    }

    @Test
    fun juniorGardeFourchetteHuitQuinzeEtLibelleTechniqueApresPremiereSeance() {
        val juniorForce = profil(age = 11, poids = 38.0, objectif = Objectif.FORCE)
        val pompes = Bibliotheque.parId("pompes")
        val hist = listOf(seance(pompes.id, listOf(10 to 0.0, 10 to 0.0)))
        val plan = Programme.planPour(pompes, juniorForce)
        val maj = Moteur.appliquer(plan, juniorForce, hist)
        assertTrue("Junior reps doit rester dans 8..15 : ${maj.repsCible}", maj.repsCible in 8..15)
        assertTrue(maj.repsLabel.contains("technique d'abord"))
    }

    @Test
    fun progressionSous25KgMonteLesRepsAuLieuDeZeroKgEtPauseLongue() {
        // 15 kg en 3x12 (Masse 8-12) : +10% plafonne sous 17,5 -> monte à 13 reps, JAMAIS +0 kg
        val hist = listOf(seance(curl.id, listOf(12 to 15.0, 12 to 15.0, 12 to 15.0)))
        val c = Moteur.cible(curl, profil(), hist)
        assertEquals(15.0, c.chargeKg!!, 0.001)
        assertEquals(13, c.repsCible)
        assertTrue("Ne doit jamais afficher +0 kg : ${c.explication}", !c.explication.contains("+0"))

        // Après 3x14 (>= f.last + 2), palier de +2,5 kg mérité -> 17,5 kg et retour à 8 reps
        val hist14 = listOf(seance(curl.id, listOf(14 to 15.0, 14 to 15.0, 14 to 15.0)))
        val c2 = Moteur.cible(curl, profil(), hist14)
        assertEquals(17.5, c2.chargeKg!!, 0.001)
        assertEquals(8, c2.repsCible)

        // Pause longue (25 jours sans séance) déclenche la décharge douce
        val ilYa25j = System.currentTimeMillis() - 25L * 86_400_000L
        val histPause = listOf(SeanceFaite(ilYa25j, "Test", 1800, listOf(SerieFaite(squat.id, 10, 60.0))))
        assertTrue(Moteur.ruptureDeRythme(histPause))
    }

    @Test
    fun memoirePostDechargeSemaine5RepartSurPicEtBrasPoidsDuCorps() {
        val jourMs = 86_400_000L
        val debutCycle = 1_700_000_000_000L
        val pCycle = profil().copy(debutCycleMillis = debutCycle)
        // Semaine 3 (jour 15..20) : pic à 60 kg ; Semaine 4 (jour 22) : décharge à 55 kg
        val sSem3 = SeanceFaite(debutCycle + 15 * jourMs, "Legs", 1800, listOf(SerieFaite(squat.id, 10, 60.0)))
        val sSem4 = SeanceFaite(debutCycle + 22 * jourMs, "Legs", 1800, listOf(SerieFaite(squat.id, 10, 55.0)))
        // Semaine 5 (jour 29, à moins de 7j de sSem4 pour éviter ruptureDeRythme) : reprend sur 60 kg
        val cibleSem5 = Moteur.cible(squat, pCycle, listOf(sSem4, sSem3), maintenantMillis = debutCycle + 28 * jourMs)
        assertEquals(60.0, cibleSem5.chargeKg!!, 0.001)
        assertTrue(cibleSem5.explication.contains("reprise"))

        // Programme sans matériel remplit bien le créneau BRAS avec "dips"
        val pCorps = Profil(Objectif.MASSE, Niveau.INTERMEDIAIRE, Equipement.CORPS, joursParSemaine = 2)
        val progCorps = Programme.generer(pCorps)
        assertTrue(progCorps.flatMap { it.exercices }.any { it.exerciceId == "dips" })
    }
}
