package com.leoy.moncoach.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.leoy.moncoach.data.Autocollant
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Conseils
import com.leoy.moncoach.data.Durees
import com.leoy.moncoach.data.Exercice
import com.leoy.moncoach.data.ExercicePlan
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.SeanceEnCours
import com.leoy.moncoach.data.SerieFaite

/** État d'une séance en cours (coach guidé). */
class EtatSeance(jour: JourProgramme, val debutMillis: Long = System.currentTimeMillis()) {
    val nomJour: String = jour.nom
    // v4.3 : ids du plan d'origine, pour détecter les exercices remplacés (reprise de séance).
    private val idsInitiaux: List<String> = jour.exercices.map { it.exerciceId }
    val plans = mutableStateListOf<ExercicePlan>().apply { addAll(jour.exercices) }
    var indexExo by mutableStateOf(0)
    var indexSerie by mutableStateOf(0) // série en cours, 0-based
    val logs = mutableStateListOf<SerieFaite>()
    var reps by mutableStateOf(10)
    var poids by mutableStateOf(20.0)
    var reposRestant by mutableStateOf<Int?>(null)
    var reposTotal by mutableStateOf(60)
    var montreRemplacement by mutableStateOf(false)
    // v3.1 : temps passé sur chaque exercice (secondes du chrono), pour le résumé de fin.
    val dureesExo = mutableStateMapOf<String, Int>()
    // v4.0 : ressenti par exercice (« DUR » / « OK » / « FACILE »), saisi dans le
    // Coach, persisté dans la séance et relu par le Moteur à la séance suivante.
    val ressentis = mutableStateMapOf<String, String>()
    // v3.1 : collection d'autocollants du profil actif (junior/ado), injectée par MainActivity.
    var autocollants: Map<String, Autocollant> = emptyMap()
    // v3.1 : autocollant en cours de célébration (affiché dans le Coach, à fermer pour continuer).
    var celebration by mutableStateOf<Autocollant?>(null)
    var suiteApresCelebration: (() -> Unit)? = null
    // v4.1 : écran « Fin d'exercice » — index de l'exercice qui vient de se
    // terminer et dont on montre le bilan avant d'avancer. null = pas de bilan affiché.
    var finExerciceIndex by mutableStateOf<Int?>(null)
    // v6.0 : Superset actif (paire d'index A1 <-> A2 dans plans)
    var supersetPaire by mutableStateOf<Pair<Int, Int>?>(null)
    // v8.1 : horodatage figé dès l'entrée sur le bilan final (évite de gonfler la durée pendant les étirements)
    var finMillis by mutableStateOf<Long?>(null)
    // v8.1.0 : chronomètre d'exercice conservé sur l'état pour survivre aux relais Duo/Trio
    var chronoExoSec by mutableStateOf(0)
    var chronoExoCle by mutableStateOf("")

    val totalSeries: Int get() = plans.sumOf { it.series }
    val seriesFaites: Int get() = logs.size
    fun planActuel(): ExercicePlan = plans[indexExo]

    fun ajouterExercice(exo: Exercice, profil: Profil) {
        val duree = Durees.dureeCibleSec(exo, profil)
        val base = com.leoy.moncoach.data.Programme.planPour(exo, profil)
        plans.add(
            if (duree != null) base else base.copy(chargeSuggereeKg = Conseils.chargeSuggeree(exo, profil))
        )
    }

    /**
     * v7.0 : « Poste occupé » — permute l'exercice en cours avec l'exercice suivant
     * (lorsqu'aucune série de l'exercice courant n'a encore été faite) pour enchaîner
     * sans perdre le mouvement initial.
     */
    fun permuterAvecSuivant(): Boolean {
        if (indexSerie > 0 || indexExo + 1 >= plans.size) return false
        val courant = plans[indexExo]
        val suivant = plans[indexExo + 1]
        plans[indexExo] = suivant
        plans[indexExo + 1] = courant
        supersetPaire = null
        reps = suivant.repsCible
        poids = suivant.chargeSuggereeKg ?: 0.0
        reposTotal = suivant.reposSec
        return true
    }

    /** v4.3 : instantané sérialisable de l'état (voir [SeanceEnCours]). */
    fun instantane(maintenantMillis: Long = System.currentTimeMillis()): SeanceEnCours = SeanceEnCours(
        nomJour = nomJour,
        debutMillis = debutMillis,
        majMillis = maintenantMillis,
        indexExo = indexExo,
        indexSerie = indexSerie,
        logs = logs.toList(),
        dureesExo = dureesExo.toMap(),
        ressentis = ressentis.toMap(),
        remplacements = plans.mapIndexedNotNull { i, p ->
            if (i < idsInitiaux.size && p.exerciceId != idsInitiaux[i]) i to p.exerciceId else null
        }.toMap(),
        plansIds = plans.map { it.exerciceId }
    )

