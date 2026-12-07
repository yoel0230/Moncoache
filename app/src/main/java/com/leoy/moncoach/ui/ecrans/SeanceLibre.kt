package com.leoy.moncoach.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Exercice
import com.leoy.moncoach.data.Groupe
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.Moteur
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.SeanceFaite

/**
 * Constructeur rapide de « Séance Libre » (1 à 8 exercices compatibles et sûrs).
 */
@Composable
fun EcranSeanceLibre(
    profil: Profil,
    equipementJour: Equipement,
    historique: List<SeanceFaite>,
    onLancer: (JourProgramme) -> Unit,
    onFermer: () -> Unit
) {
    BackHandler { onFermer() }
    val palette = MonCoachPalette
    var groupeFiltre by remember { mutableStateOf<Groupe?>(null) }
    val selection = remember { mutableStateListOf<Exercice>() }
    val disponibles = remember(profil.id, equipementJour) {
        Bibliotheque.disponiblesPour(profil, equipementJour)
    }
    val affiches = disponibles.filter { groupeFiltre == null || it.groupe == groupeFiltre }

    Column(
        Modifier.fillMaxSize().background(palette.fond).systemBarsPadding().padding(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Séance libre", style = MaterialTheme.typography.headlineLarge)
                Text("Choisis 1 à 8 exercices (${selection.size}/8)", color = palette.texteDoux, fontSize = 13.sp)
            }
            OutlinedButton(onClick = onFermer) { Text("Annuler") }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = groupeFiltre == null,
                    onClick = { groupeFiltre = null },
                    label = { Text("Tous") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentAplat, selectedLabelColor = TexteSurAccent)
                )
            }
            items(Groupe.values().toList()) { g ->
                FilterChip(
                    selected = groupeFiltre == g,
                    onClick = { groupeFiltre = if (groupeFiltre == g) null else g },
                    label = { Text(g.label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentAplat, selectedLabelColor = TexteSurAccent)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(affiches, key = { it.id }) { exo ->
                val idx = selection.indexOfFirst { it.id == exo.id }
                val choisi = idx >= 0
                CarteMonCoach(
                    modifier = Modifier.fillMaxWidth().clickable {
                        if (choisi) selection.removeAll { it.id == exo.id }
                        else if (selection.size < 8) selection.add(exo)
                    },
                    couleur = if (choisi) palette.vertEnergie.copy(alpha = 0.12f) else palette.surface
                ) {
                    Row(
                        Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(Modifier.size(56.dp)) { GifExercice(exo, compact = true) }
                        Column(Modifier.weight(1f)) {
                            Text(exo.nom, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = palette.textePrincipal)
                            Text(exo.groupe.label, color = palette.texteDoux, fontSize = 12.sp)
                        }
                        Box(
                            Modifier.size(30.dp).clip(CircleShape)
                                .background(if (choisi) AccentAplat else palette.surface2)
                                .border(1.dp, if (choisi) AccentAplat else palette.bordureFine, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (choisi) "${idx + 1}" else "+",
                                fontWeight = FontWeight.Bold,
                                color = if (choisi) TexteSurAccent else palette.textePrincipal,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        BoutonPrincipal(
            texte = if (selection.isEmpty()) "Sélectionne au moins 1 exercice"
            else "Lancer (${selection.size} exercice${if (selection.size > 1) "s" else ""})",
            onClick = {
                if (selection.isNotEmpty()) {
                    val plans = selection.map { exo ->
                        val base = Programme.planPour(exo, profil)
                        if (historique.isEmpty()) base else Moteur.appliquer(base, profil, historique)
                    }
                    onLancer(JourProgramme("Séance libre", plans))
                }
            },
            modifier = Modifier.fillMaxWidth(),
            hauteur = 58.dp
        )
    }
}
