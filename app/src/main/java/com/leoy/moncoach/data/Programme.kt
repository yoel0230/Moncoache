package com.leoy.moncoach.data

/** Générateur de programme selon objectif, niveau, équipement et jours/semaine. */
object Programme {

    private data class Schema(val seriesCompose: Int, val seriesIso: Int, val reps: Int, val repsLabel: String, val reposCompose: Int, val reposIso: Int)

    private fun schema(p: Profil): Schema {
        val base = when (p.objectif) {
            Objectif.FORCE -> Schema(5, 3, 5, "5 reps (fourchette 4-6)", 180, 90)
            Objectif.MASSE -> Schema(4, 3, 10, "8-12 reps", 90, 60)
            Objectif.PERTE -> Schema(3, 3, 13, "12-15 reps, circuit", 40, 30)
            Objectif.FORME -> Schema(3, 3, 10, "10 reps", 60, 45)
        }
        // Volume ajusté au niveau
        return when (p.niveau) {
            Niveau.DEBUTANT -> base.copy(seriesCompose = maxOf(2, base.seriesCompose - 1))
            Niveau.INTERMEDIAIRE -> base
            Niveau.AVANCE -> base.copy(seriesCompose = base.seriesCompose + 1, seriesIso = base.seriesIso + 1)
        }
    }

    /**
     * Plan d'un exercice : schéma de base, puis ajustement âge et charge suggérée
     * (v1.1, voir Conseils). v3.0 : un profil JUNIOR repasse par-dessus tout —
     * séries 2-3 max, reps 8-15, repos généreux (≥ 60 s), technique d'abord.
     */
    private fun plan(e: Exercice, s: Schema, p: Profil): ExercicePlan {
        // v3.1 : exercice À DURÉE — la « série » est un compte à rebours sur la
        // durée cible (Durees), pas un nombre de reps. Vélo : un seul bloc.
        if (e.aDuree) {
            val duree = Durees.dureeCibleSec(e, p) ?: 30
            var seriesDuree = if (e.besoin == Besoin.VELO_STATIONNAIRE) 1
                else if (e.compose) s.seriesCompose else s.seriesIso
            if (p.estJunior()) seriesDuree = seriesDuree.coerceIn(2, 3).let {
                if (e.besoin == Besoin.VELO_STATIONNAIRE) 1 else it
            }
            val reposDuree = maxOf(if (e.compose) s.reposCompose else s.reposIso, if (p.estJunior()) 60 else 0)
            return ExercicePlan(
                exerciceId = e.id,
                series = seriesDuree,
                repsCible = duree,
                repsLabel = if (e.intervalles) "Intervalles : 30 s vite / 60 s lent × ${Durees.cyclesIntervalles(p)}"
                    else "Tenir ${Durees.format(duree)}",
                reposSec = reposDuree,
                chargeSuggereeKg = null,
                dureeCibleSec = duree
            )
        }
        val aj = Conseils.ajustementAge(p.age)
        val seriesBase = if (e.compose) s.seriesCompose else s.seriesIso
        val delta = if (e.compose) aj.deltaSeriesCompose else aj.deltaSeriesIso
        var series = maxOf(1, seriesBase + delta)
        var reps = if (e.compose && aj.plafondRepsCompose != null && p.objectif != Objectif.FORCE) {
            minOf(s.reps, aj.plafondRepsCompose)
        } else s.reps
        var repos = (if (e.compose) s.reposCompose else s.reposIso) + aj.reposSupplementSec
        var label = if (reps != s.reps) "$reps reps (plafonnées selon l'âge)" else s.repsLabel
        if (p.estJunior()) {
            series = series.coerceIn(2, 3)
            reps = reps.coerceIn(8, 15)
            repos = maxOf(repos, 60)
            label = "$reps reps — technique d'abord"
        }
        return ExercicePlan(
            exerciceId = e.id,
            series = series,
            repsCible = reps,
            repsLabel = label,
            reposSec = repos,
            chargeSuggereeKg = Conseils.chargeSuggeree(e, p)
        )
    }

