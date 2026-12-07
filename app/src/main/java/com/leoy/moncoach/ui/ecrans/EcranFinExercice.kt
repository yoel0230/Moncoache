package com.leoy.moncoach.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.Durees
import com.leoy.moncoach.data.Exercice
import com.leoy.moncoach.data.ExercicePlan
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.Moteur
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.SeanceFaite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Écran « Fin d'exercice » v7.0 :
 * - Grille `chunked(3)` pour afficher proprement 4 ou 5 séries sur `360 dp`.
 * - Prédiction RÉACTIVE en direct selon le ressenti touché.
 * - Aperçu du prochain poste d'entraînement (« À suivre : … »).
 */
@Composable
internal fun EcranFinExercice(
    etat: EtatSeance,
    plan: ExercicePlan,
    exo: Exercice,
    profil: Profil,
    historique: List<SeanceFaite>,
    dernierExercice: Boolean,
    nomExerciceSuivant: String? = null,
    onSuivant: () -> Unit
) {
    val palette = MonCoachPalette
    val seriesFaites = etat.logs.filter { it.exerciceId == exo.id }.takeLast(plan.series)
    val volume = seriesFaites.sumOf { it.reps * it.poidsKg }
    val seancePrec = remember(historique, exo.id) {
        historique.sortedByDescending { it.dateMillis }.firstOrNull { se -> se.series.any { it.exerciceId == exo.id } }
    }
    val volumePrec = seancePrec?.series?.filter { it.exerciceId == exo.id }?.sumOf { it.reps * it.poidsKg } ?: 0.0
    val variation = if (volumePrec > 0) ((volume - volumePrec) / volumePrec * 100).toInt() else null
    val jourPrec = seancePrec?.let {
        SimpleDateFormat("EEEE", Locale.CANADA_FRENCH).format(Date(it.dateMillis))
    }
    val ressentiActuel = etat.ressentis[plan.exerciceId]
    val prediction = remember(exo.id, seriesFaites, ressentiActuel, historique.size) {
        Mentor.predireProchaineSeance(exo, seriesFaites, ressentiActuel, profil, historique)
    }

    var lance by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { lance = true }
    val echelle by animateFloatAsState(
        targetValue = if (lance) 1f else 0.25f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "rebondCoche"
    )

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.size(104.dp).clip(CircleShape).background(AccentAplat)
                .graphicsLayer { scaleX = echelle; scaleY = echelle },
            contentAlignment = Alignment.Center
        ) {
            Icon(IconeCoche, contentDescription = "Exercice terminé", tint = TexteSurAccent, modifier = Modifier.size(52.dp))
        }
        Text(
            "${exo.nom} terminé",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center
        )
        Text(
            if (plan.dureeCibleSec != null) "${seriesFaites.size} série${if (seriesFaites.size > 1) "s" else ""} · ${Durees.format(plan.dureeCibleSec)} par série"
            else "${seriesFaites.size} série${if (seriesFaites.size > 1) "s" else ""} · ${formatReposCourt(plan.reposSec)} de repos entre chaque",
            color = palette.texteDoux, fontSize = 14.sp
        )

        if (seriesFaites.isNotEmpty()) {
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    seriesFaites.withIndex().chunked(3).forEach { rangee ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rangee.forEach { (i, sf) ->
                                Box(
                                    Modifier.weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.surface2)
                                        .padding(horizontal = 6.dp, vertical = 10.dp)
                                ) {
                                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("SÉRIE ${i + 1}", color = palette.texteTertiaire, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                        Text(
                                            when {
                                                plan.dureeCibleSec != null -> Durees.format(sf.reps)
                                                sf.poidsKg > 0 -> "${fmtKg(sf.poidsKg)} × ${sf.reps}"
                                                else -> "× ${sf.reps}"
                                            },
                                            fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 15.5.sp,
                                            style = StyleTabulaire, color = palette.textePrincipal, maxLines = 1, softWrap = false
                                        )
                                    }
                                }
                            }
                            if (seriesFaites.size > 3) {
                                repeat(3 - rangee.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (volume > 0) "Volume total : ${formatMilliers(volume)}\u00A0kg"
                            else "Total : ${seriesFaites.sumOf { it.reps }}\u00A0reps",
                            fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, color = palette.textePrincipal,
                            style = StyleTabulaire
                        )
                        if (variation != null && jourPrec != null) {
                            Text(
                                "${if (variation >= 0) "+" else ""}$variation % vs $jourPrec",
                                fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                color = if (variation >= 0) palette.vertEnergie else palette.orangeAccent,
                                style = StyleTabulaire
                            )
                        }
                    }
                }
            }
        }

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("C'était comment ?", fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = palette.textePrincipal)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Moteur.RESSENTI_FACILE to "Trop facile",
                    Moteur.RESSENTI_OK to "Parfait",
                    Moteur.RESSENTI_DUR to "Trop dur"
                ).forEach { (valeur, label) ->
                    val choisi = ressentiActuel == valeur
                    Box(
                        Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(16.dp))
                            .background(if (choisi) palette.vertEnergie.copy(alpha = 0.16f) else palette.surface)
                            .border(if (choisi) 2.dp else 1.dp, if (choisi) AccentAplat else palette.bordureFine, RoundedCornerShape(16.dp))
                            .clickable { etat.ressentis[plan.exerciceId] = valeur },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (choisi) palette.vertEnergie else palette.textePrincipal)
                    }
                }
            }
        }

        val cibleTexte = when {
            exo.aDuree -> Durees.format(prediction.repsCible)
            prediction.chargeKg != null && prediction.chargeKg > 0 -> "${prediction.series}×${prediction.repsCible} à ${fmtKg(prediction.chargeKg)}\u00A0kg"
            else -> "${prediction.series}×${prediction.repsCible}\u00A0reps"
        }
        CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(IconeEtincelle, contentDescription = null, tint = palette.vertEnergie, modifier = Modifier.size(19.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = palette.textePrincipal)) {
                                append("Prochaine séance ($cibleTexte) : ")
                            }
                            append(prediction.explication)
                        },
                        color = palette.texteDoux, fontSize = 14.sp
                    )
                }
            }
        }

        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!dernierExercice && !nomExerciceSuivant.isNullOrBlank()) {
                Text(
                    "À suivre : $nomExerciceSuivant",
                    color = palette.vertEnergie,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
            BoutonPrincipal(
                texte = if (dernierExercice) "Terminer la séance" else "Exercice suivant",
                onClick = onSuivant,
                modifier = Modifier.fillMaxWidth(),
                hauteur = 62.dp
            )
        }
    }
}
