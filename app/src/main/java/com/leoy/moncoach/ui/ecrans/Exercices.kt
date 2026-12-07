package com.leoy.moncoach.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.Anatomie
import com.leoy.moncoach.data.Autocollant
import com.leoy.moncoach.data.Autocollants
import com.leoy.moncoach.data.Besoin
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Conseils
import com.leoy.moncoach.data.Durees
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.NiveauAutocollant
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Exercice
import com.leoy.moncoach.data.Groupe
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.Stats
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EcranExercices(equipement: Equipement, profil: Profil, modeInitial: com.leoy.moncoach.data.ModeSeance = profil.modeParDefaut(),
    historique: List<SeanceFaite> = emptyList(),
    onExclure: (String) -> Unit = {}
) {
    var recherche by remember { mutableStateOf("") }
    var groupeFiltre by remember { mutableStateOf<Groupe?>(null) }
    // v4.0 : filtre type — null = tous, true = composés, false = isolation
    var typeFiltre by remember { mutableStateOf<Boolean?>(null) }
    var detail by remember { mutableStateOf<Exercice?>(null) }
    // v3.0 : filtre de lieu, initialisé avec le mode choisi pour la séance du jour.
    // null = Tous ; SALLE = exercices avec matériel ; SANS_MATERIEL = poids du corps seulement.
    var lieuFiltre by remember(profil.id, modeInitial) {
        mutableStateOf<com.leoy.moncoach.data.ModeSeance?>(
            if (modeInitial == com.leoy.moncoach.data.ModeSeance.SANS_MATERIEL)
                com.leoy.moncoach.data.ModeSeance.SANS_MATERIEL else null
        )
    }

    // v3.1 : la bibliothèque montre tout (filtrée junior), et le filtre de lieu
    // « Sans matériel » tient compte des équipements MAISON du profil (vélo /
    // barre fixe cochés restent visibles et faisables à la maison).
    val liste = Bibliotheque.exercices
        .filter { !profil.estJunior() || Bibliotheque.juniorSafe(it) }
        .filter { e ->
            (lieuFiltre == null ||
                (lieuFiltre == com.leoy.moncoach.data.ModeSeance.SALLE && e.besoin != Besoin.CORPS) ||
                (lieuFiltre == com.leoy.moncoach.data.ModeSeance.SANS_MATERIEL && e.disponible(Equipement.CORPS, profil))) &&
                (groupeFiltre == null || e.groupe == groupeFiltre) &&
                (typeFiltre == null || e.compose == typeFiltre) &&
                (recherche.isBlank() || e.nom.contains(recherche, ignoreCase = true))
        }

    if (detail != null) {
        BackHandler { detail = null }
        val e = detail!!
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            OutlinedButton(onClick = { detail = null }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Text("  Retour à la liste")
            }
            Spacer(Modifier.height(14.dp))
            // VRAI GIF en grand, en boucle
            GifExercice(e, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(14.dp))
            Text(e.nom, style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PuceGroupe(e.groupe)
                PuceInfo(when (e.besoin) {
                    Besoin.CORPS -> "Poids du corps"; Besoin.HALTERES -> "Haltères"
                    Besoin.VELO_STATIONNAIRE -> "Vélo stationnaire"; Besoin.BARRE_FIXE -> "Barre fixe"
                    else -> "Salle"
                })
                if (e.compose) PuceInfo("Composé")
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Charge de départ suggérée pour toi : ${Conseils.chargeLabel(e, profil)}",
                fontWeight = FontWeight.Bold, color = OrangeAccent, fontSize = 16.sp
            )
            // v3.1 : durée cible du minuteur pour les exercices à durée
            val dureeCible = Durees.dureeCibleSec(e, profil)
            if (dureeCible != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    if (e.besoin == Besoin.VELO_STATIONNAIRE) "Durée du bloc pour toi : ${Durees.format(dureeCible)} (minuteur dans le Coach)"
                    else "Durée cible pour toi : ${Durees.format(dureeCible)} par série (compte à rebours dans le Coach)",
                    fontWeight = FontWeight.Bold, color = VertEnergie, fontSize = 15.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            // Muscles sollicités (primaire + secondaires)
            val contribs = remember(e.id) { Anatomie.contributions(e) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                contribs.forEach { c ->
                    Pastille(
                        texte = if (c.facteur >= 0.99) "${c.groupe.label} (Principal)" else "${c.groupe.label} (${(c.facteur * 100).toInt()}%)",
                        couleur = if (c.facteur >= 0.99) VertEnergie else TexteDoux
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            val tempoExo = remember(e.id, profil.objectif) { Mentor.tempoPour(e, profil.objectif) }
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (e.aDuree) "Respiration & Mentor" else "Tempo ${tempoExo.code()} · Conseil du Mentor",
                        fontWeight = FontWeight.Bold, color = VertEnergie, fontSize = 14.sp
                    )
                    Text(tempoExo.souffle, fontSize = 13.5.sp, color = TexteDoux)
                    Text("Astuce : ${tempoExo.pepite}", fontSize = 13.5.sp, color = TextePrincipal, fontWeight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Exécution", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Spacer(Modifier.height(4.dp))
            e.instructions.forEachIndexed { i, etape ->
                Text("${i + 1}. $etape", fontSize = 15.sp, color = TexteDoux)
            }
            Spacer(Modifier.height(14.dp))
            Text("Remplacement : ${Bibliotheque.parId(e.remplacementId).nom}", fontWeight = FontWeight.SemiBold, color = VertEnergie)
            // v4.0 : honnêteté des assets — schéma animé quand pas de GIF réel
            if (!e.gifReel) {
                Spacer(Modifier.height(8.dp))
                Text("Animation : schéma animé (GIF réel non disponible pour cet exercice)", color = OrangeAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            // v4.0 : TON historique sur cet exercice
            val mesSeries = historique.flatMap { it.series }.filter { it.exerciceId == e.id }
            if (mesSeries.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("Ton historique sur cet exercice", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                val meilleur = mesSeries.maxByOrNull { com.leoy.moncoach.data.Moteur.unRM(it.poidsKg, it.reps) }
                if (meilleur != null && meilleur.poidsKg > 0) {
                    Text("Record : ${meilleur.poidsKg} kg × ${meilleur.reps} reps (1RM estimé : ${"%.0f".format(com.leoy.moncoach.data.Moteur.unRM(meilleur.poidsKg, meilleur.reps))} kg)", fontSize = 14.sp, color = TexteDoux)
                }
                Text("Séries faites au total : ${mesSeries.size} — dernière fois : ${mesSeries.last().reps} reps" + if (mesSeries.last().poidsKg > 0) " à ${mesSeries.last().poidsKg} kg" else "", fontSize = 14.sp, color = TexteDoux)
            }
            // v4.0 : variante de la même famille (le remplacement sert aussi de variante)
            Spacer(Modifier.height(14.dp))
            if (e.id in profil.exercicesExclus) {
                Text("Tu as demandé à ne plus te proposer cet exercice (réversible dans Profil).", color = OrangeAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            } else {
                OutlinedButton(onClick = { onExclure(e.id); detail = null }) {
                    Text("Ne plus me proposer cet exercice")
                }
            }
        }
        return
    }

    var filtresAvances by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("Bibliothèque", style = MaterialTheme.typography.headlineLarge)
        Text(
            "${liste.size} exercice${if (liste.size > 1) "s" else ""} animé${if (liste.size > 1) "s" else ""} — " + when (lieuFiltre) {
                com.leoy.moncoach.data.ModeSeance.SALLE -> "Salle de sport"
                com.leoy.moncoach.data.ModeSeance.SANS_MATERIEL -> "Sans matériel"
                else -> "Tous les lieux"
            } + if (profil.estJunior()) " — Mode Junior (exercices sûrs)" else "",
            color = TexteDoux, fontSize = 13.sp
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = recherche, onValueChange = { recherche = it },
            label = { Text("Rechercher un exercice") }, modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                val nbFiltresActifs = (if (lieuFiltre != null) 1 else 0) + (if (typeFiltre != null) 1 else 0)
                FilterChip(
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = AccentAplat, selectedLabelColor = TexteSurAccent),
                    selected = filtresAvances || nbFiltresActifs > 0,
                    onClick = { filtresAvances = !filtresAvances },
                    label = { Text(if (nbFiltresActifs > 0) "Filtres ($nbFiltresActifs)" else "Filtres") }
                )
            }
            item {
                FilterChip(colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = AccentAplat, selectedLabelColor = TexteSurAccent, selectedLeadingIconColor = TexteSurAccent), selected = groupeFiltre == null, onClick = { groupeFiltre = null }, label = { Text("Tous") })
            }
            items(Groupe.values().toList()) { g ->
                FilterChip(colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = AccentAplat, selectedLabelColor = TexteSurAccent, selectedLeadingIconColor = TexteSurAccent), selected = groupeFiltre == g, onClick = { groupeFiltre = if (groupeFiltre == g) null else g }, label = { Text(g.label) })
            }
        }
        AnimatedVisibility(visible = filtresAvances) {
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = AccentAplat, selectedLabelColor = TexteSurAccent, selectedLeadingIconColor = TexteSurAccent), selected = lieuFiltre == null, onClick = { lieuFiltre = null }, label = { Text("Tous lieux") })
                    }
                    item {
                        FilterChip(
                            selected = lieuFiltre == com.leoy.moncoach.data.ModeSeance.SALLE,
                            onClick = { lieuFiltre = com.leoy.moncoach.data.ModeSeance.SALLE },
                            label = { Text("Salle") },
                            leadingIcon = { Icon(IconeHaltere, contentDescription = null, modifier = Modifier.padding(end = 2.dp)) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = lieuFiltre == com.leoy.moncoach.data.ModeSeance.SANS_MATERIEL,
                            onClick = { lieuFiltre = com.leoy.moncoach.data.ModeSeance.SANS_MATERIEL },
                            label = { Text("Sans matériel") },
                            leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.padding(end = 2.dp)) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { FilterChip(colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = AccentAplat, selectedLabelColor = TexteSurAccent, selectedLeadingIconColor = TexteSurAccent), selected = typeFiltre == null, onClick = { typeFiltre = null }, label = { Text("Tous types") }) }
                    item { FilterChip(colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = AccentAplat, selectedLabelColor = TexteSurAccent, selectedLeadingIconColor = TexteSurAccent), selected = typeFiltre == true, onClick = { typeFiltre = true }, label = { Text("Composés") }) }
                    item { FilterChip(colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = AccentAplat, selectedLabelColor = TexteSurAccent, selectedLeadingIconColor = TexteSurAccent), selected = typeFiltre == false, onClick = { typeFiltre = false }, label = { Text("Isolation") }) }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (liste.isEmpty()) {
            EtatVide(
                titre = "Aucun exercice trouvé",
                phrase = "Essaie un autre mot, ou enlève un filtre pour voir plus d'exercices.",
                icone = IconeHaltere
            )
        }
        // Grille de cartes avec GIF animé
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // key = id de l'exercice : au changement de filtre, chaque carte est liée
            // à SON exercice (v2.0.1 — plus de vignette héritée du filtre précédent).
            gridItems(liste, key = { it.id }) { e ->
                CarteModerne(modifier = Modifier.fillMaxWidth().clickable { detail = e }) {
                    Column(Modifier.padding(8.dp)) {
                        GifExercice(e, modifier = Modifier.fillMaxWidth(), compact = true)
                        Spacer(Modifier.height(8.dp))
                        Text(e.nom, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2)
                        Spacer(Modifier.height(5.dp))
                        PuceGroupe(e.groupe)
                        Spacer(Modifier.height(5.dp))
                        Text("Suggéré : ${Conseils.chargeLabel(e, profil)}", color = TexteDoux, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        if (!e.gifReel) Text("Schéma animé", color = TexteDoux, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PuceInfo(texte: String) {
    androidx.compose.foundation.layout.Box(
        Modifier
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .padding(top = 2.dp)
    ) {
        Text(texte, color = TexteDoux, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

