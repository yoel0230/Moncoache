package com.leoy.moncoach.data

data class ContributionMusculaire(val groupe: Groupe, val facteur: Double)

data class EquilibrePostural(
    val seriesPoussee: Double,
    val seriesTirage: Double,
    val ratio: Double?,
    val statut: String,
    val conseil: String
)

/**
 * Modèle anatomique v5.0 (100 % Kotlin pur) :
 * - Contributions primaires (1.0) et secondaires (0.35–0.5) par exercice.
 * - Fraîcheur musculaire par groupe sur une fenêtre de récupération de 72 h.
 * - Équilibre postural Poussée vs Tirage sur 30 jours.
 */
object Anatomie {

    val GROUPES_ANATOMIQUES = listOf(
        Groupe.PECTORAUX,
        Groupe.DOS,
        Groupe.EPAULES,
        Groupe.BRAS,
        Groupe.ABDOS,
        Groupe.JAMBES
    )

    fun contributions(exo: Exercice): List<ContributionMusculaire> {
        val res = mutableListOf(ContributionMusculaire(exo.groupe, 1.0))
        when (exo.animationPattern) {
            AnimationPattern.PUSH_HORIZONTAL -> {
                if (exo.groupe != Groupe.BRAS) res.add(ContributionMusculaire(Groupe.BRAS, 0.5))
                if (exo.groupe != Groupe.EPAULES) res.add(ContributionMusculaire(Groupe.EPAULES, 0.5))
            }
            AnimationPattern.PUSH_VERTICAL -> {
                if (exo.groupe != Groupe.BRAS) res.add(ContributionMusculaire(Groupe.BRAS, 0.5))
            }
            AnimationPattern.DIP -> {
                if (exo.groupe != Groupe.BRAS) res.add(ContributionMusculaire(Groupe.BRAS, 0.6))
                if (exo.groupe != Groupe.EPAULES) res.add(ContributionMusculaire(Groupe.EPAULES, 0.4))
            }
            AnimationPattern.PULL_HORIZONTAL, AnimationPattern.PULL_VERTICAL -> {
                if (exo.groupe != Groupe.BRAS) res.add(ContributionMusculaire(Groupe.BRAS, 0.5))
                if (exo.groupe != Groupe.EPAULES) res.add(ContributionMusculaire(Groupe.EPAULES, 0.35))
            }
            AnimationPattern.SQUAT, AnimationPattern.HINGE, AnimationPattern.LUNGE -> {
                if (exo.groupe != Groupe.ABDOS) res.add(ContributionMusculaire(Groupe.ABDOS, 0.35))
                if (exo.groupe != Groupe.DOS && exo.animationPattern == AnimationPattern.HINGE) {
                    res.add(ContributionMusculaire(Groupe.DOS, 0.4))
                }
            }
            else -> Unit
        }
        return res
    }

    /**
     * Fraîcheur musculaire estimée (0..100 %) selon les séances des 72 dernières heures.
     * 100 % = totalement frais / prêt ; < 85 % = en récupération active.
     */
    fun fraicheurParGroupe(
        hist: List<SeanceFaite>,
        maintenantMillis: Long = System.currentTimeMillis()
    ): Map<Groupe, Int> {
        val fenetreMs = 72L * 3_600_000L
        val fatigue = GROUPES_ANATOMIQUES.associateWith { 0.0 }.toMutableMap()

        for (seance in hist) {
            val ageMs = maintenantMillis - seance.dateMillis
            if (ageMs !in 0..fenetreMs) continue
            val decroissance = (1.0 - ageMs.toDouble() / fenetreMs).coerceIn(0.0, 1.0)
            for (serie in seance.series) {
                val exo = Bibliotheque.parIdOuNull(serie.exerciceId) ?: continue
                val facteurCompose = if (exo.compose) 1.15 else 0.85
                for (c in contributions(exo)) {
                    if (c.groupe in fatigue) {
                        val impact = 8.0 * c.facteur * facteurCompose * decroissance
                        fatigue[c.groupe] = (fatigue[c.groupe] ?: 0.0) + impact
                    }
                }
            }
        }
        return fatigue.mapValues { (_, f) -> (100.0 - f).toInt().coerceIn(15, 100) }
    }

    /** Volume effectif sur les 7 derniers jours (séries primaires + secondaires pondérées). */
    fun volumeEffectifSemaine(
        hist: List<SeanceFaite>,
        maintenantMillis: Long = System.currentTimeMillis()
    ): Map<Groupe, Double> {
        val debut = maintenantMillis - 7L * 86_400_000L
        val vol = GROUPES_ANATOMIQUES.associateWith { 0.0 }.toMutableMap()
        for (seance in hist) {
            if (seance.dateMillis < debut) continue
            for (serie in seance.series) {
                val exo = Bibliotheque.parIdOuNull(serie.exerciceId) ?: continue
                for (c in contributions(exo)) {
                    if (c.groupe in vol) {
                        vol[c.groupe] = (vol[c.groupe] ?: 0.0) + c.facteur
                    }
                }
            }
        }
        return vol
    }

    /** Ratio Tirage / Poussée sur les 30 derniers jours pour prévenir les déséquilibres d'épaules. */
    fun equilibrePostural(
        hist: List<SeanceFaite>,
        maintenantMillis: Long = System.currentTimeMillis()
    ): EquilibrePostural {
        val debut = maintenantMillis - 30L * 86_400_000L
        var poussee = 0.0
        var tirage = 0.0

        for (seance in hist) {
            if (seance.dateMillis < debut) continue
            for (serie in seance.series) {
                val exo = Bibliotheque.parIdOuNull(serie.exerciceId) ?: continue
                when (exo.animationPattern) {
                    AnimationPattern.PUSH_HORIZONTAL,
                    AnimationPattern.PUSH_VERTICAL,
                    AnimationPattern.FLY,
                    AnimationPattern.DIP -> poussee += 1.0
                    AnimationPattern.PULL_HORIZONTAL,
                    AnimationPattern.PULL_VERTICAL -> tirage += 1.0
                    else -> Unit
                }
            }
        }

        if (poussee == 0.0 && tirage == 0.0) {
            return EquilibrePostural(
                seriesPoussee = 0.0,
                seriesTirage = 0.0,
                ratio = null,
                statut = "Neutre",
                conseil = "Commence ton cycle : le mentor suivra l'équilibre entre tes poussées et tes tirages."
            )
        }
        if (poussee == 0.0) {
            return EquilibrePostural(
                seriesPoussee = 0.0,
                seriesTirage = tirage,
                ratio = null,
                statut = "Tirage dominant",
                conseil = "Pense à équilibrer avec des exercices de poussée (pompes, développé)."
            )
        }
        val ratio = tirage / poussee
        return when {
            ratio < 0.85 -> EquilibrePostural(
                seriesPoussee = poussee,
                seriesTirage = tirage,
                ratio = ratio,
                statut = "Déficit de tirage",
                conseil = "Tu pousses plus que tu ne tires : ajoute 2-3 séries de Face Pull ou Rowing pour protéger tes épaules."
            )
            ratio > 1.4 -> EquilibrePostural(
                seriesPoussee = poussee,
                seriesTirage = tirage,
                ratio = ratio,
                statut = "Dos solide",
                conseil = "Excellent volume de tirage : tes épaules sont bien stabilisées."
            )
            else -> EquilibrePostural(
                seriesPoussee = poussee,
                seriesTirage = tirage,
                ratio = ratio,
                statut = "Équilibré",
                conseil = "Ratio Tirage / Poussée idéal (${"%.2f".format(ratio)}) : posture protégée."
            )
        }
    }
}
