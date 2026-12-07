package com.leoy.moncoach.data

/**
 * MonCoach 8.0 — « Les Gardiens du Mouvement » (Kotlin pur, 100 % hors-ligne).
 *
 * Calcule de façon déterministe l'évolution hebdomadaire d'un compagnon à partir
 * de l'historique réel d'entraînement :
 * - Zéro régression : un stade acquis reste débloqué à vie.
 * - Zéro culpabilité : une semaine partielle donne +0,5 semaine d'XP ; une pause > 5 j
 *   met simplement le compagnon en repos calme (`REPOS`).
 * - Mode Shiny Chroma débloqué après 4 semaines consécutives d'objectif atteint.
 */
enum class EspeceCompagnon(
    val label: String,
    val element: String,
    val tagline: String,
    val couleurHex: Long,
    val assetApercu: String
) {
    PYROX("Pyrox", "Feu & Puissance", "Force, tonus et défis ardents", 0xFFF59E0B, "comp_pyrox_1.jpg"),
    VOLTIX("Voltix", "Foudre & Vélocité", "Cardio, vitesse et agilité", 0xFFA3E635, "comp_voltix_1.jpg"),
    TERROK("Terrok", "Cristal & Endurance", "Gainage, stabilité et constance", 0xFF34D399, "comp_terrok_1.jpg"),
    AQUALYS("Aqualys", "Eau & Harmonie", "Mobilité, souplesse et fluidité", 0xFF38BDF8, "comp_aqualys_1.jpg")
}

enum class AffiniteCompagnon(val label: String, val description: String) {
    FORCE("Force Solaire", "Pectoraux, épaules & bras dominants (30 j)"),
    VITESSE("Élan Cinétique", "Jambes & cardio dominants (30 j)"),
    GAINAGE("Socle Émeraude", "Dos & abdos dominants (30 j)"),
    HARMONIE("Harmonie Complète", "Mobilité & équilibre global (30 j)")
}

enum class HumeurCompagnon(val label: String) {
    RAYONNANT("Rayonnant"),
    EN_FORME("En forme"),
    REPOS("En repos")
}

data class StadeInfo(
    val niveau: Int,
    val nom: String,
    val palierSemaines: Double,
    val assetNom: String,
    val anneauxOrbitaux: Int,
    val description: String,
    val varianteVisuelle: Boolean = false
)

data class EtatCompagnon(
    val espece: EspeceCompagnon,
    val stade: StadeInfo,
    val prochainStade: StadeInfo?,
    val semainesXp: Double,
    val progressionVersSuivant: Float,
    val affinite: AffiniteCompagnon,
    val humeur: HumeurCompagnon,
    val chromatique: Boolean,
    val semainesConsecutives: Int,
    val couronneTribu: Boolean,
    val modeSobre: Boolean,
    val xpPoints: Int
)

object Compagnons {

    private const val JOUR_MS = 86_400_000L

    private val PALIERS = listOf(0.0, 1.0, 2.0, 4.0, 8.0, 12.0)

