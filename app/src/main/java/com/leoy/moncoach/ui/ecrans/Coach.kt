package com.leoy.moncoach.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.leoy.moncoach.data.AffichageCoach
import com.leoy.moncoach.data.AccessoireGardien
import com.leoy.moncoach.data.Autocollant
import com.leoy.moncoach.data.Autocollants
import com.leoy.moncoach.data.Besoin
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.CelebrationCoach
import com.leoy.moncoach.data.Compagnons
import com.leoy.moncoach.data.Conseils
import com.leoy.moncoach.data.Durees
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.SeanceEnCours
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.SerieFaite
import kotlinx.coroutines.delay
import java.util.Locale

private fun alerterFinRepos(context: Context, toneGenerator: ToneGenerator? = null) {
    try {
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 700)
    } catch (_: Exception) { }
    try {
        val vib: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 250, 120, 250), -1))
        } else {
            @Suppress("DEPRECATION") vib?.vibrate(400)
        }
    } catch (_: Exception) { }
}

@Composable
private fun TexteValeurPave(texte: String) {
    var taille by remember(texte) {
        mutableStateOf(if (texte.length > 20) 11.5.sp else 16.sp)
    }
    Text(
        texte,
        fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = taille,
        color = TextePrincipal, style = StyleTabulaire,
        maxLines = 1, softWrap = false,
        onTextLayout = { resultat ->
            if (resultat.hasVisualOverflow && taille > 10.5.sp) {
                taille = (taille.value - 0.5f).sp
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EcranCoach(
    etat: EtatSeance,
    equipement: Equipement,
    profil: Profil,
    historique: List<SeanceFaite> = emptyList(),
    onTerminee: (SeanceFaite) -> Unit,
    onAbandon: () -> Unit,
    onAutocollantsMaj: (Map<String, Autocollant>) -> Unit = {},
    onPause: (() -> Unit)? = null,
    onInstantane: (SeanceEnCours) -> Unit = {},
    coachVocalActif: Boolean = false,
    onBasculerCoachVocal: () -> Unit = {},
    duoBanner: (@Composable () -> Unit)? = null,
    prochainMembreRelais: String? = null,
    onPasserRelaisSuivant: (() -> Unit)? = null,
    couronneTribu: Boolean = false,
    estDernierParticipant: Boolean = true,
    vocalPartage: CoachVocal? = null,
    defiSurpriseFaitAujourdhui: Boolean = false,
    onValiderDefiSurprise: (() -> Boolean)? = null,
    accessoireGardien: AccessoireGardien = AccessoireGardien.AUCUN
) {
    val context = LocalContext.current
    val palette = MonCoachPalette
    val haptique = LocalHapticFeedback.current
    val vueLocale = LocalView.current

    val permissionNotifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    permissionNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            } catch (_: Exception) { }
        }
    }

    val toneGenerator = remember {
        try { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100) } catch (_: Exception) { null }
    }
    DisposableEffect(toneGenerator) {
        onDispose { try { toneGenerator?.release() } catch (_: Exception) { } }
    }

    val vocalLocal = remember(coachVocalActif, vocalPartage == null) {
        if (vocalPartage == null && coachVocalActif) CoachVocal(context) else null
    }
    DisposableEffect(vocalLocal) {
        onDispose { vocalLocal?.fermer() }
    }
    val vocal = vocalPartage ?: vocalLocal

    DisposableEffect(vueLocale) {
        vueLocale.keepScreenOn = true
        onDispose { vueLocale.keepScreenOn = false }
    }

    // Pont pour boutons +15s / Passer sur la notification persistante de repos
    DisposableEffect(etat) {
        ReposServiceBridge.onAjouter15s = {
            etat.reposRestant?.let { r ->
                etat.reposRestant = r + 15
                etat.reposTotal += 15
            }
        }
        ReposServiceBridge.onPasser = {
            etat.reposRestant = null
            ReposForegroundService.arreter(context)
        }
        onDispose {
            ReposServiceBridge.onAjouter15s = null
            ReposServiceBridge.onPasser = null
            ReposForegroundService.arreter(context)
        }
    }

    var confirmerSortie by remember { mutableStateOf(false) }
    BackHandler {
        when {
            etat.montreRemplacement -> etat.montreRemplacement = false
            etat.logs.isEmpty() -> onAbandon()
            else -> confirmerSortie = true
        }
    }

    // Chrono de séance monotone (figé dès l'entrée sur le bilan final)
    val estBilanFinal = etat.indexExo >= etat.plans.size
    var secondesSeance by remember(etat.debutMillis) {
        mutableStateOf((((etat.finMillis ?: System.currentTimeMillis()) - etat.debutMillis) / 1000).toInt().coerceAtLeast(0))
    }
    LaunchedEffect(etat.debutMillis, estBilanFinal) {
        if (estBilanFinal) {
            if (etat.finMillis == null) etat.finMillis = System.currentTimeMillis()
            secondesSeance = (((etat.finMillis ?: System.currentTimeMillis()) - etat.debutMillis) / 1000).toInt().coerceAtLeast(0)
            return@LaunchedEffect
        }
        while (true) {
            secondesSeance = ((System.currentTimeMillis() - etat.debutMillis) / 1000).toInt().coerceAtLeast(0)
            delay(500)
        }
    }

    // Compte à rebours monotone du repos + voix + service notification
    var dernierReposProgramme by remember { mutableStateOf<Int?>(null) }
    var finReposElapsedMs by remember { mutableStateOf(0L) }
    var dernierChiffreDit by remember { mutableStateOf(-1) }
    LaunchedEffect(etat.reposRestant != null, etat.celebration == null) {
        if (etat.reposRestant == null || etat.celebration != null) {
            dernierReposProgramme = null
            dernierChiffreDit = -1
            ReposForegroundService.arreter(context)
            return@LaunchedEffect
        }
        while (true) {
            val actuel = etat.reposRestant ?: break
            val maintenant = SystemClock.elapsedRealtime()
            if (dernierReposProgramme == null || actuel != dernierReposProgramme) {
                finReposElapsedMs = maintenant + actuel * 1000L
                dernierReposProgramme = actuel
                val titreExo = if (etat.indexExo < etat.plans.size) {
                    Bibliotheque.parId(etat.planActuel().exerciceId).nom
                } else "Séance"
                ReposForegroundService.demarrer(context, System.currentTimeMillis() + actuel * 1000L, titreExo)
            }
            val restant = ((finReposElapsedMs - maintenant + 999L) / 1000L).toInt().coerceAtLeast(0)
            if (restant != actuel) {
                dernierReposProgramme = restant
                etat.reposRestant = restant
            }
            if (coachVocalActif && restant in 1..3 && restant != dernierChiffreDit) {
                dernierChiffreDit = restant
                vocal?.parler(restant.toString(), urgent = true)
            }
            if (restant <= 0) {
                alerterFinRepos(context, toneGenerator)
                if (coachVocalActif) vocal?.parler("C'est parti !", urgent = true)
                val exoNom = if (etat.indexExo < etat.plans.size) Bibliotheque.parId(etat.planActuel().exerciceId).nom else "Série suivante"
                ReposForegroundService.arreter(context)
                ReposForegroundService.notifierFinRepos(context, exoNom)
                dernierReposProgramme = null
                etat.reposRestant = null
                break
            }
            delay(250)
        }
    }

    LaunchedEffect(
        etat.logs.size, etat.indexExo, etat.indexSerie,
        etat.plans.map { it.exerciceId }, etat.ressentis.toMap()
    ) {
        if (etat.logs.isNotEmpty()) onInstantane(etat.instantane())
    }

    if (confirmerSortie) {
        val n = etat.logs.size
        val pauseFn = onPause
        AlertDialog(
            onDismissRequest = { confirmerSortie = false },
            title = { Text("Quitter la séance ?") },
            text = {
                Text(
                    if (pauseFn != null) "$n série${if (n > 1) "s" else ""} déjà faite${if (n > 1) "s" else ""}. Tu peux mettre la séance en pause et la reprendre depuis l'Accueil, ou l'abandonner."
                    else "$n série${if (n > 1) "s" else ""} déjà faite${if (n > 1) "s" else ""}. Veux-tu continuer la séance de groupe ou l'abandonner ?"
                )
            },
            confirmButton = {
                if (pauseFn != null) {
                    TextButton(onClick = { confirmerSortie = false; pauseFn() }) { Text("Mettre en pause") }
                } else {
                    TextButton(onClick = { confirmerSortie = false }) { Text("Continuer") }
                }
            },
            dismissButton = {
                Row {
                    if (pauseFn != null) {
                        TextButton(onClick = { confirmerSortie = false }) { Text("Continuer") }
                    }
                    TextButton(onClick = { confirmerSortie = false; onAbandon() }) { Text("Abandonner") }
                }
            }
        )
    }

    val enFinExercice = etat.indexExo < etat.plans.size &&
        etat.finExerciceIndex != null && etat.finExerciceIndex == etat.indexExo
    val enCoursExercice = etat.indexExo < etat.plans.size && !enFinExercice
    val planActifOuNull = etat.plans.getOrNull(etat.indexExo)
    val exoIdActuel = planActifOuNull?.exerciceId ?: ""
    val dureeCibleActuelle = planActifOuNull?.dureeCibleSec

    var restantDuree by remember(etat.indexExo, etat.indexSerie, exoIdActuel) { mutableStateOf(dureeCibleActuelle ?: 0) }
    val supersetPoidsReps = remember(etat.debutMillis) { mutableMapOf<Int, Pair<Double, Int>>() }
    val supersetTermines = remember(etat.debutMillis) { mutableSetOf<Int>() }
    val autocollantsSession = remember(etat.debutMillis) { mutableSetOf<String>() }

    val cleChronoExo = "${etat.indexExo}|$exoIdActuel"
    if (etat.chronoExoCle != cleChronoExo) {
        etat.chronoExoCle = cleChronoExo
        etat.chronoExoSec = 0
    }
    var chronoActif by remember(etat.indexExo, exoIdActuel) { mutableStateOf(true) }
    LaunchedEffect(etat.indexExo, exoIdActuel, chronoActif, etat.reposRestant == null, etat.celebration == null, enCoursExercice) {
        if (enCoursExercice && chronoActif && etat.reposRestant == null && etat.celebration == null) {
            while (true) { delay(1000); etat.chronoExoSec += 1 }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            duoBanner?.invoke()

            // ---- Barre du haut fixe ----
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (etat.indexExo < etat.plans.size) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(palette.surface2)
                                .border(1.dp, palette.bordureFine, CircleShape)
                                .clickable { if (etat.logs.isEmpty()) onAbandon() else confirmerSortie = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Fermer la séance", tint = palette.textePrincipal, modifier = Modifier.size(20.dp))
                        }
                    } else {
                        Spacer(Modifier.size(44.dp))
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (etat.indexExo >= etat.plans.size) "${etat.nomJour} · bilan final"
                            else "${etat.nomJour} · exercice ${minOf(etat.indexExo + 1, etat.plans.size)} sur ${etat.plans.size}",
                            color = palette.texteDoux, fontSize = 12.5.sp, maxLines = 1, softWrap = false
                        )
                        Text(
                            Durees.format(secondesSeance),
                            fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 22.sp,
                            style = StyleTabulaire, color = palette.textePrincipal
                        )
                    }
                    Box(
                        Modifier.size(40.dp).clip(CircleShape)
                            .background(if (coachVocalActif) AccentAplat else palette.surface2)
                            .border(1.dp, if (coachVocalActif) AccentAplat else palette.bordureFine, CircleShape)
                            .clickable { onBasculerCoachVocal() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (coachVocalActif) IconeSon else IconeSonCoupe,
                            contentDescription = "Coach vocal",
                            tint = if (coachVocalActif) TexteSurAccent else palette.texteDoux,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (enCoursExercice) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(palette.surface2)
                                .border(1.dp, palette.bordureFine, CircleShape)
                                .clickable { etat.montreRemplacement = !etat.montreRemplacement },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(IconeRemplacer, contentDescription = "Adapter l'exercice", tint = palette.textePrincipal, modifier = Modifier.size(20.dp))
                        }
                    } else {
                        Spacer(Modifier.size(44.dp))
                    }
                }
                if (etat.plans.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        etat.plans.forEachIndexed { i, _ ->
                            Box(
                                Modifier.weight(1f).height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (i <= etat.indexExo) AccentAplat else palette.surface2)
                            )
                        }
                    }
                }
                if (profil.estJunior()) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier.fillMaxWidth()
                            .background(palette.orangeAccent.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            "Mode Junior — À faire avec un adulte à côté. Technique d'abord !",
                            color = palette.orangeAccent, fontWeight = FontWeight.Bold, fontSize = 12.5.sp
                        )
                    }
                }
            }

            // ---- Corps défilant ----
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                val repos = etat.reposRestant
                if (repos != null) {
                    CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("REPOS", color = palette.orangeAccent, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, letterSpacing = 2.sp)
                            Spacer(Modifier.height(8.dp))
                            val fractionRepos by androidx.compose.animation.core.animateFloatAsState(
                                targetValue = if (etat.reposTotal == 0) 0f else repos.toFloat() / etat.reposTotal,
                                animationSpec = androidx.compose.animation.core.tween(950),
                                label = "anneauRepos"
                            )
                            AnneauProgression(
                                fraction = fractionRepos,
                                taille = 200.dp, epaisseur = 13.dp, couleur = palette.orangeAccent
                            ) {
                                Text("%d:%02d".format(repos / 60, repos % 60), style = styleGrosChiffre(42))
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BoutonSecondaire(
                                    texte = "-15 s",
                                    onClick = { etat.reposRestant = maxOf(0, repos - 15); etat.reposTotal = maxOf(15, etat.reposTotal - 15) },
                                    modifier = Modifier.weight(1f)
                                )
                                BoutonSecondaire(
                                    texte = "+15 s",
                                    onClick = { etat.reposRestant = repos + 15; etat.reposTotal += 15 },
                                    modifier = Modifier.weight(1f)
                                )
                                BoutonPrincipal(
                                    texte = "Passer",
                                    onClick = { etat.reposRestant = null; ReposForegroundService.arreter(context) },
                                    modifier = Modifier.weight(1f),
                                    hauteur = 52.dp
                                )
                            }
                            if (!prochainMembreRelais.isNullOrBlank() && onPasserRelaisSuivant != null) {
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.vertEnergie.copy(alpha = 0.16f))
                                        .border(1.dp, AccentAplat, RoundedCornerShape(14.dp))
                                        .clickable { onPasserRelaisSuivant() }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "⇄ Passer le téléphone à $prochainMembreRelais",
                                        color = palette.vertEnergie,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                }
                            }
                            if (etat.indexExo < etat.plans.size) {
                                val planAct = etat.planActuel()
                                val exoAct = Bibliotheque.parId(planAct.exerciceId)
                                Spacer(Modifier.height(10.dp))
                                val souffleCycle = ((repos % 10) < 4)
                                val etatCompRepos = remember(profil, historique.size) {
                                    Compagnons.calculer(profil, historique)
                                }
                                Box(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                        .background(palette.surface2).padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        PortraitCompagnon(etat = etatCompRepos, taille = 48.dp, animer = false)
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(
                                                    if (souffleCycle) "Inspire doucement (4 s)..." else "Expire longuement (6 s)...",
                                                    color = if (souffleCycle) palette.bleuInfo else palette.vertEnergie,
                                                    fontWeight = FontWeight.Bold, fontSize = 12.5.sp
                                                )
                                                Text("À suivre : S${etat.indexSerie + 1}/${planAct.series}", color = palette.texteTertiaire, fontSize = 12.sp, style = StyleTabulaire)
                                            }
                                            Text(
                                                Compagnons.messageEncouragement(etatCompRepos, profil, enRepos = true),
                                                color = palette.texteDoux, fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (etat.indexExo >= etat.plans.size) {
                    EcranBilanSeance(
                        etat = etat,
                        profil = profil,
                        historique = historique,
                        onAlerterFinEtirement = { alerterFinRepos(context, toneGenerator) },
                        onTerminee = onTerminee,
                        couronneTribu = couronneTribu,
                        estDernierParticipant = estDernierParticipant,
                        defiSurpriseFaitAujourdhui = defiSurpriseFaitAujourdhui,
                        onValiderDefiSurprise = onValiderDefiSurprise,
                        accessoireGardien = accessoireGardien
                    )
                } else {
                    val plan = etat.planActuel()
                    val exo = Bibliotheque.parId(plan.exerciceId)
                    val estDuree = plan.dureeCibleSec != null

                    var dureeEnCours by remember(etat.indexExo, etat.indexSerie, plan.exerciceId) { mutableStateOf(estDuree) }
                    var dureeAlertee by remember(etat.indexExo, etat.indexSerie, plan.exerciceId) { mutableStateOf(false) }

                    fun avancerApresExercice() {
                        var suivantIdx = etat.indexExo + 1
                        while (suivantIdx < etat.plans.size && suivantIdx in supersetTermines) {
                            suivantIdx++
                        }
                        if (suivantIdx >= etat.plans.size) {
                            etat.indexExo = etat.plans.size
                            etat.reposRestant = null
                        } else {
                            etat.indexExo = suivantIdx
                            etat.indexSerie = 0
                            val prochain = etat.planActuel()
                            etat.reps = prochain.repsCible
                            etat.poids = prochain.chargeSuggereeKg ?: 0.0
                            etat.reposTotal = plan.reposSec
                            etat.reposRestant = plan.reposSec
                        }
                    }

                    // Compte à rebours exercice à durée (dont intervalles vocaux)
                    var dernierePhaseEffort by remember(etat.indexExo, etat.indexSerie, plan.exerciceId) { mutableStateOf<Boolean?>(null) }
                    LaunchedEffect(etat.indexExo, etat.indexSerie, dureeEnCours, etat.reposRestant == null, etat.celebration == null) {
                        if (estDuree && dureeEnCours && etat.reposRestant == null && etat.celebration == null) {
                            while (restantDuree > 0) {
                                if (coachVocalActif && exo.intervalles) {
                                    val cible = plan.dureeCibleSec ?: 0
                                    val ph = Durees.phaseIntervalles(exo, profil, cible - restantDuree)
                                    if (ph != null && ph.effort != dernierePhaseEffort) {
                                        dernierePhaseEffort = ph.effort
                                        vocal?.parler(if (ph.effort) "Accélère pendant 30 secondes !" else "Récupère doucement.", urgent = true)
                                    }
                                }
                                delay(1000)
                                restantDuree -= 1
                            }
                            if (!dureeAlertee) {
                                dureeAlertee = true
                                alerterFinRepos(context, toneGenerator)
                                val derniereSerie = etat.indexSerie + 1 >= plan.series
                                etat.logs.add(SerieFaite(plan.exerciceId, plan.dureeCibleSec ?: 0, 0.0))
                                if (!derniereSerie) {
                                    etat.indexSerie += 1
                                    etat.reposTotal = plan.reposSec
                                    etat.reposRestant = plan.reposSec
                                } else {
                                    etat.dureesExo[plan.exerciceId] = (etat.dureesExo[plan.exerciceId] ?: 0) + etat.chronoExoSec
                                    if (CelebrationCoach.requise(profil, exerciceTermine = true, exerciceId = plan.exerciceId)) {
                                        val (nouvelle, gagne) = Autocollants.enregistrer(etat.autocollants, plan.exerciceId, System.currentTimeMillis())
                                        etat.autocollants = nouvelle
                                        onAutocollantsMaj(nouvelle)
                                        etat.suiteApresCelebration = { etat.finExerciceIndex = etat.indexExo }
                                        etat.celebration = gagne
                                    } else {
                                        etat.finExerciceIndex = etat.indexExo
                                    }
                                }
                            }
                        }
                    }

                    if (enFinExercice) {
                        val prochainNom = etat.plans.getOrNull(etat.indexExo + 1)?.let { Bibliotheque.parId(it.exerciceId).nom }
                        EcranFinExercice(
                            etat = etat,
                            plan = plan,
                            exo = exo,
                            profil = profil,
                            historique = historique,
                            dernierExercice = etat.indexExo + 1 >= etat.plans.size,
                            nomExerciceSuivant = prochainNom,
                            onSuivant = {
                                etat.finExerciceIndex = null
                                avancerApresExercice()
                            }
                        )
                    } else {
                        val decisionEntete = AffichageCoach.entete(profil, plan, etat.indexExo)
                        var instructionsOuvertes by remember(etat.indexExo, plan.exerciceId) { mutableStateOf(false) }
                        var outilActif by remember(etat.indexExo, plan.exerciceId) { mutableStateOf<String?>(null) }
                        var lestActif by remember(etat.indexExo, plan.exerciceId) { mutableStateOf(etat.poids > 0.0) }
                        val tempo = remember(exo.id, profil.objectif) { Mentor.tempoPour(exo, profil.objectif) }
                        val rampeEchauff = remember(plan.exerciceId, plan.chargeSuggereeKg) {
                            val ch = plan.chargeSuggereeKg ?: 0.0
                            if (exo.compose && ch > 0.0) Mentor.rampeEchauffement(ch, exo.besoin == Besoin.SALLE) else emptyList()
                        }
                        var echauffFaits by remember(etat.indexExo, plan.exerciceId) { mutableStateOf(emptySet<Int>()) }

                        // Badge Superset si cet exercice est lié en paire A1/A2
                        val superset = etat.supersetPaire
                        if (superset != null && (etat.indexExo == superset.first || etat.indexExo == superset.second)) {
                            val tagSuper = if (etat.indexExo == superset.first) "A1" else "A2"
                            Box(
                                Modifier.fillMaxWidth().padding(bottom = 6.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.bleuInfo.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text("SUPERSET $tagSuper · Enchaînement alterné sans repos entre A1 et A2", color = palette.bleuInfo, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Text(exo.nom, style = MaterialTheme.typography.headlineLarge)
                        Text(
                            "${exo.groupe.label} · ${exo.animationPattern.label.lowercase()}",
                            color = palette.texteDoux, fontSize = 14.sp
                        )
                        Spacer(Modifier.height(10.dp))

                        if (decisionEntete.afficherGif) {
                            Box(Modifier.fillMaxWidth()) {
                                GifExercice(exo, modifier = Modifier.fillMaxWidth(), hauteurFixe = 172.dp)
                                if (!exo.gifReel) {
                                    Box(
                                        Modifier.align(Alignment.TopEnd).padding(8.dp)
                                            .clip(CircleShape).background(palette.surface.copy(alpha = 0.90f))
                                            .border(1.dp, palette.bordureFine, CircleShape)
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text("Schéma animé", color = palette.texteDoux, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                if (decisionEntete.afficherTimer && !estDuree) {
                                    Row(
                                        Modifier.align(Alignment.TopStart).padding(8.dp)
                                            .clip(CircleShape).background(palette.surface.copy(alpha = 0.90f))
                                            .border(1.dp, palette.bordureFine, CircleShape)
                                            .clickable { chronoActif = !chronoActif }
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            IconeHorloge,
                                            contentDescription = "Chronomètre de l'exercice",
                                            tint = if (chronoActif) palette.vertEnergie else palette.orangeAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(Durees.format(etat.chronoExoSec), fontWeight = FontWeight.Bold, fontSize = 13.sp, style = StyleTabulaire, color = palette.textePrincipal)
                                    }
                                }
                                // Outils Kinetic Studio + Consignes alignés sans chevauchement sur 360 dp
                                Row(
                                    Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val labelTempo = if (estDuree) "Souffle" else "Tempo ${tempo.code()}"
                                        Box(
                                            Modifier.clip(CircleShape)
                                                .background(if (outilActif == "tempo") AccentAplat else palette.surface.copy(alpha = 0.90f))
                                                .border(1.dp, if (outilActif == "tempo") AccentAplat else palette.bordureFine, CircleShape)
                                                .clickable { outilActif = if (outilActif == "tempo") null else "tempo" }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(labelTempo, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, color = if (outilActif == "tempo") TexteSurAccent else palette.textePrincipal)
                                        }
                                        if (rampeEchauff.isNotEmpty() && etat.indexSerie == 0) {
                                            Box(
                                                Modifier.clip(CircleShape)
                                                    .background(if (outilActif == "echauff") AccentAplat else palette.surface.copy(alpha = 0.90f))
                                                    .border(1.dp, if (outilActif == "echauff") AccentAplat else palette.bordureFine, CircleShape)
                                                    .clickable { outilActif = if (outilActif == "echauff") null else "echauff" }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("Échauff.", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, color = if (outilActif == "echauff") TexteSurAccent else palette.textePrincipal)
                                            }
                                        }
                                        if (!estDuree && exo.besoin == Besoin.SALLE && etat.poids >= 20.0) {
                                            Box(
                                                Modifier.clip(CircleShape)
                                                    .background(if (outilActif == "disques") AccentAplat else palette.surface.copy(alpha = 0.90f))
                                                    .border(1.dp, if (outilActif == "disques") AccentAplat else palette.bordureFine, CircleShape)
                                                    .clickable { outilActif = if (outilActif == "disques") null else "disques" }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("Disques", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, color = if (outilActif == "disques") TexteSurAccent else palette.textePrincipal)
                                            }
                                        }
                                    }
                                    Box(
                                        Modifier.clip(CircleShape).background(palette.surface2.copy(alpha = 0.94f))
                                            .border(1.dp, palette.bordureFine, CircleShape)
                                            .clickable { instructionsOuvertes = !instructionsOuvertes }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Consignes", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, softWrap = false, color = palette.textePrincipal)
                                    }
                                }
                            }
                        }

                        when (outilActif) {
                            "tempo" -> {
                                Spacer(Modifier.height(8.dp))
                                GuideTempoSouffle(tempo = tempo, estDuree = estDuree)
                            }
                            "echauff" -> if (rampeEchauff.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                CarteMonCoach(modifier = Modifier.fillMaxWidth(), couleur = palette.surface2) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("GAMME D'ÉCHAUFFEMENT (non comptée)", color = palette.texteTertiaire, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            rampeEchauff.forEachIndexed { idx, (repsE, chargeE) ->
                                                val coche = idx in echauffFaits
                                                Box(
                                                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                                        .background(if (coche) palette.vertEnergie.copy(alpha = 0.2f) else palette.surface)
                                                        .border(1.dp, if (coche) AccentAplat else palette.bordureFine, RoundedCornerShape(10.dp))
                                                        .clickable { echauffFaits = if (coche) echauffFaits - idx else echauffFaits + idx }
                                                        .padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        "$repsE × ${fmtKg(chargeE)} kg" + if (coche) " ✓" else "",
                                                        fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                                        color = if (coche) palette.vertEnergie else palette.textePrincipal,
                                                        style = StyleTabulaire
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            "disques" -> {
                                Spacer(Modifier.height(8.dp))
                                VisualiseurDisques(chargeKg = etat.poids)
                            }
                        }

                        if (instructionsOuvertes) {
                            Spacer(Modifier.height(8.dp))
                            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    if (etat.indexExo == 0 && etat.logs.isEmpty()) {
                                        Text("Échauffement", fontWeight = FontWeight.Bold, color = palette.vertEnergie, fontSize = 14.sp)
                                        Programme.echauffement(JourProgramme(etat.nomJour, etat.plans.toList()), profil).forEach { ligne ->
                                            Text("• $ligne", fontSize = 13.sp, color = palette.texteDoux)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                    }
                                    Text("Consignes", fontWeight = FontWeight.Bold, color = palette.textePrincipal, fontSize = 14.sp)
                                    exo.instructions.forEachIndexed { i, etape ->
                                        Text("${i + 1}. $etape", fontSize = 14.sp, color = palette.texteDoux)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        if (decisionEntete.afficherTimer && estDuree) {
                            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                                val cible = plan.dureeCibleSec ?: 0
                                val ecoule = cible - restantDuree
                                Row(
                                    Modifier.padding(14.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    AnneauProgression(
                                        fraction = if (cible == 0) 0f else ecoule.toFloat() / cible,
                                        taille = 84.dp, epaisseur = 9.dp, couleur = palette.orangeAccent
                                    ) {
                                        Text(Durees.format(restantDuree), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            if (exo.intervalles) "MINUTEUR — INTERVALLES" else "MINUTEUR — TIENS LA POSITION",
                                            color = palette.orangeAccent, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 1.sp
                                        )
                                        if (exo.intervalles) {
                                            val phase = Durees.phaseIntervalles(exo, profil, ecoule)
                                            if (phase != null) {
                                                Text(
                                                    if (phase.effort) "VITE ! (encore ${phase.restantesDansPhase} s)"
                                                    else "Lent… récupère (encore ${phase.restantesDansPhase} s)",
                                                    fontWeight = FontWeight.ExtraBold, fontSize = 16.sp,
                                                    color = if (phase.effort) palette.orangeAccent else palette.vertEnergie
                                                )
                                                Text("Cycle ${phase.cycle} sur ${phase.cyclesTotal}", color = palette.texteDoux, fontSize = 12.sp)
                                            }
                                        } else {
                                            Text("À zéro : ça sonne et la série se valide toute seule.", color = palette.texteDoux, fontSize = 12.sp)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            PuceFiltreMonCoach(
                                                texte = if (dureeEnCours) "Pause" else "Reprendre",
                                                selectionne = !dureeEnCours,
                                                onClick = { dureeEnCours = !dureeEnCours }
                                            )
                                            PuceFiltreMonCoach(
                                                texte = "Réinitialiser",
                                                selectionne = false,
                                                onClick = { restantDuree = cible; dureeAlertee = false; dureeEnCours = true }
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }

                        // v7.0 : Mémoire Épisodique hors-ligne en début d'exercice
                        if (etat.indexSerie == 0) {
                            val memoire = remember(exo.id, profil.id, historique.size) {
                                Mentor.memoireEpisodique(exo, profil, historique)
                            }
                            if (memoire != null) {
                                Box(
                                    Modifier.fillMaxWidth().padding(bottom = 8.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(palette.vertEnergie.copy(alpha = 0.12f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(memoire, color = palette.vertEnergie, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }

                        // Pavés OBJECTIF / DERNIÈRE FOIS (bug `asReversed` corrigé via `sortedByDescending`)
                        val fondObjectif = if (palette.sombre) androidx.compose.ui.graphics.Color(0xFF14230B) else androidx.compose.ui.graphics.Color(0xFFE7F6C8)
                        val precedentes = remember(historique, exo.id) {
                            historique.sortedByDescending { it.dateMillis }
                                .firstOrNull { se -> se.series.any { it.exerciceId == exo.id } }
                                ?.series?.filter { it.exerciceId == exo.id }.orEmpty()
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CarteMonCoach(modifier = Modifier.weight(1f), couleur = fondObjectif) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("OBJECTIF", color = palette.vertEnergie, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                    TexteValeurPave(
                                        when {
                                            plan.dureeCibleSec != null -> "Tenir ${Durees.format(plan.dureeCibleSec)}"
                                            plan.chargeSuggereeKg != null -> "${plan.repsCible} reps · ${fmtKg(plan.chargeSuggereeKg)} kg"
                                            else -> "${plan.repsCible} reps · Poids du corps"
                                        }
                                    )
                                }
                            }
                            CarteMonCoach(modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("DERNIÈRE FOIS", color = palette.texteTertiaire, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                    if (precedentes.isEmpty()) {
                                        TexteValeurPave("Première fois")
                                    } else if (estDuree) {
                                        TexteValeurPave(DureesRef(precedentes))
                                    } else {
                                        val chargeRef = precedentes.maxOf { it.poidsKg }
                                        TexteValeurPave(
                                            (if (chargeRef > 0) "${fmtKg(chargeRef)} kg · " else "") +
                                                precedentes.joinToString(" ") { "${it.reps}" }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Pastilles de séries interactives (toucher pour corriger une série déjà faite)
                        val logsExoIndexed = etat.logs.mapIndexedNotNull { idx, sf ->
                            if (sf.exerciceId == exo.id) idx to sf else null
                        }
                        val baseLogs = (logsExoIndexed.size - etat.indexSerie).coerceAtLeast(0)
                        var indexLogEditer by remember { mutableStateOf<Int?>(null) }
                        val idxEd = indexLogEditer
                        if (idxEd != null && idxEd in etat.logs.indices) {
                            val serieActuelle = etat.logs[idxEd]
                            var editReps by remember(idxEd) { mutableStateOf(serieActuelle.reps) }
                            var editPoids by remember(idxEd) { mutableStateOf(serieActuelle.poidsKg) }
                            AlertDialog(
                                onDismissRequest = { indexLogEditer = null },
                                title = { Text("Corriger la série") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        if (!estDuree) {
                                            StepperCarte(
                                                etiquette = "Poids (kg)",
                                                valeur = fmtKg(editPoids),
                                                onMoins = { editPoids = maxOf(0.0, editPoids - 2.5) },
                                                onPlus = { editPoids += 2.5 }
                                            )
                                        }
                                        StepperCarte(
                                            etiquette = if (estDuree) "Durée (s)" else "Répétitions",
                                            valeur = "$editReps",
                                            onMoins = { editReps = maxOf(1, editReps - if (estDuree) 5 else 1) },
                                            onPlus = { editReps += if (estDuree) 5 else 1 }
                                        )
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = {
                                        etat.logs[idxEd] = serieActuelle.copy(reps = editReps, poidsKg = editPoids)
                                        indexLogEditer = null
                                    }) { Text("Enregistrer") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { indexLogEditer = null }) { Text("Annuler") }
                                }
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (0 until plan.series).forEach { i ->
                                val faite = i < etat.indexSerie
                                val pairI = if (faite) logsExoIndexed.getOrNull(baseLogs + i) else null
                                val logI = pairI?.second
                                PastilleSerieTexte(
                                    texte = when {
                                        faite && logI != null && logI.poidsKg > 0 -> "S${i + 1} · ${fmtKg(logI.poidsKg)} × ${logI.reps}"
                                        faite && logI != null -> "S${i + 1} · ${logI.reps} reps"
                                        faite -> "S${i + 1}"
                                        i == etat.indexSerie -> "S${i + 1} en cours"
                                        else -> "S${i + 1}"
                                    },
                                    etatPastille = when {
                                        faite -> 0
                                        i == etat.indexSerie -> 1
                                        else -> 2
                                    },
                                    onClick = if (pairI != null) ({ indexLogEditer = pairI.first }) else null
                                )
                            }
                        }

                        if (profil.estJunior()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (plan.chargeSuggereeKg != null) "Charge légère, technique d'abord — un adulte supervise."
                                else "Un adulte supervise la séance.",
                                color = palette.orangeAccent, fontWeight = FontWeight.Bold, fontSize = 12.5.sp
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Saisie Poids / Répétitions intelligente : sur poids du corps pur, Répétitions pleine largeur + option lest
                        if (!estDuree) {
                            val estPoidsCorpsPur = exo.besoin == Besoin.CORPS && plan.chargeSuggereeKg == null && !lestActif && etat.poids == 0.0
                            if (estPoidsCorpsPur) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StepperCarte(
                                        etiquette = "Répétitions",
                                        valeur = "${etat.reps}",
                                        onMoins = { etat.reps = maxOf(0, etat.reps - 1) },
                                        onPlus = { etat.reps += 1 },
                                        description = "les répétitions",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (!profil.estJunior()) {
                                        Box(
                                            Modifier.align(Alignment.CenterHorizontally)
                                                .clip(CircleShape)
                                                .background(palette.surface2)
                                                .border(1.dp, palette.bordureFine, CircleShape)
                                                .clickable { lestActif = true }
                                                .padding(horizontal = 12.dp, vertical = 5.dp)
                                        ) {
                                            Text("+ Ajouter un lest (kg)", color = palette.texteDoux, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            } else {
                                val pasPoids = if (profil.estJunior() || etat.poids < 25.0) 1.0 else 2.5
                                val plafondJunior = if (profil.estJunior()) ((profil.poidsKg ?: 40.0) * 0.10).coerceIn(2.0, 10.0) else Double.MAX_VALUE
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    StepperCarte(
                                        etiquette = "Poids (kg)",
                                        valeur = fmtKg(etat.poids),
                                        onMoins = { etat.poids = maxOf(0.0, etat.poids - pasPoids) },
                                        onPlus = { etat.poids = minOf(plafondJunior, etat.poids + pasPoids) },
                                        description = "le poids",
                                        modifier = Modifier.weight(1f)
                                    )
                                    StepperCarte(
                                        etiquette = "Répétitions",
                                        valeur = "${etat.reps}",
                                        onMoins = { etat.reps = maxOf(0, etat.reps - 1) },
                                        onPlus = { etat.reps += 1 },
                                        description = "les répétitions",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // v7.0 : Ghost Pacer en direct sur la dernière série (Adulte / Ado uniquement)
                            if (etat.indexSerie == plan.series - 1) {
                                val seriesPrecCourantes = logsExoIndexed.drop(baseLogs).take(etat.indexSerie).map { it.second }
                                val ghost = Mentor.enjeuGhostPacer(
                                    exo = exo,
                                    plan = plan,
                                    poidsSaisi = etat.poids,
                                    repsSaisies = etat.reps,
                                    seriesPrecedentesExo = seriesPrecCourantes,
                                    profil = profil,
                                    historique = historique
                                )
                                if (ghost != null) {
                                    Spacer(Modifier.height(8.dp))
                                    val cGhost = when {
                                        ghost.estRecordDirect -> palette.orangeAccent
                                        ghost.debloqueProgression -> palette.vertEnergie
                                        else -> palette.bleuInfo
                                    }
                                    Box(
                                        Modifier.fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(cGhost.copy(alpha = 0.14f))
                                            .border(1.dp, cGhost.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(ghost.message, color = cGhost, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // ---- Pied de page fixe (protégé pendant le Repos pour éviter toute double validation !) ----
            if (enCoursExercice) {
                val plan = etat.planActuel()
                val estDuree = plan.dureeCibleSec != null
                val reposEnCours = etat.reposRestant
                Column(
                    Modifier.fillMaxWidth()
                        .background(palette.fond)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (reposEnCours != null) {
                        BoutonSecondaire(
                            texte = "Repos en cours (${Durees.format(reposEnCours)}) · Passer → Série ${etat.indexSerie + 1}",
                            onClick = {
                                etat.reposRestant = null
                                ReposForegroundService.arreter(context)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            hauteur = 54.dp,
                            couleurTexte = palette.vertEnergie
                        )
                    } else {
                        BoutonPrincipal(
                            texte = if (estDuree) "Terminé" else "Valider la série",
                            onClick = {
                            haptique.performHapticFeedback(HapticFeedbackType.LongPress)
                            val nouvelleSerie = if (estDuree) {
                                val cible = plan.dureeCibleSec ?: 0
                                val tenue = if (cible > 0 && restantDuree in 1 until cible) {
                                    (cible - restantDuree).coerceAtLeast(1)
                                } else cible
                                SerieFaite(plan.exerciceId, tenue, 0.0)
                            } else {
                                SerieFaite(plan.exerciceId, etat.reps, etat.poids)
                            }
                            etat.logs.add(nouvelleSerie)

                            // Gestion Superset A1 <-> A2 avec mémoire poids/reps et autocollants
                            val sp = etat.supersetPaire
                            if (sp != null && (etat.indexExo == sp.first || etat.indexExo == sp.second)) {
                                val (i1, i2) = sp
                                supersetPoidsReps[etat.indexExo] = etat.poids to etat.reps
                                fun faits(idx: Int) = etat.logs.count { it.exerciceId == etat.plans[idx].exerciceId }
                                val f1 = faits(i1)
                                val f2 = faits(i2)
                                if (f1 >= etat.plans[i1].series) supersetTermines.add(i1)
                                if (f2 >= etat.plans[i2].series) supersetTermines.add(i2)
                                if (etat.indexExo == i1 && f2 < etat.plans[i2].series) {
                                    etat.indexExo = i2
                                    etat.indexSerie = f2
                                    val p2 = etat.plans[i2]
                                    val mem2 = supersetPoidsReps[i2]
                                    etat.reps = mem2?.second ?: p2.repsCible
                                    etat.poids = mem2?.first ?: (p2.chargeSuggereeKg ?: 0.0)
                                    etat.reposRestant = null
                                    return@BoutonPrincipal
                                } else if (etat.indexExo == i2 && f1 < etat.plans[i1].series) {
                                    etat.indexExo = i1
                                    etat.indexSerie = f1
                                    val p1 = etat.plans[i1]
                                    val mem1 = supersetPoidsReps[i1]
                                    etat.reps = mem1?.second ?: p1.repsCible
                                    etat.poids = mem1?.first ?: (p1.chargeSuggereeKg ?: 0.0)
                                    etat.reposTotal = plan.reposSec
                                    etat.reposRestant = plan.reposSec
                                    return@BoutonPrincipal
                                } else if (f1 >= etat.plans[i1].series && f2 >= etat.plans[i2].series) {
                                    val partenaireIdx = if (etat.indexExo == i1) i2 else i1
                                    val partenaireId = etat.plans[partenaireIdx].exerciceId
                                    if (partenaireId !in autocollantsSession &&
                                        CelebrationCoach.requise(profil, exerciceTermine = true, exerciceId = partenaireId)
                                    ) {
                                        val (nouvPart, _) = Autocollants.enregistrer(etat.autocollants, partenaireId, System.currentTimeMillis())
                                        etat.autocollants = nouvPart
                                        autocollantsSession.add(partenaireId)
                                        onAutocollantsMaj(nouvPart)
                                    }
                                    etat.supersetPaire = null
                                }
                            }

                            val derniereSerie = etat.indexSerie + 1 >= plan.series
                            if (!derniereSerie) {
                                etat.indexSerie += 1
                                etat.reposTotal = plan.reposSec
                                etat.reposRestant = plan.reposSec
                                return@BoutonPrincipal
                            }

                            etat.dureesExo[plan.exerciceId] = (etat.dureesExo[plan.exerciceId] ?: 0) + etat.chronoExoSec
                            if (coachVocalActif) {
                                vocal?.parler("Exercice terminé, bravo !", urgent = false)
                            }
                            if (plan.exerciceId !in autocollantsSession &&
                                CelebrationCoach.requise(profil, exerciceTermine = true, exerciceId = plan.exerciceId)
                            ) {
                                val (nouvelle, gagne) = Autocollants.enregistrer(
                                    etat.autocollants, plan.exerciceId, System.currentTimeMillis()
                                )
                                etat.autocollants = nouvelle
                                autocollantsSession.add(plan.exerciceId)
                                onAutocollantsMaj(nouvelle)
                                etat.suiteApresCelebration = { etat.finExerciceIndex = etat.indexExo }
                                etat.celebration = gagne
                            } else {
                                etat.finExerciceIndex = etat.indexExo
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        hauteur = 58.dp
                    )
                    Text(
                        "Repos de ${formatReposCourt(plan.reposSec)} après validation",
                        color = palette.texteDoux, fontSize = 12.5.sp, textAlign = TextAlign.Center
                    )
                    }
                }
            }
        }

        // v7.0 : Tiroir ModalBottomSheet immédiat pour « Adapter l'exercice (⇄) » + Poste occupé 1-Tap
        if (etat.montreRemplacement && enCoursExercice) {
            val plan = etat.planActuel()
            val exo = Bibliotheque.parId(plan.exerciceId)
            var modeAdapte by remember { mutableStateOf(0) }
            ModalBottomSheet(
                onDismissRequest = { etat.montreRemplacement = false },
                containerColor = palette.surface
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Adapter ton poste", style = MaterialTheme.typography.titleMedium, color = palette.textePrincipal)

                    // Innovation 3 : Poste occupé -> Permuter l'ordre en 1 toucher
                    if (etat.indexSerie == 0 && etat.indexExo + 1 < etat.plans.size) {
                        val suivant = Bibliotheque.parId(etat.plans[etat.indexExo + 1].exerciceId)
                        CarteMonCoach(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (etat.permuterAvecSuivant()) etat.montreRemplacement = false
                            },
                            couleur = palette.vertEnergie.copy(alpha = 0.14f)
                        ) {
                            Row(
                                Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(IconeRemplacer, contentDescription = null, tint = palette.vertEnergie, modifier = Modifier.size(20.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Poste occupé ? Faire ${suivant.nom} d'abord", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = palette.vertEnergie)
                                    Text("${exo.nom} sera simplement décalé juste après.", color = palette.texteDoux, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    BarreSegmentee(
                        options = listOf("Remplacer", "Ajouter +", "Superset"),
                        selection = modeAdapte,
                        onChoisir = { modeAdapte = it },
                        modifier = Modifier.fillMaxWidth()
                    )

                    when (modeAdapte) {
                        0 -> {
                            val suggeres = Bibliotheque.parGroupeDisponibles(exo.groupe, profil, equipement)
                                .filter { it.id != exo.id && etat.plans.none { p -> p.exerciceId == it.id } }
                                .filter { it.id !in profil.exercicesExclus && !Bibliotheque.heurteLimite(it, profil.limites) }
                                .filter { !profil.estJunior() || Bibliotheque.juniorSafe(it) }
                                .sortedByDescending { it.id == exo.remplacementId }
                            suggeres.forEach { alt ->
                                CarteMonCoach(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        val nouveauPlan = planRemplace(plan, alt, profil)
                                        etat.plans[etat.indexExo] = nouveauPlan
                                        etat.reps = nouveauPlan.repsCible
                                        etat.poids = nouveauPlan.chargeSuggereeKg ?: 0.0
                                        etat.reposTotal = nouveauPlan.reposSec
                                        etat.montreRemplacement = false
                                    },
                                    couleur = palette.surface2
                                ) {
                                    Row(
                                        Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(Modifier.size(44.dp)) { GifExercice(alt, compact = true) }
                                        Column(Modifier.weight(1f)) {
                                            Text(alt.nom, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = palette.textePrincipal)
                                            Text(
                                                alt.groupe.label + if (alt.id == exo.remplacementId) " · Équivalent recommandé" else "",
                                                color = if (alt.id == exo.remplacementId) palette.vertEnergie else palette.texteDoux,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                            if (suggeres.isEmpty()) {
                                Text("Aucun autre exercice compatible pour ce groupe.", color = palette.texteDoux, fontSize = 13.sp)
                            }
                        }
                        1 -> {
                            val bonus = Bibliotheque.disponiblesPour(profil, equipement)
                                .filter { etat.plans.none { p -> p.exerciceId == it.id } }
                                .filter { it.id !in profil.exercicesExclus && !Bibliotheque.heurteLimite(it, profil.limites) }
                                .take(10)
                            bonus.forEach { alt ->
                                CarteMonCoach(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        etat.ajouterExercice(alt, profil)
                                        etat.montreRemplacement = false
                                    },
                                    couleur = palette.surface2
                                ) {
                                    Row(
                                        Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(Modifier.size(44.dp)) { GifExercice(alt, compact = true) }
                                        Column(Modifier.weight(1f)) {
                                            Text("+ ${alt.nom}", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = palette.textePrincipal)
                                            Text(alt.groupe.label, color = palette.texteDoux, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            if (etat.indexExo + 1 >= etat.plans.size) {
                                Text("Ajoute d'abord un exercice suivant ou termine celui-ci.", color = palette.texteDoux, fontSize = 13.sp)
                            } else {
                                val suivant = Bibliotheque.parId(etat.plans[etat.indexExo + 1].exerciceId)
                                val dejaLies = etat.supersetPaire == (etat.indexExo to etat.indexExo + 1)
                                Text(
                                    "Alterner ${exo.nom} (A1) et ${suivant.nom} (A2) sans pause entre les deux pour condenser la séance.",
                                    color = palette.texteDoux, fontSize = 13.sp
                                )
                                BoutonSecondaire(
                                    texte = if (dejaLies) "Dissocier le Superset" else "Activer Superset A1 / A2",
                                    onClick = {
                                        etat.supersetPaire = if (dejaLies) null else (etat.indexExo to etat.indexExo + 1)
                                        etat.montreRemplacement = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        val celebration = etat.celebration
        if (celebration != null) {
            Dialog(
                onDismissRequest = { },
                properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
            ) {
                CarteCelebration(
                    autocollant = celebration,
                    onContinuer = {
                        etat.celebration = null
                        val suite = etat.suiteApresCelebration
                        etat.suiteApresCelebration = null
                        suite?.invoke()
                    }
                )
            }
        }
    }
}

internal fun fmtKg(x: Double): String {
    val s = "%.1f".format(Locale.FRENCH, x)
    return if (s.endsWith(",0")) s.dropLast(2) else s
}

internal fun formatMilliers(x: Double): String =
    "%,.0f".format(Locale.FRENCH, x).replace(',', ' ').replace('\u00A0', ' ').replace('\u202F', ' ')

internal fun formatReposCourt(sec: Int): String = when {
    sec >= 60 && sec % 60 == 0 -> "${sec / 60} min"
    sec >= 60 -> "${sec / 60} min ${sec % 60}"
    else -> "$sec s"
}

@Composable
private fun PastilleSerieTexte(texte: String, etatPastille: Int, onClick: (() -> Unit)? = null) {
    val palette = MonCoachPalette
    val forme = RoundedCornerShape(999.dp)
    when (etatPastille) {
        0 -> Box(
            Modifier.clip(forme).background(palette.vertEnergie.copy(alpha = 0.16f))
                .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(IconeCoche, contentDescription = "Série faite", tint = palette.vertEnergie, modifier = Modifier.size(14.dp))
                Text(texte, color = palette.vertEnergie, fontWeight = FontWeight.Bold, fontSize = 13.sp, style = StyleTabulaire, maxLines = 1, softWrap = false)
            }
        }
        1 -> Box(
            Modifier.clip(forme).border(1.5.dp, AccentAplat, forme)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(texte, color = palette.textePrincipal, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, softWrap = false)
        }
        else -> Box {
            Canvas(Modifier.matchParentSize()) {
                drawRoundRect(
                    color = palette.texteTertiaire,
                    style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)),
                    cornerRadius = CornerRadius(999.dp.toPx(), 999.dp.toPx())
                )
            }
            Text(
                texte, color = palette.texteTertiaire, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                maxLines = 1, softWrap = false,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }
}

private fun DureesRef(series: List<SerieFaite>): String {
    val maxSec = series.maxOfOrNull { it.reps } ?: 0
    return "Tenu ${Durees.format(maxSec)}"
}
