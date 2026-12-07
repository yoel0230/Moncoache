package com.leoy.moncoach.ui

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import com.leoy.moncoach.ui.IconeMoins
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.leoy.moncoach.data.Besoin
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Conseils
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.ExercicePlan
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.SeanceEnCours
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.SerieFaite
import kotlinx.coroutines.delay

/** État d'une séance en cours (coach guidé). */
class EtatSeance(jour: JourProgramme, val debutMillis: Long = System.currentTimeMillis()) {
    val nomJour: String = jour.nom
    // v4.3 : ids du plan d'origine, pour détecter les exercices remplacés (reprise de séance).
    private val idsInitiaux: List<String> = jour.exercices.map { it.exerciceId }
    val plans = mutableStateListOf<ExercicePlan>().apply { addAll(jour.exercices) }
    var indexExo by mutableStateOf(0)
    var indexSerie by mutableStateOf(0) // série en cours, 0-based
    val logs = mutableStateListOf<SerieFaite>()
    var reps by mutableStateOf(10)
    var poids by mutableStateOf(20.0)
    var reposRestant by mutableStateOf<Int?>(null)
    var reposTotal by mutableStateOf(60)
    var montreRemplacement by mutableStateOf(false)
    // v3.1 : temps passé sur chaque exercice (secondes du chrono), pour le résumé de fin.
    val dureesExo = androidx.compose.runtime.mutableStateMapOf<String, Int>()
    // v4.0 : ressenti par exercice (« DUR » / « OK » / « FACILE »), saisi dans le
    // Coach, persisté dans la séance et relu par le Moteur à la séance suivante.
    val ressentis = androidx.compose.runtime.mutableStateMapOf<String, String>()
    // v3.1 : collection d'autocollants du profil actif (junior/ado), injectée par MainActivity.
    var autocollants: Map<String, com.leoy.moncoach.data.Autocollant> = emptyMap()
    // v3.1 : autocollant en cours de célébration (affiché dans le Coach, à fermer pour continuer).
    var celebration by mutableStateOf<com.leoy.moncoach.data.Autocollant?>(null)
    // v3.1.1 : transition DIFFÉRÉE tant que la célébration est affichée. Quand un
    // exercice se termine avec célébration requise, on n'avance PAS tout de suite
    // (ni exercice suivant, ni repos, ni écran de fin) : la suite est rangée ici
    // et exécutée seulement quand l'enfant touche « Continuer ». En v3.1.0, la
    // transition était immédiate et la célébration, composée dans l'ancienne
    // branche, était perdue (dernier exercice) ou enfouie sous le repos.
    var suiteApresCelebration: (() -> Unit)? = null
    // v4.1 : écran « Fin d'exercice » — index de l'exercice qui vient de se
    // terminer et dont on montre le bilan (séries, volume, ressenti) avant
    // d'avancer. null = pas de bilan affiché.
    var finExerciceIndex by mutableStateOf<Int?>(null)

    val totalSeries: Int get() = plans.sumOf { it.series }
    val seriesFaites: Int get() = logs.size
    fun planActuel(): ExercicePlan = plans[indexExo]

    /** v4.3 : instantané sérialisable de l'état (voir [SeanceEnCours]). */
    fun instantane(maintenantMillis: Long = System.currentTimeMillis()): SeanceEnCours = SeanceEnCours(
        nomJour = nomJour,
        debutMillis = debutMillis,
        majMillis = maintenantMillis,
        indexExo = indexExo,
        indexSerie = indexSerie,
        logs = logs.toList(),
        dureesExo = dureesExo.toMap(),
        ressentis = ressentis.toMap(),
        remplacements = plans.mapIndexedNotNull { i, p ->
            if (i < idsInitiaux.size && p.exerciceId != idsInitiaux[i]) i to p.exerciceId else null
        }.toMap()
    )

    companion object {
        /**
         * v4.3 — Reconstruit une séance à partir de son instantané. [jour] est le
         * jour régénéré par [Programme]. Retourne null si l'instantané n'est plus
         * cohérent avec le programme (exercice disparu, index hors bornes).
         * Le temps passé hors de l'app n'est pas compté : le début est recalé pour
         * que la durée écoulée reste celle de la dernière sauvegarde.
         */
        fun restaurer(jour: JourProgramme, snap: SeanceEnCours, profil: Profil, maintenantMillis: Long = System.currentTimeMillis()): EtatSeance? {
            if (snap.indexExo < 0 || snap.indexExo > jour.exercices.size) return null
            if (snap.remplacements.any { (i, id) -> i !in jour.exercices.indices || Bibliotheque.exercices.none { it.id == id } }) return null
            val ecoule = (snap.majMillis - snap.debutMillis).coerceAtLeast(0L)
            val etat = EtatSeance(jour, debutMillis = maintenantMillis - ecoule)
            snap.remplacements.forEach { (i, id) ->
                etat.plans[i] = planRemplace(etat.plans[i], Bibliotheque.parId(id), profil)
            }
            etat.logs.addAll(snap.logs)
            etat.dureesExo.putAll(snap.dureesExo)
            etat.ressentis.putAll(snap.ressentis)
            etat.indexExo = snap.indexExo
            etat.indexSerie = snap.indexSerie
            if (etat.indexExo < etat.plans.size) {
                val plan = etat.planActuel()
                val derniere = etat.logs.lastOrNull { it.exerciceId == plan.exerciceId }
                etat.reps = derniere?.reps?.takeIf { plan.dureeCibleSec == null } ?: plan.repsCible
                etat.poids = derniere?.poidsKg ?: plan.chargeSuggereeKg ?: 0.0
                etat.reposTotal = plan.reposSec
            }
            return etat
        }
    }
}

/**
 * Plan d'un exercice de remplacement (v3.1 : suit le mode durée / reps du remplaçant).
 * Extrait de l'écran Coach pour être aussi utilisé à la reprise d'une séance (v4.3).
 */
internal fun planRemplace(plan: ExercicePlan, alt: com.leoy.moncoach.data.Exercice, profil: Profil): ExercicePlan {
    val dureeAlt = com.leoy.moncoach.data.Durees.dureeCibleSec(alt, profil)
    return plan.copy(
        exerciceId = alt.id,
        chargeSuggereeKg = Conseils.chargeSuggeree(alt, profil),
        dureeCibleSec = dureeAlt,
        repsCible = dureeAlt ?: plan.repsCible,
        repsLabel = when {
            dureeAlt == null -> plan.repsLabel
            alt.intervalles -> "Intervalles : 30 s vite / 60 s lent"
            else -> "Tenir ${com.leoy.moncoach.data.Durees.format(dureeAlt)}"
        }
    )
}

private fun alerterFinRepos(context: Context, toneGenerator: ToneGenerator? = null) {
    try {
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 700)
    } catch (_: Exception) { /* pas de son possible : la vibration suffit */ }
    try {
        val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 250, 120, 250), -1))
        } else {
            @Suppress("DEPRECATION") vib?.vibrate(400)
        }
    } catch (_: Exception) { }
}

