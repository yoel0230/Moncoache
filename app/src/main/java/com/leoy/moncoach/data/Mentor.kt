package com.leoy.moncoach.data

import kotlin.math.roundToInt

enum class EnergieJour(val label: String, val multSeries: Double, val multCharge: Double, val deltaReposSec: Int) {
    FATIGUE("Fatigué", 0.75, 0.925, 30),
    NORMAL("Normal", 1.0, 1.0, 0),
    EN_FEU("En feu", 1.0, 1.0, -10)
}

data class CheckInJour(
    val energie: EnergieJour = EnergieJour.NORMAL,
    val dureeDispoMin: Int = 50,
    val geneZone: String? = null
) {
    fun isNeutre(): Boolean =
        energie == EnergieJour.NORMAL && dureeDispoMin in 40..60 && geneZone.isNullOrBlank()
}

data class TempoExercice(
    val excentriqueSec: Int,
    val pauseBasSec: Int,
    val concentriqueSec: Int,
    val pauseHautSec: Int,
    val souffle: String,
    val pepite: String
) {
    fun code(): String = "$excentriqueSec-$pauseBasSec-$concentriqueSec-$pauseHautSec"
}

data class RecordBattu(
    val exerciceId: String,
    val ancienKg: Double,
    val nouveauKg: Double,
    val estUnRM: Boolean
)

data class AlertePlateau(
    val exerciceId: String,
    val varianteSuggereeId: String,
    val message: String
)

data class BilanSeanceMentor(
    val titre: String,
    val messageMentor: String,
    val records: List<RecordBattu>,
    val plateaux: List<AlertePlateau>
)

/**
 * Cœur décisionnel du Coach-Mentor v5.0 (100 % Kotlin pur, déterministe et testable hors Android).
 */
object Mentor {

    private fun arrondir25(x: Double): Double = (x / 2.5).roundToInt() * 2.5

    fun styleEffectif(profil: Profil): StyleMentor =
        if (profil.estJunior()) StyleMentor.EXPLORATEUR else profil.styleMentor

