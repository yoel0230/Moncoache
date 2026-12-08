package com.leoy.moncoach.ui

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.AccessoireGardien
import com.leoy.moncoach.data.Autocollants
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Compagnons
import com.leoy.moncoach.data.DefisSurprises
import com.leoy.moncoach.data.Durees
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.SeanceFaite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Écran de fin de séance v7.0 :
 * - KPIs alignés sur 1 seule ligne (zéro escalier « 2 / 430 / kg »).
 * - Debrief Mentor, records personnels, détection de plateau.
 * - Étirements de retour au calme guidés au minuteur (30 s).
 * - Carte Souvenir Dark Gym (export PNG hors-ligne + partage Android hors Junior).
 */
@Composable
internal fun EcranBilanSeance(
    etat: EtatSeance,
    profil: Profil,
    historique: List<SeanceFaite>,
    onAlerterFinEtirement: () -> Unit,
    onTerminee: (SeanceFaite) -> Unit,
    couronneTribu: Boolean = false,
    estDernierParticipant: Boolean = true,
    defiSurpriseFaitAujourdhui: Boolean = false,
    onValiderDefiSurprise: (() -> Boolean)? = null,
    accessoireGardien: AccessoireGardien = AccessoireGardien.AUCUN
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = MonCoachPalette
    val duree = remember(etat.finMillis, etat.debutMillis) {
        (((etat.finMillis ?: System.currentTimeMillis()) - etat.debutMillis) / 1000).toInt().coerceAtLeast(1)
    }
    val volume = etat.logs.sumOf { it.reps * it.poidsKg }
    val seancePreview = remember(etat.logs.size, duree) {
        SeanceFaite(
            etat.finMillis ?: System.currentTimeMillis(), etat.nomJour, duree, etat.logs.toList(),
            dureesParExercice = etat.dureesExo.toMap(),
            ressentis = etat.ressentis.toMap()
        )
    }
    val bilan = remember(seancePreview, historique.size) {
        Mentor.analyserFinSeance(seancePreview, historique, profil)
    }
    val etirements = remember(etat.nomJour, etat.plans.size) {
        Programme.etirements(JourProgramme(etat.nomJour, etat.plans.toList()))
    }
    var etirementActifId by remember { mutableStateOf<String?>(null) }
    var etirementRestant by remember { mutableStateOf(30) }
    var etirementsFaits by remember { mutableStateOf(emptySet<String>()) }
    var statutCarte by remember { mutableStateOf<String?>(null) }
    val defiDuJour = remember(profil.id) { DefisSurprises.defiDuJour(profil.id) }
    var defiEnCours by remember { mutableStateOf(false) }
    var defiRestant by remember { mutableStateOf(defiDuJour.dureeSec) }
    var defiValideLocal by remember(defiSurpriseFaitAujourdhui) { mutableStateOf(defiSurpriseFaitAujourdhui) }
    val evolution = remember(seancePreview, historique.size) {
        Compagnons.vientDevoluer(profil, historique, seancePreview)
    }
    val etatGardienApres = remember(seancePreview, historique.size) {
        Compagnons.calculer(profil, listOf(seancePreview) + historique, maintenantMillis = seancePreview.dateMillis)
    }
    var montreCelebrationEvolution by remember(evolution) { mutableStateOf(evolution != null) }

    val apercuCarte by produceState<Bitmap?>(initialValue = null, seancePreview, profil.id, historique.size, couronneTribu) {
        value = withContext(Dispatchers.Default) {
            CarteSouvenirBitmap.generer(seancePreview, profil, bilan, historique, context = context, couronneTribu = couronneTribu)
        }
    }

    if (montreCelebrationEvolution && evolution != null) {
        DialogueCelebrationEvolution(
            espece = profil.especeCompagnon,
            ancien = evolution.first,
            nouveau = evolution.second,
            prenom = profil.nomAffiche(),
            onContinuer = { montreCelebrationEvolution = false }
        )
    }

    val savePngLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val resultat = withContext(Dispatchers.IO) {
                    runCatching {
                        val bmp = apercuCarte ?: CarteSouvenirBitmap.generer(
                            seancePreview, profil, bilan, historique, context = context, couronneTribu = couronneTribu
                        )
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                    }
                }
                statutCarte = if (resultat.isSuccess) {
                    "Carte souvenir PNG enregistrée !"
                } else {
                    "Erreur d'enregistrement : ${resultat.exceptionOrNull()?.message ?: "inconnue"}"
                }
            }
        }
    }

    LaunchedEffect(etirementActifId) {
        val id = etirementActifId ?: return@LaunchedEffect
        etirementRestant = 30
        while (etirementRestant > 0) {
            delay(1000)
            etirementRestant -= 1
        }
        onAlerterFinEtirement()
        etirementsFaits = etirementsFaits + id
        etirementActifId = null
    }

    LaunchedEffect(defiEnCours) {
        if (!defiEnCours) return@LaunchedEffect
        defiRestant = defiDuJour.dureeSec
        while (defiRestant > 0) {
            delay(1000)
            defiRestant -= 1
        }
        onAlerterFinEtirement()
        defiEnCours = false
        if (!defiValideLocal) {
            val ok = onValiderDefiSurprise?.invoke() ?: false
            if (ok) defiValideLocal = true
        }
    }

    CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(bilan.titre, style = MaterialTheme.typography.headlineMedium, color = palette.vertEnergie)
            Text(bilan.messageMentor, color = palette.textePrincipal, fontSize = 14.5.sp)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCarteV2("Durée", "${(duree / 60).coerceAtLeast(1)}\u00A0min", palette.vertEnergie, Modifier.weight(1f))
                if (profil.estJunior()) {
                    StatCarteV2("Séries", "${etat.logs.size}", palette.orangeAccent, Modifier.weight(1f))
                } else {
                    StatCarteV2("Tonnage", fmtTonnageCompact(volume), palette.orangeAccent, Modifier.weight(1f))
                }
                StatCarteV2("Exercices", "${etat.logs.map { it.exerciceId }.distinct().size}", palette.bleuInfo, Modifier.weight(1f))
            }

            if (bilan.records.isNotEmpty()) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(palette.vertEnergie.copy(alpha = 0.14f))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (bilan.records.size > 1) "NOUVEAUX RECORDS PERSONNELS" else "NOUVEAU RECORD PERSONNEL",
                            color = palette.vertEnergie,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            letterSpacing = 1.sp
                        )
                        bilan.records.forEach { rec ->
                            val labelRec = if (rec.estUnRM) "1RM estimé : ${fmtKg(rec.nouveauKg)}\u00A0kg" else "Charge max : ${fmtKg(rec.nouveauKg)}\u00A0kg"
                            Text(
                                "• ${Bibliotheque.nomOuInconnu(rec.exerciceId)} — $labelRec (avant : ${fmtKg(rec.ancienKg)}\u00A0kg)",
                                color = palette.textePrincipal,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (bilan.plateaux.isNotEmpty()) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(palette.orangeAccent.copy(alpha = 0.14f))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("CONSEIL DU MENTOR (PLATEAU)", color = palette.orangeAccent, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = 1.sp)
                        bilan.plateaux.forEach { alerte ->
                            Text("• ${alerte.message}", color = palette.textePrincipal, fontSize = 13.sp)
                        }
                    }
                }
            }

            if (etat.dureesExo.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Temps par exercice", color = palette.textePrincipal, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    etat.dureesExo.entries.forEach { (id, sec) ->
                        Text("• ${Bibliotheque.nomOuInconnu(id)} : ${Durees.format(sec)}", color = palette.texteDoux, fontSize = 13.sp)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Retour au calme guidé (30 s par étirement)", color = palette.textePrincipal, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                etirements.forEach { et ->
                    val enCoursEt = etirementActifId == et.id
                    val faitEt = et.id in etirementsFaits
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface2)
                            .clickable { etirementActifId = if (enCoursEt) null else et.id }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(et.nom, color = palette.textePrincipal, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Text(
                            when {
                                enCoursEt -> "${etirementRestant}\u00A0s…"
                                faitEt -> "Fait ✓"
                                else -> "Go 30\u00A0s"
                            },
                            color = if (enCoursEt) palette.orangeAccent else palette.vertEnergie,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            style = StyleTabulaire
                        )
                    }
                }
            }

            // v8.0 : Résumé du Gardien après la séance
            Box(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface2)
                    .clickable(enabled = evolution != null) { montreCelebrationEvolution = true }
                    .padding(12.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PortraitCompagnon(
                        etat = etatGardienApres,
                        taille = 54.dp,
                        animer = false,
                        accessoire = accessoireGardien
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${etatGardienApres.stade.nom} · Stade ${etatGardienApres.stade.niveau}/5",
                            color = palette.textePrincipal,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            if (evolution != null) "Évolution débloquée : ${evolution.first.nom} → ${evolution.second.nom} (toucher pour revoir)"
                            else Compagnons.messageEncouragement(etatGardienApres, profil),
                            color = if (evolution != null) palette.vertEnergie else palette.texteDoux,
                            fontSize = 12.sp
                        )
                    }
                    if (evolution != null) {
                        Pastille("ÉVOLUÉ !", couleur = palette.vertEnergie)
                    }
                }
            }

            // v7.0 / v8.1 : Aperçu en direct + export Carte Souvenir Dark Gym (PNG local + Partage système hors Junior)
            Box(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface2)
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CARTE SOUVENIR DARK GYM (HORS-LIGNE)", color = palette.texteTertiaire, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    apercuCarte?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Aperçu de ta carte souvenir",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BoutonSecondaire(
                            texte = "Sauver PNG",
                            onClick = { savePngLauncher.launch("moncoach-seance-${System.currentTimeMillis() / 1000}.png") },
                            modifier = Modifier.weight(1f),
                            hauteur = 44.dp
                        )
                        if (!profil.estJunior() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            BoutonSecondaire(
                                texte = "Partager",
                                onClick = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            val bmp = apercuCarte ?: CarteSouvenirBitmap.generer(
                                                seancePreview, profil, bilan, historique, context = context, couronneTribu = couronneTribu
                                            )
                                            CarteSouvenirBitmap.partagerHorsLigne(
                                                context,
                                                bmp,
                                                "moncoach-${System.currentTimeMillis() / 1000}.png"
                                            )
                                        }
                                        if (!ok) statutCarte = "Utilise « Enregistrer PNG » sur cet appareil."
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                hauteur = 44.dp
                            )
                        }
                    }
                    statutCarte?.let {
                        Text(it, color = palette.vertEnergie, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (onValiderDefiSurprise != null) {
                Box(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (defiValideLocal) palette.vertEnergie.copy(alpha = 0.14f) else palette.surface2)
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "DÉFI SURPRISE DU JOUR",
                                color = palette.orangeAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Pastille(
                                texte = if (defiValideLocal) "+1 ★ gagné !" else "+1 ★ bonus",
                                couleur = if (defiValideLocal) palette.vertEnergie else palette.orangeAccent
                            )
                        }
                        Text(defiDuJour.titre, color = palette.textePrincipal, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        Text(defiDuJour.consigne, color = palette.texteDoux, fontSize = 12.5.sp)
                        if (!defiValideLocal) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BoutonSecondaire(
                                    texte = if (defiEnCours) "${defiRestant} s…" else "Lancer ${defiDuJour.dureeSec} s",
                                    onClick = { defiEnCours = !defiEnCours },
                                    modifier = Modifier.weight(1f),
                                    hauteur = 44.dp
                                )
                                BoutonSecondaire(
                                    texte = "Défi réussi ✓",
                                    onClick = {
                                        defiEnCours = false
                                        if (onValiderDefiSurprise.invoke()) defiValideLocal = true
                                    },
                                    modifier = Modifier.weight(1f),
                                    hauteur = 44.dp,
                                    couleurTexte = palette.vertEnergie
                                )
                            }
                        }
                    }
                }
            }

            val nbAutoAlbum = if (Autocollants.concerne(profil)) Autocollants.nbGagnes(etat.autocollants, profil) else 0
            if (profil.estJunior() || nbAutoAlbum > 0) {
                Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (profil.estJunior()) {
                        Text("★", fontSize = 40.sp, color = palette.orangeAccent)
                        Text("+1 étoile gagnée !", color = palette.textePrincipal, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Retrouve tes badges dans Progrès.", color = palette.texteDoux, fontSize = 13.5.sp)
                    }
                    if (nbAutoAlbum > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Autocollants dans ton album : $nbAutoAlbum — va les voir dans Progrès !",
                            color = palette.textePrincipal,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    BoutonPrincipal(
        texte = if (estDernierParticipant) "Enregistrer et retour à l'accueil" else "Valider et passer au suivant",
        onClick = { onTerminee(seancePreview) },
        modifier = Modifier.fillMaxWidth()
    )
}
