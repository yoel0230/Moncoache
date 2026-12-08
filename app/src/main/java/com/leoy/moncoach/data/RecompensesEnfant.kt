package com.leoy.moncoach.data

import java.util.Calendar

/**
 * MonCoach 8.2 — Systèmes de récompenses ludiques pour enfants & famille :
 * - Accessoires visuels superposés sur le portrait 3D du Gardien.
 * - Salle des Trophées Spéciaux (exploits hors charge, jamais de tonnage).
 * - Coffret Coupons Famille validés par mot de passe parental.
 * - Défi Surprise du Jour (+1 étoile bonus, max 1 fois par jour).
 * - Boss Coopératif de la Tribu (chaque série familiale réduit les PV du Boss).
 *
 * Toutes ces mécaniques reposent uniquement en lecture sur l'historique existant et
 * stockent leurs propres données dans des clés isolées `v82_*` : l'historique des
 * séances (`v3_hist_*`) n'est jamais modifié ni altéré.
 */
enum class AccessoireGardien(val label: String, val conditionLabel: String) {
    AUCUN("Aucun", "Toujours disponible"),
    COURONNE_ETOILES("Couronne d'étoiles", "5 séances terminées"),
    LUNETTES_COOL("Lunettes Cool", "Stade 2 du Gardien"),
    CAPE_HERO("Aura Héroïque", "1 séance Duo/Trio"),
    HALO_ARC_EN_CIEL("Halo Arc-en-Ciel", "Mode Chroma ou 10 séances")
}

object AccessoiresGardien {
    fun debloques(
        hist: List<SeanceFaite>,
        etatCompagnon: EtatCompagnon,
        bonusCoopTotal: Int
    ): Set<AccessoireGardien> = buildSet {
        add(AccessoireGardien.AUCUN)
        if (hist.size >= 5) add(AccessoireGardien.COURONNE_ETOILES)
        if (etatCompagnon.stade.niveau >= 2) add(AccessoireGardien.LUNETTES_COOL)
        if (bonusCoopTotal >= 1 || etatCompagnon.couronneTribu) add(AccessoireGardien.CAPE_HERO)
        if (etatCompagnon.chromatique || hist.size >= 10) add(AccessoireGardien.HALO_ARC_EN_CIEL)
    }
}

data class TropheeSpecial(
    val id: String,
    val titre: String,
    val description: String,
    val obtenu: Boolean,
    val progres: String
)

object TropheesSpeciaux {
    fun calculer(
        profil: Profil,
        hist: List<SeanceFaite>,
        autocollants: Map<String, Autocollant>,
        etoilesBonus: Int,
        bonusCoopTotal: Int,
        maintenantMillis: Long = System.currentTimeMillis()
    ): List<TropheeSpecial> {
        val cal = Calendar.getInstance()
        val aSeanceMatin = hist.any { s ->
            cal.timeInMillis = s.dateMillis
            cal.get(Calendar.HOUR_OF_DAY) < 9
        }
        val seuilPlancheSec = if (profil.estJunior()) 20 else 45
        val maxPlancheSec = hist.flatMap { it.series }
            .filter { it.exerciceId == "planche" || it.exerciceId == "gainage-lateral" }
            .maxOfOrNull { it.reps } ?: 0
        val nbStickers = Autocollants.nbGagnes(autocollants, profil)
        val cibleSem = if (profil.estJunior()) minOf(profil.joursParSemaine, 3) else profil.joursParSemaine
        val serieProt = Stats.serieProtegee(hist, cibleSem, maintenantMillis).semainesConsecutives
        val totalEtoiles = Gamification.etoiles(hist) + etoilesBonus.coerceAtLeast(0)

        return listOf(
            TropheeSpecial(
                id = "leve-tot",
                titre = "Lève-tôt",
                description = "Terminer une séance avant 9 h du matin.",
                obtenu = aSeanceMatin,
                progres = if (aSeanceMatin) "Acquis !" else "0/1 matin"
            ),
            TropheeSpecial(
                id = "equipe-enfer",
                titre = "Équipe d'enfer",
                description = "Participer à 3 défis ou séances Duo/Trio.",
                obtenu = bonusCoopTotal >= 3,
                progres = "${minOf(bonusCoopTotal, 3)}/3"
            ),
            TropheeSpecial(
                id = "maitre-planche",
                titre = "Maître de la Planche",
                description = "Tenir $seuilPlancheSec s en gainage (planche ou latéral).",
                obtenu = maxPlancheSec >= seuilPlancheSec,
                progres = "${minOf(maxPlancheSec, seuilPlancheSec)}/$seuilPlancheSec s"
            ),
            TropheeSpecial(
                id = "collectionneur",
                titre = "Collectionneur",
                description = "Débloquer 5 autocollants distincts dans l'album.",
                obtenu = nbStickers >= 5,
                progres = "${minOf(nbStickers, 5)}/5"
            ),
            TropheeSpecial(
                id = "protecteur-serie",
                titre = "Protecteur de Série",
                description = "Valider 4 semaines protégées d'affilée.",
                obtenu = serieProt >= 4,
                progres = "${minOf(serieProt, 4)}/4 sem."
            ),
            TropheeSpecial(
                id = "super-etoile",
                titre = "Super Étoile",
                description = "Cumuler 10 étoiles (séances + défis surprises).",
                obtenu = totalEtoiles >= 10,
                progres = "${minOf(totalEtoiles, 10)}/10 ★"
            )
        )
    }
}