    /** Plan d'UN exercice pour ce profil (utilisé par les tests et les écrans de détail). */
    fun planPour(e: Exercice, p: Profil): ExercicePlan = plan(e, schema(p), p)

    /**
     * Choisit un exercice d'un groupe, de préférence composé, en évitant les doublons du jour.
     * L'équipement passé est celui du MODE de la séance (salle / sans matériel) ;
     * pour un junior, les exercices interdits (barre lourde) sont exclus d'office —
     * l'équivalent sûr du même groupe (remplacementId en tête de liste triée) prend la place.
     */
    private fun choisir(groupe: Groupe, p: Profil, equipement: Equipement, dejaPris: MutableSet<String>, composeDabord: Boolean = true, semaine: Int = 0): Exercice? {
        // v3.1 : disponibilité réelle du profil (équipements maison inclus).
        // v4.0 : filtres AVANT tout choix — exclusions de l'utilisateur et limites
        // déclarées (le filtre junior est déjà dans parGroupeDisponibles).
        val tous = Bibliotheque.parGroupeDisponibles(groupe, p, equipement)
            .filter { it.id !in dejaPris }
            .filter { it.id !in p.exercicesExclus }
            .filter { !Bibliotheque.heurteLimite(it, p.limites) }
        val composes = tous.filter { it.compose }
        val isolations = tous.filter { !it.compose }
        // v4.0 : les composés de base restent STABLES (on mesure la progression
        // dessus) ; les variantes d'ISOLATION tournent toutes les ~5 semaines,
        // de façon déterministe (graine = semaine + groupe + profil).
        val graine = (semaine / 5) + groupe.ordinal * 7 + p.id.hashCode()
        val isolationsTournees = if (isolations.size > 1) {
            val decalage = ((graine % isolations.size) + isolations.size) % isolations.size
            isolations.drop(decalage) + isolations.take(decalage)
        } else isolations
        val candidats = if (composeDabord) composes + isolationsTournees else isolationsTournees + composes
        val choix = candidats.firstOrNull() ?: return null
        dejaPris.add(choix.id)
        return choix
    }

    private fun jour(nom: String, p: Profil, equipement: Equipement, s: Schema, groupes: List<Groupe>, semaine: Int = 0): JourProgramme {
        val pris = mutableSetOf<String>()
        val exos = groupes.mapNotNull { g -> choisir(g, p, equipement, pris, semaine = semaine)?.let { plan(it, s, p) } }
        return JourProgramme(nom, exos)
    }

    /**
     * Programme hebdomadaire. Par défaut, avec l'équipement du profil ;
     * en passant [equipement] (mode « sans matériel » du jour = Equipement.CORPS),
     * on régénère le MÊME programme avec des équivalents poids du corps —
     * le programme « salle » du profil n'est pas modifié, il suffit de régénérer
     * sans l'argument pour le retrouver.
     */
    fun generer(p: Profil, equipement: Equipement = p.equipement, historique: List<SeanceFaite> = emptyList()): List<JourProgramme> {
        val s = schema(p)
        val semaine = Moteur.semainesDepuisDebut(p, historique)
        val brut = genererBrut(p, equipement, s, semaine)
        // v4.0 : le MOTEUR intelligent ajuste chaque exercice selon l'historique
        // réel (progression, ressenti, décharge) et joint son explication.
        if (historique.isEmpty()) return brut
        return brut.map { j ->
            j.copy(exercices = j.exercices.map { Moteur.appliquer(it, p, historique) })
        }
    }

