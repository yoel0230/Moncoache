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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.leoy.moncoach.data.RoutineFavorite
import com.leoy.moncoach.data.SeanceFaite

/**
 * Constructeur rapide de « Séance Libre » v7.0 :
 * recherche instantanée, couverture musculaire en direct et Routines Favorites réutilisables.
 */
@Composable
fun EcranSeanceLibre(
    profil: Profil,
    equipementJour: Equipement,
    historique: List<SeanceFaite>,
    onLancer: (JourProgramme) -> Unit,
    onFermer: () -> Unit,
    routinesFavorites: List<RoutineFavorite> = emptyList(),
    onSauverRoutine: (String, List<String>) -> Unit = { _, _ -> },
    onSupprimerRoutine: (String) -> Unit = {}
) {
    BackHandler { onFermer() }
    val palette = MonCoachPalette
    var recherche by remember { mutableStateOf("") }
    var groupeFiltre by remember { mutableStateOf<Groupe?>(null) }
    val selection = remember { mutableStateListOf<Exercice>() }
    var dialogueRoutine by remember { mutableStateOf(false) }

    val disponibles = remember(profil.id, equipementJour) {
        Bibliotheque.disponiblesPour(profil, equipementJour)
    }
    val affiches = disponibles.filter { exo ->
        (groupeFiltre == null || exo.groupe == groupeFiltre) &&
            (recherche.isBlank() || exo.nom.contains(recherche, ignoreCase = true))
    }

    fun construireJour(nom: String, exercices: List<Exercice>): JourProgramme {
        val plans = exercices.map { exo ->
            val base = Programme.planPour(exo, profil)
            if (historique.isEmpty()) base else Moteur.appliquer(base, profil, historique)
        }
        return JourProgramme(nom, plans)
    }

    if (dialogueRoutine) {
        var nomRoutine by remember {
            val groupes = selection.map { it.groupe.label }.distinct().take(2).joinToString(" & ")
            mutableStateOf(if (groupes.isNotBlank()) "Routine $groupes" else "Ma routine")
        }
        AlertDialog(
            onDismissRequest = { dialogueRoutine = false },
            title = { Text("Épingler en routine favorite") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Retrouve cette séance personnalisée (${selection.size} exercices) en un toucher sur l'Accueil et ici.",
                        color = palette.texteDoux,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = nomRoutine,
                        onValueChange = { nomRoutine = it.take(30) },
                        label = { Text("Nom de la routine") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (selection.isNotEmpty()) {
                        onSauverRoutine(nomRoutine.trim().ifBlank { "Ma routine" }, selection.map { it.id })
                    }
                    dialogueRoutine = false
                }) { Text("Épingler") }
            },
            dismissButton = {
                TextButton(onClick = { dialogueRoutine = false }) { Text("Annuler") }
            }
        )
    }

    Column(
        Modifier.fillMaxSize().background(palette.fond).systemBarsPadding().padding(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Séance libre", style = MaterialTheme.typography.headlineLarge, color = palette.textePrincipal)
                val musclesCouverts = selection.map { it.groupe.label }.distinct()
                Text(
                    if (musclesCouverts.isEmpty()) "Choisis 1 à 8 exercices (${selection.size}/8)"
                    else "${selection.size}/8 · ${musclesCouverts.joinToString(", ")}",
                    color = if (musclesCouverts.isEmpty()) palette.texteDoux else palette.vertEnergie,
                    fontSize = 13.sp,
                    fontWeight = if (musclesCouverts.isEmpty()) FontWeight.Normal else FontWeight.SemiBold
                )
            }
            PuceFiltreMonCoach(texte = "Fermer", selectionne = false, onClick = onFermer)
        }

        if (routinesFavorites.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("TES ROUTINES FAVORITES", color = palette.texteTertiaire, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(routinesFavorites, key = { it.id }) { r ->
                    Row(
                        Modifier.clip(RoundedCornerShape(12.dp))
                            .background(palette.surface2)
                            .border(1.dp, palette.bordureFine, RoundedCornerShape(12.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.defaultMinSize(minHeight = 48.dp)
                                .clickable {
                                    val exos = r.exerciceIds.mapNotNull { Bibliotheque.parIdOuNull(it) }
                                        .filter { !profil.estJunior() || Bibliotheque.juniorSafe(it) }
                                    if (exos.isNotEmpty()) onLancer(construireJour(r.nom, exos))
                                }
                                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("▶ ${r.nom} (${r.exerciceIds.size})", color = palette.vertEnergie, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                        Box(
                            Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable { onSupprimerRoutine(r.id) }
                                .semantics { contentDescription = "Supprimer la routine ${r.nom}" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "×",
                                color = palette.texteTertiaire,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = recherche,
            onValueChange = { recherche = it },
            placeholder = { Text("Rechercher un mouvement…", fontSize = 13.5.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                PuceFiltreMonCoach(texte = "Tous", selectionne = groupeFiltre == null, onClick = { groupeFiltre = null })
            }
            items(Groupe.values().toList()) { g ->
                PuceFiltreMonCoach(
                    texte = g.label,
                    selectionne = groupeFiltre == g,
                    onClick = { groupeFiltre = if (groupeFiltre == g) null else g }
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
                            Text(
                                "${exo.groupe.label} · " + if (exo.compose) "Composé" else "Isolation",
                                color = palette.texteDoux,
                                fontSize = 12.sp
                            )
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (selection.isNotEmpty()) {
                BoutonSecondaire(
                    texte = "★ Épingler",
                    onClick = { dialogueRoutine = true },
                    hauteur = 56.dp
                )
            }
            BoutonPrincipal(
                texte = if (selection.isEmpty()) "Sélectionne au moins 1 exercice"
                else "Lancer (${selection.size} exercice${if (selection.size > 1) "s" else ""})",
                onClick = {
                    if (selection.isNotEmpty()) {
                        onLancer(construireJour("Séance libre", selection.toList()))
                    }
                },
                modifier = Modifier.weight(1f),
                hauteur = 56.dp
            )
        }
    }
}
