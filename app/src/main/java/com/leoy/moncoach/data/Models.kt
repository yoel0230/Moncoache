package com.leoy.moncoach.data

enum class Objectif(val label: String) {
    FORCE("Force"), MASSE("Prise de masse"), PERTE("Perte de poids"), FORME("Remise en forme")
}

enum class Niveau(val label: String) {
    DEBUTANT("Débutant"), INTERMEDIAIRE("Intermédiaire"), AVANCE("Avancé")
}

enum class Equipement(val label: String) {
    SALLE("Salle complète"), HALTERES("Haltères seulement"), CORPS("Poids du corps")
}

enum class Groupe(val label: String) {
    PECTORAUX("Pectoraux"), DOS("Dos"), JAMBES("Jambes"), EPAULES("Épaules"), BRAS("Bras"), ABDOS("Abdos"),
    CARDIO("Cardio"), // v3.1 : vélo stationnaire
    MOBILITE("Mobilité") // v4.0 : mobilité / étirements (schémas, pas de GIF)
}

/**
 * Catégorie d'équipement minimale requise par un exercice.
 * v3.1 : VELO_STATIONNAIRE et BARRE_FIXE sont des équipements « en plus » —
 * inclus dans une salle complète, ou cochés par l'utilisateur comme
 * équipements à la maison dans son profil (voir Exercice.disponible).
 */
enum class Besoin { CORPS, HALTERES, SALLE, VELO_STATIONNAIRE, BARRE_FIXE }

/** Patron de mouvement animé (personnage bâton) associé à chaque exercice. */
enum class AnimationPattern(val label: String) {
    SQUAT("Squat"), HINGE("Soulevé / charnière de hanche"), PUSH_HORIZONTAL("Poussée horizontale"),
    PUSH_VERTICAL("Poussée verticale"), PULL_HORIZONTAL("Tirage horizontal"), PULL_VERTICAL("Tirage vertical"),
    LUNGE("Fentes"), CURL("Curl biceps"), EXTENSION_TRICEPS("Extension triceps"),
    ELEVATION_LATERALE("Élévation latérale"), FLY("Écarté"), DIP("Dips"),
    CRUNCH("Crunch"), PLANCHE("Planche"), LEG_RAISE("Relevé de jambes"),
    TWIST("Rotation du buste"), SUPERMAN("Superman"), MOLLETS("Mollets"),
    VELO("Vélo stationnaire"), ETIREMENT("Étirement / mobilité"),
    // v4.2.3 : patrons dédiés pour les deux schémas dont l'étiquette héritée
    // était FAUSSE (jumping jacks affichait « Mollets », bird-dog « Superman »).
    BIRD_DOG("Bird-dog"), JUMPING_JACK("Saut écarté")
}