    private fun genererBrut(p: Profil, equipement: Equipement, s: Schema, semaine: Int = 0): List<JourProgramme> {
        return when (p.joursParSemaine) {
            1 -> listOf(
                jour("Full Body", p, equipement, s, listOf(Groupe.JAMBES, Groupe.PECTORAUX, Groupe.DOS, Groupe.EPAULES, Groupe.BRAS, Groupe.ABDOS), semaine)
            )
            2 -> listOf(
                jour("Full Body A", p, equipement, s, listOf(Groupe.JAMBES, Groupe.PECTORAUX, Groupe.DOS, Groupe.BRAS, Groupe.ABDOS), semaine),
                jour("Full Body B", p, equipement, s, listOf(Groupe.DOS, Groupe.JAMBES, Groupe.EPAULES, Groupe.PECTORAUX, Groupe.ABDOS), semaine)
            )
            3 -> if (p.niveau == Niveau.DEBUTANT) listOf(
                jour("Full Body A", p, equipement, s, listOf(Groupe.JAMBES, Groupe.PECTORAUX, Groupe.DOS, Groupe.ABDOS), semaine),
                jour("Full Body B", p, equipement, s, listOf(Groupe.DOS, Groupe.JAMBES, Groupe.EPAULES, Groupe.BRAS), semaine),
                jour("Full Body C", p, equipement, s, listOf(Groupe.JAMBES, Groupe.PECTORAUX, Groupe.EPAULES, Groupe.ABDOS), semaine)
            ) else listOf(
                jour("Push (Poussée)", p, equipement, s, listOf(Groupe.PECTORAUX, Groupe.PECTORAUX, Groupe.EPAULES, Groupe.BRAS), semaine),
                jour("Pull (Tirage)", p, equipement, s, listOf(Groupe.DOS, Groupe.DOS, Groupe.EPAULES, Groupe.BRAS), semaine),
                jour("Legs (Jambes)", p, equipement, s, listOf(Groupe.JAMBES, Groupe.JAMBES, Groupe.JAMBES, Groupe.ABDOS), semaine)
            )
            4 -> listOf(
                jour("Haut du corps A", p, equipement, s, listOf(Groupe.PECTORAUX, Groupe.DOS, Groupe.EPAULES, Groupe.BRAS), semaine),
                jour("Bas du corps A", p, equipement, s, listOf(Groupe.JAMBES, Groupe.JAMBES, Groupe.JAMBES, Groupe.ABDOS), semaine),
                jour("Haut du corps B", p, equipement, s, listOf(Groupe.DOS, Groupe.PECTORAUX, Groupe.BRAS, Groupe.EPAULES), semaine),
                jour("Bas du corps B", p, equipement, s, listOf(Groupe.JAMBES, Groupe.JAMBES, Groupe.ABDOS, Groupe.JAMBES), semaine)
            )
            else -> listOf( // 5 jours
                jour("Push (Poussée)", p, equipement, s, listOf(Groupe.PECTORAUX, Groupe.PECTORAUX, Groupe.EPAULES, Groupe.BRAS), semaine),
                jour("Pull (Tirage)", p, equipement, s, listOf(Groupe.DOS, Groupe.DOS, Groupe.BRAS, Groupe.EPAULES), semaine),
                jour("Legs (Jambes)", p, equipement, s, listOf(Groupe.JAMBES, Groupe.JAMBES, Groupe.JAMBES, Groupe.ABDOS), semaine),
                jour("Haut du corps", p, equipement, s, listOf(Groupe.PECTORAUX, Groupe.DOS, Groupe.EPAULES, Groupe.BRAS), semaine),
                jour("Bas du corps", p, equipement, s, listOf(Groupe.JAMBES, Groupe.JAMBES, Groupe.ABDOS, Groupe.JAMBES), semaine)
            )
        }
    }

