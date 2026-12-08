package com.leoy.moncoach.data

import kotlin.math.roundToInt

/**
 * v4.0 — MOTEUR DE PROGRAMMES INTELLIGENT.
 *
 * Fonctions pures et déterministes, pilotées par l'HISTORIQUE réel du profil
 * (séries faites + ressentis saisis dans le Coach). Aucune donnée distante.
 *
 * Règles :
 * 1) DOUBLE PROGRESSION par exercice, dans la fourchette de reps de l'objectif :
 *    - toutes les séries de la dernière séance >= haut de fourchette
 *      -> charge +2,5 kg (haut du corps) / +5 kg (bas du corps), JAMAIS plus
 *      de +10 % d'une séance à l'autre ; au poids du corps -> +1 rep cible ;
 *    - bas de fourchette manqué 1 fois -> on maintient ;
 *    - manqué 2 fois de suite -> charge -7,5 % (ou -1 rep au poids du corps).
 * 2) 1RM estimé par la formule d'Epley depuis les séries RÉELLES ; la charge de
 *    travail dérive des performances. Le % du poids du corps (Conseils) ne sert
 *    QUE pour un exercice jamais pratiqué.
 * 3) AUTORÉGULATION : ressenti de la dernière séance — « FACILE » -> petit bonus
 *    (+2,5 kg / +1 rep), « DUR » -> -5 % et -1 série. En cas de conflit, le
 *    ressenti NÉGATIF prime toujours (on ne charge jamais après un « trop dur »).
 * 4) PÉRIODISATION : cycles de 4 semaines depuis Profil.debutCycleMillis
 *    (ou la première séance connue) : semaines 1-3 progression, semaine 4
 *    DÉCHARGE (volume x0,6, charges x0,9). Décharge ANTICIPÉE si >= 2 exercices
 *    en double échec, ou >= 2 séances manquées la semaine précédente.
 * 5) SÉCURITÉ D'ABORD : le résultat repasse par les gardes existantes — plafond
 *    Junior (jamais de charge au-delà du plafond Conseils junior), ADO prudent,
 *    ajustements d'âge de Conseils pour les séries/repos de base.
 */
object Moteur {

    const val RESSENTI_DUR = "DUR"
    const val RESSENTI_OK = "OK"
    const val RESSENTI_FACILE = "FACILE"

    /** Fourchette de reps cible selon l'objectif (bas, haut). Toujours 8-15 pour Junior (< 14 ans). */
    fun fourchette(p: Profil, compose: Boolean): IntRange =
        if (p.estJunior()) 8..15
        else when (p.objectif) {
            Objectif.FORCE -> 4..6
            Objectif.MASSE -> 8..12
            Objectif.PERTE -> 12..15
            Objectif.FORME -> 8..12
        }

    /** 1RM estimé (Epley) : charge x (1 + reps/30). 0 si pas de charge. */
    fun unRM(chargeKg: Double, reps: Int): Double =
        if (chargeKg <= 0.0 || reps <= 0) 0.0 else chargeKg * (1.0 + reps / 30.0)

    /** Meilleur 1RM estimé d'un exercice dans tout l'historique. */
    fun meilleurUnRM(hist: List<SeanceFaite>, exerciceId: String): Double =
        hist.flatMap { it.series }.filter { it.exerciceId == exerciceId }
            .maxOfOrNull { unRM(it.poidsKg, it.reps) } ?: 0.0

    /** Séries de la séance la plus récente contenant cet exercice (vide si jamais pratiqué). */
    fun dernieresSeries(hist: List<SeanceFaite>, exerciceId: String): List<SerieFaite> =
        dernieresSeriesTriees(hist.sortedByDescending { it.dateMillis }, exerciceId)

    private fun dernieresSeriesTriees(histTrie: List<SeanceFaite>, exerciceId: String): List<SerieFaite> {
        for (s in histTrie) {
            val dedans = s.series.filter { it.exerciceId == exerciceId }
            if (dedans.isNotEmpty()) return dedans
        }
        return emptyList()
    }

    /** Les deux dernières séances contenant l'exercice (pour le double échec et la reprise post-décharge). */
    fun deuxDernieresSeries(hist: List<SeanceFaite>, exerciceId: String): List<List<SerieFaite>> =
        deuxDernieresSeriesTriees(hist.sortedByDescending { it.dateMillis }, exerciceId)

