package com.leoy.moncoach.data

/**
 * v3.1 — AUTOCOLLANTS de motivation pour les enfants (profils JUNIOR < 14 ans,
 * étendu aux ADOS 14-17 ans). La cible : transformer « j'ai fini l'exercice »
 * en récompense visible et collectionnable, pour donner envie de revenir.
 *
 * Mécanique :
 * - Quand l'enfant termine TOUTES les séries d'un exercice dans le Coach, il
 *   gagne l'autocollant de cet exercice (célébration immédiate dans le Coach).
 * - Re-terminer le même exercice fait monter son COMPTEUR, et son NIVEAU :
 *   Bronze (1×) → Argent (3×) → Or (5×) → Arc-en-ciel / Légende (10×).
 * - L'ALBUM (Profil et Progrès) montre tous les autocollants possibles :
 *   gagnés en couleur avec niveau et compteur, non gagnés en silhouette grisée.
 * - Trophée spécial « Collection complète » quand tous les autocollants de
 *   l'album sont obtenus au moins en Bronze.
 * - Les adultes n'ont PAS d'autocollants : chez eux, la motivation reste les
 *   records et le score de force. La collection est namespacée par profil
 *   (voir RegistreProfils) : les enfants ne partagent pas leurs albums.
 */
data class Autocollant(
    val exerciceId: String,
    val compteur: Int,
    val dernierGainMillis: Long
)

enum class NiveauAutocollant(val label: String, val seuil: Int) {
    BRONZE("Bronze", 1),
    ARGENT("Argent", 3),
    OR("Or", 5),
    LEGENDE("Arc-en-ciel", 10);

    companion object {
        /** Niveau atteint pour un compteur donné ; null si jamais gagné. */
        fun pour(compteur: Int): NiveauAutocollant? =
            values().lastOrNull { compteur >= it.seuil }

        /** Prochain seuil à viser (null si Légende déjà atteint). */
        fun prochainSeuil(compteur: Int): Int? =
            values().firstOrNull { compteur < it.seuil }?.seuil
    }
}

object Autocollants {

    /** Les autocollants concernent les Junior et les Ados — jamais les adultes. */
    fun concerne(p: Profil): Boolean = p.trancheAge() != TrancheAge.ADULTE

    /**
     * Enregistre un exercice terminé : compteur +1, date de gain mise à jour.
     * Retourne la NOUVELLE collection et l'autocollant gagné/mis à jour.
     */
    fun enregistrer(
        collection: Map<String, Autocollant>,
        exerciceId: String,
        maintenantMillis: Long
    ): Pair<Map<String, Autocollant>, Autocollant> {
        val actuel = collection[exerciceId]
        val maj = Autocollant(
            exerciceId = exerciceId,
            compteur = (actuel?.compteur ?: 0) + 1,
            dernierGainMillis = maintenantMillis
        )
        return (collection + (exerciceId to maj)) to maj
    }

    /**
     * L'album des enfants/ados ne contient QUE les exercices au poids du corps
     * (dont toutes les variantes de pompes) et les exercices à la barre fixe
     * disponibles pour le profil (filtrés par sécurité junior si < 14 ans).
     */
    fun album(p: Profil): List<Exercice> = Bibliotheque.exercices.filter { e ->
        (e.besoin == Besoin.CORPS || (e.besoin == Besoin.BARRE_FIXE && (p.barreFixe || p.equipement == Equipement.SALLE))) &&
            (!p.estJunior() || Bibliotheque.juniorSafe(e))
    }

    /** Vrai si cet exercice fait partie de l'album d'autocollants du profil. */
    fun estDansAlbum(p: Profil, exerciceId: String): Boolean =
        album(p).any { it.id == exerciceId }

    /** Trophée « Collection complète » : tous les autocollants de l'album gagnés ≥ 1 fois. */
    fun collectionComplete(collection: Map<String, Autocollant>, p: Profil): Boolean {
        val possibles = album(p)
        return possibles.isNotEmpty() && possibles.all { (collection[it.id]?.compteur ?: 0) >= 1 }
    }

    /** Nombre d'autocollants distincts gagnés dans [collection]. */
    fun nbGagnes(collection: Map<String, Autocollant>): Int =
        collection.values.count { it.compteur >= 1 }

    /** Nombre d'autocollants distincts gagnés qui appartiennent à l'album de [p]. */
    fun nbGagnes(collection: Map<String, Autocollant>, p: Profil): Int {
        val idsAlbum = album(p).map { it.id }.toSet()
        return collection.count { (id, a) -> id in idsAlbum && a.compteur >= 1 }
    }
}
