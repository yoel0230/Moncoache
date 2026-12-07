package com.leoy.moncoach.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.Anatomie
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.CheckInJour
import com.leoy.moncoach.data.EnergieJour
import com.leoy.moncoach.data.EquilibrePostural
import com.leoy.moncoach.data.Exercice
import com.leoy.moncoach.data.Groupe
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.Moteur
import com.leoy.moncoach.data.QueteFamiliale
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.TempoExercice
import kotlin.math.roundToInt

/**
 * Check-in Bio-Mentor (5 secondes) sur l'Accueil :
 * énergie du jour, temps disponible (20–70 min), gêne articulaire passagère.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CarteCheckInBioMentor(
    checkIn: CheckInJour,
    onChange: (CheckInJour) -> Unit,
    noteAdaptation: String,
    modifier: Modifier = Modifier,
    initialementOuvert: Boolean = false
) {
    var ouvert by remember { mutableStateOf(initialementOuvert) }
    val p = MonCoachPalette

    CarteMonCoach(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable { ouvert = !ouvert },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(IconeEtincelle, contentDescription = null, tint = p.vertEnergie, modifier = Modifier.size(18.dp))
                    Column {
                        Text("Check-in Bio-Mentor", style = MaterialTheme.typography.titleSmall, color = p.textePrincipal)
                        Text(
                            if (checkIn.isNeutre()) "Forme du jour · ${checkIn.dureeDispoMin} min · Toucher pour adapter"
                            else "${checkIn.energie.label} · ${checkIn.dureeDispoMin} min" +
                                (checkIn.geneZone?.let { " · ménage $it" } ?: ""),
                            color = if (checkIn.isNeutre()) p.texteDoux else p.vertEnergie,
                            fontSize = 12.sp,
                            fontWeight = if (checkIn.isNeutre()) FontWeight.Normal else FontWeight.SemiBold
                        )
                    }
                }
                Pastille(
                    texte = if (ouvert) "Fermer" else if (checkIn.isNeutre()) "Adapter" else "Actif",
                    couleur = if (checkIn.isNeutre() && !ouvert) p.texteDoux else p.vertEnergie
                )
            }

            if (noteAdaptation.isNotBlank()) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(p.vertEnergie.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(noteAdaptation, color = p.textePrincipal, fontSize = 12.5.sp)
                }
            }

            AnimatedVisibility(visible = ouvert) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Énergie & sommeil aujourd'hui", color = p.texteDoux, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EnergieJour.values().forEach { en ->
                            val actif = checkIn.energie == en
                            Box(
                                Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(12.dp))
                                    .background(if (actif) AccentAplat else p.surface2)
                                    .border(1.dp, if (actif) AccentAplat else p.bordureFine, RoundedCornerShape(12.dp))
                                    .clickable { onChange(checkIn.copy(energie = en)) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    en.label,
                                    color = if (actif) TexteSurAccent else p.textePrincipal,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Temps disponible", color = p.texteDoux, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("${checkIn.dureeDispoMin} min", fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, color = p.vertEnergie, style = StyleTabulaire)
                    }
                    Slider(
                        value = checkIn.dureeDispoMin.toFloat(),
                        onValueChange = { v ->
                            val palier = ((v / 5f).roundToInt() * 5).coerceIn(20, 70)
                            onChange(checkIn.copy(dureeDispoMin = palier))
                        },
                        valueRange = 20f..70f,
                        steps = 9,
                        colors = SliderDefaults.colors(
                            thumbColor = AccentAplat,
                            activeTrackColor = AccentAplat,
                            inactiveTrackColor = p.surface2
                        )
                    )

                    Text("Une raideur aujourd'hui ?", color = p.texteDoux, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("dos" to "Dos", "genoux" to "Genoux", "epaules" to "Épaules", "poignets" to "Poignets").forEach { (cle, lib) ->
                            val sel = checkIn.geneZone == cle
                            PuceFiltreMonCoach(
                                texte = lib,
                                selectionne = sel,
                                onClick = { onChange(checkIn.copy(geneZone = if (sel) null else cle)) },
                                couleurActive = p.orangeAccent,
                                texteSurActif = if (p.sombre) Color(0xFF1A0E02) else Color.White
                            )
                        }
                    }
                    if (!checkIn.isNeutre()) {
                        TextButton(onClick = { onChange(CheckInJour()) }) {
                            Text("Revenir à la séance normale", color = p.texteDoux, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Guide visuel rythmé de Tempo & Respiration pendant une série.
 */
