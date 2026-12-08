package com.leoy.moncoach.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * v3.0 — Stockage multi-profils.
 *
 * Architecture :
 * - [Entrepot] : abstraction clé/valeur minimale (SharedPreferences côté Android,
 *   simple Map dans les tests unitaires JVM).
 * - [RegistreProfils] : TOUTE la logique (profils, profil actif, historiques,
 *   mode du jour, migration) en Kotlin pur, sérialisation texte compacte maison.
 *   Chaque profil a son propre espace : historique sous « v3_hist_<id> », mode du
 *   jour sous « v3_mode_<id> » — les données de deux profils ne se mélangent jamais.
 * - [Store] : adaptateur Android. Au premier lancement v3, il lit les anciennes
 *   clés v2 (« profil » / « historique », JSON) et les migre via le registre :
 *   le profil unique devient le premier profil, historique et réglages intacts.
 */
interface Entrepot {
    fun lire(cle: String): String?
    fun ecrire(cle: String, valeur: String)
    fun supprimer(cle: String)
}

class RegistreProfils(private val e: Entrepot) {

    companion object {
        // v4.0 : version de schéma des données (incrémentée à chaque migration de format).
        const val VERSION_SCHEMA = 4
        const val CLE_SCHEMA = "schema_version"
        const val CLE_PROFILS = "v3_profils"
        const val CLE_ACTIF = "v3_actif"
        fun cleHistorique(id: String) = "v3_hist_$id"
        fun cleMode(id: String) = "v3_mode_$id"
        fun cleAutocollants(id: String) = "v3_stickers_$id"
        // v4.3 : instantané de la séance en cours (un seul par profil).
        fun cleEnCours(id: String) = "v3_live_$id"
        // v6.0 : journal des pesées corporelles par profil et préférence Coach Vocal.
        fun clePesees(id: String) = "v3_poids_$id"
        const val CLE_VOCAL = "v6_vocal"
        const val CLE_THEME = "v8_theme"
        const val CLE_MDP_PARENTAL = "v8_mdp_parental"
        // v8.2 : récompenses enfants isolées (aucune modification du format v3_hist_*)
        const val CLE_COUPONS_FAMILLE = "v82_coupons"
        fun cleCouponsUtilises(id: String) = "v82_coupons_used_$id"
        fun cleEtoilesBonus(id: String) = "v82_bonus_etoiles_$id"
        fun cleDernierDefiJour(id: String) = "v82_defi_jour_$id"
        fun cleAccessoire(id: String) = "v82_accessoire_$id"
        // v7.0 : routines favorites, contrat de prévention 1-tap et bonus coopératifs Duo.
        fun cleRoutines(id: String) = "v7_routines_$id"
        fun clePrevention(id: String) = "v7_prev_$id"
        const val CLE_BONUS_DUO = "v7_bonus_duo"
        /** Au-delà de cette durée sans mise à jour, un instantané est considéré périmé (12 h). */
        const val VALIDITE_EN_COURS_MS = 12 * 3_600_000L
    }

    // ---- Sérialisation texte (échappement minimal des séparateurs) ----
    private fun esc(s: String): String = s
        .replace("%", "%25").replace("|", "%7C").replace(";", "%3B")
        .replace(",", "%2C").replace("\n", "%0A").replace("=", "%3D")

    private fun unesc(s: String): String = s
        .replace("%3D", "=").replace("%0A", "\n").replace("%2C", ",")
        .replace("%3B", ";").replace("%7C", "|").replace("%25", "%")

    private fun profilEnLigne(p: Profil): String = listOf(
        esc(p.id), esc(p.prenom), p.objectif.name, p.niveau.name, p.equipement.name,
        p.joursParSemaine.toString(), p.age?.toString() ?: "", p.poidsKg?.toString() ?: "",
        p.couleurIndex.toString(), p.iconeIndex.toString(),
        // v3.1 : équipements maison (vélo stationnaire / barre fixe)
        p.veloStationnaire.toString(), p.barreFixe.toString(),
        // v4.0 : exclusions, limites, début de cycle (absents des lignes v3.x -> valeurs par défaut)
        p.exercicesExclus.joinToString(",") { esc(it) }, p.limites.joinToString(",") { esc(it) }, p.debutCycleMillis.toString(),
        // v5.0 : style du coach-mentor
        p.styleMentor.name,
        // v8.0 : compagnon évolutif & v8.1 : stade max atteint
        p.especeCompagnon.name, p.modeHoloSobriete.toString(), p.meilleurStadeCompagnon.toString()
    ).joinToString("|")