    private val CATALOGUE: Map<EspeceCompagnon, List<StadeInfo>> = mapOf(
        EspeceCompagnon.PYROX to listOf(
            StadeInfo(0, "Œuf Énergétique", PALIERS[0], "comp_oeuf_energie.jpg", 0, "Un œuf ancien qui s'illumine à chaque séance terminée."),
            StadeInfo(1, "Étinçoux", PALIERS[1], "comp_pyrox_1.jpg", 0, "Lionceau solaire curieux dont la flamme grandit avec ton élan."),
            StadeInfo(2, "Féliflam", PALIERS[2], "comp_pyrox_1.jpg", 1, "Ses appuis se renforcent et un anneau doré entoure sa foulée.", varianteVisuelle = true),
            StadeInfo(3, "Léotitan", PALIERS[3], "comp_pyrox_3.jpg", 0, "Guerrier à crinière ardente et armure de braise forgée par la régularité."),
            StadeInfo(4, "Solarius", PALIERS[4], "comp_pyrox_3.jpg", 2, "Maîtrise la double orbite thermique aux portes de la forme légendaire.", varianteVisuelle = true),
            StadeInfo(5, "Apex Solaire", PALIERS[5], "comp_pyrox_5.jpg", 1, "Gardien mythique couronné d'un halo solaire éternel.")
        ),
        EspeceCompagnon.VOLTIX to listOf(
            StadeInfo(0, "Œuf Énergétique", PALIERS[0], "comp_oeuf_energie.jpg", 0, "Des étincelles lime parcourent la coquille avant l'éclosion."),
            StadeInfo(1, "Zéphyrin", PALIERS[1], "comp_voltix_1.jpg", 0, "Renardeau électrique vif qui adore les séries dynamiques."),
            StadeInfo(2, "Véloce", PALIERS[2], "comp_voltix_2.jpg", 1, "Son champ statique trace une orbite cinétique lumineuse."),
            StadeInfo(3, "Fulgugriffe", PALIERS[3], "comp_voltix_3.jpg", 0, "Lynx-éclair athlétique aux gantelets de foudre et queue en éclair."),
            StadeInfo(4, "Stratos", PALIERS[4], "comp_voltix_3.jpg", 2, "Fend l'air grâce à un double flux électrique maîtrisé.", varianteVisuelle = true),
            StadeInfo(5, "Tempête Astrale", PALIERS[5], "comp_voltix_5.jpg", 1, "Griffon-renard supersonique aux ailes de foudre et double queue plasma.")
        ),
        EspeceCompagnon.TERROK to listOf(
            StadeInfo(0, "Œuf Énergétique", PALIERS[0], "comp_oeuf_energie.jpg", 0, "Un noyau cristallin bat paisiblement dans cet œuf taillé pour durer."),
            StadeInfo(1, "Galetou", PALIERS[1], "comp_terrok_1.jpg", 0, "Ourson de basalte calme dont la gemme s'éclaire à chaque effort."),
            StadeInfo(2, "Rocours", PALIERS[2], "comp_terrok_1.jpg", 1, "Ses cristaux dorsaux gagnent en éclat et stabilisent son aura.", varianteVisuelle = true),
            StadeInfo(3, "Bastion", PALIERS[3], "comp_terrok_3.jpg", 0, "Guerrier de basalte agile doté de brassards minéraux et d'épaules d'émeraude."),
            StadeInfo(4, "Monolithe", PALIERS[4], "comp_terrok_3.jpg", 2, "Son cœur d'émeraude vibre en harmonie après deux mois de constance.", varianteVisuelle = true),
            StadeInfo(5, "Colosse Émeraude", PALIERS[5], "comp_terrok_5.jpg", 1, "Titan protecteur bienveillant, emblème d'une assiduité exemplaire.")
        ),
        EspeceCompagnon.AQUALYS to listOf(
            StadeInfo(0, "Œuf Énergétique", PALIERS[0], "comp_oeuf_energie.jpg", 0, "Des perles nacrées flottent autour de cet œuf prêt à éclore."),
            StadeInfo(1, "Gouttelys", PALIERS[1], "comp_aqualys_1.jpg", 0, "Petit dragon-axolotl lumineux, doux et complice des entraînements en famille."),
            StadeInfo(2, "Ondinor", PALIERS[2], "comp_aqualys_1.jpg", 1, "Ses branchies irisées tracent des ondes calmes à chaque semaine complète.", varianteVisuelle = true),
            StadeInfo(3, "Dracozen", PALIERS[3], "comp_aqualys_5.jpg", 1, "Prend son envol aquatique entre maîtrise, souffle et reflets lagon.", varianteVisuelle = true),
            StadeInfo(4, "Léviathan Doux", PALIERS[4], "comp_aqualys_5.jpg", 2, "Équilibre parfait entre effort intense et récupération sereine.", varianteVisuelle = true),
            StadeInfo(5, "Dragon Céleste", PALIERS[5], "comp_aqualys_5.jpg", 1, "Dragon serpentin légendaire ceint d'un anneau d'eau cristalline.")
        )
    )