    private fun deuxDernieresSeriesTriees(histTrie: List<SeanceFaite>, exerciceId: String): List<List<SerieFaite>> {
        val res = mutableListOf<List<SerieFaite>>()
        for (s in histTrie) {
            val dedans = s.series.filter { it.exerciceId == exerciceId }
            if (dedans.isNotEmpty()) { res.add(dedans); if (res.size == 2) break }
        }
        return res
    }

    /** Les deux dernières paires `(séance, séries de l'exercice)` pour analyser la semaine de décharge précédente. */
    private fun deuxDernieresSeancesAvecSeriesTriees(
        histTrie: List<SeanceFaite>,
        exerciceId: String
    ): List<Pair<SeanceFaite, List<SerieFaite>>> {
        val res = mutableListOf<Pair<SeanceFaite, List<SerieFaite>>>()
        for (s in histTrie) {
            val dedans = s.series.filter { it.exerciceId == exerciceId }
            if (dedans.isNotEmpty()) { res.add(s to dedans); if (res.size == 2) break }
        }
        return res
    }

    fun dernierRessenti(hist: List<SeanceFaite>, exerciceId: String): String? =
        dernierRessentiTrie(hist.sortedByDescending { it.dateMillis }, exerciceId)

    private fun dernierRessentiTrie(histTrie: List<SeanceFaite>, exerciceId: String): String? {
        for (s in histTrie) s.ressentis[exerciceId]?.let { return it }
        return null
    }

    private fun arrondir25(x: Double): Double = (x / 2.5).roundToInt() * 2.5

    /** Bas du corps = jambes ou patterns squat/charnière/fentes : paliers de +5 kg. */
    private fun estBasDuCorps(e: Exercice): Boolean =
        e.groupe == Groupe.JAMBES || e.animationPattern in setOf(
            AnimationPattern.SQUAT, AnimationPattern.HINGE, AnimationPattern.LUNGE
        )

    /** Nombre de semaines écoulées depuis le début du cycle (ou première séance) ; 0 si aucun historique. */
    fun semainesDepuisDebut(p: Profil, hist: List<SeanceFaite>, maintenantMillis: Long = System.currentTimeMillis()): Int {
        val debut = when {
            p.debutCycleMillis > 0 -> p.debutCycleMillis
            hist.isNotEmpty() -> hist.minOf { it.dateMillis }
            else -> return 0
        }
        return ((maintenantMillis - debut) / (7L * 86_400_000L)).toInt().coerceAtLeast(0)
    }

    /** Semaine dans le cycle de 4 semaines (0..3) ; 3 = décharge. */
    fun semaineDansCycle(p: Profil, hist: List<SeanceFaite>, maintenantMillis: Long = System.currentTimeMillis()): Int =
        semainesDepuisDebut(p, hist, maintenantMillis) % 4

    /** Nombre d'exercices en double échec (bas de fourchette manqué 2 fois de suite). */
    fun nbDoublesEchecs(p: Profil, hist: List<SeanceFaite>): Int {
        if (hist.isEmpty()) return 0
        val histTrie = hist.sortedByDescending { it.dateMillis }
        return nbDoublesEchecsTries(p, histTrie)
    }

    private fun nbDoublesEchecsTries(p: Profil, histTrie: List<SeanceFaite>): Int {
        if (histTrie.isEmpty()) return 0
        val ids = histTrie.flatMap { it.series }.map { it.exerciceId }.distinct()
        return ids.count { id ->
            val e = Bibliotheque.parIdOuNull(id) ?: return@count false
            if (e.aDuree) return@count false
            val f = fourchette(p, e.compose)
            val deux = deuxDernieresSeriesTriees(histTrie, id)
            deux.size == 2 && deux.all { series -> series.all { it.reps < f.first } }
        }
    }

    /** Séances manquées la semaine précédente (attendues - faites, borné à >= 0). */
    fun seancesManqueesSemainePrecedente(p: Profil, hist: List<SeanceFaite>, maintenantMillis: Long = System.currentTimeMillis()): Int {
        val jourMs = 86_400_000L
        val debutSemainePrecedente = maintenantMillis - 7 * jourMs
        val faites = hist.count { it.dateMillis in debutSemainePrecedente..maintenantMillis }
        return maxOf(0, p.joursParSemaine - faites)
    }

    /**
     * Rupture de rythme : aucune séance dans les 7 derniers jours alors que
     * le profil a déjà un historique -> reprise en douceur (décharge anticipée),
     * quelle que soit la durée de la pause (>= 7 j).
     */
    fun ruptureDeRythme(hist: List<SeanceFaite>, maintenantMillis: Long = System.currentTimeMillis()): Boolean {
        if (hist.isEmpty()) return false
        val jourMs = 86_400_000L
        return hist.none { it.dateMillis >= maintenantMillis - 7L * jourMs }
    }