    private fun ligneEnProfil(ligne: String): Profil? = try {
        val c = ligne.split("|")
        Profil(
            objectif = Objectif.valueOf(c[2]),
            niveau = Niveau.valueOf(c[3]),
            equipement = Equipement.valueOf(c[4]),
            joursParSemaine = c[5].toInt(),
            age = c[6].toIntOrNull(),
            poidsKg = c[7].toDoubleOrNull(),
            id = unesc(c[0]),
            prenom = unesc(c[1]),
            couleurIndex = c.getOrNull(8)?.toIntOrNull() ?: 0,
            iconeIndex = c.getOrNull(9)?.toIntOrNull() ?: 0,
            // Lignes v3.0 (sans ces champs) : false par défaut — la salle inclut déjà tout sur place.
            veloStationnaire = c.getOrNull(10)?.toBoolean() ?: false,
            barreFixe = c.getOrNull(11)?.toBoolean() ?: false,
            exercicesExclus = c.getOrNull(12)?.split(",")?.filter { it.isNotBlank() }?.map { unesc(it) }?.toSet() ?: emptySet(),
            limites = c.getOrNull(13)?.split(",")?.filter { it.isNotBlank() }?.map { unesc(it) }?.toSet() ?: emptySet(),
            debutCycleMillis = c.getOrNull(14)?.toLongOrNull() ?: 0L,
            styleMentor = c.getOrNull(15)?.let { nom ->
                try { StyleMentor.valueOf(nom) } catch (_: Exception) { null }
            } ?: StyleMentor.BIENVEILLANT,
            especeCompagnon = c.getOrNull(16)?.let { nom ->
                try { EspeceCompagnon.valueOf(nom) } catch (_: Exception) { null }
            } ?: EspeceCompagnon.PYROX,
            modeHoloSobriete = c.getOrNull(17)?.toBoolean() ?: false,
            meilleurStadeCompagnon = c.getOrNull(18)?.toIntOrNull() ?: 0
        )
    } catch (ex: Exception) { null }

    private fun seanceEnLigne(s: SeanceFaite): String {
        val series = s.series.joinToString(",") { "${it.exerciceId};${it.reps};${it.poidsKg}" }
        // v3.1 : 5e champ optionnel = durées par exercice « id=secondes » (absent = séance d'avant la v3.1)
        val durees = s.dureesParExercice.entries.joinToString(",") { "${it.key}=${it.value}" }
        val ressentis = s.ressentis.entries.joinToString(",") { "${it.key}=${it.value}" }
        return "${s.dateMillis}|${esc(s.nomJour)}|${s.dureeSec}|$series|$durees|$ressentis"
    }

    private fun ligneEnSeance(ligne: String): SeanceFaite? = try {
        val c = ligne.split("|")
        val series = if (c[3].isBlank()) emptyList() else c[3].split(",").map { morceau ->
            val m = morceau.split(";")
            SerieFaite(m[0], m[1].toInt(), m[2].toDouble())
        }
        val durees = c.getOrNull(4)?.takeIf { it.isNotBlank() }?.split(",")?.mapNotNull { morceau ->
            val m = morceau.split("=")
            if (m.size == 2) m[0] to (m[1].toIntOrNull() ?: return@mapNotNull null) else null
        }?.toMap() ?: emptyMap()
        val ressentis = c.getOrNull(5)?.takeIf { it.isNotBlank() }?.split(",")?.mapNotNull { morceau ->
            val m = morceau.split("=")
            if (m.size == 2) m[0] to m[1] else null
        }?.toMap() ?: emptyMap()
        SeanceFaite(c[0].toLong(), unesc(c[1]), c[2].toInt(), series, durees, ressentis)
    } catch (ex: Exception) { null }

    // ---- Profils ----
    fun profils(): List<Profil> {
        val brut = e.lire(CLE_PROFILS) ?: return emptyList()
        return brut.lines().filter { it.isNotBlank() }.mapNotNull { ligneEnProfil(it) }
    }

    private fun sauverProfils(liste: List<Profil>) {
        e.ecrire(CLE_PROFILS, liste.joinToString("\n") { profilEnLigne(it) })
    }

    /** Insère ou met à jour un profil ; assigne un id stable s'il n'en a pas. Retourne le profil sauvé. */
    fun sauverProfil(p: Profil): Profil {
        val liste = profils().toMutableList()
        val avecId = if (p.id.isBlank()) {
            var n = 1
            while (liste.any { it.id == "profil-$n" }) n++
            p.copy(id = "profil-$n")
        } else p
        val idx = liste.indexOfFirst { it.id == avecId.id }
        if (idx >= 0) liste[idx] = avecId else liste.add(avecId)
        sauverProfils(liste)
        if (idActif() == null) definirActif(avecId.id)
        return avecId
    }

    /** Supprime un profil ET ses données. Refuse de supprimer le dernier profil. */
    fun supprimerProfil(id: String): Boolean {
        val liste = profils()
        if (liste.size <= 1 || liste.none { it.id == id }) return false
        val etaitActif = e.lire(CLE_ACTIF) == id
        val restants = liste.filter { it.id != id }
        sauverProfils(restants)
        e.supprimer(cleHistorique(id))
        e.supprimer(cleMode(id))
        e.supprimer(cleAutocollants(id))
        e.supprimer(cleEnCours(id))
        e.supprimer(clePesees(id))
        e.supprimer(cleRoutines(id))
        e.supprimer(clePrevention(id))
        e.supprimer(cleCouponsUtilises(id))
        e.supprimer(cleEtoilesBonus(id))
        e.supprimer(cleDernierDefiJour(id))
        e.supprimer(cleAccessoire(id))
        if (etaitActif || idActif() == null) definirActif(restants.first().id)
        return true
    }

    fun idActif(): String? = e.lire(CLE_ACTIF)?.takeIf { id -> profils().any { it.id == id } }
        ?: profils().firstOrNull()?.id

    fun definirActif(id: String) { e.ecrire(CLE_ACTIF, id) }

    fun profilActif(): Profil? = idActif()?.let { id -> profils().firstOrNull { it.id == id } }