    fun adapterSeance(
        jour: JourProgramme,
        checkIn: CheckInJour,
        profil: Profil,
        equipement: Equipement
    ): Pair<JourProgramme, String> {
        if (checkIn.isNeutre()) return jour to ""

        val zone = checkIn.geneZone?.takeIf { it.isNotBlank() }
        // Pré-remplir avec tous les exercices non remplacés pour éviter qu'un remplacement n'introduise un doublon.
        val pris = jour.exercices
            .filter { p -> zone == null || !Bibliotheque.heurteLimite(Bibliotheque.parId(p.exerciceId), setOf(zone)) }
            .map { it.exerciceId }
            .toMutableSet()
        var nbRemplaces = 0

        // 1. Remplacement temporaire si une gêne articulaire est signalée pour aujourd'hui.
        val plansZone = jour.exercices.map { plan ->
            val exo = Bibliotheque.parId(plan.exerciceId)
            if (zone != null && Bibliotheque.heurteLimite(exo, setOf(zone))) {
                val candidats = Bibliotheque.parGroupeDisponibles(exo.groupe, profil, equipement)
                    .filter { it.id != exo.id && it.id !in pris && it.id !in profil.exercicesExclus }
                    .filter { !Bibliotheque.heurteLimite(it, profil.limites + zone) }
                    .sortedByDescending { it.id == exo.remplacementId }
                val alt = candidats.firstOrNull()
                if (alt != null) {
                    pris.add(alt.id)
                    nbRemplaces++
                    val dureeAlt = Durees.dureeCibleSec(alt, profil)
                    val planBase = if (dureeAlt == null && plan.dureeCibleSec != null) {
                        Programme.planPour(alt, profil)
                    } else null
                    plan.copy(
                        exerciceId = alt.id,
                        series = when {
                            alt.besoin == Besoin.VELO_STATIONNAIRE -> 1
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
                        reposSec = planBase?.reposSec ?: plan.reposSec,
                        explication = "Protégé ($zone) : remplacé temporairement par ${alt.nom}."
                    )
                } else {
                    pris.add(exo.id)
                    plan
                }
            } else {
                pris.add(exo.id)
                plan
            }
        }

        // 2. Condensation si temps court (<= 35 min).
        val plansTemps = when {
            checkIn.dureeDispoMin <= 25 -> {
                val composes = plansZone.filter { Bibliotheque.parId(it.exerciceId).compose }
                val premiereIso = plansZone.firstOrNull { !Bibliotheque.parId(it.exerciceId).compose }
                (composes + listOfNotNull(premiereIso)).distinctBy { it.exerciceId }.ifEmpty { plansZone.take(3) }
            }
            checkIn.dureeDispoMin <= 35 -> {
                val composes = plansZone.filter { Bibliotheque.parId(it.exerciceId).compose }
                val isos = plansZone.filter { !Bibliotheque.parId(it.exerciceId).compose }
                (composes + isos).take(4)
            }
            else -> plansZone
        }

        // 3. Ajustement volume / intensité / repos selon l'énergie et la durée.
        val estCourt = checkIn.dureeDispoMin <= 35
        val plansFinal = plansTemps.map { plan ->
            val exo = Bibliotheque.parId(plan.exerciceId)
            val estVelo = exo.besoin == Besoin.VELO_STATIONNAIRE
            var series = plan.series
            var charge = plan.chargeSuggereeKg
            var repos = plan.reposSec

            if (checkIn.energie == EnergieJour.FATIGUE) {
                if (!estVelo && series > 2) series = maxOf(2, (series * checkIn.energie.multSeries).roundToInt())
                if (charge != null && charge > 0.0) {
                    charge = maxOf(2.5, arrondir25(charge * checkIn.energie.multCharge))
                }
                repos += checkIn.energie.deltaReposSec
            } else if (checkIn.energie == EnergieJour.EN_FEU && !profil.estJunior()) {
                repos = maxOf(30, repos + checkIn.energie.deltaReposSec)
            }

            if (estCourt && !estVelo) {
                val facteur = if (checkIn.dureeDispoMin <= 25) 0.65 else 0.75
                series = maxOf(2, (series * facteur).roundToInt())
                repos = maxOf(45, (repos * 0.8).roundToInt())
            }

            if (profil.estJunior()) {
                series = if (estVelo) 1 else series.coerceIn(2, 3)
                repos = maxOf(60, repos)
                val plafond = Conseils.chargeSuggeree(exo, profil)
                if (plafond != null && charge != null) charge = minOf(charge, plafond)
            }

            plan.copy(series = series, chargeSuggereeKg = charge, reposSec = repos)
        }

        val nomAdapte = when {
            checkIn.dureeDispoMin <= 25 -> "${jour.nom} · Express ${checkIn.dureeDispoMin} min"
            checkIn.dureeDispoMin <= 35 -> "${jour.nom} · Dense ${checkIn.dureeDispoMin} min"
            else -> jour.nom
        }

        val raisonParts = mutableListOf<String>()
        if (nbRemplaces > 0 && zone != null) {
            val s = if (nbRemplaces > 1) "s" else ""
            raisonParts.add("$nbRemplaces exercice$s adapté$s pour ménager ($zone)")
        }
        when (checkIn.energie) {
            EnergieJour.FATIGUE -> raisonParts.add("charge allégée de 7,5 %, repos +30 s pour préserver la technique")
            EnergieJour.EN_FEU -> raisonParts.add("rythme dynamique activé — garde une exécution propre")
            EnergieJour.NORMAL -> Unit
        }
        if (estCourt) {
            raisonParts.add("format compact ~${checkIn.dureeDispoMin} min axé sur les mouvements clés")
        }

        if (raisonParts.isEmpty()) return jour.copy(nom = nomAdapte, exercices = plansFinal) to ""
        val resume = raisonParts.joinToString(" · ")
        val message = when (styleEffectif(profil)) {
            StyleMentor.SCIENTIFIQUE -> "Adaptation bio-mécanique : $resume."
            StyleMentor.ENERGIQUE -> "Plan recalibré : $resume. On garde le focus !"
            StyleMentor.EXPLORATEUR -> "Mission adaptée : $resume. Technique propre avant tout !"
            StyleMentor.BIENVEILLANT -> "À ton écoute aujourd'hui : $resume."
        }

        return jour.copy(nom = nomAdapte, exercices = plansFinal) to message
    }

    fun tempoPour(exo: Exercice, objectif: Objectif): TempoExercice {
        if (exo.aDuree) {
            return TempoExercice(
                excentriqueSec = 0,
                pauseBasSec = 1,
                concentriqueSec = 0,
                pauseHautSec = 0,
                souffle = "Respiration nasale régulière et profonde — ne bloque jamais le souffle.",
                pepite = when (exo.id) {
                    "planche", "gainage-lateral" -> "Serre les fessiers et pousse les avant-bras dans le sol pour verrouiller le bassin."
                    "suspension-barre" -> "Abaisse les épaules loin des oreilles (dorsaux actifs) plutôt que de subir la gravité."
                    else -> "Reste relâché sur le haut du corps et conserve une cadence constante."
                }
            )
        }
        val exc = when (objectif) {
            Objectif.FORCE -> 2
            Objectif.MASSE -> 3
            Objectif.PERTE -> 2
            Objectif.FORME -> 2
        }
        val pauseBas = if (exo.compose) 1 else 0
        val conc = 1
        val souffle = when (exo.animationPattern) {
            AnimationPattern.SQUAT, AnimationPattern.LUNGE, AnimationPattern.HINGE ->
                "Inspire en descendant, bloque brièvement en bas (gainage) et expire fort à la montée."
            AnimationPattern.PUSH_HORIZONTAL, AnimationPattern.PUSH_VERTICAL, AnimationPattern.DIP ->
                "Inspire à la descente contrôlée, expire en poussant la charge."
            AnimationPattern.PULL_HORIZONTAL, AnimationPattern.PULL_VERTICAL, AnimationPattern.CURL ->
                "Expire en tirant/contractant, inspire sur la phase de retour lente."
            else ->
                "Expire sur l'effort principal, inspire pendant la phase de retour contrôlée."
        }
        val pepite = when (exo.animationPattern) {
            AnimationPattern.SQUAT -> "Visse tes pieds dans le sol et garde la poitrine fière pendant toute la descente."
            AnimationPattern.HINGE -> "Pousse les hanches vers un mur imaginaire derrière toi ; la charge frôle les jambes."
            AnimationPattern.PUSH_HORIZONTAL -> "Pense à « tordre » la barre ou ancrer les omoplates pour protéger l'avant de l'épaule."
            AnimationPattern.PUSH_VERTICAL -> "Contracte les fessiers et les abdos avant de pousser pour éviter de cambrer le bas du dos."
            AnimationPattern.PULL_HORIZONTAL, AnimationPattern.PULL_VERTICAL -> "Initie le mouvement en tirant avec les coudes vers les hanches, pas avec les mains."
            AnimationPattern.LUNGE -> "Garde le tibia avant presque vertical et pousse à travers tout le pied avant."
            AnimationPattern.CURL, AnimationPattern.EXTENSION_TRICEPS -> "Verrouille les coudes dans l'espace : seul l'avant-bras doit voyager."
            AnimationPattern.ELEVATION_LATERALE -> "Lève les mains vers les côtés comme si tu versais deux verres d'eau, sans hausser les trapèzes."
            AnimationPattern.CRUNCH, AnimationPattern.LEG_RAISE, AnimationPattern.BIRD_DOG -> "Plaque les lombaires sans à-coups : la lenteur double le travail profond."
            else -> "Maîtrise la descente sur $exc secondes : c'est là que se construit la force articulaire."
        }
        return TempoExercice(
            excentriqueSec = exc,
            pauseBasSec = pauseBas,
            concentriqueSec = conc,
            pauseHautSec = 0,
            souffle = souffle,
            pepite = pepite
        )
    }

    /** Décomposition gloutonne des disques à charger de chaque côté d'une barre olympique. */
    fun calculerDisquesParCote(chargeTotaleKg: Double, poidsBarreKg: Double = 20.0): List<Double> {
        if (chargeTotaleKg <= poidsBarreKg) return emptyList()
        var restantParCote = (chargeTotaleKg - poidsBarreKg) / 2.0
        val disquesDispos = listOf(20.0, 10.0, 5.0, 2.5, 1.25)
        val res = mutableListOf<Double>()
        for (d in disquesDispos) {
            while (restantParCote >= d - 0.01) {
                res.add(d)
                restantParCote -= d
            }
        }
        return res
    }

    /** Rampe d'échauffement 40 % / 60 % / 80 % arrondie au palier de 2,5 kg. */
    fun rampeEchauffement(chargeCibleKg: Double, estBarre: Boolean): List<Pair<Int, Double>> {
        if (chargeCibleKg <= 0.0) return emptyList()
        val plancher = if (estBarre && chargeCibleKg >= 25.0) 20.0 else 2.5
        val pourcentages = listOf(5 to 0.40, 3 to 0.60, 2 to 0.80)
        return pourcentages.map { (reps, pct) ->
            val brut = arrondir25(chargeCibleKg * pct)
            val charge = brut.coerceIn(plancher, maxOf(plancher, chargeCibleKg - 2.5))
            reps to charge
        }
    }

    fun citationRepos(exo: Exercice, style: StyleMentor): String {
        val pepite = tempoPour(exo, Objectif.MASSE).pepite
        return when (style) {
            StyleMentor.SCIENTIFIQUE -> "Récupération ATP : $pepite"
            StyleMentor.ENERGIQUE -> "Respire grand, recharge à 100 % : $pepite"
            StyleMentor.EXPLORATEUR -> "Super souffle ! Astuce de capitaine : $pepite"
            StyleMentor.BIENVEILLANT -> "Prends ton temps pour relâcher les épaules. $pepite"
        }
    }

    fun analyserFinSeance(
        faite: SeanceFaite,
        historiqueAvant: List<SeanceFaite>,
        profil: Profil
    ): BilanSeanceMentor {
        val records = mutableListOf<RecordBattu>()
        val plateaux = mutableListOf<AlertePlateau>()

        if (!profil.estJunior()) {
            val parExo = faite.series.groupBy { it.exerciceId }
            for ((exoId, series) in parExo) {
                val maxKgActuel = series.maxOfOrNull { it.poidsKg } ?: 0.0
                if (maxKgActuel <= 0.0) continue
                val maxUnRmActuel = series.maxOfOrNull { Moteur.unRM(it.poidsKg, it.reps) } ?: 0.0
                val seriesAvant = historiqueAvant.flatMap { it.series }.filter { it.exerciceId == exoId }
                if (seriesAvant.isEmpty()) continue

                val ancienMaxKg = seriesAvant.maxOf { it.poidsKg }
                val ancienMaxUnRm = seriesAvant.maxOf { Moteur.unRM(it.poidsKg, it.reps) }

                if (maxKgActuel > ancienMaxKg + 0.01) {
                    records.add(RecordBattu(exoId, ancienMaxKg, maxKgActuel, estUnRM = false))
                } else if (maxUnRmActuel > ancienMaxUnRm + 1.0) {
                    records.add(RecordBattu(exoId, ancienMaxUnRm, maxUnRmActuel, estUnRM = true))
                }

                // Détection de plateau sur les 3 dernières séances (2 précédentes + celle-ci)
                val deuxPrec = Moteur.deuxDernieresSeries(historiqueAvant, exoId)
                if (deuxPrec.size == 2) {
                    val v0 = series.sumOf { it.reps * it.poidsKg }
                    val v1 = deuxPrec[0].sumOf { it.reps * it.poidsKg }
                    val v2 = deuxPrec[1].sumOf { it.reps * it.poidsKg }
                    if (v0 > 0 && kotlin.math.abs(v0 - v1) < 0.01 && kotlin.math.abs(v1 - v2) < 0.01) {
                        val exo = Bibliotheque.parIdOuNull(exoId)
                        if (exo != null && exo.remplacementId != exo.id) {
                            val alt = Bibliotheque.parId(exo.remplacementId)
                            plateaux.add(
                                AlertePlateau(
                                    exerciceId = exoId,
                                    varianteSuggereeId = alt.id,
                                    message = "${exo.nom} stagne sur 3 séances : teste la variante « ${alt.nom} » ou un tempo plus lent (3-1-1-0)."
                                )
                            )
                        }
                    }
                }
            }
        }

        val volume = faite.volumeKg
        val style = styleEffectif(profil)
        val titre = when {
            profil.estJunior() -> "Mission accomplie, ${profil.nomAffiche()} !"
            records.isNotEmpty() -> "Séance record validée !"
            else -> "Séance terminée, bravo !"
        }
        val nbRec = records.size
        val sRec = if (nbRec > 1) "s" else ""
        val msg = when (style) {
            StyleMentor.EXPLORATEUR -> "Tu as bouclé ${faite.series.size} séries avec maîtrise. Ton niveau et ton album avancent !"
            StyleMentor.SCIENTIFIQUE -> when {
                records.isNotEmpty() -> "$nbRec record$sRec battu$sRec aujourd'hui pour ${volume.toInt()} kg de tonnage total. Récupère bien 48h."
                else -> "${faite.series.size} séries enregistrées (${volume.toInt()} kg). L'adaptation musculaire se construit pendant le sommeil."
            }
            StyleMentor.ENERGIQUE -> when {
                records.isNotEmpty() -> "BOOM ! $nbRec record$sRec tombé$sRec aujourd'hui. Continue sur cette lancée !"
                else -> "Solide travail : ${faite.series.size} séries dans la poche. Chaque séance te rapproche de ton sommet."
            }
            StyleMentor.BIENVEILLANT -> when {
                records.isNotEmpty() -> "Superbe progression : $nbRec record$sRec personnel$sRec aujourd'hui, tout en gardant le contrôle."
                else -> "Bravo pour ta régularité : ${faite.series.size} séries complétées. Prends 2 minutes pour calmer le rythme."
            }
        }
        return BilanSeanceMentor(titre = titre, messageMentor = msg, records = records, plateaux = plateaux)
    }

    /**
     * v7.0 : Boussole de Mésocycle (4 semaines) — donne un repère narratif clair à l'athlète.
     */
    fun etatCycle(
        profil: Profil,
        historique: List<SeanceFaite>,
        maintenantMillis: Long = System.currentTimeMillis()
    ): EtatCycleMentor {
        val idx = Moteur.semaineDansCycle(profil, historique, maintenantMillis)
        val decharge = Moteur.estSemaineDecharge(profil, historique, maintenantMillis)
        if (profil.estJunior()) {
            return EtatCycleMentor(
                semaineIndex = idx,
                phaseCourt = "Sem. ${idx + 1}/4 · Maîtrise",
                detail = "Cycle ludique : régularité, posture propre et nouvelles étoiles.",
                enDecharge = false
            )
        }
        if (decharge) {
            return EtatCycleMentor(
                semaineIndex = idx,
                phaseCourt = "Sem. ${idx + 1}/4 · Décharge",
                detail = "Surcompensation active : volume allégé pour réparer tendons et système nerveux.",
                enDecharge = true
            )
        }
        return when (idx) {
            0 -> EtatCycleMentor(0, "Sem. 1/4 · Acclimatation", "Construction de la base technique et du volume cible.", false)
            1 -> EtatCycleMentor(1, "Sem. 2/4 · Surcharge", "Progression régulière des répétitions dans ta fourchette.", false)
            else -> EtatCycleMentor(2, "Sem. 3/4 · Pic de cycle", "Semaine clé pour valider le haut de fourchette avant la décharge.", false)
        }
    }

    /**
     * v7.0 : Mémoire Épisodique Hors-Ligne — relie la séance actuelle aux débuts de l'athlète sur ce mouvement.
     */
    fun memoireEpisodique(
        exo: Exercice,
        profil: Profil,
        historique: List<SeanceFaite>
    ): String? {
        val seancesExo = historique.sortedBy { it.dateMillis }
            .filter { s -> s.series.any { it.exerciceId == exo.id } }
        if (seancesExo.size < 3) return null
        if (profil.estJunior()) {
            return "Mémoire Capitaine : déjà ${seancesExo.size} séances validées sur ce mouvement — ta maîtrise grandit !"
        }
        val premiere = seancesExo.first().series.filter { it.exerciceId == exo.id }
        val derniere = seancesExo.last().series.filter { it.exerciceId == exo.id }
        if (exo.aDuree) {
            val d0 = premiere.maxOfOrNull { it.reps } ?: return null
            val d1 = derniere.maxOfOrNull { it.reps } ?: return null
            if (d1 > d0) return "Mémoire Mentor : tu tenais ${Durees.format(d0)} à tes débuts, contre ${Durees.format(d1)} récemment."
            return null
        }
        val kg0 = premiere.maxOfOrNull { it.poidsKg } ?: 0.0
        val kg1 = derniere.maxOfOrNull { it.poidsKg } ?: 0.0
        if (kg0 > 0.0 && kg1 > kg0 + 0.1) {
            val gainPct = (((kg1 - kg0) / kg0) * 100.0).roundToInt()
            val s0 = if (kg0 % 1.0 == 0.0) kg0.toInt().toString() else "%.1f".format(java.util.Locale.FRENCH, kg0)
            val s1 = if (kg1 % 1.0 == 0.0) kg1.toInt().toString() else "%.1f".format(java.util.Locale.FRENCH, kg1)
            return "Mémoire Mentor : tu démarrais à $s0 kg sur cet exercice — aujourd'hui $s1 kg (+$gainPct %) est ta base."
        }
        val r0 = premiere.maxOfOrNull { it.reps } ?: 0
        val r1 = derniere.maxOfOrNull { it.reps } ?: 0
        return if (kg1 == 0.0 && r1 > r0) {
            "Mémoire Mentor : de $r0 reps à tes débuts jusqu'à $r1 reps récemment."
        } else null
    }

    /**
     * v7.0 : Ghost Pacer sur la dernière série d'un exercice (Adulte / Ado uniquement).
     * Calcule en temps réel ce que la combinaison (poidsSaisi, repsSaisies) débloque.
     */
    fun enjeuGhostPacer(
        exo: Exercice,
        plan: ExercicePlan,
        poidsSaisi: Double,
        repsSaisies: Int,
        seriesPrecedentesExo: List<SerieFaite>,
        profil: Profil,
        historique: List<SeanceFaite>
    ): EnjeuGhostPacer? {
        if (profil.estJunior() || exo.aDuree || repsSaisies <= 0) return null
        val fourchette = Moteur.fourchette(profil, exo.compose)
        val haut = plan.repsMax ?: fourchette.last
        val meilleur1RM = Moteur.meilleurUnRM(historique, exo.id)
        val unRmActuel = Moteur.unRM(poidsSaisi, repsSaisies)
        val toutesHautAvant = seriesPrecedentesExo.all { it.reps >= haut }

        if (poidsSaisi > 0.0 && meilleur1RM > 0.0 && unRmActuel > meilleur1RM + 0.5) {
            return EnjeuGhostPacer(
                message = "★ NOUVEAU RECORD 1RM en vue (${unRmActuel.roundToInt()} kg vs ${meilleur1RM.roundToInt()} kg) si tu valides cette série !",
                estRecordDirect = true,
                debloqueProgression = toutesHautAvant && repsSaisies >= haut
            )
        }
        if (toutesHautAvant && repsSaisies >= haut) {
            val gain = if (poidsSaisi > 0.0) "la hausse de charge" else "+1 rep cible"
            return EnjeuGhostPacer(
                message = "Cap Mentor atteint : valide $repsSaisies reps pour débloquer $gain à la prochaine séance !",
                estRecordDirect = false,
                debloqueProgression = true
            )
        }
        if (poidsSaisi > 0.0 && meilleur1RM > 0.0) {
            val repsPourRecord = ((meilleur1RM / poidsSaisi - 1.0) * 30.0).toInt() + 1
            if (repsPourRecord in (repsSaisies + 1)..(repsSaisies + 4)) {
                return EnjeuGhostPacer(
                    message = "Ghost Pacer : $haut reps = objectif haut · $repsPourRecord reps = Nouveau Record 1RM !",
                    estRecordDirect = false,
                    debloqueProgression = false
                )
            }
        }
        return if (toutesHautAvant && repsSaisies < haut) {
            EnjeuGhostPacer(
                message = "Ghost Pacer : vise $haut reps sur cette dernière série pour débloquer le palier supérieur.",
                estRecordDirect = false,
                debloqueProgression = false
            )
        } else null
    }

    /** v7.0 : Exercice correctif suggéré pour combler un déficit de tirage ou un groupe en retard. */
    fun suggestionCorrectiveTirage(profil: Profil, equipement: Equipement): Exercice? {
        val priorites = listOf("face-pull", "rowing-halteres", "rowing-barre", "tirage-vertical", "superman")
        val dispos = Bibliotheque.disponiblesPour(profil, equipement)
        return priorites.firstNotNullOfOrNull { id -> dispos.firstOrNull { it.id == id } }
            ?: dispos.firstOrNull { it.groupe == Groupe.DOS }
    }

    fun suggestionCorrectiveGroupe(groupe: Groupe, profil: Profil, equipement: Equipement): Exercice? =
        Bibliotheque.parGroupeDisponibles(groupe, profil, equipement)
            .firstOrNull { it.id !in profil.exercicesExclus && !Bibliotheque.heurteLimite(it, profil.limites) }

    /** v7.0 : Injecte 2 séries préventives dans la séance du jour si un Contrat Prévention est actif. */
    fun appliquerIntentionPrevention(
        jour: JourProgramme,
        exoPreventionId: String?,
        profil: Profil,
        equipement: Equipement,
        historique: List<SeanceFaite> = emptyList()
    ): JourProgramme {
        val id = exoPreventionId ?: return jour
        val exo = Bibliotheque.parIdOuNull(id) ?: return jour
        if (profil.estJunior() && !Bibliotheque.juniorSafe(exo)) return jour
        if (!exo.disponible(equipement, profil)) return jour
        if (jour.exercices.any { it.exerciceId == exo.id }) return jour
        val base = Programme.planPour(exo, profil)
        val adapte = if (historique.isEmpty()) base else Moteur.appliquer(base, profil, historique)
        val planPrev = adapte.copy(
            series = 2,
            explication = "Contrat Prévention : +2 séries ciblées programmées depuis ton bilan Progrès."
        )
        return jour.copy(exercices = jour.exercices + planPrev)
    }

    /** v7.0 : Finisher Coopératif Duo (durées équilibrées par tranche d'âge). */
    fun defiFinisherDuo(profilA: Profil, profilB: Profil): DefiFinisherDuo {
        val g = defiFinisherGroupe(listOf(profilA, profilB))
        val dA = g.participants.getOrNull(0)?.dureeSec ?: 45
        val dB = g.participants.getOrNull(1)?.dureeSec ?: 20
        return DefiFinisherDuo(
            titre = g.titre,
            exerciceId = g.exerciceId,
            dureeASec = dA,
            dureeBSec = dB,
            description = g.description
        )
    }

    /** v7.1 : Finisher Coopératif Duo ou Trio (ex. parent + 2 enfants, durées équitables par âge). */
    fun defiFinisherGroupe(membres: List<Profil>): DefiFinisherGroupe {
        fun dureeEquitable(p: Profil): Int = when (p.trancheAge()) {
            TrancheAge.JUNIOR -> 20
            TrancheAge.ADO -> 30
            TrancheAge.ADULTE -> 45
        }
        val participants = membres.map { ParticipantFinisher(it, dureeEquitable(it)) }
        val bonus = (membres.size - 1).coerceAtLeast(1)
        val etiquettes = participants.joinToString(", ") { "${it.profil.nomAffiche()} (${it.dureeSec} s)" }
        val modeNom = if (membres.size >= 3) "Trio" else "Duo"
        return DefiFinisherGroupe(
            titre = "Finisher Synchro $modeNom · Gainage",
            exerciceId = "planche",
            participants = participants,
            bonusUnite = bonus,
            description = "$etiquettes partent en même temps pour débloquer +$bonus Bonus d'Unité pour la Quête de la Tribu !"
        )
    }

    /**
     * v6.0 : Prédiction RÉACTIVE en fin d'exercice à partir des séries que l'athlète
     * vient juste de valider et du ressenti sélectionné à l'instant.
     */
    fun predireProchaineSeance(
        exo: Exercice,
        seriesFaites: List<SerieFaite>,
        ressentiActuel: String?,
        profil: Profil,
        historiqueAvant: List<SeanceFaite>,
        maintenantMillis: Long = System.currentTimeMillis()
    ): Moteur.Cible {
        if (seriesFaites.isEmpty()) {
            return Moteur.cible(exo, profil, historiqueAvant, maintenantMillis)
        }
        val simulee = SeanceFaite(
            dateMillis = maintenantMillis,
            nomJour = "Séance actuelle",
            dureeSec = 600,
            series = seriesFaites,
            ressentis = if (ressentiActuel != null) mapOf(exo.id to ressentiActuel) else emptyMap()
        )
        return Moteur.cible(exo, profil, listOf(simulee) + historiqueAvant, maintenantMillis)
    }
}
