package com.leoy.moncoach.data

/**
 * Sauvegarde souveraine 100 % Kotlin pur (zéro dépendance `org.json`) :
 * exporte et réimporte tous les profils, historiques, autocollants et pesées
 * au format JSON versionné (version 6).
 */
object SauvegardeJson {

    private fun escJson(s: String): String = buildString(s.length + 8) {
        append('"')
        for (c in s) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c.code < 0x20) append("\\u%04x".format(c.code)) else append(c)
            }
        }
        append('"')
    }

    private fun mapStrIntJson(m: Map<String, Int>): String =
        m.entries.joinToString(",", "{", "}") { (k, v) -> "${escJson(k)}:$v" }

    private fun mapStrStrJson(m: Map<String, String>): String =
        m.entries.joinToString(",", "{", "}") { (k, v) -> "${escJson(k)}:${escJson(v)}" }

    fun exporter(registre: RegistreProfils): String {
        val profils = registre.profils()
        val actifId = registre.idActif()
        val vocal = registre.coachVocalActif()
        val bonusCoop = registre.bonusCoopTimestamps()

        return buildString {
            append("{\n")
            append("  \"version\": 8,\n")
            append("  \"actifId\": ").append(if (actifId != null) escJson(actifId) else "null").append(",\n")
            append("  \"coachVocal\": ").append(vocal).append(",\n")
            append("  \"bonusCoop\": ").append(bonusCoop.joinToString(",", "[", "]")).append(",\n")
            append("  \"profils\": [\n")
            profils.forEachIndexed { idxP, p ->
                val hist = registre.historique(p.id)
                val stickers = registre.autocollants(p.id)
                val pesees = registre.pesees(p.id)
                val routines = registre.routinesFavorites(p.id)
                val prevention = registre.intentionPrevention(p.id)
                val etoilesBonus = registre.etoilesBonus(p.id)
                val accessoire = registre.accessoireGardien(p.id)
                val couponsUtilises = registre.couponsUtilises(p.id)
                append("    {\n")
                append("      \"id\": ").append(escJson(p.id)).append(",\n")
                append("      \"prenom\": ").append(escJson(p.prenom)).append(",\n")
                append("      \"objectif\": ").append(escJson(p.objectif.name)).append(",\n")
                append("      \"niveau\": ").append(escJson(p.niveau.name)).append(",\n")
                append("      \"equipement\": ").append(escJson(p.equipement.name)).append(",\n")
                append("      \"joursParSemaine\": ").append(p.joursParSemaine).append(",\n")
                append("      \"age\": ").append(p.age?.toString() ?: "null").append(",\n")
                append("      \"poidsKg\": ").append(p.poidsKg?.toString() ?: "null").append(",\n")
                append("      \"couleurIndex\": ").append(p.couleurIndex).append(",\n")
                append("      \"iconeIndex\": ").append(p.iconeIndex).append(",\n")
                append("      \"veloStationnaire\": ").append(p.veloStationnaire).append(",\n")
                append("      \"barreFixe\": ").append(p.barreFixe).append(",\n")
                append("      \"exercicesExclus\": ").append(p.exercicesExclus.joinToString(",", "[", "]") { escJson(it) }).append(",\n")
                append("      \"limites\": ").append(p.limites.joinToString(",", "[", "]") { escJson(it) }).append(",\n")
                append("      \"debutCycleMillis\": ").append(p.debutCycleMillis).append(",\n")
                append("      \"styleMentor\": ").append(escJson(p.styleMentor.name)).append(",\n")
                append("      \"especeCompagnon\": ").append(escJson(p.especeCompagnon.name)).append(",\n")
                append("      \"modeHoloSobriete\": ").append(p.modeHoloSobriete).append(",\n")
                append("      \"meilleurStadeCompagnon\": ").append(p.meilleurStadeCompagnon).append(",\n")
                append("      \"historique\": [\n")
                hist.forEachIndexed { idxH, s ->
                    append("        {")
                    append("\"dateMillis\":${s.dateMillis},")
                    append("\"nomJour\":${escJson(s.nomJour)},")
                    append("\"dureeSec\":${s.dureeSec},")
                    append("\"series\":[")
                    append(s.series.joinToString(",") { "{\"exerciceId\":${escJson(it.exerciceId)},\"reps\":${it.reps},\"poidsKg\":${it.poidsKg}}" })
                    append("],")
                    append("\"dureesParExercice\":${mapStrIntJson(s.dureesParExercice)},")
                    append("\"ressentis\":${mapStrStrJson(s.ressentis)}")
                    append("}")
                    if (idxH < hist.lastIndex) append(",")
                    append("\n")
                }
                append("      ],\n")
                append("      \"autocollants\": [\n")
                val stickList = stickers.values.toList()
                stickList.forEachIndexed { idxA, a ->
                    append("        {\"exerciceId\":${escJson(a.exerciceId)},\"compteur\":${a.compteur},\"dernierGainMillis\":${a.dernierGainMillis}}")
                    if (idxA < stickList.lastIndex) append(",")
                    append("\n")
                }
                append("      ],\n")
                append("      \"pesees\": [\n")
                pesees.forEachIndexed { idxW, w ->
                    append("        {\"dateMillis\":${w.dateMillis},\"poidsKg\":${w.poidsKg}}")
                    if (idxW < pesees.lastIndex) append(",")
                    append("\n")
                }
                append("      ],\n")
                append("      \"intentionPrevention\": ").append(if (prevention != null) escJson(prevention) else "null").append(",\n")
                append("      \"routinesFavorites\": [\n")
                routines.forEachIndexed { idxR, r ->
                    append("        {\"id\":${escJson(r.id)},\"nom\":${escJson(r.nom)},\"exerciceIds\":${r.exerciceIds.joinToString(",", "[", "]") { escJson(it) }}}")
                    if (idxR < routines.lastIndex) append(",")
                    append("\n")
                }
                append("      ],\n")
                append("      \"etoilesBonus\": ").append(etoilesBonus).append(",\n")
                append("      \"accessoireGardien\": ").append(escJson(accessoire.name)).append(",\n")
                append("      \"couponsUtilises\": [\n")
                couponsUtilises.forEachIndexed { idxC, cu ->
                    append("        {\"dateMillis\":${cu.dateMillis},\"couponId\":${escJson(cu.couponId)},\"titre\":${escJson(cu.titre)},\"coutEtoiles\":${cu.coutEtoiles}}")
                    if (idxC < couponsUtilises.lastIndex) append(",")
                    append("\n")
                }
                append("      ]\n")
                append("    }")
                if (idxP < profils.lastIndex) append(",")
                append("\n")
            }
            append("  ],\n")
            val couponsFamille = registre.couponsFamille()
            append("  \"couponsFamille\": [\n")
            couponsFamille.forEachIndexed { idxCf, c ->
                append("    {\"id\":${escJson(c.id)},\"titre\":${escJson(c.titre)},\"coutEtoiles\":${c.coutEtoiles}}")
                if (idxCf < couponsFamille.lastIndex) append(",")
                append("\n")
            }
            append("  ]\n")
            append("}\n")
        }
    }

    data class ApercuSauvegarde(
        val version: Int,
        val nbProfils: Int,
        val nomsProfils: List<String>,
        val nbSeances: Int,
        val nbBonusCoop: Int
    )

    private data class ProfilPrepare(
        val profil: Profil,
        val historique: List<SeanceFaite>,
        val autocollants: Map<String, Autocollant>,
        val pesees: List<Pesee>,
        val prevention: String?,
        val routines: List<RoutineFavorite>,
        val etoilesBonus: Int,
        val accessoire: AccessoireGardien,
        val couponsUtilises: List<CouponUtilise>
    )

    private data class SauvegardeParsee(
        val version: Int,
        val actifId: String?,
        val coachVocal: Boolean?,
        val bonusCoop: List<Long>?,
        val couponsFamille: List<CouponFamille>?,
        val prepares: List<ProfilPrepare>
    )

    private fun parserSauvegarde(json: String): SauvegardeParsee {
        val root = ParseurJson(json).parseObject()
        val version = (root["version"] as? Number)?.toInt() ?: error("Champ 'version' manquant")
        require(version in 1..8) { "Version de sauvegarde non supportée : $version" }

        @Suppress("UNCHECKED_CAST")
        val profilsRaw = root["profils"] as? List<Map<String, Any?>> ?: error("Liste 'profils' invalide")
        require(profilsRaw.isNotEmpty()) { "Aucun profil dans la sauvegarde" }

        val prepares = profilsRaw.map { pMap ->
            val idBrut = (pMap["id"] as? String).orEmpty()
            val objectif = Objectif.valueOf((pMap["objectif"] as? String) ?: Objectif.FORME.name)
            val niveau = Niveau.valueOf((pMap["niveau"] as? String) ?: Niveau.DEBUTANT.name)
            val equipement = Equipement.valueOf((pMap["equipement"] as? String) ?: Equipement.SALLE.name)
            val style = (pMap["styleMentor"] as? String)?.let {
                try { StyleMentor.valueOf(it) } catch (_: Exception) { null }
            } ?: StyleMentor.BIENVEILLANT
            val espece = (pMap["especeCompagnon"] as? String)?.let {
                try { EspeceCompagnon.valueOf(it) } catch (_: Exception) { null }
            } ?: EspeceCompagnon.PYROX
            val modeSobre = (pMap["modeHoloSobriete"] as? Boolean) ?: false
            val meilleurStade = (pMap["meilleurStadeCompagnon"] as? Number)?.toInt()?.coerceIn(0, 5) ?: 0

            @Suppress("UNCHECKED_CAST")
            val exclus = (pMap["exercicesExclus"] as? List<Any?>)?.mapNotNull { it as? String }?.toSet() ?: emptySet()
            @Suppress("UNCHECKED_CAST")
            val limites = (pMap["limites"] as? List<Any?>)?.mapNotNull { it as? String }?.toSet() ?: emptySet()

            val profil = Profil(
                objectif = objectif,
                niveau = niveau,
                equipement = equipement,
                joursParSemaine = (pMap["joursParSemaine"] as? Number)?.toInt() ?: 3,
                age = (pMap["age"] as? Number)?.toInt(),
                poidsKg = (pMap["poidsKg"] as? Number)?.toDouble(),
                id = idBrut,
                prenom = (pMap["prenom"] as? String).orEmpty(),
                couleurIndex = (pMap["couleurIndex"] as? Number)?.toInt() ?: 0,
                iconeIndex = (pMap["iconeIndex"] as? Number)?.toInt() ?: 0,
                veloStationnaire = (pMap["veloStationnaire"] as? Boolean) ?: false,
                barreFixe = (pMap["barreFixe"] as? Boolean) ?: false,
                exercicesExclus = exclus,
                limites = limites,
                debutCycleMillis = (pMap["debutCycleMillis"] as? Number)?.toLong() ?: 0L,
                styleMentor = style,
                especeCompagnon = espece,
                modeHoloSobriete = modeSobre,
                meilleurStadeCompagnon = meilleurStade
            )

            @Suppress("UNCHECKED_CAST")
            val histRaw = pMap["historique"] as? List<Map<String, Any?>> ?: emptyList()
            val hist = histRaw.map { hMap ->
                @Suppress("UNCHECKED_CAST")
                val seriesRaw = hMap["series"] as? List<Map<String, Any?>> ?: emptyList()
                val series = seriesRaw.map { sMap ->
                    SerieFaite(
                        exerciceId = (sMap["exerciceId"] as? String).orEmpty(),
                        reps = (sMap["reps"] as? Number)?.toInt() ?: 0,
                        poidsKg = (sMap["poidsKg"] as? Number)?.toDouble() ?: 0.0
                    )
                }
                @Suppress("UNCHECKED_CAST")
                val dureesRaw = hMap["dureesParExercice"] as? Map<String, Any?> ?: emptyMap()
                val durees = dureesRaw.mapNotNull { (k, v) -> (v as? Number)?.toInt()?.let { k to it } }.toMap()
                @Suppress("UNCHECKED_CAST")
                val ressRaw = hMap["ressentis"] as? Map<String, Any?> ?: emptyMap()
                val ress = ressRaw.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()
                SeanceFaite(
                    dateMillis = (hMap["dateMillis"] as? Number)?.toLong() ?: 0L,
                    nomJour = (hMap["nomJour"] as? String).orEmpty(),
                    dureeSec = (hMap["dureeSec"] as? Number)?.toInt() ?: 0,
                    series = series,
                    dureesParExercice = durees,
                    ressentis = ress
                )
            }

            @Suppress("UNCHECKED_CAST")
            val stickersRaw = pMap["autocollants"] as? List<Map<String, Any?>> ?: emptyList()
            val stickers = stickersRaw.mapNotNull { aMap ->
                val eid = aMap["exerciceId"] as? String ?: return@mapNotNull null
                eid to Autocollant(
                    exerciceId = eid,
                    compteur = (aMap["compteur"] as? Number)?.toInt() ?: 1,
                    dernierGainMillis = (aMap["dernierGainMillis"] as? Number)?.toLong() ?: 0L
                )
            }.toMap()

            @Suppress("UNCHECKED_CAST")
            val peseesRaw = pMap["pesees"] as? List<Map<String, Any?>> ?: emptyList()
            val pesees = peseesRaw.mapNotNull { wMap ->
                val d = (wMap["dateMillis"] as? Number)?.toLong() ?: return@mapNotNull null
                val kg = (wMap["poidsKg"] as? Number)?.toDouble() ?: return@mapNotNull null
                Pesee(d, kg)
            }

            val prev = pMap["intentionPrevention"] as? String

            @Suppress("UNCHECKED_CAST")
            val routinesRaw = pMap["routinesFavorites"] as? List<Map<String, Any?>> ?: emptyList()
            val routines = routinesRaw.mapNotNull { rMap ->
                val rid = (rMap["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val rnom = (rMap["nom"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                @Suppress("UNCHECKED_CAST")
                val eids = (rMap["exerciceIds"] as? List<Any?>)?.mapNotNull { it as? String }
                    ?.filter { Bibliotheque.parIdOuNull(it) != null }.orEmpty()
                if (eids.isEmpty()) null else RoutineFavorite(rid, rnom, eids)
            }

            val etoilesBonus = (pMap["etoilesBonus"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            val accessoire = (pMap["accessoireGardien"] as? String)?.let {
                try { AccessoireGardien.valueOf(it) } catch (_: Exception) { null }
            } ?: AccessoireGardien.AUCUN
            @Suppress("UNCHECKED_CAST")
            val couponsUtilisesRaw = pMap["couponsUtilises"] as? List<Map<String, Any?>> ?: emptyList()
            val couponsUtilises = couponsUtilisesRaw.mapNotNull { cMap ->
                val d = (cMap["dateMillis"] as? Number)?.toLong() ?: return@mapNotNull null
                val cid = (cMap["couponId"] as? String).orEmpty()
                val titre = (cMap["titre"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val cout = (cMap["coutEtoiles"] as? Number)?.toInt()?.coerceIn(1, 50) ?: return@mapNotNull null
                CouponUtilise(d, cid, titre, cout)
            }

            ProfilPrepare(profil, hist, stickers, pesees, prev, routines, etoilesBonus, accessoire, couponsUtilises)
        }

        @Suppress("UNCHECKED_CAST")
        val bonusCoop = (root["bonusCoop"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toLong() }
        @Suppress("UNCHECKED_CAST")
        val couponsFamille = (root["couponsFamille"] as? List<Map<String, Any?>>)?.mapNotNull { cMap ->
            val cid = (cMap["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val titre = (cMap["titre"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val cout = (cMap["coutEtoiles"] as? Number)?.toInt()?.coerceIn(1, 50) ?: return@mapNotNull null
            CouponFamille(cid, titre, cout)
        }
        return SauvegardeParsee(
            version = version,
            actifId = root["actifId"] as? String,
            coachVocal = root["coachVocal"] as? Boolean,
            bonusCoop = bonusCoop,
            couponsFamille = couponsFamille,
            prepares = prepares
        )
    }

    fun apercu(json: String): Result<ApercuSauvegarde> = runCatching {
        val parsed = parserSauvegarde(json)
        ApercuSauvegarde(
            version = parsed.version,
            nbProfils = parsed.prepares.size,
            nomsProfils = parsed.prepares.map { it.profil.nomAffiche() },
            nbSeances = parsed.prepares.sumOf { it.historique.size },
            nbBonusCoop = parsed.bonusCoop?.size ?: 0
        )
    }

    fun importer(registre: RegistreProfils, json: String): Result<Int> = runCatching {
        val parsed = parserSauvegarde(json)

        // Phase 2 : écriture atomique une fois tout le JSON validé
        val nouveauxIds = mutableListOf<String>()
        for (item in parsed.prepares) {
            val sauve = registre.sauverProfil(item.profil)
            nouveauxIds.add(sauve.id)
            registre.effacerEnCours(sauve.id)
            registre.sauverHistorique(sauve.id, item.historique)
            registre.sauverAutocollants(sauve.id, item.autocollants)
            registre.sauverPesees(sauve.id, item.pesees)
            registre.definirIntentionPrevention(sauve.id, item.prevention)
            registre.sauverRoutinesFavorites(sauve.id, item.routines)
            if (item.etoilesBonus > 0 || pMapHasV82(parsed)) {
                registre.sauverEtoilesBonus(sauve.id, item.etoilesBonus)
            }
            if (item.accessoire != AccessoireGardien.AUCUN) {
                registre.definirAccessoireGardien(sauve.id, item.accessoire)
            }
            if (item.couponsUtilises.isNotEmpty()) {
                registre.sauverCouponsUtilises(sauve.id, item.couponsUtilises)
            }
        }

        val actifImporte = parsed.actifId
        if (actifImporte != null && actifImporte in nouveauxIds) {
            registre.definirActif(actifImporte)
        } else if (nouveauxIds.isNotEmpty()) {
            registre.definirActif(nouveauxIds.first())
        }
        parsed.coachVocal?.let { registre.definirCoachVocal(it) }
        parsed.bonusCoop?.let { registre.sauverBonusCoopTimestamps(it) }
        parsed.couponsFamille?.let { registre.sauverCouponsFamille(it) }
        parsed.prepares.size
    }

    private fun pMapHasV82(parsed: SauvegardeParsee): Boolean =
        parsed.couponsFamille != null

    private class ParseurJson(private val src: String) {
        private var pos = 0

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun peek(): Char {
            skipWs()
            if (pos >= src.length) error("Fin de JSON inattendue")
            return src[pos]
        }

        fun parseObject(): Map<String, Any?> {
            skipWs()
            require(pos < src.length && src[pos] == '{') { "Objet JSON attendu à $pos" }
            pos++
            val map = linkedMapOf<String, Any?>()
            if (peek() == '}') { pos++; return map }
            while (true) {
                val key = parseString()
                skipWs()
                require(pos < src.length && src[pos] == ':') { "':' attendu à $pos" }
                pos++
                map[key] = parseValue()
                when (peek()) {
                    ',' -> pos++
                    '}' -> { pos++; return map }
                    else -> error("',' ou '}' attendu à $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            skipWs()
            require(pos < src.length && src[pos] == '[') { "Tableau JSON attendu à $pos" }
            pos++
            val list = mutableListOf<Any?>()
            if (peek() == ']') { pos++; return list }
            while (true) {
                list.add(parseValue())
                when (peek()) {
                    ',' -> pos++
                    ']' -> { pos++; return list }
                    else -> error("',' ou ']' attendu à $pos")
                }
            }
        }

        private fun parseValue(): Any? = when (peek()) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> { require(src.startsWith("true", pos)); pos += 4; true }
            'f' -> { require(src.startsWith("false", pos)); pos += 5; false }
            'n' -> { require(src.startsWith("null", pos)); pos += 4; null }
            else -> parseNumber()
        }

        private fun parseString(): String {
            skipWs()
            require(pos < src.length && src[pos] == '"') { "Chaîne attendue à $pos" }
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) error("Échappement incomplet")
                        when (val e = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(e)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            error("Chaîne non terminée")
        }

        private fun parseNumber(): Number {
            skipWs()
            val start = pos
            while (pos < src.length && (src[pos].isDigit() || src[pos] in "-+.eE")) pos++
            val txt = src.substring(start, pos)
            return if ('.' in txt || 'e' in txt || 'E' in txt) txt.toDouble() else txt.toLong()
        }
    }
}