data class Exercice(
    val id: String,
    val nom: String,
    val groupe: Groupe,
    val besoin: Besoin,
    val compose: Boolean, // gros mouvement composé vs isolation
    val animationPattern: AnimationPattern,
    val instructions: List<String>,
    val remplacementId: String,
    /**
     * v3.0 — interdit au programme JUNIOR (< 14 ans) : composé lourd à la barre
     * (squat barre, développé couché barre, rowing barre, développé militaire barre,
     * soulevé type barre au front / curl barre) ou machine lourde (presse à jambes).
     * Ces exercices sont remplacés, pour un profil junior, par un équivalent sûr
     * du même groupe musculaire (voir Bibliotheque.juniorSafe et Programme).
     */
    val juniorInterdit: Boolean = false,
    /**
     * v3.1 : exercice À DURÉE (planche, suspension, vélo…) — dans le Coach, ce n'est
     * pas un chrono libre mais un compte à rebours sur la durée cible de la série
     * (voir Durees.dureeCibleSec). [intervalles] = séance fractionnée guidée par le
     * minuteur (phases effort / récupération, vélo intervalles).
     */
    val aDuree: Boolean = false,
    val intervalles: Boolean = false,
    // v4.0 : false = pas de GIF réel téléchargé pour cet exercice, l'UI affiche
    // le schéma animé (AnimationExercice) avec un badge « Schéma » explicite.
    val gifReel: Boolean = true
) {
    /**
     * Vrai GIF animé de l'exercice (v2.0), téléchargé depuis le dépôt
     * hasaneyldrm/exercises-dataset (médias © Gym visual) et embarqué dans les assets.
     * Convention : exercices/<id>.gif — un test unitaire vérifie que le fichier existe pour les 38 exercices.
     */
    val gifAsset: String get() = "exercices/$id.gif"

    /** Filtrage strict : l'exercice est utilisable avec l'équipement choisi. */
    fun compatible(e: Equipement): Boolean = when (e) {
        Equipement.CORPS -> besoin == Besoin.CORPS
        Equipement.HALTERES -> besoin == Besoin.CORPS || besoin == Besoin.HALTERES
        Equipement.SALLE -> true
    }

    /**
     * v3.1 — Disponibilité réelle pour UN profil, selon l'équipement de base de la
     * séance ([base] = équipement effectif du mode du jour : CORPS en mode
     * « sans matériel ») et les équipements « en plus » cochés dans le profil :
     * - base SALLE (salle complète) : tout est disponible, vélo et barre fixe inclus.
     * - sinon, vélo stationnaire / barre fixe ne sont disponibles que si l'utilisateur
     *   les a cochés comme équipements À LA MAISON — ils restent donc utilisables
     *   même un jour « sans matériel », contrairement au reste du matériel de salle.
     */
    fun disponible(base: Equipement, p: Profil): Boolean = when (besoin) {
        Besoin.CORPS -> true
        Besoin.HALTERES -> base == Equipement.HALTERES || base == Equipement.SALLE
        Besoin.SALLE -> base == Equipement.SALLE
        Besoin.VELO_STATIONNAIRE -> base == Equipement.SALLE || p.veloStationnaire
        Besoin.BARRE_FIXE -> base == Equipement.SALLE || p.barreFixe
    }
}

/** Tranche d'âge qui pilote les règles de sécurité et de suggestion (v3.0). */
enum class TrancheAge(val label: String) {
    JUNIOR("Junior"), ADO("Ado"), ADULTE("Adulte")
}

/**
 * Mode de lieu choisi POUR LA SÉANCE DU JOUR (v3.0) — distinct de l'équipement
 * par défaut du profil : SALLE = on utilise l'équipement du profil ;
 * SANS_MATERIEL = poids du corps uniquement, juste pour aujourd'hui.
 */
enum class ModeSeance(val label: String) {
    SALLE("Salle de sport"), SANS_MATERIEL("Sans matériel")
}

/** Préférence d'apparence choisie dans Profil (v8.1). */
enum class ModeTheme(val label: String) {
    SYSTEME("Système"), SOMBRE("Sombre"), CLAIR("Clair")
}

/** Voix et approche pédagogique du coach-mentor (v5.0). */
enum class StyleMentor(val label: String, val description: String) {
    BIENVEILLANT("Mentor Bienveillant", "Constance, écoute et progression durable"),
    SCIENTIFIQUE("Physicien Sportif", "Précision biomécanique, 1RM et volumes"),
    ENERGIQUE("Coach Performance", "Direct, énergique et orienté défis"),
    EXPLORATEUR("Capitaine Junior", "Ludique, technique et encourageant")
}