    // ---- Historique (namespacé par profil) ----
    fun historique(id: String): List<SeanceFaite> {
        val brut = e.lire(cleHistorique(id)) ?: return emptyList()
        return brut.lines().filter { it.isNotBlank() }.mapNotNull { ligneEnSeance(it) }
            .sortedByDescending { it.dateMillis }
    }

    fun ajouterSeance(id: String, s: SeanceFaite) {
        val hist = (listOf(s) + historique(id)).sortedByDescending { it.dateMillis }
        e.ecrire(cleHistorique(id), hist.joinToString("\n") { seanceEnLigne(it) })
    }

    fun sauverHistorique(id: String, liste: List<SeanceFaite>) {
        if (liste.isEmpty()) {
            e.supprimer(cleHistorique(id))
        } else {
            e.ecrire(cleHistorique(id), liste.sortedByDescending { it.dateMillis }.joinToString("\n") { seanceEnLigne(it) })
        }
    }

    fun effacerHistorique(id: String) { e.supprimer(cleHistorique(id)) }

    // ---- Mode du jour (salle / sans matériel), par profil et par date ----
    private fun aujourdhui(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

    fun modeDuJour(id: String): ModeSeance? {
        val brut = e.lire(cleMode(id)) ?: return null
        val parties = brut.split("|")
        if (parties.size != 2 || parties[0] != aujourdhui()) return null // un autre jour : oublié
        return try { ModeSeance.valueOf(parties[1]) } catch (ex: Exception) { null }
    }

    fun sauverModeDuJour(id: String, mode: ModeSeance) {
        e.ecrire(cleMode(id), "${aujourdhui()}|$mode")
    }

    // ---- Autocollants (v3.1, namespacés par profil comme l'historique) ----
    fun autocollants(id: String): Map<String, Autocollant> {
        val brut = e.lire(cleAutocollants(id)) ?: return emptyMap()
        return brut.lines().filter { it.isNotBlank() }.mapNotNull { ligne ->
            try {
                val c = ligne.split("|")
                Autocollant(c[0], c[1].toInt(), c[2].toLong())
            } catch (ex: Exception) { null }
        }.associateBy { it.exerciceId }
    }

    fun sauverAutocollants(id: String, collection: Map<String, Autocollant>) {
        e.ecrire(
            cleAutocollants(id),
            collection.values.joinToString("\n") { "${it.exerciceId}|${it.compteur}|${it.dernierGainMillis}" }
        )
    }

    // ---- Séance en cours (v4.3) : instantané pour reprendre après un arrêt du processus ----
    // Format : début|majMillis|nomJour|indexExo|indexSerie|séries|durées|ressentis|remplacements
    // (séries / durées / ressentis comme dans seanceEnLigne ; remplacements « index=exerciceId »).
    private fun enCoursEnLigne(s: SeanceEnCours): String {
        val series = s.logs.joinToString(",") { "${it.exerciceId};${it.reps};${it.poidsKg}" }
        val durees = s.dureesExo.entries.joinToString(",") { "${it.key}=${it.value}" }
        val ressentis = s.ressentis.entries.joinToString(",") { "${it.key}=${it.value}" }
        val remplacements = s.remplacements.entries.joinToString(",") { "${it.key}=${it.value}" }
        val plansIds = s.plansIds.joinToString(",") { esc(it) }
        return listOf(
            s.debutMillis, s.majMillis, esc(s.nomJour), s.indexExo, s.indexSerie,
            series, durees, ressentis, remplacements, plansIds
        ).joinToString("|")
    }

    private fun paires(brut: String?): List<Pair<String, String>> =
        brut?.takeIf { it.isNotBlank() }?.split(",")?.mapNotNull { morceau ->
            val m = morceau.split("=")
            if (m.size == 2) m[0] to m[1] else null
        } ?: emptyList()

    private fun ligneEnEnCours(ligne: String): SeanceEnCours? = try {
        val c = ligne.split("|")
        val logs = if (c[5].isBlank()) emptyList() else c[5].split(",").map { morceau ->
            val m = morceau.split(";")
            SerieFaite(m[0], m[1].toInt(), m[2].toDouble())
        }
        SeanceEnCours(
            debutMillis = c[0].toLong(),
            majMillis = c[1].toLong(),
            nomJour = unesc(c[2]),
            indexExo = c[3].toInt(),
            indexSerie = c[4].toInt(),
            logs = logs,
            dureesExo = paires(c.getOrNull(6)).mapNotNull { (k, v) -> v.toIntOrNull()?.let { k to it } }.toMap(),
            ressentis = paires(c.getOrNull(7)).toMap(),
            remplacements = paires(c.getOrNull(8)).mapNotNull { (k, v) -> k.toIntOrNull()?.let { it to v } }.toMap(),
            plansIds = c.getOrNull(9)?.split(",")?.filter { it.isNotBlank() }?.map { unesc(it) } ?: emptyList()
        )
    } catch (ex: Exception) { null }

    /** Écrase l'instantané de la séance en cours de ce profil. */
    fun sauverEnCours(id: String, s: SeanceEnCours) { e.ecrire(cleEnCours(id), enCoursEnLigne(s)) }

    /**
     * Instantané de la séance en cours, ou null s'il n'y en a pas, s'il est illisible
     * ou s'il est périmé (plus de [VALIDITE_EN_COURS_MS] sans mise à jour).
     */
    fun enCours(id: String, maintenantMillis: Long = System.currentTimeMillis()): SeanceEnCours? {
        val s = e.lire(cleEnCours(id))?.let { ligneEnEnCours(it) } ?: return null
        return s.takeIf { maintenantMillis - it.majMillis in 0..VALIDITE_EN_COURS_MS }
    }

    fun effacerEnCours(id: String) { e.supprimer(cleEnCours(id)) }

    // ---- v6.0 : Pesées corporelles (namespacées par profil) & Coach Vocal ----
    fun pesees(id: String): List<Pesee> {
        val brut = e.lire(clePesees(id)) ?: return emptyList()
        return brut.lines().filter { it.isNotBlank() }.mapNotNull { ligne ->
            try {
                val c = ligne.split("|")
                Pesee(c[0].toLong(), c[1].toDouble())
            } catch (_: Exception) { null }
        }.sortedByDescending { it.dateMillis }
    }

    fun ajouterPesee(id: String, pesee: Pesee) {
        val maj = (listOf(pesee) + pesees(id))
            .distinctBy { Dates.jourEpochLocal(it.dateMillis) }
            .sortedByDescending { it.dateMillis }
        e.ecrire(clePesees(id), maj.joinToString("\n") { "${it.dateMillis}|${it.poidsKg}" })
    }

    fun sauverPesees(id: String, liste: List<Pesee>) {
        if (liste.isEmpty()) {
            e.supprimer(clePesees(id))
        } else {
            e.ecrire(clePesees(id), liste.sortedByDescending { it.dateMillis }.joinToString("\n") { "${it.dateMillis}|${it.poidsKg}" })
        }
    }

    fun coachVocalActif(): Boolean = e.lire(CLE_VOCAL)?.toBoolean() ?: false
    fun definirCoachVocal(actif: Boolean) { e.ecrire(CLE_VOCAL, actif.toString()) }

    fun modeTheme(): ModeTheme = e.lire(CLE_THEME)?.let { nom ->
        try { ModeTheme.valueOf(nom) } catch (_: Exception) { null }
    } ?: ModeTheme.SYSTEME

    fun definirModeTheme(mode: ModeTheme) { e.ecrire(CLE_THEME, mode.name) }

    // ---- v8.1.0 : Protection parentale par mot de passe haché (SHA-256) ----
    private fun hashMotDePasse(brut: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(("moncoach-parental-v8:${brut.trim()}").toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun aMotDePasseParental(): Boolean = !e.lire(CLE_MDP_PARENTAL).isNullOrBlank()

    fun verifierMotDePasseParental(saisie: String): Boolean {
        val stocke = e.lire(CLE_MDP_PARENTAL)?.takeIf { it.isNotBlank() } ?: return true
        val candidat = hashMotDePasse(saisie)
        return MessageDigest.isEqual(
            stocke.toByteArray(Charsets.UTF_8),
            candidat.toByteArray(Charsets.UTF_8)
        )
    }

    fun definirMotDePasseParental(nouveau: String, ancien: String? = null): Boolean {
        val propre = nouveau.trim()
        if (propre.length < 4) return false
        if (aMotDePasseParental() && (ancien == null || !verifierMotDePasseParental(ancien))) {
            return false
        }
        e.ecrire(CLE_MDP_PARENTAL, hashMotDePasse(propre))
        return true
    }

    fun supprimerMotDePasseParental(ancien: String): Boolean {
        if (!aMotDePasseParental()) return true
        if (!verifierMotDePasseParental(ancien)) return false
        e.supprimer(CLE_MDP_PARENTAL)
        return true
    }

    // ---- v7.0 : Routines favorites, Contrat Prévention & Bonus Coopératif Duo ----
    fun routinesFavorites(id: String): List<RoutineFavorite> {
        val brut = e.lire(cleRoutines(id)) ?: return emptyList()
        return brut.lines().filter { it.isNotBlank() }.mapNotNull { ligne ->
            try {
                val c = ligne.split("|")
                val ids = c[2].split(",").filter { exoId -> exoId.isNotBlank() && Bibliotheque.parIdOuNull(exoId) != null }
                if (ids.isEmpty()) null else RoutineFavorite(c[0], unesc(c[1]), ids)
            } catch (_: Exception) { null }
        }
    }

    fun sauverRoutinesFavorites(id: String, liste: List<RoutineFavorite>) {
        if (liste.isEmpty()) {
            e.supprimer(cleRoutines(id))
        } else {
            e.ecrire(
                cleRoutines(id),
                liste.joinToString("\n") { "${it.id}|${esc(it.nom)}|${it.exerciceIds.joinToString(",")}" }
            )
        }
    }

    fun ajouterRoutineFavorite(id: String, nom: String, exerciceIds: List<String>): RoutineFavorite {
        val propres = exerciceIds.filter { Bibliotheque.parIdOuNull(it) != null }.distinct().take(8)
        val existantes = routinesFavorites(id).toMutableList()
        var n = 1
        while (existantes.any { it.id == "r-$n" }) n++
        val nouvelle = RoutineFavorite("r-$n", nom.trim().ifBlank { "Routine $n" }, propres)
        existantes.add(0, nouvelle)
        sauverRoutinesFavorites(id, existantes.take(12))
        return nouvelle
    }

    fun supprimerRoutineFavorite(id: String, routineId: String) {
        sauverRoutinesFavorites(id, routinesFavorites(id).filterNot { it.id == routineId })
    }

    fun intentionPrevention(id: String): String? =
        e.lire(clePrevention(id))?.takeIf { Bibliotheque.parIdOuNull(it) != null }

    fun definirIntentionPrevention(id: String, exerciceId: String?) {
        if (exerciceId.isNullOrBlank() || Bibliotheque.parIdOuNull(exerciceId) == null) {
            e.supprimer(clePrevention(id))
        } else {
            e.ecrire(clePrevention(id), exerciceId)
        }
    }

    fun enregistrerBonusCoopDuo(maintenantMillis: Long = System.currentTimeMillis(), points: Int = 1) {
        val precedents = e.lire(CLE_BONUS_DUO)?.split(",")?.mapNotNull { it.toLongOrNull() }.orEmpty()
        val ajouts = List(points.coerceIn(1, 5)) { i -> maintenantMillis + i }
        val recents = (ajouts + precedents).take(40)
        e.ecrire(CLE_BONUS_DUO, recents.joinToString(","))
    }

    fun bonusCoopSemaine(maintenantMillis: Long = System.currentTimeMillis()): Int {
        val debutSemaine = Dates.debutSemaineLundiMillis(maintenantMillis)
        return e.lire(CLE_BONUS_DUO)?.split(",")?.mapNotNull { it.toLongOrNull() }
            ?.count { it >= debutSemaine } ?: 0
    }

    fun bonusCoopTimestamps(): List<Long> =
        e.lire(CLE_BONUS_DUO)?.split(",")?.mapNotNull { it.toLongOrNull() }.orEmpty()

    fun sauverBonusCoopTimestamps(timestamps: List<Long>) {
        if (timestamps.isEmpty()) e.supprimer(CLE_BONUS_DUO)
        else e.ecrire(CLE_BONUS_DUO, timestamps.take(40).joinToString(","))
    }

    fun bonusCoopTotal(): Int = bonusCoopTimestamps().size

    // ---- v8.2 : Coupons Famille, Étoiles Bonus, Défi Surprise & Accessoires Gardien ----
    fun couponsFamille(): List<CouponFamille> {
        val brut = e.lire(CLE_COUPONS_FAMILLE) ?: return CouponsFamille.DEFAUT
        if (brut == "EMPTY") return emptyList()
        return brut.lines().filter { it.isNotBlank() }.mapNotNull { ligne ->
            try {
                val c = ligne.split("|")
                val cout = c[2].toIntOrNull()?.coerceIn(1, 50) ?: return@mapNotNull null
                CouponFamille(c[0], unesc(c[1]), cout)
            } catch (_: Exception) { null }
        }
    }

    fun sauverCouponsFamille(liste: List<CouponFamille>) {
        if (liste.isEmpty()) {
            e.ecrire(CLE_COUPONS_FAMILLE, "EMPTY")
        } else {
            e.ecrire(
                CLE_COUPONS_FAMILLE,
                liste.joinToString("\n") { "${esc(it.id)}|${esc(it.titre)}|${it.coutEtoiles.coerceIn(1, 50)}" }
            )
        }
    }

    fun ajouterCouponFamille(titre: String, cout: Int): CouponFamille {
        val existants = couponsFamille().toMutableList()
        var n = 1
        while (existants.any { it.id == "c-$n" }) n++
        val nouveau = CouponFamille("c-$n", titre.trim().ifBlank { "Récompense $n" }, cout.coerceIn(1, 50))
        existants.add(nouveau)
        sauverCouponsFamille(existants.take(15))
        return nouveau
    }

    fun supprimerCouponFamille(couponId: String) {
        sauverCouponsFamille(couponsFamille().filterNot { it.id == couponId })
    }

    fun couponsUtilises(id: String): List<CouponUtilise> {
        val brut = e.lire(cleCouponsUtilises(id)) ?: return emptyList()
        return brut.lines().filter { it.isNotBlank() }.mapNotNull { ligne ->
            try {
                val c = ligne.split("|")
                CouponUtilise(c[0].toLong(), unesc(c[1]), unesc(c[2]), c[3].toInt())
            } catch (_: Exception) { null }
        }.sortedByDescending { it.dateMillis }
    }

    fun sauverCouponsUtilises(id: String, liste: List<CouponUtilise>) {
        if (liste.isEmpty()) {
            e.supprimer(cleCouponsUtilises(id))
        } else {
            e.ecrire(
                cleCouponsUtilises(id),
                liste.sortedByDescending { it.dateMillis }.joinToString("\n") {
                    "${it.dateMillis}|${esc(it.couponId)}|${esc(it.titre)}|${it.coutEtoiles}"
                }
            )
        }
    }

    fun encaisserCoupon(id: String, coupon: CouponFamille, maintenantMillis: Long = System.currentTimeMillis()): Boolean {
        val hist = historique(id)
        val bonus = etoilesBonus(id)
        val utilises = couponsUtilises(id)
        val dispo = CouponsFamille.etoilesDisponibles(hist, bonus, utilises)
        if (dispo < coupon.coutEtoiles) return false
        val entree = CouponUtilise(maintenantMillis, coupon.id, coupon.titre, coupon.coutEtoiles)
        sauverCouponsUtilises(id, listOf(entree) + utilises)
        return true
    }

    fun etoilesBonus(id: String): Int =
        e.lire(cleEtoilesBonus(id))?.toIntOrNull()?.coerceAtLeast(0) ?: 0

    fun sauverEtoilesBonus(id: String, nb: Int) {
        val v = nb.coerceAtLeast(0)
        if (v == 0) e.supprimer(cleEtoilesBonus(id)) else e.ecrire(cleEtoilesBonus(id), v.toString())
    }

    fun defiSurpriseFaitAujourdhui(id: String, maintenantMillis: Long = System.currentTimeMillis()): Boolean {
        val dernierJour = e.lire(cleDernierDefiJour(id))?.toLongOrNull() ?: return false
        return dernierJour == Dates.jourEpochLocal(maintenantMillis)
    }

    fun validerDefiSurprise(id: String, maintenantMillis: Long = System.currentTimeMillis()): Boolean {
        if (defiSurpriseFaitAujourdhui(id, maintenantMillis)) return false
        val jour = Dates.jourEpochLocal(maintenantMillis)
        e.ecrire(cleDernierDefiJour(id), jour.toString())
        sauverEtoilesBonus(id, etoilesBonus(id) + 1)
        return true
    }

    fun accessoireGardien(id: String): AccessoireGardien = e.lire(cleAccessoire(id))?.let { nom ->
        try { AccessoireGardien.valueOf(nom) } catch (_: Exception) { null }
    } ?: AccessoireGardien.AUCUN

    fun definirAccessoireGardien(id: String, accessoire: AccessoireGardien) {
        if (accessoire == AccessoireGardien.AUCUN) e.supprimer(cleAccessoire(id))
        else e.ecrire(cleAccessoire(id), accessoire.name)
    }

    /**
     * Migration v2 -> v3 : le profil unique hérité devient le premier profil
     * (id « profil-1 », prénom « Moi » modifiable), avec son historique rattaché.
     * Ne fait rien si des profils v3 existent déjà ou s'il n'y a rien à migrer.
     */
    fun migrer(legacyProfil: Profil?, legacyHistorique: List<SeanceFaite>): Profil? {
        if (profils().isNotEmpty()) return profilActif()
        if (legacyProfil == null) return null
        val premier = legacyProfil.copy(
            id = "profil-1",
            prenom = legacyProfil.prenom.ifBlank { "Moi" }
        )
        sauverProfils(listOf(premier))
        definirActif(premier.id)
        if (legacyHistorique.isNotEmpty()) {
            e.ecrire(
                cleHistorique(premier.id),
                legacyHistorique.sortedByDescending { it.dateMillis }
                    .joinToString("\n") { seanceEnLigne(it) }
            )
        }
        return premier
    }
}

/** Adaptateur Android : SharedPreferences + lecture des anciennes clés v2 (JSON) pour la migration. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("moncoach", Context.MODE_PRIVATE)

    private val entrepot = object : Entrepot {
        override fun lire(cle: String): String? = prefs.getString(cle, null)
        override fun ecrire(cle: String, valeur: String) { prefs.edit().putString(cle, valeur).apply() }
        override fun supprimer(cle: String) { prefs.edit().remove(cle).apply() }
    }

    val registre = RegistreProfils(entrepot)

    init {
        // v4.0 : migration versionnée — le format texte v3 est lu tel quel par le
        // registre (champs v4 optionnels avec défauts) ; on tamponne la version.
        if (entrepot.lire(RegistreProfils.CLE_SCHEMA) == null) {
            entrepot.ecrire(RegistreProfils.CLE_SCHEMA, RegistreProfils.VERSION_SCHEMA.toString())
        }
        // Migration v2 -> v3 au premier lancement v3 (les anciennes clés sont conservées, intactes).
        if (entrepot.lire(RegistreProfils.CLE_PROFILS) == null) {
            val legacy = chargerProfilLegacy()
            if (legacy != null) registre.migrer(legacy, chargerHistoriqueLegacy())
        }
    }

    // ---- Ancien format v2 (lecture seule, pour la migration) ----
    private fun chargerProfilLegacy(): Profil? {
        val brut = prefs.getString("profil", null) ?: return null
        return try {
            val o = JSONObject(brut)
            Profil(
                Objectif.valueOf(o.getString("objectif")),
                Niveau.valueOf(o.getString("niveau")),
                Equipement.valueOf(o.getString("equipement")),
                o.getInt("jours"),
                age = if (o.has("age") && !o.isNull("age")) o.getInt("age") else null,
                poidsKg = if (o.has("poids") && !o.isNull("poids")) o.getDouble("poids") else null
            )
        } catch (e: Exception) { null }
    }

    private fun chargerHistoriqueLegacy(): List<SeanceFaite> {
        val brut = prefs.getString("historique", null) ?: return emptyList()
        return try {
            val arr = JSONArray(brut)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val sArr = o.getJSONArray("series")
                val series = (0 until sArr.length()).map { j ->
                    val s = sArr.getJSONObject(j)
                    SerieFaite(s.getString("exo"), s.getInt("reps"), s.getDouble("poids"))
                }
                SeanceFaite(o.getLong("date"), o.getString("nom"), o.getInt("duree"), series)
            }.sortedByDescending { it.dateMillis }
        } catch (e: Exception) { emptyList() }
    }

    // ---- API v3 (multi-profils) ----
    fun chargerProfils(): List<Profil> = registre.profils()
    fun sauverProfil(p: Profil): Profil = registre.sauverProfil(p)
    fun supprimerProfil(id: String): Boolean = registre.supprimerProfil(id)
    fun idActif(): String? = registre.idActif()
    fun definirActif(id: String) = registre.definirActif(id)
    fun chargerHistorique(id: String): List<SeanceFaite> = registre.historique(id)
    fun ajouterSeance(id: String, s: SeanceFaite) = registre.ajouterSeance(id, s)
    fun effacerHistorique(id: String) = registre.effacerHistorique(id)
    fun modeDuJour(id: String): ModeSeance? = registre.modeDuJour(id)
    fun sauverModeDuJour(id: String, mode: ModeSeance) = registre.sauverModeDuJour(id, mode)
    fun chargerAutocollants(id: String): Map<String, Autocollant> = registre.autocollants(id)
    fun sauverAutocollants(id: String, collection: Map<String, Autocollant>) =
        registre.sauverAutocollants(id, collection)

    fun sauverEnCours(id: String, s: SeanceEnCours) = registre.sauverEnCours(id, s)
    fun chargerEnCours(id: String): SeanceEnCours? = registre.enCours(id)
    fun effacerEnCours(id: String) = registre.effacerEnCours(id)
    fun chargerPesees(id: String): List<Pesee> = registre.pesees(id)
    fun ajouterPesee(id: String, p: Pesee) = registre.ajouterPesee(id, p)
    fun coachVocalActif(): Boolean = registre.coachVocalActif()
    fun definirCoachVocal(actif: Boolean) = registre.definirCoachVocal(actif)
    fun modeTheme(): ModeTheme = registre.modeTheme()
    fun definirModeTheme(mode: ModeTheme) = registre.definirModeTheme(mode)
    fun aMotDePasseParental(): Boolean = registre.aMotDePasseParental()
    fun verifierMotDePasseParental(saisie: String): Boolean = registre.verifierMotDePasseParental(saisie)
    fun definirMotDePasseParental(nouveau: String, ancien: String? = null): Boolean =
        registre.definirMotDePasseParental(nouveau, ancien)
    fun supprimerMotDePasseParental(ancien: String): Boolean = registre.supprimerMotDePasseParental(ancien)
    fun chargerRoutinesFavorites(id: String): List<RoutineFavorite> = registre.routinesFavorites(id)
    fun ajouterRoutineFavorite(id: String, nom: String, exerciceIds: List<String>): RoutineFavorite =
        registre.ajouterRoutineFavorite(id, nom, exerciceIds)
    fun supprimerRoutineFavorite(id: String, routineId: String) =
        registre.supprimerRoutineFavorite(id, routineId)
    fun intentionPrevention(id: String): String? = registre.intentionPrevention(id)
    fun definirIntentionPrevention(id: String, exerciceId: String?) =
        registre.definirIntentionPrevention(id, exerciceId)
    fun enregistrerBonusCoopDuo(maintenantMillis: Long = System.currentTimeMillis(), points: Int = 1) =
        registre.enregistrerBonusCoopDuo(maintenantMillis, points)
    fun bonusCoopSemaine(maintenantMillis: Long = System.currentTimeMillis()): Int =
        registre.bonusCoopSemaine(maintenantMillis)
    fun bonusCoopTotal(): Int = registre.bonusCoopTotal()
    fun couponsFamille(): List<CouponFamille> = registre.couponsFamille()
    fun ajouterCouponFamille(titre: String, cout: Int): CouponFamille =
        registre.ajouterCouponFamille(titre, cout)
    fun supprimerCouponFamille(couponId: String) = registre.supprimerCouponFamille(couponId)
    fun couponsUtilises(id: String): List<CouponUtilise> = registre.couponsUtilises(id)
    fun encaisserCoupon(id: String, coupon: CouponFamille): Boolean =
        registre.encaisserCoupon(id, coupon)
    fun etoilesBonus(id: String): Int = registre.etoilesBonus(id)
    fun defiSurpriseFaitAujourdhui(id: String): Boolean = registre.defiSurpriseFaitAujourdhui(id)
    fun validerDefiSurprise(id: String): Boolean = registre.validerDefiSurprise(id)
    fun accessoireGardien(id: String): AccessoireGardien = registre.accessoireGardien(id)
    fun definirAccessoireGardien(id: String, accessoire: AccessoireGardien) =
        registre.definirAccessoireGardien(id, accessoire)

    // ---- API compatible (profil actif) ----
    fun chargerProfil(): Profil? = registre.profilActif()
    fun chargerHistorique(): List<SeanceFaite> =
        registre.profilActif()?.let { registre.historique(it.id) } ?: emptyList()

    fun ajouterSeance(s: SeanceFaite) {
        registre.profilActif()?.let { registre.ajouterSeance(it.id, s) }
    }

    fun effacerHistorique() {
        registre.profilActif()?.let { registre.effacerHistorique(it.id) }
    }
}

/** Calculs de progression : records, scores de force, streak. */
object Stats {
    /** Poids max par exercice, sur tout l'historique. */
    fun records(hist: List<SeanceFaite>): Map<String, Double> {
        val r = mutableMapOf<String, Double>()
        for (s in hist) for (serie in s.series) {
            val actuel = r[serie.exerciceId] ?: 0.0
            if (serie.poidsKg > actuel) r[serie.exerciceId] = serie.poidsKg
        }
        return r
    }

    /** Score de force simple par groupe : somme des poids max des exercices du groupe (kg). */
    fun scoresParGroupe(hist: List<SeanceFaite>): Map<Groupe, Double> {
        val rec = records(hist)
        val scores = mutableMapOf<Groupe, Double>()
        for ((id, poids) in rec) {
            val g = Bibliotheque.parIdOuNull(id)?.groupe ?: continue
            scores[g] = (scores[g] ?: 0.0) + poids
        }
        return scores
    }

    /** Nombre de jours consécutifs avec séance, en remontant depuis aujourd'hui (ou hier). */
    fun streakJours(hist: List<SeanceFaite>): Int {
        if (hist.isEmpty()) return 0
        val jours = hist.map { jourEpoch(it.dateMillis) }.toSet()
        var curseur = jourEpoch(System.currentTimeMillis())
        if (curseur !in jours) curseur -= 1 // la journée n'est pas finie
        var streak = 0
        while (curseur in jours) { streak++; curseur-- }
        return streak
    }

    /** Séances dans la semaine en cours (lundi à dimanche, indépendant de la locale). */
    fun seancesCetteSemaine(hist: List<SeanceFaite>): Int {
        val lundi = Dates.debutSemaineLundiMillis()
        return hist.count { it.dateMillis >= lundi }
    }

    /**
     * v8.1 — Série Protégée (jours de repos intelligents) :
     * compte le nombre de semaines consécutives où la cible hebdomadaire a été atteinte,
     * sans jamais retomber à 0 pendant les jours de repos autorisés de la semaine en cours.
     */
    data class SerieProtegee(
        val semainesConsecutives: Int,
        val seancesCetteSemaine: Int,
        val cibleSemaine: Int,
        val semaineValidee: Boolean
    )

    fun serieProtegee(
        hist: List<SeanceFaite>,
        cibleSemaine: Int,
        maintenantMillis: Long = System.currentTimeMillis()
    ): SerieProtegee {
        val cible = cibleSemaine.coerceIn(1, 7)
        val semCourante = Dates.cleSemaineLundi(maintenantMillis)
        val comptesParSemaine = hist.groupingBy { Dates.cleSemaineLundi(it.dateMillis) }.eachCount()
        val seancesSemaine = comptesParSemaine[semCourante] ?: 0
        val validee = seancesSemaine >= cible
        var consecutives = if (validee) 1 else 0
        var curseur = semCourante - 7L
        while ((comptesParSemaine[curseur] ?: 0) >= cible) {
            consecutives++
            curseur -= 7L
        }
        return SerieProtegee(
            semainesConsecutives = consecutives,
            seancesCetteSemaine = seancesSemaine,
            cibleSemaine = cible,
            semaineValidee = validee
        )
    }

    private fun jourEpoch(millis: Long): Long = Dates.jourEpochLocal(millis)

    /**
     * v6.0 / v7.0 : Force relative (1RM Epley / poids corporel) sur les mouvements clés.
     * En v7.0, les développés bilatéraux aux haltères (charge saisie par main) comptent la charge
     * totale déplacée (×2) avec seuils dédiés, et le goblet squat utilise son propre barème.
     */
    fun scoreForceRelatif(hist: List<SeanceFaite>, poidsCorporelKg: Double?): List<PalierForceRelatif> {
        val pc = poidsCorporelKg?.takeIf { it > 0.0 } ?: return emptyList()
        val halteresDeuxMains = setOf("dev-couche-halteres", "dev-incline-halteres", "dev-epaules-halteres")
        val cles = listOf(
            "squat-barre", "dev-couche-barre", "souleve-roumain-barre",
            "dev-militaire-barre", "rowing-barre", "dev-couche-halteres", "goblet-squat"
        )
        return cles.mapNotNull { id ->
            val unRmBrut = hist.flatMap { it.series }
                .filter { it.exerciceId == id && it.poidsKg > 0.0 }
                .maxOfOrNull { Moteur.unRM(it.poidsKg, it.reps) } ?: return@mapNotNull null
            val unRmEffectif = if (id in halteresDeuxMains) unRmBrut * 2.0 else unRmBrut
            val ratio = unRmEffectif / pc
            val label = when {
                id == "goblet-squat" -> when {
                    ratio >= 0.85 -> "Élite"
                    ratio >= 0.60 -> "Athlète"
                    ratio >= 0.38 -> "Confirmé"
                    else -> "Débutant"
                }
                id in halteresDeuxMains -> when {
                    ratio >= 1.55 -> "Élite"
                    ratio >= 1.10 -> "Athlète"
                    ratio >= 0.75 -> "Confirmé"
                    else -> "Débutant"
                }
                else -> when {
                    ratio >= 1.75 -> "Élite"
                    ratio >= 1.25 -> "Athlète"
                    ratio >= 0.85 -> "Confirmé"
                    else -> "Débutant"
                }
            }
            PalierForceRelatif(id, ratio, label, unRmEffectif)
        }.sortedByDescending { it.ratioPC }
    }
}