/**
 * v4.2.2 — valeur d'un pavé OBJECTIF / DERNIÈRE FOIS, TOUJOURS en entier.
 * Bug vu sur la capture utilisateur (Squat bulgare) : « 5 reps · Poids du
 * corps » était tronqué en « 5 reps · Poids du c… » (16 sp, une ligne,
 * softWrap=false). Correctif : la taille de police RÉDUIT automatiquement
 * tant que le texte déborde — taille de départ réduite d'emblée pour les
 * valeurs longues (> 20 caractères), puis ajustement fin via onTextLayout
 * (plancher 10,5 sp). Le cas nominal « 10 reps · 62,5 kg » (17 caractères,
 * aucun débordement) reste strictement à 16 sp, inchangé.
 */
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

@Composable
private fun GrosBoutonCompteur(symbole: @Composable () -> Unit, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(56.dp).clip(CircleShape).background(Surface2)
    ) { symbole() }
}

@Composable
fun EcranCoach(
    etat: EtatSeance,
    equipement: Equipement,
    profil: Profil,
    historique: List<SeanceFaite> = emptyList(),
    onTerminee: (SeanceFaite) -> Unit,
    onAbandon: () -> Unit,
    onAutocollantsMaj: (Map<String, com.leoy.moncoach.data.Autocollant>) -> Unit = {},
    // v4.3 : « Mettre en pause » (garde l'instantané, reprise depuis l'Accueil) et
    // sauvegarde de l'instantané après chaque changement d'état de la séance.
    onPause: () -> Unit = onAbandon,
    onInstantane: (SeanceEnCours) -> Unit = {}
) {
    val context = LocalContext.current
    val palette = MonCoachPalette
    val toneGenerator = remember {
        try { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100) } catch (_: Exception) { null }
    }
    androidx.compose.runtime.DisposableEffect(toneGenerator) {
        onDispose {
            try { toneGenerator?.release() } catch (_: Exception) { }
        }
    }

    // v4.0 : écran ALLUMÉ pendant toute la séance (on ne touche pas son
    // téléphone les mains moites pour le rallumer entre deux séries).
    val vueLocale = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(vueLocale) {
        vueLocale.keepScreenOn = true
        onDispose { vueLocale.keepScreenOn = false }
    }
    val haptique = androidx.compose.ui.platform.LocalHapticFeedback.current

    // v5.0 : chrono de séance basé sur l'horodatage réel (aucune dérive en arrière-plan).
    var secondesSeance by remember(etat.debutMillis) {
        mutableStateOf(((System.currentTimeMillis() - etat.debutMillis) / 1000).toInt().coerceAtLeast(0))
    }
    LaunchedEffect(etat.debutMillis) {
        while (true) {
            secondesSeance = ((System.currentTimeMillis() - etat.debutMillis) / 1000).toInt().coerceAtLeast(0)
            delay(500)
        }
    }

    // Compte à rebours monotone du repos (survive aux mises en arrière-plan).
    var dernierReposProgramme by remember { mutableStateOf<Int?>(null) }
    var finReposElapsedMs by remember { mutableStateOf(0L) }
    LaunchedEffect(etat.reposRestant != null, etat.celebration == null) {
        if (etat.reposRestant == null || etat.celebration != null) {
            dernierReposProgramme = null
            return@LaunchedEffect
        }
        while (true) {
            val actuel = etat.reposRestant ?: break
            val maintenant = SystemClock.elapsedRealtime()
            if (dernierReposProgramme == null || actuel != dernierReposProgramme) {
                finReposElapsedMs = maintenant + actuel * 1000L
                dernierReposProgramme = actuel
            }
            val restant = ((finReposElapsedMs - maintenant + 999L) / 1000L).toInt().coerceAtLeast(0)
            if (restant != actuel) {
                dernierReposProgramme = restant
                etat.reposRestant = restant
            }
            if (restant <= 0) {
                alerterFinRepos(context, toneGenerator)
                dernierReposProgramme = null
                etat.reposRestant = null
                break
            }
            delay(250)
        }
    }

    // v4.3 : instantané persistant — à chaque série validée, changement d'exercice,
    // remplacement, ressenti ou fin de séance. Rien à sauver tant qu'aucune série n'est faite.
    LaunchedEffect(
        etat.logs.size, etat.indexExo, etat.indexSerie,
        etat.plans.map { it.exerciceId }, etat.ressentis.toMap()
    ) {
        if (etat.logs.isNotEmpty()) onInstantane(etat.instantane())
    }
    // v4.3 : le X ne quitte plus d'un seul tap quand des séries sont déjà faites.
    var confirmerSortie by remember { mutableStateOf(false) }
    if (confirmerSortie) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmerSortie = false },
            title = { Text("Quitter la séance ?") },
            text = { Text("${etat.logs.size} série(s) déjà faite(s). Tu peux mettre la séance en pause et la reprendre depuis l'Accueil, ou l'abandonner.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { confirmerSortie = false; onPause() }) { Text("Mettre en pause") }
            },
            dismissButton = {
                Row {
                    androidx.compose.material3.TextButton(onClick = { confirmerSortie = false }) { Text("Continuer") }
                    androidx.compose.material3.TextButton(onClick = { confirmerSortie = false; onAbandon() }) { Text("Abandonner") }
                }
            }
        )
    }

    // v3.1.1 : racine en Box — la colonne défilante d'un côté, la célébration
    // en surcouche (Dialog) de l'autre, TOUJOURS au premier plan.
    Box(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        // ---- En-tête compact de séance (v3.1.1) : ~60 dp au lieu de ~190 dp.
        // Avant : titre + bandeau + anneau de progression de 74 dp précédaient
        // le GIF et repoussaient le timer hors du premier écran.
        // v4.2 — Barre du haut (maquettes Séance + Fin d'exercice) : disque X à
        // gauche, au CENTRE « Jour · exercice X sur Y » en petit secondaire +
        // chrono de séance en gras dessous, disque « remplacer » (double
        // flèche) à droite (masqué en fin d'exercice et en fin de séance).
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(Surface2)
                    .border(1.dp, BordureFine, CircleShape)
                    .clickable { if (etat.logs.isEmpty()) onAbandon() else confirmerSortie = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Fermer la séance", tint = TextePrincipal, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${etat.nomJour} · exercice ${minOf(etat.indexExo + 1, etat.plans.size)} sur ${etat.plans.size}",
                    color = TexteDoux, fontSize = 13.sp, maxLines = 1, softWrap = false
                )
                Text(
                    com.leoy.moncoach.data.Durees.format(secondesSeance),
                    fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 24.sp,
                    style = StyleTabulaire, color = TextePrincipal
                )
            }
            if (etat.indexExo < etat.plans.size && etat.finExerciceIndex == null) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(Surface2)
                        .border(1.dp, BordureFine, CircleShape)
                        .clickable { etat.montreRemplacement = !etat.montreRemplacement },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(IconeRemplacer, contentDescription = "Remplacer l'exercice", tint = TextePrincipal, modifier = Modifier.size(22.dp))
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }
        }
        // v4.1 — Segments de progression : un par exercice (accent = fait / en cours).
        if (etat.plans.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                etat.plans.forEachIndexed { i, _ ->
                    Box(
                        Modifier.weight(1f).height(5.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
                            .background(
                                // v4.2.1 (captures vs prototypes) : le segment
                                // de l'exercice EN COURS est en accent PLEIN
                                // dans les prototypes (Séance et Fin
                                // d'exercice), pas en accent atténué.
                                if (i <= etat.indexExo) AccentAplat else Surface2
                            )
                    )
                }
            }
        }
        if (profil.estJunior()) {
            Spacer(Modifier.height(8.dp))
            // Bandeau sécurité junior compact : visible pendant toute la séance.
            Box(
                Modifier.fillMaxWidth()
                    .background(OrangeAccent.copy(alpha = 0.16f), androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    "Mode Junior — À faire avec un adulte à côté. Technique d'abord !",
                    color = OrangeAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        val repos = etat.reposRestant
        if (repos != null) {
            // ---- Minuteur de repos en anneau circulaire ----
            CarteModerne(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("REPOS", color = OrangeAccent, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, letterSpacing = 2.sp)
                    Spacer(Modifier.height(10.dp))
                    val fractionRepos by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (etat.reposTotal == 0) 0f else repos.toFloat() / etat.reposTotal,
                        animationSpec = androidx.compose.animation.core.tween(950),
                        label = "anneauRepos"
                    )
                    AnneauProgression(
                        fraction = fractionRepos,
                        taille = 228.dp, epaisseur = 14.dp, couleur = OrangeAccent
                    ) {
                        Text("%d:%02d".format(repos / 60, repos % 60), style = styleGrosChiffre(44))
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BoutonSecondaire(texte = "-15 s", onClick = { etat.reposRestant = maxOf(0, repos - 15); etat.reposTotal = maxOf(15, etat.reposTotal - 15) })
                        BoutonSecondaire(texte = "+15 s", onClick = { etat.reposRestant = repos + 15; etat.reposTotal += 15 })
                        BoutonPrincipal(texte = "Passer", onClick = { etat.reposRestant = null }, hauteur = 52.dp)
                    }
                    if (etat.indexExo < etat.plans.size) {
                        val planAct = etat.planActuel()
                        val exoAct = Bibliotheque.parId(planAct.exerciceId)
                        Spacer(Modifier.height(12.dp))
                        // Cohérence cardiaque + pépite du mentor pendant le repos actif
                        val souffleCycle = ((repos % 10) < 4)
                        Box(
                            Modifier.fillMaxWidth()
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                .background(palette.surface2)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        if (souffleCycle) "Inspire doucement (4 s)..." else "Expire longuement (6 s)...",
                                        color = if (souffleCycle) palette.bleuInfo else palette.vertEnergie,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    )
                                    Text(
                                        "À suivre : S${etat.indexSerie + 1}/${planAct.series}",
                                        color = palette.texteTertiaire,
                                        fontSize = 12.sp,
                                        style = StyleTabulaire
                                    )
                                }
                                Text(
                                    Mentor.citationRepos(exoAct, Mentor.styleEffectif(profil)),
                                    color = palette.texteDoux,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // v4.2 : l'échauffement généré (v4.0) n'occupe plus le haut de
        // l'écran — il est rangé dans le panneau « Consignes » du premier
        // exercice (voir plus bas), pour coller à la maquette (nom de
        // l'exercice juste sous les segments de progression).

        if (etat.indexExo >= etat.plans.size) {
            // ---- Fin de séance : Debrief Mentor (compatible thème clair & sombre) ----
            val duree = ((System.currentTimeMillis() - etat.debutMillis) / 1000).toInt().coerceAtLeast(1)
            val volume = etat.logs.sumOf { it.reps * it.poidsKg }
            val seancePreview = remember(etat.logs.size, duree) {
                SeanceFaite(
                    System.currentTimeMillis(), etat.nomJour, duree, etat.logs.toList(),
                    dureesParExercice = etat.dureesExo.toMap(),
                    ressentis = etat.ressentis.toMap()
                )
            }
            val bilan = remember(seancePreview, historique.size) {
                Mentor.analyserFinSeance(seancePreview, historique, profil)
            }
            val etirements = remember(etat.nomJour, etat.plans.size) {
                com.leoy.moncoach.data.Programme.etirements(JourProgramme(etat.nomJour, etat.plans.toList()))
            }
            var etirementActifId by remember { mutableStateOf<String?>(null) }
            var etirementRestant by remember { mutableStateOf(30) }
            var etirementsFaits by remember { mutableStateOf(emptySet<String>()) }
            LaunchedEffect(etirementActifId) {
                val id = etirementActifId ?: return@LaunchedEffect
                etirementRestant = 30
                while (etirementRestant > 0) {
                    delay(1000)
                    etirementRestant -= 1
                }
                alerterFinRepos(context, toneGenerator)
                etirementsFaits = etirementsFaits + id
                etirementActifId = null
            }

            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(bilan.titre, style = MaterialTheme.typography.headlineMedium, color = palette.vertEnergie)
                    Text(bilan.messageMentor, color = palette.textePrincipal, fontSize = 14.5.sp)

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCarteV2("Durée", "${duree / 60} min", palette.vertEnergie, Modifier.weight(1f))
                        if (profil.estJunior()) {
                            StatCarteV2("Séries", "${etat.logs.size}", palette.orangeAccent, Modifier.weight(1f))
                        } else {
                            StatCarteV2("Tonnage", "${formatMilliers(volume)} kg", palette.orangeAccent, Modifier.weight(1f))
                        }
                        StatCarteV2("Exercices", "${etat.logs.map { it.exerciceId }.distinct().size}", palette.bleuInfo, Modifier.weight(1f))
                    }

                    if (bilan.records.isNotEmpty()) {
                        Box(
                            Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                                .background(palette.vertEnergie.copy(alpha = 0.14f))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("NOUVEAUX RECORDS PERSONNELS", color = palette.vertEnergie, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = 1.sp)
                                bilan.records.forEach { rec ->
                                    val labelRec = if (rec.estUnRM) "1RM estimé : ${fmtKg(rec.nouveauKg)} kg" else "Charge max : ${fmtKg(rec.nouveauKg)} kg"
                                    Text("• ${Bibliotheque.nomOuInconnu(rec.exerciceId)} — $labelRec (avant : ${fmtKg(rec.ancienKg)} kg)", color = palette.textePrincipal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    if (bilan.plateaux.isNotEmpty()) {
                        Box(
                            Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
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
                                Text("• ${Bibliotheque.nomOuInconnu(id)} : ${com.leoy.moncoach.data.Durees.format(sec)}", color = palette.texteDoux, fontSize = 13.sp)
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
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                    .background(palette.surface2)
                                    .clickable { etirementActifId = if (enCoursEt) null else et.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(et.nom, color = palette.textePrincipal, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                Text(
                                    when {
                                        enCoursEt -> "${etirementRestant} s..."
                                        faitEt -> "Fait ✓"
                                        else -> "Go 30 s"
                                    },
                                    color = when {
                                        enCoursEt -> palette.orangeAccent
                                        faitEt -> palette.vertEnergie
                                        else -> palette.vertEnergie
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    style = StyleTabulaire
                                )
                            }
                        }
                    }

                    if (profil.estJunior() || (com.leoy.moncoach.data.Autocollants.concerne(profil) && etat.autocollants.isNotEmpty())) {
                        Column(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (profil.estJunior()) {
                                Text("★", fontSize = 40.sp, color = palette.orangeAccent)
                                Text("+1 étoile gagnée !", color = palette.textePrincipal, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Retrouve tes badges dans Progrès.", color = palette.texteDoux, fontSize = 13.5.sp)
                            }
                            if (com.leoy.moncoach.data.Autocollants.concerne(profil) && etat.autocollants.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Autocollants gagnés : ${etat.autocollants.size} dans ton album — va les voir dans Progrès !", color = palette.textePrincipal, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            BoutonPrincipal(
                texte = "Enregistrer et retour à l'accueil",
                onClick = {
                    onTerminee(
                        SeanceFaite(
                            System.currentTimeMillis(), etat.nomJour, duree, etat.logs.toList(),
                            dureesParExercice = etat.dureesExo.toMap(),
                            ressentis = etat.ressentis.toMap()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            val plan = etat.planActuel()
            val exo = Bibliotheque.parId(plan.exerciceId)

            // ===== v3.1 : TIMER d'exercice =====
            val estDuree = plan.dureeCibleSec != null
            // Chronomètre de l'exercice en cours : démarre tout seul à l'arrivée sur
            // l'exercice, se met en pause pendant le repos et la célébration.
            var chronoSec by remember(etat.indexExo) { mutableStateOf(0) }
            var chronoActif by remember(etat.indexExo) { mutableStateOf(true) }
            // Compte à rebours des exercices à durée, par série.
            var restantDuree by remember(etat.indexExo, etat.indexSerie) { mutableStateOf(plan.dureeCibleSec ?: 0) }
            var dureeEnCours by remember(etat.indexExo, etat.indexSerie) { mutableStateOf(estDuree) }
            var dureeAlertee by remember(etat.indexExo, etat.indexSerie) { mutableStateOf(false) }

            // Transition à effectuer quand l'exercice en cours est terminé :
            // exercice suivant (avec repos), ou écran de fin si c'était le dernier.
            fun avancerApresExercice() {
                val dernierExo = etat.indexExo + 1 >= etat.plans.size
                if (dernierExo) {
                    etat.indexExo = etat.plans.size // écran de fin
                    etat.reposRestant = null
                } else {
                    etat.indexExo += 1
                    etat.indexSerie = 0
                    val prochain = etat.planActuel()
                    etat.reps = prochain.repsCible
                    etat.poids = prochain.chargeSuggereeKg ?: 0.0
                    etat.reposTotal = plan.reposSec
                    etat.reposRestant = plan.reposSec
                }
            }

            // Valide la série en cours (bouton, ou automatiquement à la fin du compte à rebours).
            fun validerSerie() {
                if (estDuree) {
                    etat.logs.add(SerieFaite(plan.exerciceId, plan.dureeCibleSec ?: 0, 0.0))
                } else {
                    etat.logs.add(SerieFaite(plan.exerciceId, etat.reps, etat.poids))
                }
                val derniereSerie = etat.indexSerie + 1 >= plan.series
                if (!derniereSerie) {
                    etat.indexSerie += 1
                    etat.reposTotal = plan.reposSec
                    etat.reposRestant = plan.reposSec
                    return
                }
                // Exercice terminé : on cumule le temps passé dessus…
                etat.dureesExo[plan.exerciceId] =
                    (etat.dureesExo[plan.exerciceId] ?: 0) + chronoSec
                // v3.1.1 : célébration d'autocollant — décision en fonction pure
                // (CelebrationCoach.requise, testée). Si elle est requise, elle
                // s'affiche en surcouche bloquante et la transition est DIFFÉRÉE :
                // ni exercice suivant, ni repos, ni écran de fin avant « Continuer ».
                // En v3.1.0, la transition était immédiate : la célébration,
                // composée dans l'ancienne branche sous la carte de repos, était
                // perdue pour le dernier exercice et invisible pour les autres.
                if (com.leoy.moncoach.data.CelebrationCoach.requise(profil, exerciceTermine = true)) {
                    val (nouvelle, gagne) = com.leoy.moncoach.data.Autocollants.enregistrer(
                        etat.autocollants, plan.exerciceId, System.currentTimeMillis()
                    )
                    etat.autocollants = nouvelle
                    onAutocollantsMaj(nouvelle)
                    etat.suiteApresCelebration = { etat.finExerciceIndex = etat.indexExo }
                    etat.celebration = gagne
                } else {
                    // v4.1 : on montre d'abord le bilan « Fin d'exercice »
                    // (séries, volume, ressenti) ; « Exercice suivant » avance.
                    etat.finExerciceIndex = etat.indexExo
                }
            }

            // Chrono : +1 s tant qu'il est actif, hors repos et hors célébration.
            LaunchedEffect(etat.indexExo, chronoActif, etat.reposRestant == null, etat.celebration == null) {
                if (chronoActif && etat.reposRestant == null && etat.celebration == null) {
                    while (true) { delay(1000); chronoSec += 1 }
                }
            }
            // Compte à rebours : à zéro, son + vibration, puis la série se valide toute seule.
            LaunchedEffect(etat.indexExo, etat.indexSerie, dureeEnCours, etat.reposRestant == null, etat.celebration == null) {
                if (estDuree && dureeEnCours && etat.reposRestant == null && etat.celebration == null) {
                    while (restantDuree > 0) { delay(1000); restantDuree -= 1 }
                    if (!dureeAlertee) {
                        dureeAlertee = true
                        alerterFinRepos(context, toneGenerator)
                        validerSerie()
                    }
                }
            }

            // ===== v3.1.1 : EN-TÊTE D'EXERCICE — GIF PUIS TIMER, TOUJOURS EN PREMIER =====
            // Décision d'affichage en fonction pure (AffichageCoach.entete,
            // testée sur toutes les combinaisons profil × type × position) :
            // le GIF et le timer sont rendus ICI, en tête de l'exercice, avant
            // le titre et les instructions — plus jamais enfouis dans la
            // colonne défilante après ~750 dp de contenu comme en v3.1.0.
            // (La célébration d'autocollant n'est plus ici : elle est en
            // surcouche Dialog à la racine de l'écran, voir plus bas.)
                val decisionEntete = com.leoy.moncoach.data.AffichageCoach.entete(profil, plan, etat.indexExo)
            val enFinExercice = etat.finExerciceIndex != null && etat.finExerciceIndex == etat.indexExo
            var instructionsOuvertes by remember(etat.indexExo) { mutableStateOf(false) }
            var outilActif by remember(etat.indexExo) { mutableStateOf<String?>(null) }
            val tempo = remember(exo.id, profil.objectif) { Mentor.tempoPour(exo, profil.objectif) }
            val rampeEchauff = remember(plan.exerciceId, plan.chargeSuggereeKg) {
                val ch = plan.chargeSuggereeKg ?: 0.0
                if (exo.compose && ch > 0.0) Mentor.rampeEchauffement(ch, exo.besoin == Besoin.SALLE) else emptyList()
            }
            var echauffFaits by remember(etat.indexExo) { mutableStateOf(emptySet<Int>()) }
            if (!enFinExercice) {
                // v4.2 (maquette Séance) : nom ≈30 sp, puis groupes en
                // minuscules séparés par « · » (groupe réel + patron moteur —
                // l'app n'a pas de muscles secondaires en données).
                Text(exo.nom, style = MaterialTheme.typography.headlineLarge)
                Text(
                    // v4.2.1 : groupe avec sa majuscule d'origine, comme le
                    // prototype (« Pectoraux · … ») — il était en minuscules.
                    "${exo.groupe.label} · ${exo.animationPattern.label.lowercase()}",
                    color = TexteDoux, fontSize = 14.5.sp
                )
                Spacer(Modifier.height(12.dp))
                // Zone d'animation ≈180 dp : le GIF réel joue dedans ;
                // chip du chrono exercice en haut à gauche (exercices à
                // reps), pastille « Consignes » en bas à droite, par-dessus.
                if (decisionEntete.afficherGif) {
                    Box(Modifier.fillMaxWidth()) {
                        GifExercice(exo, modifier = Modifier.fillMaxWidth(), hauteurFixe = 180.dp)
                        if (!exo.gifReel) {
                            Box(
                                Modifier.align(Alignment.TopEnd).padding(10.dp)
                                    .clip(CircleShape).background(Surface.copy(alpha = 0.88f))
                                    .border(1.dp, BordureFine, CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Schéma animé", color = TexteDoux, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (decisionEntete.afficherTimer && !estDuree) {
                            // v4.2.1 (captures vs prototype) : la pastille
                            // chrono débordait sur l'animation avec ses
                            // libellés « Pause / Réinit. ». Elle se réduit à
                            // icône + temps (le prototype n'a aucun élément
                            // sur la zone) ; un toucher sur la pastille met
                            // le chrono en pause / le reprend (teinte orange
                            // quand il est en pause).
                            Row(
                                Modifier.align(Alignment.TopStart).padding(10.dp)
                                    .clip(CircleShape).background(Surface.copy(alpha = 0.88f))
                                    .border(1.dp, BordureFine, CircleShape)
                                    .clickable { chronoActif = !chronoActif }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    IconeHorloge,
                                    contentDescription = if (chronoActif) "Chronomètre de l'exercice — toucher pour mettre en pause" else "Chronomètre en pause — toucher pour reprendre",
                                    tint = if (chronoActif) VertEnergie else OrangeAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    com.leoy.moncoach.data.Durees.format(chronoSec),
                                    fontWeight = FontWeight.Bold, fontSize = 13.5.sp,
                                    style = StyleTabulaire, color = TextePrincipal
                                )
                            }
                        }
                        Box(
                            Modifier.align(Alignment.BottomEnd).padding(10.dp)
                                .clip(CircleShape).background(Surface2)
                                .border(1.dp, BordureFine, CircleShape)
                                .clickable { instructionsOuvertes = !instructionsOuvertes }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Consignes", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextePrincipal)
                        }
                    }
                }
                // Panneau consignes (bascule) : échauffement au 1er exercice,
                // puis les étapes numérotées de l'exercice.
                if (instructionsOuvertes) {
                    Spacer(Modifier.height(10.dp))
                    CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (etat.indexExo == 0 && etat.logs.isEmpty()) {
                                Text("Échauffement", fontWeight = FontWeight.Bold, color = VertEnergie, fontSize = 14.sp)
                                com.leoy.moncoach.data.Programme.echauffement(JourProgramme(etat.nomJour, etat.plans.toList()), profil).forEach { ligne ->
                                    Text("• $ligne", fontSize = 13.sp, color = TexteDoux)
                                }
                                Spacer(Modifier.height(6.dp))
                            }
                            Text("Consignes", fontWeight = FontWeight.Bold, color = TextePrincipal, fontSize = 14.sp)
                            exo.instructions.forEachIndexed { i, etape ->
                                Text("${i + 1}. $etape", fontSize = 14.sp, color = TexteDoux)
                            }
                        }
                    }
                }
                // Barre compacte d'outils Kinetic Studio (Tempo / Échauffement / Disques)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val labelTempo = if (estDuree) "Respiration" else "Tempo ${tempo.code()}"
                    Box(
                        Modifier.clip(CircleShape)
                            .background(if (outilActif == "tempo") AccentAplat else palette.surface2)
                            .border(1.dp, if (outilActif == "tempo") AccentAplat else palette.bordureFine, CircleShape)
                            .clickable { outilActif = if (outilActif == "tempo") null else "tempo" }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(labelTempo, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (outilActif == "tempo") TexteSurAccent else palette.textePrincipal)
                    }
                    if (rampeEchauff.isNotEmpty() && etat.indexSerie == 0) {
                        Box(
                            Modifier.clip(CircleShape)
                                .background(if (outilActif == "echauff") AccentAplat else palette.surface2)
                                .border(1.dp, if (outilActif == "echauff") AccentAplat else palette.bordureFine, CircleShape)
                                .clickable { outilActif = if (outilActif == "echauff") null else "echauff" }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text("Échauff. (${echauffFaits.size}/${rampeEchauff.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (outilActif == "echauff") TexteSurAccent else palette.textePrincipal)
                        }
                    }
                    if (!estDuree && exo.besoin == Besoin.SALLE && etat.poids >= 20.0) {
                        Box(
                            Modifier.clip(CircleShape)
                                .background(if (outilActif == "disques") AccentAplat else palette.surface2)
                                .border(1.dp, if (outilActif == "disques") AccentAplat else palette.bordureFine, CircleShape)
                                .clickable { outilActif = if (outilActif == "disques") null else "disques" }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text("Disques", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (outilActif == "disques") TexteSurAccent else palette.textePrincipal)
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
                                            Modifier.weight(1f).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                                                .background(if (coche) palette.vertEnergie.copy(alpha = 0.2f) else palette.surface)
                                                .border(1.dp, if (coche) AccentAplat else palette.bordureFine, androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                                                .clickable {
                                                    echauffFaits = if (coche) echauffFaits - idx else echauffFaits + idx
                                                }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${repsE} × ${fmtKg(chargeE)} kg" + if (coche) " ✓" else "",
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
            }
            Spacer(Modifier.height(10.dp))

            // ---- TIMER : compte à rebours des exercices à durée (anneau).
            // Pour les exercices à reps, le chrono est la pastille superposée
            // à la zone d'animation (v4.2) — plus de carte séparée.
            if (decisionEntete.afficherTimer && estDuree && !enFinExercice) {
            CarteModerne(modifier = Modifier.fillMaxWidth()) {
                if (estDuree) {
                    val cible = plan.dureeCibleSec ?: 0
                    val ecoule = cible - restantDuree
                    Row(
                        Modifier.padding(14.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AnneauProgression(
                            fraction = if (cible == 0) 0f else ecoule.toFloat() / cible,
                            taille = 84.dp, epaisseur = 9.dp, couleur = OrangeAccent
                        ) {
                            Text(com.leoy.moncoach.data.Durees.format(restantDuree), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (exo.intervalles) "MINUTEUR — INTERVALLES" else "MINUTEUR — TIENS LA POSITION",
                                color = OrangeAccent, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 1.sp
                            )
                            if (exo.intervalles) {
                                val phase = com.leoy.moncoach.data.Durees.phaseIntervalles(exo, profil, ecoule)
                                if (phase != null) {
                                    Text(
                                        if (phase.effort) "VITE ! (encore ${phase.restantesDansPhase} s)"
                                        else "Lent… récupère (encore ${phase.restantesDansPhase} s)",
                                        fontWeight = FontWeight.ExtraBold, fontSize = 16.sp,
                                        color = if (phase.effort) OrangeAccent else VertEnergie
                                    )
                                    Text("Cycle ${phase.cycle} sur ${phase.cyclesTotal}", color = TexteDoux, fontSize = 12.sp)
                                }
                            } else {
                                Text("À zéro : ça sonne et la série se valide toute seule.", color = TexteDoux, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { dureeEnCours = !dureeEnCours }) {
                                    Text(if (dureeEnCours) "Pause" else "Reprendre")
                                }
                                OutlinedButton(onClick = { restantDuree = cible; dureeAlertee = false; dureeEnCours = true }) {
                                    Text("Réinitialiser")
                                }
                            }
                        }
                    }
                }
            }
            }
            Spacer(Modifier.height(12.dp))

            // ===== v4.1 : ÉCRAN « FIN D'EXERCICE » =====
            // Après la dernière série (et après la célébration autocollant
            // pour les juniors, dont la suite différée mène ici), on montre le
            // bilan de l'exercice : coche animée, séries faites, volume,
            // ressenti en 3 gros boutons, carte coach — puis « Exercice
            // suivant » exécute la transition (avancerApresExercice).
            if (etat.finExerciceIndex != null && etat.finExerciceIndex == etat.indexExo) {
                EcranFinExercice(
                    etat = etat, plan = plan, exo = exo, profil = profil, historique = historique,
                    dernierExercice = etat.indexExo + 1 >= etat.plans.size,
                    onSuivant = {
                        etat.finExerciceIndex = null
                        avancerApresExercice()
                    }
                )
            } else {

            // v4.2 : l'ancienne carte titre a disparu — le nom est en en-tête
            // (maquette), les consignes sont sous la pastille « Consignes » de
            // la zone d'animation, et l'explication du moteur est affichée
            // juste sous les pavés OBJECTIF / DERNIÈRE FOIS (voir plus bas).

            // ===== v4.1 : pavés OBJECTIF / DERNIÈRE FOIS + pastilles de séries =====
            run {
                val fondObjectif = if (themeSombreActuel) Color(0xFF14230B) else Color(0xFFE7F6C8)
                val precedentes = historique.asReversed().firstOrNull { se ->
                    se.series.any { it.exerciceId == exo.id }
                }?.series?.filter { it.exerciceId == exo.id }.orEmpty()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // v4.2.1 (captures vs prototype) : les pavés n'ont que
                    // DEUX lignes dans le prototype (étiquette + valeur sur
                    // UNE ligne). Les 3e lignes (« 3 séries · 10 reps »,
                    // « charge · reps par série »…) sont retirées et la
                    // valeur passe en 16 sp sur une seule ligne — en 17 sp
                    // elle se repliait (« 62,5 / kg »).
                    CarteMonCoach(modifier = Modifier.weight(1f), couleur = fondObjectif) {
                        Column(Modifier.padding(12.dp)) {
                            // v4.2 (maquette) : étiquette OBJECTIF en ACCENT sur fond vert très sombre.
                            Text("OBJECTIF", color = VertEnergie, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            // v4.2.2 : TexteValeurPave (réduction auto) —
                            // « 5 reps · Poids du corps » ne tronque plus.
                            TexteValeurPave(
                                when {
                                    plan.dureeCibleSec != null -> "Tenir ${com.leoy.moncoach.data.Durees.format(plan.dureeCibleSec)}"
                                    plan.chargeSuggereeKg != null -> "${plan.repsCible} reps · ${fmtKg(plan.chargeSuggereeKg)} kg"
                                    else -> "${plan.repsCible} reps · Poids du corps"
                                }
                            )
                        }
                    }
                    CarteMonCoach(modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("DERNIÈRE FOIS", color = TexteTertiaire, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            if (precedentes.isEmpty()) {
                                TexteValeurPave("Première fois")
                            } else if (estDuree) {
                                TexteValeurPave(DureesRef(precedentes))
                            } else {
                                // v4.2 (maquette) : « 60 kg · 10 10 9 » — charge
                                // max de la dernière séance + reps de CHAQUE série.
                                // v4.2.2 : même réduction auto que l'OBJECTIF
                                // (une longue liste de reps ne tronque plus).
                                val chargeRef = precedentes.maxOf { it.poidsKg }
                                TexteValeurPave(
                                    (if (chargeRef > 0) "${fmtKg(chargeRef)} kg · " else "") +
                                        precedentes.joinToString(" ") { "${it.reps}" }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                // v4.2 (maquette) : pastilles de séries TEXTUELLES — faite =
                // fond vert sombre, coche + « S1 · 62,5 × 10 » en accent ;
                // toucher une pastille faite permet de la corriger (v5.0).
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
                    androidx.compose.material3.AlertDialog(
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
                            androidx.compose.material3.TextButton(onClick = {
                                etat.logs[idxEd] = serieActuelle.copy(reps = editReps, poidsKg = editPoids)
                                indexLogEditer = null
                            }) { Text("Enregistrer") }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = { indexLogEditer = null }) { Text("Annuler") }
                        }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (0 until plan.series).chunked(3).forEach { rangee ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rangee.forEach { i ->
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
                    }
                }
                // v4.2.1 (captures vs prototype) : la ligne « Coach : … »
                // sous les pastilles n'existe pas dans le prototype et
                // repoussait le bouton « Valider » hors écran — retirée de
                // la séance en cours. L'explication du moteur reste visible
                // sur l'Accueil (carte coach) et en Fin d'exercice.
                // (Note junior conservée : sécurité, profils enfants seulement.)
                if (profil.estJunior()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (plan.chargeSuggereeKg != null) "Charge légère, technique d'abord — un adulte supervise."
                        else "Un adulte supervise la séance.",
                        color = OrangeAccent, fontWeight = FontWeight.Bold, fontSize = 12.5.sp
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            if (!estDuree) {
            // ---- v4.2 (maquette) : deux CARTES stepper côte à côte —
            // étiquette centrée, valeur ≈40 sp tabulaire centrée, boutons
            // − et + EN DESSOUS dans la carte (StepperCarte, ≥48 dp).
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StepperCarte(
                    etiquette = "Poids (kg)",
                    valeur = fmtKg(etat.poids),
                    onMoins = { etat.poids = maxOf(0.0, etat.poids - 2.5) },
                    onPlus = { etat.poids += 2.5 },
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
            } // fin du bloc saisie reps/poids (masqué pour les exercices à durée)

            Spacer(Modifier.height(20.dp))

            BoutonPrincipal(
                texte = if (estDuree) "Terminé" else "Valider la série",
                onClick = {
                    haptique.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    validerSerie()
                },
                modifier = Modifier.fillMaxWidth(),
                hauteur = 64.dp
            )

            // (v4.1 : le ressenti se choisit sur l'écran « Fin d'exercice », plus en cours de route.)

            // v4.2 (maquette) : sous le bouton, en secondaire centré, la durée
            // de repos RÉELLE du plan. (Remplacer = disque en haut à droite,
            // abandonner = disque X en haut à gauche — les anciens boutons
            // du bas ont disparu.)
            Spacer(Modifier.height(10.dp))
            Text(
                "Repos de ${formatReposCourt(plan.reposSec)} après validation",
                color = TexteDoux, fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            if (etat.montreRemplacement) {
                Spacer(Modifier.height(10.dp))
                Text("Remplacements (${exo.groupe.label}) :", fontWeight = FontWeight.SemiBold)
                val suggeres = Bibliotheque.parGroupeDisponibles(exo.groupe, profil, equipement)
                    .filter { it.id != exo.id && etat.plans.none { p -> p.exerciceId == it.id } }
                    // Junior : jamais de remplacement par un exercice interdit (barre lourde).
                    .filter { !profil.estJunior() || Bibliotheque.juniorSafe(it) }
                val ordonnes = suggeres.sortedByDescending { it.id == exo.remplacementId }
                ordonnes.forEach { alt ->
                    OutlinedButton(
                        onClick = {
                            etat.plans[etat.indexExo] = planRemplace(plan, alt, profil)
                            etat.poids = Conseils.chargeSuggeree(alt, profil) ?: 0.0
                            etat.montreRemplacement = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(alt.nom + if (alt.id == exo.remplacementId) " (suggéré)" else "") }
                }
                if (ordonnes.isEmpty()) Text("Aucun autre exercice compatible pour ce groupe.", color = TexteDoux)
            }
            } // fin du else « pas en fin d'exercice » (v4.1)
        }
        Spacer(Modifier.height(24.dp))
    }

    // ===== v3.1.1 : CÉLÉBRATION D'AUTOCOLLANT EN SURCOUCHE BLOQUANTE =====
    // Dialog centré, par-dessus tout le Coach, impossible à sauter (ni retour,
    // ni toucher extérieur) : seul « Continuer » la ferme, et c'est LUI qui
    // exécute la transition différée (exercice suivant / repos / écran de fin).
    // Elle est composée ICI, à la racine de l'écran — pas dans une branche de
    // la colonne défilante — donc elle s'affiche aussi après le DERNIER
    // exercice de la séance, ce que la v3.1.0 ne faisait jamais.
    val celebration = etat.celebration
    if (celebration != null) {
        Dialog(
            onDismissRequest = { /* bloquant : seul « Continuer » ferme la célébration */ },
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
    } // fin du Box racine
}

/** v4.1 — libellé « dernière fois » pour un exercice à durée (les secondes sont rangées dans le champ reps). */
/**
 * v4.2 — Charge au format des maquettes : « 62,5 » (virgule française), « 60 » si entier.
 * v4.2.1 — BUG vu sur les captures : un Double brut (variation 1RM Epley,
 * 83,33 − 66,67) s'affichait « +16,666666666666664 kg ». Formatage à UNE
 * décimale max : 62,5 → « 62,5 », 16,667 → « 16,7 », 60,0 → « 60 ».
 */
internal fun fmtKg(x: Double): String {
    val s = "%.1f".format(java.util.Locale.FRENCH, x)
    return if (s.endsWith(",0")) s.dropLast(2) else s
}

/** v4.2 — Milliers à la française : « 1 875 ». */
internal fun formatMilliers(x: Double): String =
    "%,.0f".format(java.util.Locale.FRENCH, x).replace(',', ' ').replace('\u00A0', ' ').replace('\u202F', ' ')

/** v4.2 — Repos court façon maquette : « 1 min 30 », « 2 min », « 45 s ». */
internal fun formatReposCourt(sec: Int): String = when {
    sec >= 60 && sec % 60 == 0 -> "${sec / 60} min"
    sec >= 60 -> "${sec / 60} min ${sec % 60}"
    else -> "$sec s"
}

/**
 * v4.2 — Pastille de série textuelle (maquette Séance) :
 * etatPastille 0 = faite (fond vert sombre, coche + texte accent),
 * 1 = en cours (bordure accent), 2 = à venir (bordure pointillée).
 */
@Composable
private fun PastilleSerieTexte(texte: String, etatPastille: Int, onClick: (() -> Unit)? = null) {
    val forme = androidx.compose.foundation.shape.RoundedCornerShape(999.dp)
    when (etatPastille) {
        0 -> Box(
            Modifier.clip(forme).background(VertEnergie.copy(alpha = 0.16f))
                .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(IconeCoche, contentDescription = "Série faite", tint = VertEnergie, modifier = Modifier.size(14.dp))
                Text(texte, color = VertEnergie, fontWeight = FontWeight.Bold, fontSize = 13.sp, style = StyleTabulaire, maxLines = 1, softWrap = false)
            }
        }
        1 -> Box(
            Modifier.clip(forme).border(1.5.dp, AccentAplat, forme)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(texte, color = TextePrincipal, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, softWrap = false)
        }
        else -> Box {
            Canvas(Modifier.matchParentSize()) {
                drawRoundRect(
                    color = TexteTertiaire,
                    style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)),
                    cornerRadius = CornerRadius(999.dp.toPx(), 999.dp.toPx())
                )
            }
            Text(
                texte, color = TexteTertiaire, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                maxLines = 1, softWrap = false,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }
}

private fun DureesRef(series: List<SerieFaite>): String {
    val maxSec = series.maxOfOrNull { it.reps } ?: 0
    return "Tenu ${com.leoy.moncoach.data.Durees.format(maxSec)}"
}

/**
 * v4.1 — Écran « FIN D'EXERCICE » (habillage uniquement, logique inchangée) :
 * grande coche accent avec léger rebond, séries faites en cartes, volume
 * total et variation vs la dernière fois, ressenti en 3 boutons de 56 dp
 * (même persistance que les anciens boutons v4 : etat.ressentis, relu par
 * le Moteur), carte coach, puis « Exercice suivant » qui avance.
 */
@Composable
private fun EcranFinExercice(
    etat: EtatSeance,
    plan: ExercicePlan,
    exo: com.leoy.moncoach.data.Exercice,
    profil: Profil,
    historique: List<SeanceFaite>,
    dernierExercice: Boolean,
    onSuivant: () -> Unit
) {
    val seriesFaites = etat.logs.filter { it.exerciceId == exo.id }.takeLast(plan.series)
    val volume = seriesFaites.sumOf { it.reps * it.poidsKg }
    val seancePrec = historique.asReversed().firstOrNull { se -> se.series.any { it.exerciceId == exo.id } }
    val volumePrec = seancePrec?.series?.filter { it.exerciceId == exo.id }?.sumOf { it.reps * it.poidsKg } ?: 0.0
    val variation = if (volumePrec > 0) ((volume - volumePrec) / volumePrec * 100).toInt() else null
    // v4.2 (maquette) : jour de semaine RÉEL de la séance précédente (« vs lundi »).
    val jourPrec = seancePrec?.let {
        java.text.SimpleDateFormat("EEEE", java.util.Locale.CANADA_FRENCH).format(java.util.Date(it.dateMillis))
    }

    var lance by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { lance = true }
    val echelle by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (lance) 1f else 0.25f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
        ),
        label = "rebondCoche"
    )

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // v4.2 (maquette) : grand disque accent ≈110 dp, coche sombre épaisse.
        Box(
            Modifier.size(110.dp).clip(CircleShape).background(AccentAplat)
                .graphicsLayer { scaleX = echelle; scaleY = echelle },
            contentAlignment = Alignment.Center
        ) {
            Icon(IconeCoche, contentDescription = "Exercice terminé", tint = TexteSurAccent, modifier = Modifier.size(56.dp))
        }
        Text(
            "${exo.nom} terminé",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Text(
            if (plan.dureeCibleSec != null) "${seriesFaites.size} séries · ${com.leoy.moncoach.data.Durees.format(plan.dureeCibleSec)} par série"
            else "${seriesFaites.size} séries · ${formatReposCourt(plan.reposSec)} de repos entre chaque",
            color = TexteDoux, fontSize = 14.sp
        )

        // v4.2 (maquette) : UNE carte — sous-cartes des séries côte à côte,
        // puis « Volume total : X kg » + variation réelle vs la dernière
        // fois (avec son jour de semaine réel) en accent à droite.
        if (seriesFaites.isNotEmpty()) {
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        seriesFaites.forEachIndexed { i, sf ->
                            Box(
                                Modifier.weight(1f)
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                                    .background(Surface2)
                                    .padding(horizontal = 6.dp, vertical = 10.dp)
                            ) {
                                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("SÉRIE ${i + 1}", color = TexteTertiaire, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                    Text(
                                        when {
                                            plan.dureeCibleSec != null -> com.leoy.moncoach.data.Durees.format(sf.reps)
                                            sf.poidsKg > 0 -> "${fmtKg(sf.poidsKg)} × ${sf.reps}"
                                            else -> "× ${sf.reps}"
                                        },
                                        fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                                        style = StyleTabulaire, color = TextePrincipal, maxLines = 1, softWrap = false
                                    )
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (volume > 0) "Volume total : ${formatMilliers(volume)} kg"
                            else "Total : ${seriesFaites.sumOf { it.reps }} reps",
                            fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, color = TextePrincipal,
                            style = StyleTabulaire
                        )
                        if (variation != null && jourPrec != null) {
                            Text(
                                "${if (variation >= 0) "+" else ""}$variation % vs $jourPrec",
                                fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                color = if (variation >= 0) VertEnergie else OrangeAccent,
                                style = StyleTabulaire
                            )
                        }
                    }
                }
            }
        }

        // Ressenti : 3 boutons de 56 dp (sélection = bordure accent + fond vert sombre)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // v4.2.1 : titre en police titres ~19 sp comme le prototype
            // (titleSmall Inter 15 sp paraissait petit et d'une autre famille).
            Text("C'était comment ?", fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = TextePrincipal)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    com.leoy.moncoach.data.Moteur.RESSENTI_FACILE to "Trop facile",
                    com.leoy.moncoach.data.Moteur.RESSENTI_OK to "Parfait",
                    com.leoy.moncoach.data.Moteur.RESSENTI_DUR to "Trop dur"
                ).forEach { (valeur, label) ->
                    val choisi = etat.ressentis[plan.exerciceId] == valeur
                    Box(
                        Modifier.weight(1f).height(56.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                            // v4.2.1 : non sélectionné = fond Surface (sombre)
                            // comme le prototype, pas Surface2 (trop clair).
                            .background(if (choisi) VertEnergie.copy(alpha = 0.16f) else Surface)
                            .border(if (choisi) 2.dp else 1.dp, if (choisi) AccentAplat else BordureFine, androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                            .clickable { etat.ressentis[plan.exerciceId] = valeur },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (choisi) VertEnergie else TextePrincipal)
                    }
                }
            }
        }

        if (plan.explication.isNotBlank()) {
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(IconeEtincelle, contentDescription = null, tint = VertEnergie, modifier = Modifier.size(19.dp))
                    Text(
                        androidx.compose.ui.text.buildAnnotatedString {
                            withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = TextePrincipal)) {
                                append("Prochaine séance : ")
                            }
                            append(plan.explication)
                        },
                        color = TexteDoux, fontSize = 14.sp, modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        BoutonPrincipal(
            texte = if (dernierExercice) "Terminer la séance" else "Exercice suivant",
            onClick = onSuivant,
            modifier = Modifier.fillMaxWidth(),
            hauteur = 64.dp
        )
    }
}

/**
 * v3.1 — Célébration d'autocollant (Junior/Ado) : confettis dessinés en Canvas
 * (aucune librairie), le GIF de l'exercice terminé, son nom, le niveau atteint
 * et la progression vers le niveau suivant. Bouton « Continuer » pour reprendre.
 */
@Composable
private fun CarteCelebration(
    autocollant: com.leoy.moncoach.data.Autocollant,
    onContinuer: () -> Unit
) {
    val exo = Bibliotheque.parId(autocollant.exerciceId)
    val niveau = com.leoy.moncoach.data.NiveauAutocollant.pour(autocollant.compteur)
    val prochainSeuil = com.leoy.moncoach.data.NiveauAutocollant.prochainSeuil(autocollant.compteur)
    val transition = rememberInfiniteTransition(label = "confettis")
    val chute by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "chuteConfettis"
    )
    CarteModerne(modifier = Modifier.fillMaxWidth(), couleur = Surface2) {
        Column(Modifier.padding(18.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.fillMaxWidth().height(84.dp)) {
                val couleurs = listOf(VertEnergie, OrangeAccent, TextePrincipal, Emeraude) // v4.1 : célébration plus sobre, tons du thème seulement
                for (i in 0 until 42) {
                    val graineX = ((i * 37) % 100) / 100f
                    val decalage = ((i * 53) % 100) / 100f
                    val x = graineX * size.width
                    val y = ((chute + decalage) % 1f) * size.height
                    drawRect(
                        color = couleurs[i % couleurs.size],
                        topLeft = Offset(x, y),
                        size = Size(10f, 15f),
                        alpha = 0.9f
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(IconeTrophee, contentDescription = "Trophée", tint = OrangeAccent, modifier = Modifier.size(28.dp))
                Text("Nouvel autocollant gagné !", fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, color = OrangeAccent)
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth(0.55f)) {
                GifExercice(exo, compact = true)
            }
            Spacer(Modifier.height(10.dp))
            Text(exo.nom, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text(
                "Niveau ${niveau?.label ?: "Bronze"} — gagné ${autocollant.compteur} fois",
                fontWeight = FontWeight.Bold, fontSize = 15.sp, color = VertEnergie
            )
            Text(
                if (prochainSeuil != null) "Plus que ${prochainSeuil - autocollant.compteur} fois cet exercice pour le niveau suivant !"
                else "Niveau maximum : tu es une LÉGENDE de cet exercice !",
                color = TexteDoux, fontSize = 13.sp
            )
            Spacer(Modifier.height(12.dp))
            BoutonDegrade(texte = "Continuer", onClick = onContinuer, modifier = Modifier.fillMaxWidth())
        }
    }
}
