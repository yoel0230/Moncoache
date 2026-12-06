package com.leoy.moncoach.data

import kotlin.math.roundToInt

/**
 * Suggestions personnalisées (v1.1) — règles affichées aussi dans l'écran Profil
 * (« Comment ton programme est calculé »).
 *
 * 1) SÉRIES DE BASE selon objectif + niveau (voir Programme.schema).
 *
 * 2) AJUSTEMENT ÂGE (appliqué par-dessus la base) :
 *    - moins de 18 ans : -1 série (accent technique, charges légères)
 *    - 18-39 ans : base, aucun ajustement
 *    - 40-49 ans : volume inchangé, repos +15 s
 *    - 50-59 ans : -1 série sur les exercices composés, repos +30 s
 *    - 60 ans et plus : -2 séries sur les composés, -1 série sur l'isolation,
 *      repos +45 s, et reps plafonnées à 8 sur les composés (sauf objectif Force, déjà bas)
 *    Le nombre de séries ne descend jamais sous 1.
 *
 * 3) CHARGE DE DÉPART SUGGÉRÉE selon poids corporel (PC) + niveau :
 *    pourcentage du PC selon le patron de mouvement (repères débutant) :
 *    squat 40 %, développé couché / poussée horizontale 30 %, soulevé de terre (hinge) 50 %,
 *    rowing / tirage horizontal 30 %, tirage vertical 35 %, développé épaules 20 %,
 *    fentes 20 %, écarté 15 %, dips assistés 20 %, isolation (curl, triceps, élévations) 5-8 % par main.
 *    Multiplicateur de niveau : débutant ×1,0 — intermédiaire ×1,5 — avancé ×2,0.
 *    Arrondi au palier de 2,5 kg, minimum 2,5 kg pour un exercice avec charge.
 *    Exercices au poids du corps : aucune charge suggérée (null), on joue sur les reps.
 *
 * 4) TRANCHES D'ÂGE v3.0 (l'âge DU PROFIL pilote tout — jamais celui d'un autre profil) :
 *    - JUNIOR (< 14 ans) : les composés lourds à la barre sont exclus du programme
 *      (Exercice.juniorInterdit) ; séries 2-3 max, reps 8-15, repos généreux (≥ 60 s) ;
 *      charge suggérée : poids du corps, ou haltère léger plafonné à 10 % du PC
 *      (arrondi vers le bas au palier de 2,5 kg) — JAMAIS de barre. Supervision adulte.
 *    - ADO (14-17 ans) : barre autorisée, mais coefficients de charge réduits à ×0,6
 *      des repères adultes et -1 série (règle < 18 ans ci-dessus) ; accent technique.
 *    - ADULTE (18 ans et +) : règles 1 à 3 ci-dessus, sans réduction.
 */
object Conseils {

    data class AjustementAge(
        val deltaSeriesCompose: Int,
        val deltaSeriesIso: Int,
        val reposSupplementSec: Int,
        val plafondRepsCompose: Int?,
        val noteTechnique: Boolean
    )

    fun ajustementAge(age: Int?): AjustementAge = when {
        age == null -> AjustementAge(0, 0, 0, null, false) // profil non complété : base
        age < 18 -> AjustementAge(-1, -1, 0, null, true)
        age < 40 -> AjustementAge(0, 0, 0, null, false)
        age < 50 -> AjustementAge(0, 0, 15, null, false)
        age < 60 -> AjustementAge(-1, 0, 30, null, false)
        else -> AjustementAge(-2, -1, 45, 8, false)
    }

    /** Pourcentage du poids corporel (débutant) selon le patron de mouvement. */
    private fun pourcentagePC(e: Exercice): Double = when (e.animationPattern) {
        AnimationPattern.SQUAT -> 0.40
        AnimationPattern.PUSH_HORIZONTAL -> 0.30
        AnimationPattern.HINGE -> 0.50
        AnimationPattern.PULL_HORIZONTAL -> 0.30
        AnimationPattern.PULL_VERTICAL -> 0.35
        AnimationPattern.PUSH_VERTICAL -> 0.20
        AnimationPattern.LUNGE -> 0.20
        AnimationPattern.FLY -> 0.15
        AnimationPattern.DIP -> 0.20
        AnimationPattern.CURL -> 0.08
        AnimationPattern.EXTENSION_TRICEPS -> 0.08
        AnimationPattern.ELEVATION_LATERALE -> 0.05
        else -> if (e.compose) 0.25 else 0.06
    }

    private fun multiplicateurNiveau(n: Niveau): Double = when (n) {
        Niveau.DEBUTANT -> 1.0
        Niveau.INTERMEDIAIRE -> 1.5
        Niveau.AVANCE -> 2.0
    }

    /** Plafond de charge junior : 10 % du poids corporel (par haltère), jamais de barre. */
    const val PLAFOND_JUNIOR_FRACTION_PC = 0.10

    /**
     * Charge de départ suggérée (kg), multiple de 2,5.
     * Retourne null pour les exercices au poids du corps (ou si le poids corporel est inconnu).
     * JUNIOR : null hors haltères légers ; haltères plafonnés à 10 % du PC (arrondi vers le bas).
     * ADO : repères adultes × 0,6.
     */
    fun chargeSuggeree(e: Exercice, p: Profil): Double? {
        if (e.besoin == Besoin.CORPS) return null
        // v3.1 : vélo = pas de charge ; barre fixe = poids du corps (on ne suggère
        // jamais de lest pour une traction — la progression se fait aux répétitions).
        if (e.besoin == Besoin.VELO_STATIONNAIRE || e.besoin == Besoin.BARRE_FIXE) return null
        val pc = p.poidsKg ?: return null
        when (p.trancheAge()) {
            TrancheAge.JUNIOR -> {
                // Jamais de barre ni de machine pour un junior : seuls les haltères,
                // légers (≤ 10 % du PC), ont une charge chiffrée. Le reste = poids du corps
                // ou charge réglée par l'adulte présent (voir chargeLabel).
                if (e.besoin != Besoin.HALTERES || e.juniorInterdit) return null
                val plafond = pc * PLAFOND_JUNIOR_FRACTION_PC
                val brut = minOf(pc * pourcentagePC(e) * multiplicateurNiveau(p.niveau), plafond)
                val arrondiBas = kotlin.math.floor(brut / 2.5) * 2.5
                return maxOf(2.5, arrondiBas)
            }
            TrancheAge.ADO -> {
                val brut = pc * pourcentagePC(e) * multiplicateurNiveau(p.niveau) * 0.6
                return maxOf(2.5, (brut / 2.5).roundToInt() * 2.5)
            }
            TrancheAge.ADULTE -> {
                val brut = pc * pourcentagePC(e) * multiplicateurNiveau(p.niveau)
                return maxOf(2.5, (brut / 2.5).roundToInt() * 2.5)
            }
        }
    }

    /** Libellé prêt à afficher : « 45 kg », « Poids du corps », mentions junior… */
    fun chargeLabel(e: Exercice, p: Profil): String {
        val c = chargeSuggeree(e, p)
        if (c == null) {
            // Junior sur machine (tirage vertical…) : la charge existe mais c'est
            // l'adulte présent qui la règle au plus léger — jamais un chiffre de l'app.
            if (p.estJunior() && e.besoin == Besoin.SALLE) return "Léger — réglé par un adulte"
            return "Poids du corps"
        }
        val base = if (c % 1.0 == 0.0) "${c.toInt()} kg" else "$c kg"
        return if (p.estJunior()) "$base (léger)" else base
    }
}