    fun tousLesAssets(): Set<String> =
        CATALOGUE.values.flatten().map { it.assetNom }.toSet()

    fun tousLesStades(espece: EspeceCompagnon): List<StadeInfo> =
        CATALOGUE.getValue(espece)

    fun stadePour(espece: EspeceCompagnon, niveau: Int): StadeInfo {
        val stades = tousLesStades(espece)
        return stades.getOrElse(niveau.coerceIn(0, stades.lastIndex)) { stades.first() }
    }

    fun cibleHebdoPour(profil: Profil): Int =
        if (profil.estJunior()) profil.joursParSemaine.coerceIn(1, 2)
        else profil.joursParSemaine.coerceAtLeast(1)

    fun calculer(
        profil: Profil,
        historique: List<SeanceFaite>,
        couronneTribu: Boolean = false,
        maintenantMillis: Long = System.currentTimeMillis()
    ): EtatCompagnon {
        val cibleHebdo = cibleHebdoPour(profil)
        val parSemaine: Map<Long, Int> = historique
            .groupBy { Dates.cleSemaineLundi(it.dateMillis) }
            .mapValues { (_, list) -> list.size }

        val semainesXp = parSemaine.values.sumOf { count ->
            when {
                count >= cibleHebdo -> 1.0
                count >= 1 -> 0.5
                else -> 0.0
            }
        }

        val stades = tousLesStades(profil.especeCompagnon)
        val stadeCalcule = stades.lastOrNull { semainesXp >= it.palierSemaines } ?: stades.first()
        val niveauEffectif = maxOf(stadeCalcule.niveau, profil.meilleurStadeCompagnon)
            .coerceIn(0, stades.lastIndex)
        val stadeActuel = stades[niveauEffectif]
        val prochain = stades.getOrNull(stadeActuel.niveau + 1)
        val progression = if (prochain == null) {
            1f
        } else {
            val plage = (prochain.palierSemaines - stadeActuel.palierSemaines).coerceAtLeast(0.5)
            ((semainesXp - stadeActuel.palierSemaines) / plage).toFloat().coerceIn(0f, 1f)
        }

        val cleSemaineActuelle = Dates.cleSemaineLundi(maintenantMillis)
        val consecutives = calculerSemainesConsecutives(parSemaine, cleSemaineActuelle, cibleHebdo)
        val chromatique = consecutives >= 4

        val affinite = calculerAffinite(historique, maintenantMillis)

        val nbSemaineCourante = parSemaine[cleSemaineActuelle] ?: 0
        val derniereDate = historique.maxOfOrNull { it.dateMillis }
        val humeur = when {
            nbSemaineCourante >= cibleHebdo -> HumeurCompagnon.RAYONNANT
            derniereDate != null && (maintenantMillis - derniereDate) > 5L * JOUR_MS -> HumeurCompagnon.REPOS
            historique.isEmpty() -> HumeurCompagnon.EN_FORME
            else -> HumeurCompagnon.EN_FORME
        }

        val xpPoints = (semainesXp * 500).toInt() + historique.size * 35 + (if (chromatique) 500 else 0)

        return EtatCompagnon(
            espece = profil.especeCompagnon,
            stade = stadeActuel,
            prochainStade = prochain,
            semainesXp = semainesXp,
            progressionVersSuivant = progression,
            affinite = affinite,
            humeur = humeur,
            chromatique = chromatique,
            semainesConsecutives = consecutives,
            couronneTribu = couronneTribu,
            modeSobre = profil.modeHoloSobriete,
            xpPoints = xpPoints
        )
    }