data class Profil(
    val objectif: Objectif,
    val niveau: Niveau,
    val equipement: Equipement,
    val joursParSemaine: Int,
    // v1.1 : âge et poids corporel servent aux suggestions (séries, repos, charge de départ).
    // Null = profil hérité de la v1 pas encore complété (migration au lancement).
    val age: Int? = null,
    val poidsKg: Double? = null,
    // v3.0 : identité du profil dans l'app multi-profils. Toutes les données
    // (programme, historique, records) sont namespacées par `id` dans le stockage.
    val id: String = "",
    val prenom: String = "",
    val couleurIndex: Int = 0, // index dans la palette d'avatars (UI)
    val iconeIndex: Int = 0,    // 0 = initiale du prénom, sinon icône simple (UI)
    // v3.1 : équipements « en plus », À LA MAISON (cases à cocher du profil).
    // Une salle complète les inclut déjà sur place (voir Exercice.disponible) ;
    // ces cases servent pour les jours « sans matériel » et les profils
    // haltères / poids du corps qui ont ce matériel chez eux.
    val veloStationnaire: Boolean = false,
    val barreFixe: Boolean = false,
    // v4.0 : exercices que l'utilisateur ne veut plus se voir proposer (« Ne plus proposer »), réversible dans Profil.
    val exercicesExclus: Set<String> = emptySet(),
    // v4.0 : limites/blessures déclarées — clés simples : "dos", "genoux", "epaules", "poignets".
    val limites: Set<String> = emptySet(),
    // v4.0 : début du cycle de périodisation de 4 semaines (millis, 0 = pas encore démarré).
    val debutCycleMillis: Long = 0L,
    // v5.0 : personnalité du coach-mentor choisie par le profil.
    val styleMentor: StyleMentor = StyleMentor.BIENVEILLANT,
    // v8.0 : compagnon évolutif « Les Gardiens du Mouvement ».
    val especeCompagnon: EspeceCompagnon = EspeceCompagnon.PYROX,
    val modeHoloSobriete: Boolean = false,
    // v8.1 : stade maximum déjà atteint (garantit la monotonie même si la cible hebdo change).
    val meilleurStadeCompagnon: Int = 0
) {
    fun estComplet(): Boolean = age != null && poidsKg != null

    /**
     * Tranche d'âge du profil — JAMAIS déduite d'un autre profil :
     * < 14 ans = JUNIOR (mode sécurité automatique), 14-17 = ADO (prudent), 18+ = ADULTE.
     * Âge inconnu (profil hérité non complété) = ADULTE, comme avant la v3.
     */
    fun trancheAge(): TrancheAge = when {
        age == null -> TrancheAge.ADULTE
        age < 14 -> TrancheAge.JUNIOR
        age < 18 -> TrancheAge.ADO
        else -> TrancheAge.ADULTE
    }

    fun estJunior(): Boolean = trancheAge() == TrancheAge.JUNIOR

    /** Équipement réellement utilisable selon le mode choisi pour la séance du jour. */
    fun equipementPour(mode: ModeSeance): Equipement = when (mode) {
        ModeSeance.SALLE -> equipement
        ModeSeance.SANS_MATERIEL -> Equipement.CORPS
    }

    /** Mode par défaut d'un profil : sans matériel si son équipement est « poids du corps ». */
    fun modeParDefaut(): ModeSeance =
        if (equipement == Equipement.CORPS) ModeSeance.SANS_MATERIEL else ModeSeance.SALLE

    fun nomAffiche(): String = prenom.ifBlank { "Profil" }
}

/** Décision de migration v1 -> v1.1 : un profil sans âge/poids doit être complété. */
object MigrationProfil {
    fun doitCompleter(p: Profil?): Boolean = p != null && !p.estComplet()
}

data class ExercicePlan(
    val exerciceId: String,
    val series: Int,
    val repsCible: Int,
    val repsLabel: String,
    val reposSec: Int,
    // Charge de départ suggérée (kg) calculée depuis le poids corporel ; null = poids du corps.
    val chargeSuggereeKg: Double? = null,
    // v3.1 : pour un exercice à durée, durée cible d'UNE série (secondes) —
    // le Coach affiche un compte à rebours au lieu d'un chrono libre.
    // Pour le vélo, series = 1 et dureeCibleSec = durée totale du bloc.
    val dureeCibleSec: Int? = null,
    // v4.0 : explication du moteur intelligent (« +2,5 kg : tu as fait 3×12… ») et haut de fourchette de reps.
    val explication: String = "",
    val repsMax: Int? = null
)