    /**
     * v3.1 — Échauffement vélo optionnel : proposé sur l'Accueil (carte
     * « Échauffement vélo ») quand le profil a un vélo stationnaire disponible
     * avec l'équipement du jour. Durée courte et fixe (5 min, 3 min junior),
     * indépendante de la durée d'endurance complète de l'exercice.
     */
    fun echauffementVelo(p: Profil, equipement: Equipement = p.equipement): ExercicePlan? {
        val velo = Bibliotheque.parId("velo-endurance")
        if (!velo.disponible(equipement, p)) return null
        if (p.estJunior() && !Bibliotheque.juniorSafe(velo)) return null
        val duree = if (p.estJunior()) 180 else 300
        return ExercicePlan(
            exerciceId = velo.id,
            series = 1,
            repsCible = duree,
            repsLabel = "Échauffement — pédale tranquillement",
            reposSec = 0,
            chargeSuggereeKg = null,
            dureeCibleSec = duree
        )
    }

    // ================= v4.0 : express, échauffement, retour au calme, séance logique =================

    /** Séance EXPRESS (~30 min) : on garde les composés, volume réduit de moitié, isolations réduites à la première. */
    fun versionExpress(jour: JourProgramme): JourProgramme {
        val composes = jour.exercices.filter { Bibliotheque.parId(it.exerciceId).compose }
        val premiereIso = jour.exercices.firstOrNull { !Bibliotheque.parId(it.exerciceId).compose }
        val gardes = (composes + listOfNotNull(premiereIso)).distinctBy { it.exerciceId }
        return jour.copy(
            nom = jour.nom + " — Express 30 min",
            exercices = gardes.map { it.copy(series = maxOf(1, (it.series + 1) / 2)) }
        )
    }

    private const val SUFFIXE_EXPRESS = " — Express 30 min"
    const val NOM_ROUTINE_MOBILITE = "Routine Mobilité 5 min"

    /** v6.0 : Routine mobilité 5 min pour les jours de repos (sans matériel, sans charge). */
    fun routineMobilite(p: Profil): JourProgramme {
        val ids = listOf("chat-vache", "mobilite-hanches", "mobilite-epaules", "etirement-ischios", "etirement-pectoraux")
            .filter { id ->
                val e = Bibliotheque.parId(id)
                (!p.estJunior() || Bibliotheque.juniorSafe(e)) && !Bibliotheque.heurteLimite(e, p.limites)
            }
        val exos = ids.map { id ->
            ExercicePlan(
                exerciceId = id,
                series = 1,
                repsCible = 45,
                repsLabel = "Tenir 0:45",
                reposSec = 15,
                chargeSuggereeKg = null,
                dureeCibleSec = 45,
                explication = "Mobilité douce pour garder ton élan sans fatiguer les muscles."
            )
        }
        return JourProgramme(NOM_ROUTINE_MOBILITE, exos)
    }

    /**
     * v4.3 / v6.0 — Retrouve un jour du [programme] à partir de son nom, y compris
     * Express, Routine Mobilité, ou les variantes Bio-Mentor (« · Express / Dense »).
     */
    fun jourParNom(programme: List<JourProgramme>, nom: String, profil: Profil? = null): JourProgramme? {
        programme.firstOrNull { it.nom == nom }?.let { return it }
        if (nom == NOM_ROUTINE_MOBILITE && profil != null) {
            return routineMobilite(profil)
        }
        if (nom.endsWith(SUFFIXE_EXPRESS)) {
            val base = nom.removeSuffix(SUFFIXE_EXPRESS)
            return programme.firstOrNull { it.nom == base }?.let { versionExpress(it) }
        }
        val baseBio = nom.substringBefore(" · Express ").substringBefore(" · Dense ")
        if (baseBio != nom) {
            return programme.firstOrNull { it.nom == baseBio }
        }
        return null
    }

