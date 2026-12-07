package com.leoy.moncoach.data

data class QueteFamiliale(
    val faitesSemaine: Int,
    val objectifSemaine: Int,
    val fraction: Float,
    val rang: String,
    val message: String
)

/**
 * Dynamique coopérative de la Tribu (multi-profils) :
 * Chaque séance terminée par un parent ou un enfant compte à égalité vers l'objectif hebdomadaire commun.
 */
object Tribu {

    fun queteSemaine(
        famille: List<Pair<Profil, List<SeanceFaite>>>,
        maintenantMillis: Long = System.currentTimeMillis(),
        bonusCoopSemaine: Int = 0
    ): QueteFamiliale {
        val debutSemaine = Dates.debutSemaineLundiMillis(maintenantMillis)
        val faites = famille.sumOf { (_, hist) -> hist.count { it.dateMillis >= debutSemaine } } + bonusCoopSemaine
        val objectif = famille.sumOf { (p, _) -> p.joursParSemaine }.coerceAtLeast(1)
        val fraction = (faites.toFloat() / objectif.toFloat()).coerceIn(0f, 1f)
        val restant = (objectif - faites).coerceAtLeast(0)
        val motSeance = if (restant > 1) "séances" else "séance"
        val (rang, msg) = when {
            faites >= objectif -> "Tribu Légendaire" to "Objectif collectif de $objectif séances atteint ensemble !"
            fraction >= 0.6f -> "Tribu Unie" to "Plus que $restant $motSeance à vous tous cette semaine !"
            faites > 0 -> "Tribu en Marche" to "Beau départ : $faites sur $objectif séances validées en famille."
            else -> "Nouvelle Semaine" to "Première séance de la tribu à débloquer aujourd'hui !"
        }
        return QueteFamiliale(
            faitesSemaine = faites,
            objectifSemaine = objectif,
            fraction = fraction,
            rang = rang,
            message = msg
        )
    }
}
