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
     * Les exercices de l'album d'un profil : ceux qu'il peut réellement faire
     * (équipement + équipements maison, filtre Junior si < 14 ans) — un enfant
     * ne doit pas voir un autocollant impossible à gagner (barre lourde…).
     */
    fun album(p: Profil): List<Exercice> = Bibliotheque.compatiblesPour(p, Equipement.SALLE)

    /** Trophée « Collection complète » : tous les autocollants de l'album gagnés ≥ 1 fois. */
    fun collectionComplete(collection: Map<String, Autocollant>, p: Profil): Boolean {
        val possibles = album(p)
        return possibles.isNotEmpty() && possibles.all { (collection[it.id]?.compteur ?: 0) >= 1 }
    }

    /** Nombre d'autocollants distincts gagnés (pour « X / N autocollants »). */
    fun nbGagnes(collection: Map<String, Autocollant>): Int =
        collection.values.count { it.compteur >= 1 }
}