    /**
     * Échauffement généré : 2-3 mouvements de mobilité + montée progressive
     * (40/60/80 % de la charge cible, séries NON comptées) avant le 1er composé.
     * Retourné en lignes prêtes à afficher dans le Coach et l'Accueil.
     */
    fun echauffement(jour: JourProgramme, p: Profil): List<String> {
        val lignes = mutableListOf<String>()
        val mob = Bibliotheque.mobilite().filter { !p.estJunior() || Bibliotheque.juniorSafe(it) }
        if (mob.isNotEmpty()) lignes.add("Mobilité : ${mob[0].nom} — 1 minute en douceur")
        if (mob.size > 2) lignes.add("Mobilité : ${mob[2].nom} — 1 minute en douceur")
        val premierCompose = jour.exercices.firstOrNull { Bibliotheque.parId(it.exerciceId).compose }
        if (premierCompose != null) {
            val e = Bibliotheque.parId(premierCompose.exerciceId)
            val charge = premierCompose.chargeSuggereeKg
            if (charge != null && charge > 0) {
                lignes.add("Montée progressive sur ${e.nom} : 5 reps à ${(charge * 0.4).toInt()} kg, 3 reps à ${(charge * 0.6).toInt()} kg, 2 reps à ${(charge * 0.8).toInt()} kg (non comptées)")
            } else {
                lignes.add("Montée progressive sur ${e.nom} : commence par quelques reps faciles, sans forcer")
            }
        }
        return lignes
    }

    /** Étirements de fin de séance : 2-3 mouvements ciblés sur les groupes du jour. */
    fun etirements(jour: JourProgramme): List<Exercice> {
        val groupesJour = jour.exercices.map { Bibliotheque.parId(it.exerciceId).groupe }.toSet()
        val parGroupe = mapOf(
            Groupe.JAMBES to "etirement-quadriceps", Groupe.DOS to "chat-vache",
            Groupe.PECTORAUX to "etirement-pectoraux", Groupe.EPAULES to "mobilite-epaules",
            Groupe.BRAS to "etirement-pectoraux", Groupe.ABDOS to "chat-vache",
            Groupe.CARDIO to "etirement-ischios", Groupe.MOBILITE to "mobilite-hanches"
        )
        val ids = groupesJour.mapNotNull { parGroupe[it] }.distinct().take(3)
        val res = ids.map { Bibliotheque.parId(it) }.toMutableList()
        if (res.size < 2) res.add(Bibliotheque.parId("etirement-ischios"))
        return res.distinctBy { it.id }.take(3)
    }

    /**
     * Prochaine séance LOGIQUE : si des séances ont été manquées, le programme ne
     * s'empile pas — on repart de la séance qui suit la dernière faite dans la
     * rotation (et non d'un rattrapage). Sans historique, on garde le calendrier.
     */
    fun indexJourSuggere(p: Profil, historique: List<SeanceFaite>): Int? {
        if (historique.isEmpty()) return indexJourAujourdhui(p)
        val programme = genererBrut(p, p.equipement, schema(p))
        if (programme.isEmpty()) return null
        val derniere = historique.maxByOrNull { it.dateMillis } ?: return indexJourAujourdhui(p)
        val nomNorm = derniere.nomJour
            .removeSuffix(SUFFIXE_EXPRESS)
            .substringBefore(" · Express ")
            .substringBefore(" · Dense ")
        if (nomNorm == NOM_ROUTINE_MOBILITE || nomNorm.startsWith("Séance libre", ignoreCase = true)) {
            return indexJourAujourdhui(p)
        }
        val idxDerniere = programme.indexOfFirst { it.nom == nomNorm }
        return if (idxDerniere >= 0) (idxDerniere + 1) % programme.size else (historique.size % programme.size)
    }

    /** Jour suggéré aujourd'hui : lun..ven mappés sur les jours du programme, repos la fin de semaine si 5 j max. */
    fun indexJourAujourdhui(p: Profil): Int? {
        val cal = java.util.Calendar.getInstance()
        val dow = cal.get(java.util.Calendar.DAY_OF_WEEK) // 1=dim .. 7=sam
        val lundi0 = (dow + 5) % 7 // 0=lundi .. 6=dimanche
        return if (lundi0 < p.joursParSemaine) lundi0 else null
    }
}