    fun estSemaineDecharge(p: Profil, hist: List<SeanceFaite>, maintenantMillis: Long = System.currentTimeMillis()): Boolean {
        val histTrie = hist.sortedByDescending { it.dateMillis }
        return estSemaineDechargeTrie(p, histTrie, maintenantMillis)
    }

    private fun estSemaineDechargeTrie(p: Profil, histTrie: List<SeanceFaite>, maintenantMillis: Long): Boolean =
        semaineDansCycle(p, histTrie, maintenantMillis) == 3 ||
            nbDoublesEchecsTries(p, histTrie) >= 2 ||
            ruptureDeRythme(histTrie, maintenantMillis)

    /** Cible complète d'un exercice pour la prochaine séance, AVEC son explication. */
    data class Cible(
        val series: Int, val repsCible: Int, val repsMax: Int?,
        val chargeKg: Double?, val reposSec: Int, val explication: String
    )

    fun cible(e: Exercice, p: Profil, hist: List<SeanceFaite>, maintenantMillis: Long = System.currentTimeMillis()): Cible {
        val base = Programme.planPour(e, p) // séries/repos/charge de départ + gardes âge et junior
        val histTrie = hist.sortedByDescending { it.dateMillis }
        val enDecharge = estSemaineDechargeTrie(p, histTrie, maintenantMillis)
        val deuxAvecSeance = deuxDernieresSeancesAvecSeriesTriees(histTrie, e.id)
        val dernieres = deuxAvecSeance.firstOrNull()?.second ?: emptyList()
        if (e.aDuree) {
            if (dernieres.isEmpty()) {
                return Cible(base.series, base.repsCible, null, null, base.reposSec,
                    if (histTrie.isEmpty()) "Première fois : durée prudente." else "Durée cible selon ton niveau.")
            }
            if (e.intervalles) {
                return Cible(base.series, base.repsCible, null, null, base.reposSec,
                    "Intervalles guidés : garde le rythme sur chaque phase rapide.")
            }
            val estVelo = e.besoin == Besoin.VELO_STATIONNAIRE
            val pas = when {
                estVelo -> 60
                p.trancheAge() != TrancheAge.ADULTE -> 5
                else -> 10
            }
            val minDuree = if (estVelo) 180 else 15
            val maxDuree = when {
                estVelo && p.estJunior() -> 360
                estVelo -> 1800
                p.estJunior() -> 45
                else -> 180
            }
            val derniereDuree = dernieres.maxOf { it.reps }.coerceAtLeast(minDuree)
            var seriesDuree = base.series
            var dureeCible = derniereDuree
            var explicationDuree: String
            val ressenti = dernierRessentiTrie(histTrie, e.id)
            val toutesTenues = dernieres.all { it.reps >= base.repsCible }
            when {
                ressenti == RESSENTI_DUR -> {
                    dureeCible = maxOf(minDuree, derniereDuree - pas)
                    if (!estVelo && seriesDuree > 1) seriesDuree -= 1
                    explicationDuree = "C'était trop dur la dernière fois : durée ajustée à ${Durees.format(dureeCible)}."
                }
                toutesTenues || ressenti == RESSENTI_FACILE -> {
                    dureeCible = minOf(maxDuree, maxOf(base.repsCible, derniereDuree) + pas)
                    val delta = dureeCible - derniereDuree
                    explicationDuree = if (delta > 0) "+$delta s : tu as tenu ${Durees.format(derniereDuree)} la dernière fois."
                    else "Durée maintenue au palier optimal (${Durees.format(dureeCible)})."
                }
                else -> {
                    dureeCible = maxOf(minDuree, base.repsCible)
                    explicationDuree = "On vise ${Durees.format(dureeCible)} proprement avant d'allonger."
                }
            }
            if (enDecharge) {
                seriesDuree = maxOf(1, (seriesDuree * 0.6).roundToInt())
                dureeCible = maxOf(minDuree, ((dureeCible * 0.85) / 5.0).roundToInt() * 5)
                explicationDuree = "Semaine de décharge : durée allégée pour récupérer. ($explicationDuree)"
            }
            if (p.estJunior()) {
                seriesDuree = if (estVelo) 1 else seriesDuree.coerceIn(2, 3)
                dureeCible = minOf(dureeCible, maxDuree)
            }
            return Cible(seriesDuree, dureeCible, null, null, base.reposSec, explicationDuree)
        }
        val f = fourchette(p, e.compose)
        if (dernieres.isEmpty()) {
            return Cible(base.series, base.repsCible, f.last, base.chargeSuggereeKg, base.reposSec,
                "Première fois : charge de départ prudente, on apprend le mouvement.")
        }
        val derniereSeanceExo = deuxAvecSeance.first().first
        val chargeReelle = dernieres.maxOf { it.poidsKg }
        val auPoidsDuCorps = chargeReelle <= 0.0 && base.chargeSuggereeKg == null
        var charge: Double? = if (auPoidsDuCorps) null else maxOf(chargeReelle, 0.0)
        var reps = f.first + (f.last - f.first) / 2 // milieu de fourchette par défaut
        var series = base.series
        var explication: String
        val deux = deuxAvecSeance.map { it.second }
        val reprisePostDecharge = !enDecharge &&
            semaineDansCycle(p, histTrie, derniereSeanceExo.dateMillis) == 3 &&
            deuxAvecSeance.size >= 2
        val picAvantDecharge = if (reprisePostDecharge) deux[1].maxOf { it.poidsKg } else 0.0
        val toutesEnHaut = dernieres.all { it.reps >= f.last }
        val toutesEnBas = dernieres.all { it.reps < f.first }
        val doubleEchec = toutesEnBas && deux.size == 2 && deux[1].all { it.reps < f.first }
        if (reprisePostDecharge && charge != null && picAvantDecharge > chargeReelle) {
            charge = picAvantDecharge
            reps = f.first
            explication = "Fin de décharge : reprise sur ton pic précédent (${fmt(picAvantDecharge)} kg)."
        } else {
            when {
                doubleEchec -> {
                    if (charge != null && charge > 0) {
                        charge = maxOf(2.5, arrondir25(charge * 0.925))
                        explication = "Deux fois sous la cible : on baisse un peu (${fmt(charge)} kg) pour repartir proprement."
                    } else {
                        reps = maxOf(1, f.first - 1)
                        explication = "Deux fois sous la cible : on vise $reps reps pour repartir proprement."
                    }
                }
                toutesEnHaut -> {
                    if (charge != null && charge > 0) {
                        val pas = if (estBasDuCorps(e)) 5.0 else 2.5
                        val plafond = charge * 1.10 // JAMAIS plus de +10 %
                        // Arrondi vers le BAS au palier de 2,5 : un arrondi au plus
                        // proche pourrait dépasser le plafond de +10 %.
                        val proposee = kotlin.math.floor(minOf(charge + pas, plafond) / 2.5) * 2.5
                        when {
                            proposee > charge -> {
                                charge = proposee
                                explication = "+${fmt(charge - chargeReelle)} kg : tu as fait ${dernieres.size}×${f.last} la dernière fois."
                                reps = f.first
                            }
                            dernieres.all { it.reps >= f.last + 2 } -> {
                                charge = arrondir25(charge + pas)
                                explication = "+${fmt(charge - chargeReelle)} kg mérités après ${dernieres.size}×${dernieres.minOf { it.reps }} reps."
                                reps = f.first
                            }
                            else -> {
                                reps = (dernieres.maxOf { it.reps } + 1).coerceAtMost(f.last + 2)
                                explication = "+1 rep ($reps visées à ${fmt(charge)} kg) avant le prochain palier."
                            }
                        }
                    } else {
                        reps = f.last + 1
                        explication = "+1 rep : tu as atteint le haut de la fourchette (${f.last} reps) la dernière fois."
                    }
                }
                toutesEnBas -> {
                    explication = "On garde la même charge : la cible (${f.first}-${f.last} reps) n'est pas encore atteinte."
                    reps = f.first
                }
                else -> {
                    explication = "Même charge : vise le haut de la fourchette (${f.last} reps) cette fois."
                    reps = minOf(f.last, (dernieres.maxOf { it.reps } + 1))
                }
            }
        }
        // ---- Autorégulation : le ressenti prime, surtout en négatif ----
        when (dernierRessentiTrie(histTrie, e.id)) {
            RESSENTI_DUR -> {
                if (!doubleEchec && charge != null && charge > 0) {
                    val baseDur = if (picAvantDecharge > chargeReelle) picAvantDecharge else if (chargeReelle > 0.0) chargeReelle else charge
                    charge = maxOf(2.5, arrondir25(baseDur * 0.95))
                } else if (toutesEnHaut) {
                    reps = f.first
                }
                series = maxOf(1, series - 1)
                explication = "C'était trop dur la dernière fois : charge -5 % et une série de moins."
            }
            RESSENTI_FACILE -> {
                if (!doubleEchec && !toutesEnBas) {
                    if (charge != null && charge > 0) {
                        val baseFacile = maxOf(chargeReelle, charge)
                        val plafond = baseFacile * 1.10
                        val cibleBrute = minOf((charge ?: 0.0) + 2.5, if (plafond > 0) plafond else (charge ?: 0.0) + 2.5)
                        charge = maxOf(charge ?: 0.0, arrondir25(cibleBrute))
                        explication = "C'était trop facile la dernière fois : on ajoute un peu de charge."
                    } else {
                        reps += 1
                        explication = "C'était trop facile la dernière fois : +1 rep cible."
                    }
                }
            }
        }
        // ---- Décharge ----
        if (enDecharge) {
            series = maxOf(1, (series * 0.6).roundToInt())
            if (charge != null && charge > 0) charge = arrondir25(charge * 0.9)
            explication = "Semaine de décharge : volume réduit pour récupérer et mieux repartir. ($explication)"
        }
        // ---- Garde JUNIOR : jamais au-delà du plafond Conseils, reps 8..15, pas d'augmentation forcée ----
        if (p.estJunior()) {
            val plafondJunior = Conseils.chargeSuggeree(e, p)
            val chargeAvantJunior = charge
            charge = when {
                plafondJunior == null -> null
                charge == null -> plafondJunior
                else -> minOf(charge, plafondJunior)
            }
            if (chargeAvantJunior != null && charge != null && charge < chargeAvantJunior && explication.startsWith("+")) {
                explication = "Mode Junior : charge plafonnée à ${fmt(charge)} kg pour privilégier la technique."
            }
            reps = reps.coerceIn(8, 15)
            series = series.coerceIn(2, 3)
        }
        return Cible(series, reps, f.last, charge, base.reposSec, explication)
    }

