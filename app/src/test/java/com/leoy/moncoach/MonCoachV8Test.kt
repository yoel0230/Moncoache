package com.leoy.moncoach

import com.leoy.moncoach.data.AccessoireGardien
import com.leoy.moncoach.data.AccessoiresGardien
import com.leoy.moncoach.data.AffiniteCompagnon
import com.leoy.moncoach.data.Autocollant
import com.leoy.moncoach.data.Autocollants
import com.leoy.moncoach.data.Besoin
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.BossTribu
import com.leoy.moncoach.data.Compagnons
import com.leoy.moncoach.data.CouponsFamille
import com.leoy.moncoach.data.DefisSurprises
import com.leoy.moncoach.data.Durees
import com.leoy.moncoach.data.Entrepot
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.EspeceCompagnon
import com.leoy.moncoach.data.Gamification
import com.leoy.moncoach.data.HumeurCompagnon
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.ModeTheme
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.RegistreProfils
import com.leoy.moncoach.data.SauvegardeJson
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.SerieFaite
import com.leoy.moncoach.data.Stats
import com.leoy.moncoach.data.TropheesSpeciaux
import com.leoy.moncoach.ui.CarteSouvenirBitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MonCoachV8Test {

    private class FauxEntrepot : Entrepot {
        private val map = mutableMapOf<String, String>()
        override fun lire(cle: String): String? = map[cle]
        override fun ecrire(cle: String, valeur: String) { map[cle] = valeur }
        override fun supprimer(cle: String) { map.remove(cle) }
    }

    private fun profilAdulte(espece: EspeceCompagnon = EspeceCompagnon.PYROX) = Profil(
        objectif = Objectif.FORCE,
        niveau = Niveau.INTERMEDIAIRE,
        equipement = Equipement.SALLE,
        joursParSemaine = 3,
        age = 35,
        poidsKg = 78.0,
        id = "papa",
        prenom = "Papa",
        especeCompagnon = espece
    )

    private fun profilJunior(espece: EspeceCompagnon = EspeceCompagnon.AQUALYS) = Profil(
        objectif = Objectif.FORME,
        niveau = Niveau.DEBUTANT,
        equipement = Equipement.CORPS,
        joursParSemaine = 2,
        age = 9,
        poidsKg = 30.0,
        id = "leo",
        prenom = "Léo",
        especeCompagnon = espece
    )

    private fun lundiBaseMillis(decalageSemaines: Int, jourOffset: Int = 0): Long {
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
            set(2026, Calendar.OCTOBER, 5, 18, 0, 0) // Lundi fixe
            set(Calendar.MILLISECOND, 0)
            add(Calendar.WEEK_OF_YEAR, decalageSemaines)
            add(Calendar.DAY_OF_YEAR, jourOffset)
        }
        return cal.timeInMillis
    }

    @Test
    fun tousLesAssets3DSontPresentsDansAssetsCompagnons() {
        val racines = listOf(File("src/main/assets/compagnons"), File("app/src/main/assets/compagnons"))
        val dossier = racines.firstOrNull { it.isDirectory }
        assertNotNull("Le dossier assets/compagnons doit exister", dossier)
        assertEquals(14, Compagnons.tousLesAssets().size)
        Compagnons.tousLesAssets().forEach { asset ->
            val f = File(dossier, asset)
            assertTrue("Asset manquant : ${f.path}", f.isFile && f.length() > 1000L)
        }
        // Aucun doublon Stade 3 vs Stade 5 pour les 4 lignées (Pyrox, Voltix, Terrok, Aqualys)
        assertTrue(Compagnons.stadePour(EspeceCompagnon.PYROX, 3).assetNom != Compagnons.stadePour(EspeceCompagnon.PYROX, 5).assetNom)
        assertTrue(Compagnons.stadePour(EspeceCompagnon.VOLTIX, 3).assetNom != Compagnons.stadePour(EspeceCompagnon.VOLTIX, 5).assetNom)
        assertTrue(Compagnons.stadePour(EspeceCompagnon.TERROK, 3).assetNom != Compagnons.stadePour(EspeceCompagnon.TERROK, 5).assetNom)
        assertTrue(Compagnons.stadePour(EspeceCompagnon.AQUALYS, 3).assetNom != Compagnons.stadePour(EspeceCompagnon.AQUALYS, 5).assetNom)
        assertEquals(
            4,
            listOf(1, 2, 3, 5).map { Compagnons.stadePour(EspeceCompagnon.VOLTIX, it).assetNom }.distinct().size
        )
    }

    @Test
    fun evolutionHebdomadaireZeroRegressionEtReposDoux() {
        val p = profilAdulte(EspeceCompagnon.TERROK)
        val maintenant = lundiBaseMillis(10, 0)

        // Semaine 0 : aucune séance -> Œuf Énergétique (Stade 0)
        val s0 = Compagnons.calculer(p, emptyList(), maintenantMillis = maintenant)
        assertEquals(0, s0.stade.niveau)
        assertEquals("Œuf Énergétique", s0.stade.nom)

        // 1 semaine complète (3 séances dans la même semaine il y a 5 semaines) + 1 séance partielle (+0,5) -> Stade 1 (Galetou)
        val hist = listOf(
            SeanceFaite(lundiBaseMillis(5, 0), "Push", 1800, listOf(SerieFaite("dev-couche-barre", 8, 60.0))),
            SeanceFaite(lundiBaseMillis(5, 2), "Pull", 1800, listOf(SerieFaite("rowing-barre", 8, 60.0))),
            SeanceFaite(lundiBaseMillis(5, 4), "Legs", 1800, listOf(SerieFaite("squat-barre", 8, 80.0))),
            SeanceFaite(lundiBaseMillis(4, 1), "Dos", 1500, listOf(SerieFaite("planche", 45, 0.0)))
        )
        val apresPause = Compagnons.calculer(p, hist, maintenantMillis = maintenant)
        assertEquals(1.5, apresPause.semainesXp, 0.01)
        assertEquals(1, apresPause.stade.niveau)
        assertEquals("Galetou", apresPause.stade.nom)
        // Pause > 5 jours -> Humeur REPOS mais zéro régression de stade !
        assertEquals(HumeurCompagnon.REPOS, apresPause.humeur)
    }

    @Test
    fun chromaDebloqueApresQuatreSemainesConsecutivesEtAffinite30Jours() {
        val p = profilJunior(EspeceCompagnon.VOLTIX)
        val maintenant = lundiBaseMillis(6, 5)

        // 3 semaines consécutives -> pas encore Chroma
        val troisSemaines = (4..6).flatMap { sem ->
            listOf(
                SeanceFaite(lundiBaseMillis(sem, 0), "Sprint", 1200, listOf(SerieFaite("jumping-jacks", 30, 0.0))),
                SeanceFaite(lundiBaseMillis(sem, 3), "Agilité", 1200, listOf(SerieFaite("squat-poids-corps", 15, 0.0)))
            )
        }
        val st3 = Compagnons.calculer(p, troisSemaines, maintenantMillis = maintenant)
        assertFalse(st3.chromatique)
        assertEquals(3, st3.semainesConsecutives)
        assertEquals(AffiniteCompagnon.VITESSE, st3.affinite)

        // 4e semaine consécutive -> Chroma activé + Humeur Rayonnant !
        val quatreSemaines = troisSemaines + listOf(
            SeanceFaite(lundiBaseMillis(3, 0), "Cardio", 1200, listOf(SerieFaite("fentes-poids-corps", 12, 0.0))),
            SeanceFaite(lundiBaseMillis(3, 2), "Jambes", 1200, listOf(SerieFaite("squat-poids-corps", 15, 0.0)))
        )
        val st4 = Compagnons.calculer(p, quatreSemaines, couronneTribu = true, maintenantMillis = maintenant)
        assertTrue(st4.chromatique)
        assertEquals(4, st4.semainesConsecutives)
        assertEquals(3, st4.stade.niveau) // 4.0 sem. -> Fulgugriffe
        assertEquals("Fulgugriffe", st4.stade.nom)
        assertEquals(HumeurCompagnon.RAYONNANT, st4.humeur)
        assertTrue(st4.couronneTribu)
    }

    @Test
    fun vientDevoluerDetectePassageStadeZeroVersStadeUn() {
        val p = profilJunior(EspeceCompagnon.PYROX)
        val s1 = SeanceFaite(lundiBaseMillis(8, 0), "Jour 1", 900, listOf(SerieFaite("pompes-genoux", 10, 0.0)))
        val s2 = SeanceFaite(lundiBaseMillis(8, 2), "Jour 2", 900, listOf(SerieFaite("pompes-genoux", 12, 0.0)))
        val evo = Compagnons.vientDevoluer(p, listOf(s1), s2)
        assertNotNull(evo)
        assertEquals(0, evo!!.first.niveau)
        assertEquals(1, evo.second.niveau)
        assertEquals("Étinçoux", evo.second.nom)
    }

    @Test
    fun persistanceStoreEtSauvegardeJsonV8Retrocompatible() {
        val e = FauxEntrepot()
        val r = RegistreProfils(e)
        val papa = r.sauverProfil(profilAdulte(EspeceCompagnon.TERROK).copy(modeHoloSobriete = true))
        val rechargé = r.profils().first { it.id == papa.id }
        assertEquals(EspeceCompagnon.TERROK, rechargé.especeCompagnon)
        assertTrue(rechargé.modeHoloSobriete)

        val jsonV8 = SauvegardeJson.exporter(r)
        assertTrue(jsonV8.contains("\"version\": 8"))
        assertTrue(jsonV8.contains("\"especeCompagnon\": \"TERROK\""))

        val r2 = RegistreProfils(FauxEntrepot())
        assertTrue(SauvegardeJson.importer(r2, jsonV8).isSuccess)
        val pImporte = r2.profils().single()
        assertEquals(EspeceCompagnon.TERROK, pImporte.especeCompagnon)
        assertTrue(pImporte.modeHoloSobriete)

        // Rétrocompatibilité stricte d'une sauvegarde JSON v7 sans champs compagnon
        val jsonV7Simule = jsonV8
            .replace("\"version\": 8", "\"version\": 7")
            .replace(Regex("""\s*"especeCompagnon": "TERROK","""), "")
            .replace(Regex("""\s*"modeHoloSobriete": true,"""), "")
        val r3 = RegistreProfils(FauxEntrepot())
        assertTrue(SauvegardeJson.importer(r3, jsonV7Simule).isSuccess)
        assertEquals(EspeceCompagnon.PYROX, r3.profils().single().especeCompagnon)
        assertFalse(r3.profils().single().modeHoloSobriete)
    }

    @Test
    fun carteSouvenirBitmapConserveDimensionsAvecGardien() {
        val p = profilAdulte(EspeceCompagnon.AQUALYS)
        val seance = SeanceFaite(lundiBaseMillis(10, 0), "Full Body", 2400, listOf(SerieFaite("dev-couche-barre", 8, 70.0)))
        val bilan = Mentor.analyserFinSeance(seance, emptyList(), p)
        val bmp = CarteSouvenirBitmap.generer(seance, p, bilan, emptyList(), context = null, couronneTribu = true)
        assertEquals(900, bmp.width)
        assertEquals(1120, bmp.height)
    }

    @Test
    fun remplacementDureeVersRepsReprisePlansIdsEtMonotonieStade() {
        val p = profilAdulte(EspeceCompagnon.TERROK).copy(meilleurStadeCompagnon = 4)
        val planPlanche = com.leoy.moncoach.data.Programme.planPour(
            com.leoy.moncoach.data.Bibliotheque.parId("planche"), p
        )
        val crunch = com.leoy.moncoach.data.Bibliotheque.parId("crunch")
        val remplace = com.leoy.moncoach.ui.planRemplace(planPlanche, crunch, p)
        assertEquals(null, remplace.dureeCibleSec)
        assertEquals(com.leoy.moncoach.data.Programme.planPour(crunch, p).repsCible, remplace.repsCible)
        assertTrue("Remplacer 45s planche par crunch ne doit pas donner 45 reps : ${remplace.repsCible}", remplace.repsCible in 1..25)

        // Reprise de séance conserve plansIds dans RegistreProfils
        val e = FauxEntrepot()
        val r = RegistreProfils(e)
        r.sauverProfil(p)
        val jourLibre = com.leoy.moncoach.data.JourProgramme("Séance libre", listOf(remplace))
        val etat = com.leoy.moncoach.ui.EtatSeance(jourLibre, debutMillis = 1000L)
        r.sauverEnCours(p.id, etat.instantane(maintenantMillis = 2000L))
        val relu = r.enCours(p.id, maintenantMillis = 3000L)
        assertNotNull(relu)
        assertEquals(listOf("crunch"), relu!!.plansIds)

        // Monotonie stricte : meilleurStadeCompagnon = 4 empêche toute régression même avec historique vide
        val etatComp = Compagnons.calculer(p, emptyList())
        assertEquals(4, etatComp.stade.niveau)
    }

    @Test
    fun importJsonAtomiqueEtSuppressionProfilActifPropre() {
        val e = FauxEntrepot()
        val r = RegistreProfils(e)
        val p1 = r.sauverProfil(profilAdulte(EspeceCompagnon.PYROX))
        val p2 = r.sauverProfil(profilJunior(EspeceCompagnon.AQUALYS))
        r.definirActif(p1.id)
        r.ajouterSeance(p1.id, SeanceFaite(lundiBaseMillis(9, 0), "Push", 1800, emptyList()))

        // JSON corrompu sur le 2e profil ne doit RIEN écraser sur p1
        val jsonCorrompu = """{"version": 8, "profils": [{"id":"p1","objectif":"FORCE","niveau":"AVANCE","equipement":"SALLE"},{"id":"p2","objectif":"INVALIDE"}]}"""
        assertTrue(SauvegardeJson.importer(r, jsonCorrompu).isFailure)
        assertEquals(1, r.historique(p1.id).size)

        // Suppression du profil actif p1 bascule proprement CLE_ACTIF vers p2
        assertTrue(r.supprimerProfil(p1.id))
        assertEquals(p2.id, e.lire(RegistreProfils.CLE_ACTIF))
    }

    @Test
    fun serieProtegeeJoursReposEtCompteurHebdo() {
        val sem = 7L * 86_400_000L
        val base = lundiBaseMillis(9, 0)
        // 3 semaines passées consécutives validées (2 séances/sem), semaine en cours (mercredi) avec 1 seule séance -> série protégée = 3
        val hist = listOf(
            SeanceFaite(base - sem, "A", 1800, emptyList()),
            SeanceFaite(base - sem + 2 * 86_400_000L, "B", 1800, emptyList()),
            SeanceFaite(base - 2 * sem, "A", 1800, emptyList()),
            SeanceFaite(base - 2 * sem + 3 * 86_400_000L, "B", 1800, emptyList()),
            SeanceFaite(base - 3 * sem, "A", 1800, emptyList()),
            SeanceFaite(base - 3 * sem + 2 * 86_400_000L, "B", 1800, emptyList()),
            SeanceFaite(base, "A", 1800, emptyList())
        )
        val protEnCours = Stats.serieProtegee(hist, cibleSemaine = 2, maintenantMillis = base + 2 * 86_400_000L)
        assertEquals(3, protEnCours.semainesConsecutives)
        assertEquals(1, protEnCours.seancesCetteSemaine)
        assertFalse(protEnCours.semaineValidee)

        // Dès la 2e séance de la semaine en cours, elle passe à 4 semaines validées
        val protValidee = Stats.serieProtegee(
            hist + SeanceFaite(base + 2 * 86_400_000L, "B", 1800, emptyList()),
            cibleSemaine = 2,
            maintenantMillis = base + 2 * 86_400_000L
        )
        assertEquals(4, protValidee.semainesConsecutives)
        assertTrue(protValidee.semaineValidee)

        // Semaine précédente manquée -> repart à 0 tant que la semaine en cours n'est pas validée
        val trou = listOf(SeanceFaite(base - 2 * sem, "A", 1800, emptyList()), SeanceFaite(base - 2 * sem + 86_400_000L, "B", 1800, emptyList()))
        assertEquals(0, Stats.serieProtegee(trou, cibleSemaine = 2, maintenantMillis = base).semainesConsecutives)
    }

    @Test
    fun apercuJsonThemeEtReglesBioLotsCD() {
        val e = FauxEntrepot()
        val r = RegistreProfils(e)
        assertEquals(ModeTheme.SYSTEME, r.modeTheme())
        r.definirModeTheme(ModeTheme.CLAIR)
        assertEquals(ModeTheme.CLAIR, r.modeTheme())
        r.definirModeTheme(ModeTheme.SOMBRE)
        assertEquals(ModeTheme.SOMBRE, r.modeTheme())

        val pA = r.sauverProfil(profilAdulte(EspeceCompagnon.PYROX))
        val pJ = r.sauverProfil(profilJunior(EspeceCompagnon.AQUALYS))
        r.ajouterSeance(pA.id, SeanceFaite(lundiBaseMillis(9, 0), "Push", 1800, emptyList()))
        r.enregistrerBonusCoopDuo(lundiBaseMillis(12, 0), points = 2)

        val json = SauvegardeJson.exporter(r)
        val ap = SauvegardeJson.apercu(json).getOrThrow()
        assertEquals(8, ap.version)
        assertEquals(2, ap.nbProfils)
        assertEquals(1, ap.nbSeances)
        assertEquals(2, ap.nbBonusCoop)
        assertTrue(SauvegardeJson.apercu("{corrompu").isFailure)

        assertEquals(20, Durees.dureeCibleSec(Bibliotheque.parId("gainage-lateral"), pJ))
        val prog1 = Programme.generer(pA.copy(joursParSemaine = 1))
        assertEquals(1, prog1.size)

        val juniorSansBarre = profilJunior().copy(equipement = Equipement.CORPS, barreFixe = false)
        assertTrue(Autocollants.album(juniorSansBarre).none { it.besoin == Besoin.BARRE_FIXE })

        val longNom = "Séance Extrêmement Longue Avec Un Intitulé Interminable Pour Tester La Troncature Canvas"
        val seanceLongue = SeanceFaite(
            lundiBaseMillis(10, 0), longNom, 2400,
            listOf(SerieFaite("dev-couche-barre", 8, 70.0))
        )
        val pLong = pA.copy(prenom = "Alexandrine-Maximilienne De La Haute-Montagne")
        val bilan = Mentor.analyserFinSeance(seanceLongue, emptyList(), pLong)
        val bmp = CarteSouvenirBitmap.generer(seanceLongue, pLong, bilan, emptyList(), context = null, couronneTribu = true)
        assertEquals(900, bmp.width)
        assertEquals(1120, bmp.height)

        // EtatSeance.chronoExoSec survit à un changement de participant dans EtatSeanceGroupe
        val pB = profilJunior(EspeceCompagnon.AQUALYS)
        val progA = Programme.generer(pA)
        val progB = Programme.generer(pB)
        val etatA = com.leoy.moncoach.ui.EtatSeance(progA.first())
        val etatB = com.leoy.moncoach.ui.EtatSeance(progB.first())
        val groupe = com.leoy.moncoach.ui.EtatSeanceGroupe(listOf(pA to etatA, pB to etatB))
        etatA.chronoExoSec = 42
        groupe.basculerSuivant()
        assertEquals(0, groupe.etatCourant.chronoExoSec)
        groupe.basculerSuivant()
        assertEquals(42, groupe.etatCourant.chronoExoSec)
    }

    @Test
    fun motDePasseParentalProtegeEtNeStockeJamaisEnClair() {
        val e = FauxEntrepot()
        val r = RegistreProfils(e)
        assertFalse(r.aMotDePasseParental())
        assertTrue(r.verifierMotDePasseParental(""))

        assertFalse(r.definirMotDePasseParental("123"))
        assertTrue(r.definirMotDePasseParental("4321"))
        assertTrue(r.aMotDePasseParental())

        val stocke = e.lire(RegistreProfils.CLE_MDP_PARENTAL)
        assertNotNull(stocke)
        assertFalse(stocke == "4321")
        assertEquals(64, stocke!!.length)

        assertTrue(r.verifierMotDePasseParental("4321"))
        assertFalse(r.verifierMotDePasseParental("0000"))

        assertFalse(r.definirMotDePasseParental("9876", ancien = "0000"))
        assertTrue(r.definirMotDePasseParental("9876", ancien = "4321"))
        assertTrue(r.verifierMotDePasseParental("9876"))
        assertFalse(r.verifierMotDePasseParental("4321"))

        assertFalse(r.supprimerMotDePasseParental("0000"))
        assertTrue(r.aMotDePasseParental())
        assertTrue(r.supprimerMotDePasseParental("9876"))
        assertFalse(r.aMotDePasseParental())
    }

    @Test
    fun recompensesNeBrisentJamaisHistoriqueEtRetrocompatJson() {
        val e = FauxEntrepot()
        val r = RegistreProfils(e)
        val kid = r.sauverProfil(profilJunior(EspeceCompagnon.AQUALYS))
        val maintenant = lundiBaseMillis(6, 2)
        // Enregistre 5 séances historiques
        for (i in 0 until 5) {
            r.ajouterSeance(
                kid.id,
                SeanceFaite(
                    maintenant - i * 86_400_000L,
                    "Séance $i",
                    1200,
                    listOf(SerieFaite("pompes", 10, 0.0))
                )
            )
        }
        val histAvant = r.historique(kid.id)
        assertEquals(5, histAvant.size)

        // Défi surprise (+1 étoile bonus, refusé une 2e fois le même jour)
        assertTrue(r.validerDefiSurprise(kid.id, maintenant))
        assertFalse(r.validerDefiSurprise(kid.id, maintenant + 3_600_000L))
        assertEquals(1, r.etoilesBonus(kid.id))
        assertEquals(6, CouponsFamille.etoilesTotales(histAvant, r.etoilesBonus(kid.id)))

        // Encaisser un coupon à 4 étoiles laisse TOUTES les séances intactes !
        val coupon = r.couponsFamille().first() // 4 étoiles
        assertTrue(r.encaisserCoupon(kid.id, coupon, maintenant))
        assertEquals(2, CouponsFamille.etoilesDisponibles(r.historique(kid.id), r.etoilesBonus(kid.id), r.couponsUtilises(kid.id)))
        assertEquals(histAvant, r.historique(kid.id))
        assertEquals(5, Gamification.etoiles(r.historique(kid.id)))

        // Accessoire équipé + ajout/suppression coupon
        r.definirAccessoireGardien(kid.id, AccessoireGardien.COURONNE_ETOILES)
        val ajout = r.ajouterCouponFamille("Soirée pizza", 7)
        assertEquals(4, r.couponsFamille().size)

        // Export JSON puis import dans un nouveau registre -> historique + récompenses préservés
        val json = SauvegardeJson.exporter(r)
        val r2 = RegistreProfils(FauxEntrepot())
        assertTrue(SauvegardeJson.importer(r2, json).isSuccess)
        assertEquals(histAvant, r2.historique(kid.id))
        assertEquals(1, r2.etoilesBonus(kid.id))
        assertEquals(AccessoireGardien.COURONNE_ETOILES, r2.accessoireGardien(kid.id))
        assertEquals(1, r2.couponsUtilises(kid.id).size)
        assertEquals(4, r2.couponsFamille().size)
        r2.supprimerCouponFamille(ajout.id)
        assertEquals(3, r2.couponsFamille().size)
    }

    @Test
    fun tropheesSpeciauxAccessoiresDefiEtBossTribu() {
        val pJunior = profilJunior(EspeceCompagnon.VOLTIX)
        val pAdulte = profilAdulte(EspeceCompagnon.PYROX)
        val matin = Calendar.getInstance(TimeZone.getDefault()).apply {
            timeInMillis = lundiBaseMillis(6, 1)
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 15)
        }.timeInMillis

        val hist = (0..3).flatMap { sem ->
            listOf(
                SeanceFaite(lundiBaseMillis(6 - sem, 0), "Matin", 1200, listOf(SerieFaite("planche", 25, 0.0))),
                SeanceFaite(lundiBaseMillis(6 - sem, 2), "Soir", 1200, listOf(SerieFaite("pompes-genoux", 10, 0.0)))
            )
        } + listOf(
            SeanceFaite(matin, "Matinal", 1200, listOf(SerieFaite("pompes", 10, 0.0)))
        )

        val stickers = listOf("pompes", "pompes-genoux", "planche", "squat-poids-corps", "fentes-place")
            .associateWith { id -> Autocollant(id, 1, matin) }
        val trophees = TropheesSpeciaux.calculer(
            profil = pJunior,
            hist = hist,
            autocollants = stickers,
            etoilesBonus = 1,
            bonusCoopTotal = 3,
            maintenantMillis = lundiBaseMillis(6, 4)
        )
        assertEquals(6, trophees.size)
        assertTrue(trophees.all { it.obtenu })

        val etatComp = Compagnons.calculer(pJunior, hist, couronneTribu = true, maintenantMillis = lundiBaseMillis(6, 4))
        val debloques = AccessoiresGardien.debloques(hist, etatComp, bonusCoopTotal = 1)
        assertTrue(AccessoireGardien.COURONNE_ETOILES in debloques)
        assertTrue(AccessoireGardien.LUNETTES_COOL in debloques)
        assertTrue(AccessoireGardien.CAPE_HERO in debloques)
        assertTrue(AccessoireGardien.HALO_ARC_EN_CIEL in debloques)

        val defi = DefisSurprises.defiDuJour(pJunior.id, matin)
        assertEquals(20, defi.dureeSec)

        // Boss Tribu : 2 membres -> 120 PV. 10 séries de la semaine + 2 bonus coop = 10*10 + 30 = 130 dégâts -> vaincu !
        val sFam = SeanceFaite(
            lundiBaseMillis(6, 0),
            "Tribu",
            1800,
            List(10) { SerieFaite("pompes", 8, 0.0) }
        )
        val boss = BossTribu.etatSemaine(
            famille = listOf(pJunior to listOf(sFam), pAdulte to emptyList()),
            bonusCoopSemaine = 2,
            maintenantMillis = lundiBaseMillis(6, 3)
        )
        assertEquals(120, boss.pvMax)
        assertEquals(0, boss.pvRestants)
        assertTrue(boss.vaincu)
    }
}