    companion object {
        /**
         * v4.3 — Reconstruit une séance à partir de son instantané. [jour] est le
         * jour régénéré par [Programme]. Retourne null si l'instantané n'est plus
         * cohérent avec le programme (exercice disparu, index hors bornes).
         */
        fun restaurer(
            jour: JourProgramme,
            snap: SeanceEnCours,
            profil: Profil,
            maintenantMillis: Long = System.currentTimeMillis()
        ): EtatSeance? {
            if (snap.indexExo < 0 || snap.indexExo > jour.exercices.size) return null
            if (snap.remplacements.any { (i, id) -> i !in jour.exercices.indices || Bibliotheque.exercices.none { it.id == id } }) return null
            val ecoule = (snap.majMillis - snap.debutMillis).coerceAtLeast(0L)
            val etat = EtatSeance(jour, debutMillis = maintenantMillis - ecoule)
            snap.remplacements.forEach { (i, id) ->
                etat.plans[i] = planRemplace(etat.plans[i], Bibliotheque.parId(id), profil)
            }
            etat.logs.addAll(snap.logs)
            etat.dureesExo.putAll(snap.dureesExo)
            etat.ressentis.putAll(snap.ressentis)
            etat.indexExo = snap.indexExo
            etat.indexSerie = snap.indexSerie
            if (etat.indexExo < etat.plans.size) {
                val plan = etat.planActuel()
                val derniere = etat.logs.lastOrNull { it.exerciceId == plan.exerciceId }
                etat.reps = derniere?.reps?.takeIf { plan.dureeCibleSec == null } ?: plan.repsCible
                etat.poids = derniere?.poidsKg ?: plan.chargeSuggereeKg ?: 0.0
                etat.reposTotal = plan.reposSec
            }
            return etat
        }
    }
}

/**
 * v6.0 — État d'une séance Duo (2 profils sur 1 téléphone, chacun gardant
 * ses propres charges, son minuteur de repos et ses autocollants isolés).
 */
class EtatSeanceDuo(
    val profilA: Profil,
    val etatA: EtatSeance,
    val profilB: Profil,
    val etatB: EtatSeance
) {
    var tourB by mutableStateOf(false)
    var aTermine by mutableStateOf(false)
    var bTermine by mutableStateOf(false)

    val profilCourant: Profil get() = if (tourB) profilB else profilA
    val etatCourant: EtatSeance get() = if (tourB) etatB else etatA
    val profilAutre: Profil get() = if (tourB) profilA else profilB
    val etatAutre: EtatSeance get() = if (tourB) etatA else etatB

    fun basculer() {
        if (tourB && !aTermine) tourB = false
        else if (!tourB && !bTermine) tourB = true
    }
}

/**
 * v7.1 — État d'une séance multi-profils en famille (Duo à 2 ou Trio à 3 sur 1 téléphone).
 * Chaque participant (parent + 1 ou 2 enfants) conserve strictement son programme adapté à son âge,
 * ses charges, son propre minuteur de repos en direct et ses autocollants isolés.
 */
class EtatSeanceGroupe(
    membres: List<Pair<Profil, EtatSeance>>
) {
    init {
        require(membres.size >= 2) { "Une séance de groupe requiert au moins 2 profils." }
    }

    val participants: List<Profil> = membres.map { it.first }
    val etats: List<EtatSeance> = membres.map { it.second }
    var indexActif by mutableStateOf(0)
    private val termines = mutableStateMapOf<String, Boolean>()

    val taille: Int get() = participants.size
    val estTrio: Boolean get() = participants.size >= 3
    val labelMode: String get() = when (participants.size) {
        2 -> "DUO"
        3 -> "TRIO"
        else -> "TRIBU"
    }

    val profilCourant: Profil get() = participants[indexActif]
    val etatCourant: EtatSeance get() = etats[indexActif]

    fun estTermine(profilId: String): Boolean = termines[profilId] == true
    fun tousTermines(): Boolean = participants.all { estTermine(it.id) }

    /** Prochain participant dans la ronde (ex. Papa -> Enfant 1 -> Enfant 2 -> Papa) non encore terminé. */
    fun prochainParticipant(): Pair<Int, Profil>? {
        for (decalage in 1 until participants.size) {
            val idx = (indexActif + decalage) % participants.size
            val p = participants[idx]
            if (!estTermine(p.id)) return idx to p
        }
        return null
    }

    fun choisirParticipant(index: Int) {
        if (index in participants.indices && !estTermine(participants[index].id)) {
            indexActif = index
        }
    }

    fun basculerSuivant() {
        prochainParticipant()?.let { (idx, _) -> indexActif = idx }
    }

    /** Marque [profilId] comme terminé et passe automatiquement le tour au suivant s'il en reste. */
    fun marquerTermine(profilId: String): Boolean {
        termines[profilId] = true
        if (tousTermines()) return true
        if (participants[indexActif].id == profilId) {
            basculerSuivant()
        }
        return false
    }
}

/**
 * Plan d'un exercice de remplacement (v3.1 : suit le mode durée / reps du remplaçant).
 */
internal fun planRemplace(plan: ExercicePlan, alt: com.leoy.moncoach.data.Exercice, profil: Profil): ExercicePlan {
    val dureeAlt = Durees.dureeCibleSec(alt, profil)
    val planBase = if (dureeAlt == null && plan.dureeCibleSec != null) {
        com.leoy.moncoach.data.Programme.planPour(alt, profil)
    } else null
    return plan.copy(
        exerciceId = alt.id,
        series = when {
            alt.besoin == com.leoy.moncoach.data.Besoin.VELO_STATIONNAIRE -> 1
            planBase != null -> planBase.series
            else -> plan.series
        },
        chargeSuggereeKg = planBase?.chargeSuggereeKg ?: Conseils.chargeSuggeree(alt, profil),
        dureeCibleSec = dureeAlt,
        repsCible = dureeAlt ?: planBase?.repsCible ?: plan.repsCible,
        repsLabel = when {
            dureeAlt == null -> planBase?.repsLabel ?: plan.repsLabel
            alt.intervalles -> "Intervalles : 30 s vite / 60 s lent"
            else -> "Tenir ${Durees.format(dureeAlt)}"
        },
        reposSec = planBase?.reposSec ?: plan.reposSec
    )
}