    /** Applique le moteur à un plan de base : séries/reps/charge/explication remplacés par la cible. */
    fun appliquer(plan: ExercicePlan, p: Profil, hist: List<SeanceFaite>, maintenantMillis: Long = System.currentTimeMillis()): ExercicePlan {
        val e = Bibliotheque.parId(plan.exerciceId)
        val c = cible(e, p, hist, maintenantMillis)
        return plan.copy(
            series = c.series,
            repsCible = c.repsCible,
            repsMax = c.repsMax,
            dureeCibleSec = if (e.aDuree) c.repsCible else plan.dureeCibleSec,
            repsLabel = when {
                e.aDuree -> if (e.intervalles) plan.repsLabel else "Tenir ${Durees.format(c.repsCible)}"
                p.estJunior() -> "${c.repsCible} reps — technique d'abord"
                else -> "${c.repsCible} reps (fourchette ${fourchette(p, e.compose).first}-${fourchette(p, e.compose).last})"
            },
            chargeSuggereeKg = c.chargeKg,
            explication = c.explication
        )
    }

    /** Message coach principal du jour (Accueil) : la première explication « notable » du jour, sinon la décharge, sinon un encouragement. */
    fun messageCoach(jour: JourProgramme, p: Profil, hist: List<SeanceFaite>, maintenantMillis: Long = System.currentTimeMillis()): String {
        if (hist.isEmpty()) return "Première séance : on découvre les mouvements, technique d'abord."
        if (estSemaineDecharge(p, hist, maintenantMillis)) return "Semaine de décharge : on récupère pour mieux progresser ensuite."
        val notable = jour.exercices.firstOrNull { it.explication.contains("+") || it.explication.contains("baisse") || it.explication.contains("trop") }
        if (notable != null) {
            val e = Bibliotheque.parId(notable.exerciceId)
            return "Aujourd'hui : ${notable.explication} (${e.nom})"
        }
        return "Aujourd'hui : vise le haut de tes fourchettes de reps, c'est comme ça qu'on progresse."
    }

    /** Plages de séries hebdomadaires par groupe visées selon l'objectif (Étape 4 — documentées). */
    fun cibleSeriesParGroupe(p: Profil): IntRange = when (p.objectif) {
        Objectif.MASSE -> 10..16
        Objectif.FORCE -> 8..12
        Objectif.PERTE -> 8..12
        Objectif.FORME -> 6..10
    }

    private fun fmt(x: Double): String = if (x % 1.0 == 0.0) x.toInt().toString() else x.toString()
}