data class JourProgramme(
    val nom: String,
    val exercices: List<ExercicePlan>
)

/** Une série réellement faite pendant une séance. */
data class SerieFaite(val exerciceId: String, val reps: Int, val poidsKg: Double)

/**
 * v4.3 — Instantané d'une séance EN COURS, sauvegardé après chaque série validée
 * pour pouvoir la reprendre si Android tue le processus ou si l'utilisateur
 * « met en pause ». Les plans ne sont pas stockés : ils sont régénérés par
 * [Programme.generer] (déterministe, historique inchangé pendant la séance) à
 * partir de [nomJour] ; seuls les exercices REMPLACÉS sont gardés
 * ([remplacements] : index du plan -> nouvel exerciceId).
 */
data class SeanceEnCours(
    val nomJour: String,
    val debutMillis: Long,
    val majMillis: Long,
    val indexExo: Int,
    val indexSerie: Int,
    val logs: List<SerieFaite>,
    val dureesExo: Map<String, Int> = emptyMap(),
    val ressentis: Map<String, String> = emptyMap(),
    val remplacements: Map<Int, String> = emptyMap(),
    val plansIds: List<String> = emptyList()
)

data class SeanceFaite(
    val dateMillis: Long,
    val nomJour: String,
    val dureeSec: Int,
    val series: List<SerieFaite>,
    // v3.1 : temps réellement passé sur chaque exercice (secondes, chrono du Coach),
    // affiché dans le résumé de fin de séance et l'historique.
    val dureesParExercice: Map<String, Int> = emptyMap(),
    // v4.0 : ressenti par exercice saisi dans le Coach — valeurs « DUR », « OK », « FACILE ».
    val ressentis: Map<String, String> = emptyMap()
) {
    val volumeKg: Double get() = series.sumOf { it.reps * it.poidsKg }
}

/** v6.0 : pesée corporelle horodatée pour le suivi de poids et la force relative. */
data class Pesee(val dateMillis: Long, val poidsKg: Double)

/** v6.0 : palier de force relatif au poids corporel (1RM / poids corporel). */
data class PalierForceRelatif(
    val exerciceId: String,
    val ratioPC: Double,
    val niveauLabel: String,
    val unRmKg: Double
)

/** v7.0 : routine personnalisée enregistrée par l'utilisateur depuis « Séance libre ». */
data class RoutineFavorite(
    val id: String,
    val nom: String,
    val exerciceIds: List<String>
)

/** v7.0 : Boussole de mésocycle sur 4 semaines (Acclimatation -> Construction -> Pic -> Décharge). */
data class EtatCycleMentor(
    val semaineIndex: Int,
    val phaseCourt: String,
    val detail: String,
    val enDecharge: Boolean
)

/** v7.0 : Ghost Pacer en direct sur la dernière série d'un exercice (Adulte / Ado uniquement). */
data class EnjeuGhostPacer(
    val message: String,
    val estRecordDirect: Boolean,
    val debloqueProgression: Boolean
)

/** v7.0 : Défi Finisher Coopératif en fin de séance Duo (durées équilibrées selon la tranche d'âge). */
data class DefiFinisherDuo(
    val titre: String,
    val exerciceId: String,
    val dureeASec: Int,
    val dureeBSec: Int,
    val description: String
)

/** v7.1 : Participant d'un Finisher Synchro familial (Duo ou Trio). */
data class ParticipantFinisher(
    val profil: Profil,
    val dureeSec: Int
)

/** v7.1 : Défi Finisher Coopératif multi-membres (Duo à 2 ou Trio à 3 avec ses deux enfants). */
data class DefiFinisherGroupe(
    val titre: String,
    val exerciceId: String,
    val participants: List<ParticipantFinisher>,
    val bonusUnite: Int,
    val description: String
)
