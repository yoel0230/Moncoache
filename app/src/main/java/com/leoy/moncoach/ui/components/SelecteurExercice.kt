package com.leoy.moncoach.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Exercice
import com.leoy.moncoach.data.Groupe
import com.leoy.moncoach.data.Profil

/**
 * v4.4 — Choix d'un exercice à ajouter à la séance (séance libre ou ajout en cours
 * de route) : puces de groupe musculaire, puis les exercices utilisables par CE
 * profil. Mêmes garde-fous que le générateur de programme : équipement du jour,
 * filtre Junior, exercices exclus par l'utilisateur et limites déclarées.
 * Les exercices déjà dans la séance ([dejaPris]) ne sont pas reproposés.
 */
@Composable
fun SelecteurExercice(
    profil: Profil,
    equipement: Equipement,
    dejaPris: Set<String>,
    onChoisir: (Exercice) -> Unit,
    modifier: Modifier = Modifier
) {
    var groupe by remember { mutableStateOf(Groupe.PECTORAUX) }
    val candidats = remember(groupe, profil, equipement, dejaPris) {
        Bibliotheque.parGroupeDisponibles(groupe, profil, equipement)
            .filter { it.id !in dejaPris && it.id !in profil.exercicesExclus }
            .filter { !Bibliotheque.heurteLimite(it, profil.limites) }
    }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Groupe.values().forEach { g ->
                FilterChip(selected = groupe == g, onClick = { groupe = g }, label = { Text(g.label) })
            }
        }
        Spacer(Modifier.height(8.dp))
        if (candidats.isEmpty()) {
            Text("Aucun exercice disponible pour ce groupe avec ton équipement du jour.", color = TexteDoux)
        }
        candidats.forEach { e ->
            OutlinedButton(onClick = { onChoisir(e) }, modifier = Modifier.fillMaxWidth()) { Text(e.nom) }
        }
    }
}