data class CouponFamille(
    val id: String,
    val titre: String,
    val coutEtoiles: Int
)

data class CouponUtilise(
    val dateMillis: Long,
    val couponId: String,
    val titre: String,
    val coutEtoiles: Int
)

object CouponsFamille {
    val DEFAUT: List<CouponFamille> = listOf(
        CouponFamille("c-jeu", "30 min de jeu en famille", 4),
        CouponFamille("c-film", "Choisir le film du vendredi", 5),
        CouponFamille("c-dessert", "Dessert ou goûter au choix", 6)
    )

    fun etoilesTotales(hist: List<SeanceFaite>, etoilesBonus: Int): Int =
        Gamification.etoiles(hist) + etoilesBonus.coerceAtLeast(0)

    fun etoilesDisponibles(
        hist: List<SeanceFaite>,
        etoilesBonus: Int,
        utilises: List<CouponUtilise>
    ): Int = (etoilesTotales(hist, etoilesBonus) - utilises.sumOf { it.coutEtoiles.coerceAtLeast(0) }).coerceAtLeast(0)
}

data class DefiSurprise(
    val id: String,
    val titre: String,
    val consigne: String,
    val dureeSec: Int
)

object DefisSurprises {
    private val LISTE = listOf(
        DefiSurprise("flamant", "Équilibre du Flamant", "Tiens 20 s sur un pied sans poser l'autre (bras en avion !).", 20),
        DefiSurprise("saut-etoile", "Pluie d'Étoiles", "Enchaîne des jumping jacks avec le sourire pendant 20 s.", 20),
        DefiSurprise("statue", "Statue Ninja", "Reste figé en demi-squat comme un ninja pendant 20 s.", 20),
        DefiSurprise("superheros", "Vol de Super-Héros", "Allongé sur le ventre, décolle bras et pieds comme un héros !", 20),
        DefiSurprise("ours", "Pas de l'Ours", "Marche à quatre pattes en gardant les genoux juste au-dessus du sol.", 20),
        DefiSurprise("grenouille", "Bonds de Grenouille", "Fais des petits sauts doux en amortissant silencieusement.", 20),
        DefiSurprise("montagne", "Montagne Zen", "Grandis-toi les bras vers le ciel et respire lentement 20 s.", 20),
        DefiSurprise("sprint-place", "Turbo sur Place", "Cours sur place à genoux hauts pendant 20 s à ton rythme !", 20)
    )

    fun defiDuJour(profilId: String, maintenantMillis: Long = System.currentTimeMillis()): DefiSurprise {
        val jour = Dates.jourEpochLocal(maintenantMillis).toInt()
        val raw = (jour * 31 + profilId.hashCode()) % LISTE.size
        val idx = (raw + LISTE.size) % LISTE.size
        return LISTE[idx]
    }
}

data class BossTribuSemaine(
    val nom: String,
    val sousTitre: String,
    val pvMax: Int,
    val pvRestants: Int,
    val degatsInfliges: Int,
    val vaincu: Boolean,
    val fractionVie: Float,
    val message: String
)

object BossTribu {
    private val BOSS_PAR_SEMAINE = listOf(
        "Golem de la Paresse" to "Chaque série validée en famille fissure son armure !",
        "Dragon Canapé" to "Faites bouger la tribu cette semaine pour le faire décoller !",
        "Nuage de Sommeil" to "Vos séances et défis coop dissipent la fatigue collective.",
        "Titan des Écrans" to "Une semaine active en famille pour remporter la couronne !"
    )

    fun etatSemaine(
        famille: List<Pair<Profil, List<SeanceFaite>>>,
        bonusCoopSemaine: Int = 0,
        maintenantMillis: Long = System.currentTimeMillis()
    ): BossTribuSemaine {
        val cleSem = Dates.cleSemaineLundi(maintenantMillis)
        val idxRaw = ((cleSem / 7L).toInt() % BOSS_PAR_SEMAINE.size)
        val idx = (idxRaw + BOSS_PAR_SEMAINE.size) % BOSS_PAR_SEMAINE.size
        val (nom, sousTitre) = BOSS_PAR_SEMAINE[idx]

        val debutSemaine = Dates.debutSemaineLundiMillis(maintenantMillis)
        val nbSeriesSemaine = famille.sumOf { (_, hist) ->
            hist.filter { it.dateMillis >= debutSemaine }.sumOf { it.series.size }
        }
        val pvMax = (famille.size.coerceAtLeast(1) * 60)
        val degats = nbSeriesSemaine * 10 + bonusCoopSemaine.coerceAtLeast(0) * 15
        val pvRestants = (pvMax - degats).coerceAtLeast(0)
        val vaincu = pvRestants == 0
        val fractionVie = (pvRestants.toFloat() / pvMax.toFloat()).coerceIn(0f, 1f)
        val msg = if (vaincu) {
            "Victoire collective ! $nom vaincu ($degats PV infligés cette semaine)."
        } else {
            "$degats PV infligés · encore $pvRestants PV à retirer ensemble avant dimanche soir !"
        }
        return BossTribuSemaine(
            nom = nom,
            sousTitre = sousTitre,
            pvMax = pvMax,
            pvRestants = pvRestants,
            degatsInfliges = degats,
            vaincu = vaincu,
            fractionVie = fractionVie,
            message = msg
        )
    }
}
