package com.leoy.moncoach.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.Autocollant
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.NiveauAutocollant

/**
 * Célébration d'autocollant (Junior/Ado) : confettis dessinés en Canvas,
 * GIF de l'exercice terminé, niveau atteint et progression.
 */
@Composable
internal fun CarteCelebration(
    autocollant: Autocollant,
    onContinuer: () -> Unit
) {
    val palette = MonCoachPalette
    val exo = Bibliotheque.parId(autocollant.exerciceId)
    val niveau = NiveauAutocollant.pour(autocollant.compteur)
    val prochainSeuil = NiveauAutocollant.prochainSeuil(autocollant.compteur)
    val transition = rememberInfiniteTransition(label = "confettis")
    val chute by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "chuteConfettis"
    )
    CarteMonCoach(modifier = Modifier.fillMaxWidth(), couleur = palette.surface2) {
        Column(Modifier.padding(18.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.fillMaxWidth().height(84.dp)) {
                val couleurs = listOf(palette.vertEnergie, palette.orangeAccent, palette.textePrincipal, palette.emeraude)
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
                Icon(IconeTrophee, contentDescription = "Trophée", tint = palette.orangeAccent, modifier = Modifier.size(28.dp))
                Text("Nouvel autocollant gagné !", fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, color = palette.orangeAccent)
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth(0.55f)) {
                GifExercice(exo, compact = true)
            }
            Spacer(Modifier.height(10.dp))
            Text(exo.nom, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text(
                "Niveau ${niveau?.label ?: "Bronze"} — gagné ${autocollant.compteur} fois",
                fontWeight = FontWeight.Bold, fontSize = 15.sp, color = palette.vertEnergie
            )
            Text(
                if (prochainSeuil != null) "Plus que ${prochainSeuil - autocollant.compteur} fois cet exercice pour le niveau suivant !"
                else "Niveau maximum : tu es une LÉGENDE de cet exercice !",
                color = palette.texteDoux, fontSize = 13.sp
            )
            Spacer(Modifier.height(12.dp))
            BoutonPrincipal(texte = "Continuer", onClick = onContinuer, modifier = Modifier.fillMaxWidth())
        }
    }
}