@Composable
fun GuideTempoSouffle(
    tempo: TempoExercice,
    estDuree: Boolean,
    modifier: Modifier = Modifier
) {
    val p = MonCoachPalette
    val dureeCycleMs = if (estDuree) 6000 else ((tempo.excentriqueSec + tempo.pauseBasSec + tempo.concentriqueSec).coerceAtLeast(3) * 1000)
    val transition = rememberInfiniteTransition(label = "tempoGuide")
    val prog by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(dureeCycleMs, easing = LinearEasing), RepeatMode.Restart),
        label = "tempoPhase"
    )

    val (phaseNom, phaseCouleur) = if (estDuree) {
        if (prog < 0.45f) "Inspire par le nez (3 s)" to p.bleuInfo
        else "Expire lentement (3-4 s)" to p.vertEnergie
    } else {
        val tSec = prog * (tempo.excentriqueSec + tempo.pauseBasSec + tempo.concentriqueSec).coerceAtLeast(3)
        when {
            tSec < tempo.excentriqueSec -> "Descente contrôlée (${tempo.excentriqueSec} s) · Inspire" to p.bleuInfo
            tSec < tempo.excentriqueSec + tempo.pauseBasSec -> "Pause gainée (${tempo.pauseBasSec} s)" to p.orangeAccent
            else -> "Effort (${tempo.concentriqueSec} s) · Expire !" to p.vertEnergie
        }
    }

    CarteMonCoach(modifier = modifier.fillMaxWidth(), couleur = p.surface2) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (estDuree) "RYTHME RESPIRATOIRE" else "TEMPO ${tempo.code()}",
                    color = p.texteTertiaire, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                )
                Text(phaseNom, color = phaseCouleur, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { prog },
                color = phaseCouleur,
                trackColor = p.surface,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
            )
            Text(tempo.souffle, color = p.texteDoux, fontSize = 12.sp)
            Text("Astuce : ${tempo.pepite}", color = p.textePrincipal, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/**
 * Calculateur visuel de disques pour une charge à la barre olympique (20 kg).
 */
@Composable
fun VisualiseurDisques(chargeKg: Double, modifier: Modifier = Modifier) {
    val p = MonCoachPalette
    val disques = Mentor.calculerDisquesParCote(chargeKg, 20.0)
    CarteMonCoach(modifier = modifier.fillMaxWidth(), couleur = p.surface2) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("DISQUES PAR CÔTÉ (barre 20 kg)", color = p.texteTertiaire, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("${fmtKg(chargeKg)} kg total", color = p.vertEnergie, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, style = StyleTabulaire)
            }
            if (disques.isEmpty()) {
                Text("Barre olympique seule (20 kg) ou charge inférieure à 20 kg.", color = p.texteDoux, fontSize = 12.5.sp)
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(Modifier.width(24.dp).height(6.dp).background(p.texteTertiaire, RoundedCornerShape(3.dp)))
                    Spacer(Modifier.width(4.dp))
                    disques.forEach { d ->
                        val (hauteur, couleur) = when {
                            d >= 20.0 -> 44.dp to p.bleuInfo
                            d >= 10.0 -> 38.dp to AccentAplat
                            d >= 5.0 -> 32.dp to p.orangeAccent
                            d >= 2.5 -> 26.dp to p.violetAccent
                            else -> 22.dp to p.texteDoux
                        }
                        Box(
                            Modifier.padding(horizontal = 2.dp).height(hauteur).clip(RoundedCornerShape(5.dp))
                                .background(couleur).padding(horizontal = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val couleurTexteDisque = when {
                                d >= 10.0 && d < 20.0 -> TexteSurAccent
                                p.sombre -> TexteSurAccent
                                else -> Color.White
                            }
                            Text(
                                fmtDisqueKg(d),
                                color = couleurTexteDisque,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                style = StyleTabulaire
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(Modifier.width(12.dp).height(6.dp).background(p.texteTertiaire, RoundedCornerShape(3.dp)))
                }
            }
        }
    }
}

/**
 * Jumeau Anatomique interactif v7.0 (Canvas Face / Dos basculable) :
 * carte de fraîcheur 72h + volume effectif + équilibre Push/Pull + Contrat Prévention 1-Tap.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CarteJumeauAnatomique(
    fraicheur: Map<Groupe, Int>,
    volumeEffectif: Map<Groupe, Double>,
    equilibre: EquilibrePostural,
    historique: List<SeanceFaite>,
    modifier: Modifier = Modifier,
    exoCorrectifTirage: Exercice? = null,
    preventionActiveId: String? = null,
    onProgrammerPrevention: ((String?) -> Unit)? = null
) {
    val p = MonCoachPalette
    var groupeSelectionne by remember { mutableStateOf(Groupe.PECTORAUX) }
    var vueDos by remember { mutableStateOf(false) }

    fun couleurPour(g: Groupe): Color {
        val f = fraicheur[g] ?: 100
        val v = volumeEffectif[g] ?: 0.0
        return when {
            f < 85 -> p.orangeAccent
            v < 3.0 -> p.bleuInfo
            else -> p.vertEnergie
        }
    }

    CarteMonCoach(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Jumeau anatomique", style = MaterialTheme.typography.titleSmall)
                    Text("Récupération 72 h · Touche un muscle", color = p.texteTertiaire, fontSize = 11.5.sp)
                }
                Row(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(p.surface2)
                        .border(1.dp, p.bordureFine, RoundedCornerShape(10.dp)).padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(false to "Face", true to "Dos").forEach { (estDos, lib) ->
                        val act = vueDos == estDos
                        Box(
                            Modifier.clip(RoundedCornerShape(8.dp))
                                .background(if (act) AccentAplat else Color.Transparent)
                                .clickable { vueDos = estDos }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                lib,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (act) TexteSurAccent else p.texteDoux
                            )
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                // Silhouette anatomique organique Face / Dos cliquable en capsules proportionnées
                Canvas(
                    Modifier
                        .size(width = 118.dp, height = 160.dp)
                        .semantics { contentDescription = "Silhouette anatomique interactive" }
                        .pointerInput(vueDos) {
                            detectTapGestures { offset ->
                                val x = offset.x / size.width.toFloat().coerceAtLeast(1f)
                                val y = offset.y / size.height.toFloat().coerceAtLeast(1f)
                                val touche = when {
                                    y >= 0.56f -> Groupe.JAMBES
                                    y in 0.19f..0.33f && (x < 0.31f || x > 0.69f) -> Groupe.EPAULES
                                    y in 0.31f..0.59f && (x < 0.27f || x > 0.73f) -> Groupe.BRAS
                                    vueDos && y in 0.20f..0.55f -> Groupe.DOS
                                    !vueDos && y in 0.20f..0.34f -> Groupe.PECTORAUX
                                    !vueDos && y in 0.34f..0.56f -> Groupe.ABDOS
                                    else -> null
                                }
                                if (touche != null) groupeSelectionne = touche
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    // Contour tête & cou
                    drawCircle(
                        color = p.texteTertiaire.copy(alpha = 0.55f),
                        radius = w * 0.095f,
                        center = Offset(w * 0.50f, h * 0.09f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawRoundRect(
                        color = p.texteTertiaire.copy(alpha = 0.30f),
                        topLeft = Offset(w * 0.45f, h * 0.16f),
                        size = Size(w * 0.10f, h * 0.045f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )

                    fun capsule(g: Groupe, x: Float, y: Float, zw: Float, zh: Float, rx: Float = 12f) {
                        val sel = groupeSelectionne == g
                        val c = couleurPour(g)
                        val rPx = rx.dp.toPx()
                        drawRoundRect(
                            color = c.copy(alpha = if (sel) 0.96f else 0.62f),
                            topLeft = Offset(w * x, h * y),
                            size = Size(w * zw, h * zh),
                            cornerRadius = CornerRadius(rPx, rPx)
                        )
                        if (sel) {
                            drawRoundRect(
                                color = p.textePrincipal,
                                topLeft = Offset(w * x, h * y),
                                size = Size(w * zw, h * zh),
                                cornerRadius = CornerRadius(rPx, rPx),
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                        }
                    }

                    // Deltoïdes (visibles Face & Dos)
                    capsule(Groupe.EPAULES, 0.17f, 0.205f, 0.14f, 0.105f, 14f)
                    capsule(Groupe.EPAULES, 0.69f, 0.205f, 0.14f, 0.105f, 14f)
                    // Bras + Avant-bras (biceps/triceps + avant-bras fuselés)
                    capsule(Groupe.BRAS, 0.13f, 0.32f, 0.11f, 0.13f, 10f)
                    capsule(Groupe.BRAS, 0.76f, 0.32f, 0.11f, 0.13f, 10f)
                    capsule(Groupe.BRAS, 0.11f, 0.46f, 0.095f, 0.115f, 9f)
                    capsule(Groupe.BRAS, 0.795f, 0.46f, 0.095f, 0.115f, 9f)

                    if (!vueDos) {
                        // FACE : Pectoraux jumeaux + Sangle abdominale + Quadriceps + Mollets
                        capsule(Groupe.PECTORAUX, 0.32f, 0.21f, 0.17f, 0.125f, 10f)
                        capsule(Groupe.PECTORAUX, 0.51f, 0.21f, 0.17f, 0.125f, 10f)
                        capsule(Groupe.ABDOS, 0.365f, 0.35f, 0.27f, 0.20f, 11f)
                        // Ligne médiane abdos subtile
                        drawLine(
                            color = p.surface.copy(alpha = 0.55f),
                            start = Offset(w * 0.50f, h * 0.36f),
                            end = Offset(w * 0.50f, h * 0.54f),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    } else {
                        // DOS : Trapèzes / Grands dorsaux en V + Lombaires
                        capsule(Groupe.DOS, 0.29f, 0.205f, 0.42f, 0.15f, 14f)
                        capsule(Groupe.DOS, 0.34f, 0.365f, 0.32f, 0.175f, 12f)
                        drawLine(
                            color = p.surface.copy(alpha = 0.55f),
                            start = Offset(w * 0.50f, h * 0.21f),
                            end = Offset(w * 0.50f, h * 0.53f),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }

                    // Cuisses + Mollets anatomiques
                    capsule(Groupe.JAMBES, 0.31f, 0.575f, 0.17f, 0.215f, 12f)
                    capsule(Groupe.JAMBES, 0.52f, 0.575f, 0.17f, 0.215f, 12f)
                    capsule(Groupe.JAMBES, 0.33f, 0.805f, 0.135f, 0.165f, 10f)
                    capsule(Groupe.JAMBES, 0.535f, 0.805f, 0.135f, 0.165f, 10f)
                }

                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val fSel = fraicheur[groupeSelectionne] ?: 100
                    val vSel = volumeEffectif[groupeSelectionne] ?: 0.0
                    val meilleur1RM = historique.flatMap { it.series }
                        .filter { Bibliotheque.parIdOuNull(it.exerciceId)?.groupe == groupeSelectionne && it.poidsKg > 0 }
                        .maxOfOrNull { Moteur.unRM(it.poidsKg, it.reps) }

                    Text(groupeSelectionne.label, fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = p.textePrincipal)
                    Text(
                        "Fraîcheur : $fSel % · " + if (fSel >= 85) "Prêt" else "En récupération",
                        color = couleurPour(groupeSelectionne),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        style = StyleTabulaire
                    )
                    Text(
                        "Volume effectif 7 j : ${"%.1f".format(java.util.Locale.FRENCH, vSel)} séries (secondaires incluses)",
                        color = p.texteDoux,
                        fontSize = 12.sp
                    )
                    if (meilleur1RM != null && meilleur1RM > 0.0) {
                        Text(
                            "Pic 1RM estimé : ${fmtKg(meilleur1RM)}\u00A0kg",
                            color = p.textePrincipal,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            style = StyleTabulaire
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LegendeCouleur(p.vertEnergie, "Prêt")
                        LegendeCouleur(p.orangeAccent, "Récup.")
                        LegendeCouleur(p.bleuInfo, "À cibler")
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Anatomie.GROUPES_ANATOMIQUES.forEach { g ->
                    val sel = g == groupeSelectionne
                    PuceFiltreMonCoach(
                        texte = g.label,
                        selectionne = sel,
                        onClick = {
                            groupeSelectionne = g
                            if (g == Groupe.DOS) vueDos = true
                            else if (g == Groupe.PECTORAUX || g == Groupe.ABDOS) vueDos = false
                        }
                    )
                }
            }

            // Équilibre Tirage / Poussée + Contrat Prévention 1-Tap
            val deficitTirage = equilibre.statut == "Déficit de tirage"
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(p.surface2).padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Équilibre Tirage / Poussée (30 j)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = p.textePrincipal,
                            modifier = Modifier.weight(1f)
                        )
                        Pastille(
                            texte = equilibre.statut,
                            couleur = if (deficitTirage) p.orangeAccent else p.vertEnergie
                        )
                    }
                    Text(equilibre.conseil, color = p.texteDoux, fontSize = 12.sp)
                    if (deficitTirage && exoCorrectifTirage != null && onProgrammerPrevention != null) {
                        val dejaActif = preventionActiveId == exoCorrectifTirage.id
                        Box(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (dejaActif) p.vertEnergie.copy(alpha = 0.16f) else AccentAplat)
                                .border(
                                    1.dp,
                                    if (dejaActif) p.vertEnergie else AccentAplat,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onProgrammerPrevention(if (dejaActif) null else exoCorrectifTirage.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (dejaActif) "✓ Prévention programmée : +2 séries ${exoCorrectifTirage.nom} (toucher pour annuler)"
                                else "+ Programmer 2 séries de ${exoCorrectifTirage.nom} à ma prochaine séance",
                                color = if (dejaActif) p.vertEnergie else TexteSurAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendeCouleur(couleur: Color, texte: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(couleur))
        Text(texte, color = MonCoachPalette.texteTertiaire, fontSize = 11.sp)
    }
}

/**
 * Carte Quête Coopérative de la Tribu (multi-profils).
 */
@Composable
fun CarteQueteTribu(quete: QueteFamiliale, modifier: Modifier = Modifier) {
    val p = MonCoachPalette
    CarteMonCoach(modifier = modifier.fillMaxWidth(), couleur = p.surface2) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(IconeTrophee, contentDescription = null, tint = p.orangeAccent, modifier = Modifier.size(18.dp))
                    Text(
                        "Quête de la tribu · ${quete.rang}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = p.textePrincipal
                    )
                }
                Text(
                    "${quete.faitesSemaine} / ${quete.objectifSemaine}",
                    fontFamily = PoliceTitres,
                    fontWeight = FontWeight.Bold,
                    color = p.vertEnergie,
                    style = StyleTabulaire,
                    maxLines = 1,
                    softWrap = false
                )
            }
            LinearProgressIndicator(
                progress = { quete.fraction },
                color = AccentAplat,
                trackColor = p.surface,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
            )
            Text(quete.message, color = p.texteDoux, fontSize = 12.5.sp)
        }
    }
}