    private fun calculerSemainesConsecutives(
        parSemaine: Map<Long, Int>,
        cleSemaineActuelle: Long,
        cibleHebdo: Int
    ): Int {
        val couranteValidee = (parSemaine[cleSemaineActuelle] ?: 0) >= cibleHebdo
        var curseur = if (couranteValidee) cleSemaineActuelle else cleSemaineActuelle - 7L
        var streak = 0
        while ((parSemaine[curseur] ?: 0) >= cibleHebdo) {
            streak++
            curseur -= 7L
        }
        return streak
    }

    private fun calculerAffinite(
        historique: List<SeanceFaite>,
        maintenantMillis: Long
    ): AffiniteCompagnon {
        val debutFenetre = maintenantMillis - 30L * JOUR_MS
        val recent = historique.filter { it.dateMillis >= debutFenetre }
        if (recent.isEmpty()) return AffiniteCompagnon.HARMONIE

        var force = 0
        var vitesse = 0
        var gainage = 0
        var harmonie = 0

        recent.forEach { seance ->
            seance.series.forEach { serie ->
                when (Bibliotheque.parIdOuNull(serie.exerciceId)?.groupe) {
                    Groupe.PECTORAUX, Groupe.EPAULES, Groupe.BRAS -> force++
                    Groupe.JAMBES, Groupe.CARDIO -> vitesse++
                    Groupe.DOS, Groupe.ABDOS -> gainage++
                    Groupe.MOBILITE -> harmonie++
                    null -> {}
                }
            }
        }

        val maxScore = maxOf(force, vitesse, gainage, harmonie)
        if (maxScore == 0) return AffiniteCompagnon.HARMONIE

        val gagnants = listOf(
            AffiniteCompagnon.FORCE to force,
            AffiniteCompagnon.VITESSE to vitesse,
            AffiniteCompagnon.GAINAGE to gainage,
            AffiniteCompagnon.HARMONIE to harmonie
        ).filter { it.second == maxScore }

        return if (gagnants.size > 1) AffiniteCompagnon.HARMONIE else gagnants.first().first
    }

    fun vientDevoluer(
        profil: Profil,
        historiqueAvant: List<SeanceFaite>,
        nouvelleSeance: SeanceFaite,
        maintenantMillis: Long = nouvelleSeance.dateMillis
    ): Pair<StadeInfo, StadeInfo>? {
        val avant = calculer(profil, historiqueAvant, false, maintenantMillis).stade
        val apres = calculer(profil, listOf(nouvelleSeance) + historiqueAvant, false, maintenantMillis).stade
        return if (apres.niveau > avant.niveau) avant to apres else null
    }

    fun messageEncouragement(
        etat: EtatCompagnon,
        profil: Profil,
        enRepos: Boolean = false
    ): String {
        val prenom = profil.nomAffiche()
        if (enRepos) {
            return when {
                profil.estJunior() -> "Respire tranquille $prenom ! ${etat.stade.nom} garde ton énergie pour la série suivante."
                etat.chromatique -> "Souffle posé — ${etat.stade.nom} brille en mode Chroma ✨"
                else -> "Récupération calme — ${etat.stade.nom} veille sur ton tempo."
            }
        }
        return when (etat.humeur) {
            HumeurCompagnon.RAYONNANT -> if (profil.estJunior()) {
                "Semaine validée ! ${etat.stade.nom} rayonne grâce à toi, $prenom !"
            } else {
                "Objectif hebdo atteint — ${etat.stade.nom} est à pleine charge."
            }
            HumeurCompagnon.REPOS -> "En pause douce (Zzz) : aucune évolution perdue, reprends quand tu veux !"
            HumeurCompagnon.EN_FORME -> {
                val suivant = etat.prochainStade
                if (suivant != null) {
                    val resteSem = (suivant.palierSemaines - etat.semainesXp).coerceAtLeast(0.5)
                    val txtReste = if (resteSem % 1.0 == 0.0) "${resteSem.toInt()}" else "%.1f".format(resteSem).replace('.', ',')
                    "Encore $txtReste sem. avant « ${suivant.nom} » !"
                } else {
                    "Stade Légende maîtrisé — cap sur la constance Chroma ✨"
                }
            }
        }
    }
}
