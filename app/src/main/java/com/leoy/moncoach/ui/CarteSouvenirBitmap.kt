package com.leoy.moncoach.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.BilanSeanceMentor
import com.leoy.moncoach.data.Compagnons
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.Stats
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * v7.0 — Générateur 100 % natif et hors-ligne de « Carte Souvenir Dark Gym » (PNG).
 * Aucune donnée sensible (ni âge ni poids corporel) n'y figure.
 * Pour un profil Junior, seul le nombre d'étoiles / séries est mis en avant (jamais de tonnage).
 */
object CarteSouvenirBitmap {

    private fun tronquer(texte: String, paint: Paint, largeurMax: Float): String {
        if (texte.isEmpty() || largeurMax <= 0f || paint.measureText(texte) <= largeurMax) return texte
        val nb = paint.breakText(texte, true, (largeurMax - paint.measureText("…")).coerceAtLeast(1f), null)
        return texte.take(nb.coerceAtLeast(1)) + "…"
    }

    fun generer(
        seance: SeanceFaite,
        profil: Profil,
        bilan: BilanSeanceMentor,
        historiqueComplet: List<SeanceFaite>,
        context: Context? = null,
        couronneTribu: Boolean = false
    ): Bitmap {
        val w = 900
        val h = 1120
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val etatComp = Compagnons.calculer(profil, listOf(seance) + historiqueComplet, couronneTribu, seance.dateMillis)

        val pFond = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0E12.toInt() }
        val pCarte = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF121920.toInt() }
        val pSurface2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B232E.toInt() }
        val pBordure = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1F2A36.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val pCitron = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFA3E635.toInt() }
        val pOrange = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFB923C.toInt() }

        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), pFond)

        val rectCarte = RectF(44f, 44f, w - 44f, h - 44f)
        canvas.drawRoundRect(rectCarte, 44f, 44f, pCarte)
        canvas.drawRoundRect(rectCarte, 44f, 44f, pBordure)

        // Bande supérieure citron
        canvas.drawRoundRect(RectF(88f, 96f, 250f, 108f), 6f, 6f, pCitron)

        val tMarque = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFA3E635.toInt()
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.12f
        }
        canvas.drawText("MONCOACH · BILAN ATHLÉTIQUE", 88f, 156f, tMarque)

        val medX0 = w - 272f
        val medY0 = 92f
        val medTaille = 156f
        val fmtDate = SimpleDateFormat("EEEE d MMMM yyyy", Locale.CANADA_FRENCH)
        val dateStr = fmtDate.format(Date(seance.dateMillis)).replaceFirstChar { it.uppercase() }
        val tDoux = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9AA7B8.toInt()
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(tronquer("${profil.nomAffiche()} · $dateStr", tDoux, medX0 - 112f), 88f, 202f, tDoux)

        val tTitre = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF1F5F9.toInt()
            textSize = 62f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(tronquer(seance.nomJour, tTitre, medX0 - 112f), 88f, 294f, tTitre)

        // Médaillon Gardien Évolutif v8.0 en haut à droite
        val medRect = RectF(medX0, medY0, medX0 + medTaille, medY0 + medTaille)
        val pMedFond = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0E12.toInt() }
        val pMedBord = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = etatComp.espece.couleurHex.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(medRect, 28f, 28f, pMedFond)
        val bmpComp = context?.let { CompagnonAssets.chargerBitmap(it, etatComp.stade.assetNom) }
        if (bmpComp != null) {
            canvas.save()
            val clipPath = android.graphics.Path().apply {
                addRoundRect(RectF(medX0 + 4f, medY0 + 4f, medX0 + medTaille - 4f, medY0 + medTaille - 4f), 24f, 24f, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            canvas.drawBitmap(bmpComp, null, RectF(medX0 + 4f, medY0 + 4f, medX0 + medTaille - 4f, medY0 + medTaille - 4f), Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        } else {
            canvas.drawCircle(medX0 + medTaille / 2f, medY0 + medTaille / 2f, 44f, pMedBord)
        }
        canvas.drawRoundRect(medRect, 28f, 28f, pMedBord)
        val tGardien = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = etatComp.espece.couleurHex.toInt()
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val tagExtra = buildString {
            if (etatComp.chromatique) append(" ✨")
            if (couronneTribu) append(" ♛")
        }
        val libGardien = tronquer("${etatComp.stade.nom} · St.${etatComp.stade.niveau}$tagExtra", tGardien, medTaille + 44f)
        canvas.drawText(libGardien, medX0 + medTaille / 2f, medY0 + medTaille + 28f, tGardien)

        // 3 tuiles KPI
        val junior = profil.estJunior()
        val kpis = listOf(
            "DURÉE" to "${(seance.dureeSec / 60).coerceAtLeast(1)} min",
            (if (junior) "ÉTOILE" else "TONNAGE") to (if (junior) "★ +1" else fmtTonnageCompact(seance.volumeKg)),
            "SÉRIES" to "${seance.series.size}"
        )
        val largeurTuile = (w - 176f - 32f) / 3f
        kpis.forEachIndexed { idx, (etiq, valeur) ->
            val x0 = 88f + idx * (largeurTuile + 16f)
            val r = RectF(x0, 346f, x0 + largeurTuile, 496f)
            canvas.drawRoundRect(r, 26f, 26f, pSurface2)
            val tLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF8B98A9.toInt()
                textSize = 21f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val tVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (idx == 1) 0xFFFB923C.toInt() else 0xFFA3E635.toInt()
                textSize = 44f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(etiq, x0 + 24f, 392f, tLabel)
            canvas.drawText(valeur, x0 + 24f, 456f, tVal)
        }

        // Groupes musculaires sollicités
        val groupes = seance.series.mapNotNull { Bibliotheque.parIdOuNull(it.exerciceId)?.groupe?.label }.distinct()
        val tSection = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF8B98A9.toInt()
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("GROUPES SOLLICITÉS", 88f, 566f, tSection)
        val tCorps = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF1F5F9.toInt()
            textSize = 32f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(tronquer(groupes.joinToString("  ·  ").ifBlank { "Corps complet" }, tCorps, w - 176f), 88f, 614f, tCorps)

        // Exercices clés (jusqu'à 4)
        canvas.drawText("MOUVEMENTS VALIDÉS", 88f, 690f, tSection)
        val parExo = seance.series.groupBy { it.exerciceId }.entries.take(4)
        var yExo = 742f
        val tExo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF1F5F9.toInt()
            textSize = 27f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        parExo.forEach { (exoId, series) ->
            val nomExo = Bibliotheque.nomOuInconnu(exoId)
            val maxPoids = series.maxOfOrNull { it.poidsKg } ?: 0.0
            val motS = if (series.size > 1) "séries" else "série"
            val detail = if (!junior && maxPoids > 0.0) {
                "${series.size} $motS · pic ${fmtKg(maxPoids)} kg"
            } else {
                "${series.size} $motS"
            }
            canvas.drawText(tronquer("• $nomExo ($detail)", tExo, w - 176f), 88f, yExo, tExo)
            yExo += 46f
        }

        // Bandeau bas : Records & Streak
        val streak = Stats.streakJours(listOf(seance) + historiqueComplet)
        val rBas = RectF(88f, 946f, w - 88f, 1034f)
        canvas.drawRoundRect(rBas, 24f, 24f, pSurface2)
        val nbRec = bilan.records.size
        val texteBas = when {
            !junior && nbRec > 0 -> "★ $nbRec record${if (nbRec > 1) "s" else ""} personnel${if (nbRec > 1) "s" else ""}  ·  Série de $streak jour${if (streak > 1) "s" else ""}"
            else -> "Régularité : $streak jour${if (streak > 1) "s" else ""} de suite  ·  100 % Hors-Ligne"
        }
        val tBas = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (!junior && nbRec > 0) 0xFFA3E635.toInt() else 0xFFFB923C.toInt()
            textSize = 27f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawCircle(124f, 990f, 10f, if (!junior && nbRec > 0) pCitron else pOrange)
        canvas.drawText(tronquer(texteBas, tBas, w - 262f), 150f, 999f, tBas)

        return bmp
    }

    /** Partage hors-ligne via MediaStore (API 29+) sans permission de stockage ni FileProvider externe. */
    fun partagerHorsLigne(context: Context, bitmap: Bitmap, nomFichier: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, nomFichier)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MonCoach")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri: Uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Partager ma carte MonCoach"))
            true
        } catch (_: Exception) {
            false
        }
    }
}
