package com.leoy.moncoach.data

/** Mode du timer affiché dans l'en-tête du Coach pour l'exercice en cours. */
enum class ModeTimer { CHRONO, COMPTE_A_REBOURS }

/** Décision d'affichage de l'en-tête d'exercice du Coach (GIF + timer). */
data class DecisionEnteteCoach(
    val afficherGif: Boolean,
    val afficherTimer: Boolean,
    val modeTimer: ModeTimer
)

/**
 * v3.1.1 — GARDE-FOU d'affichage du Coach.
 *
 * Bug corrigé : en v3.1.0, le GIF et le timer du Coach étaient de simples
 * éléments d'une longue colonne à défilement, composés APRÈS le titre du jour,
 * le bandeau junior, l'anneau de progression de séance et la carte complète
 * d'instructions : le timer se retrouvait à ~750 dp du haut (sous la ligne de
 * flottaison, invisible à l'ouverture) et le GIF sortait de l'écran dès que
 * l'utilisateur défilait vers les contrôles. Sur la capture de l'utilisateur
 * (premier exercice, profil Junior, squat au poids du corps), ni le GIF ni le
 * chrono n'étaient visibles — seulement la carte et le bouton « Série terminée ».
 *
 * La décision d'affichage est donc extraite ici, en fonction PURE, pour être
 * testée sur toutes les combinaisons : l'en-tête du Coach affiche TOUJOURS le
 * GIF et le timer, pour tout profil (junior/ado/adulte), tout type d'exercice
 * (reps → chrono libre ; durée → compte à rebours) et toute position dans la
 * séance (premier exercice inclus). Aucune condition ne peut les masquer.
 */
object AffichageCoach {

    fun entete(profil: Profil, plan: ExercicePlan, indexExo: Int): DecisionEnteteCoach =
        DecisionEnteteCoach(
            afficherGif = true,
            afficherTimer = true,
            modeTimer = if (plan.dureeCibleSec != null) ModeTimer.COMPTE_A_REBOURS else ModeTimer.CHRONO
        )
}

/**
 * v3.1.1 — Décision de CÉLÉBRATION d'autocollant, en fonction pure testable.
 *
 * Bug corrigé : en v3.1.0, la célébration était composée dans la branche
 * « exercice en cours » de l'écran Coach, SOUS la carte du minuteur de repos,
 * alors que `validerSerie()` avait déjà avancé à l'exercice suivant (ou à
 * l'écran de fin pour le dernier exercice, où la célébration n'était jamais
 * composée) et déjà démarré le minuteur de repos — dont le compte à rebours
 * n'avait aucun garde sur la célébration. Résultat : l'enfant ne voyait jamais
 * l'animation, seuls les compteurs (étoiles) bougeaient.
 *
 * Règle : la célébration est REQUISE quand un profil Junior/Ado termine un
 * exercice (dernière série validée) ; jamais pour un adulte, jamais en cours
 * d'exercice. Quand elle est requise, le Coach l'affiche en surcouche
 * bloquante AVANT toute transition (exercice suivant, repos ou écran de fin).
 */
object CelebrationCoach {
    fun requise(profil: Profil, exerciceTermine: Boolean, exerciceId: String? = null): Boolean =
        exerciceTermine &&
            Autocollants.concerne(profil) &&
            (exerciceId == null || Autocollants.estDansAlbum(profil, exerciceId))
}
