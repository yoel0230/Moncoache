package com.leoy.moncoach.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.Autocollant
import com.leoy.moncoach.data.Autocollants
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Conseils
import com.leoy.moncoach.data.Gamification
import com.leoy.moncoach.data.MigrationProfil
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.ModeSeance
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.Stats
import com.leoy.moncoach.data.Store
import com.leoy.moncoach.data.TrancheAge
import com.leoy.moncoach.ui.AnneauProgression
import com.leoy.moncoach.ui.AvatarProfil
import com.leoy.moncoach.ui.BoutonDegrade
import com.leoy.moncoach.ui.CarteModerne
import com.leoy.moncoach.ui.CouleursAvatar
import com.leoy.moncoach.ui.DegradeHeros
import com.leoy.moncoach.ui.EcranCoach
import com.leoy.moncoach.ui.EcranExercices
import com.leoy.moncoach.ui.EcranProgres
import com.leoy.moncoach.ui.EcranSelectionProfils
import com.leoy.moncoach.ui.EtatSeance
import com.leoy.moncoach.ui.GifExercice
import com.leoy.moncoach.ui.GrilleAlbum
import com.leoy.moncoach.ui.IconeBarreFixe
import com.leoy.moncoach.ui.IconeCoche
import com.leoy.moncoach.ui.IconeGraphique
import com.leoy.moncoach.ui.IconeHaltere
import com.leoy.moncoach.ui.IconeHorloge
import com.leoy.moncoach.ui.IconeVelo
import com.leoy.moncoach.ui.MonCoachTheme
import com.leoy.moncoach.ui.OrangeAccent
import com.leoy.moncoach.ui.PastilleStreak
import com.leoy.moncoach.ui.StatCarteV2
import com.leoy.moncoach.ui.Surface2
import com.leoy.moncoach.ui.TexteDoux
import com.leoy.moncoach.ui.VertEnergie
import com.leoy.moncoach.ui.BleuInfo
import com.leoy.moncoach.ui.BordureLumineuse
import com.leoy.moncoach.ui.Emeraude
import com.leoy.moncoach.ui.RoseAccent
import com.leoy.moncoach.ui.couleurAvatar
import com.leoy.moncoach.ui.iconeAvatar
import java.util.Calendar

@Composable
fun EcranOnboarding(initial: Profil?, onValider: (Profil) -> Unit, onAnnuler: (() -> Unit)?) {
    var prenom by remember { mutableStateOf(initial?.prenom ?: "") }
    var couleur by remember { mutableStateOf(initial?.couleurIndex ?: 0) }
    var icone by remember { mutableStateOf(initial?.iconeIndex ?: 0) }
    var objectif by remember { mutableStateOf(initial?.objectif ?: Objectif.FORME) }
    var niveau by remember { mutableStateOf(initial?.niveau ?: Niveau.DEBUTANT) }
    var equipement by remember { mutableStateOf(initial?.equipement ?: Equipement.SALLE) }
    var veloMaison by remember { mutableStateOf(initial?.veloStationnaire ?: false) }
    var barreMaison by remember { mutableStateOf(initial?.barreFixe ?: false) }
    var jours by remember { mutableStateOf(initial?.joursParSemaine ?: 3) }
    var styleMentor by remember { mutableStateOf(initial?.styleMentor ?: com.leoy.moncoach.data.StyleMentor.BIENVEILLANT) }
    var ageTxt by remember { mutableStateOf(initial?.age?.toString() ?: "") }
    var poidsTxt by remember { mutableStateOf(initial?.poidsKg?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
    var erreur by remember { mutableStateOf<String?>(null) }
    val ageSaisi = ageTxt.toIntOrNull()
    val estJuniorSaisi = ageSaisi != null && ageSaisi < 14

    LazyColumn(
        // v4.2.2 (insets) : écran plein écran HORS Scaffold principal —
        // systemBarsPadding() garde le titre et le bouton du bas hors des
        // barres système (edge-to-edge forcé, targetSdk 35).
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("MonCoach", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = VertEnergie)
            Text(
                if (initial == null) "Crée un profil : chacun a son programme, ses séries et ses progrès."
                else "Modifie ce profil : son programme sera régénéré, son historique est conservé.",
                color = TexteDoux
            )
        }
        item {
            Text("Prénom", fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = prenom, onValueChange = { prenom = it.take(24) },
                label = { Text("Prénom (ex. Papa, Léo…)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )
        }
        item {
            Text("Avatar : couleur et symbole", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                // Aperçu en direct
                val apercu = Profil(Objectif.FORME, Niveau.DEBUTANT, Equipement.SALLE, 3, 30, 70.0,
                    prenom = prenom.ifBlank { "?" }, couleurIndex = couleur, iconeIndex = icone)
                AvatarProfil(apercu, taille = 58.dp)
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CouleursAvatar.forEachIndexed { idx, c ->
                            Box(
                                Modifier.size(30.dp).clip(CircleShape).background(c)
                                    .border(if (couleur == idx) 3.dp else 0.dp, Color.White, CircleShape)
                                    .clickable { couleur = idx }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (0..5).forEach { idx ->
                            val ic = iconeAvatar(idx)
                            Box(
                                Modifier.size(38.dp).clip(CircleShape)
                                    .background(if (icone == idx) VertEnergie.copy(alpha = 0.25f) else Surface2)
                                    .border(1.dp, if (icone == idx) VertEnergie else BordureLumineuse, CircleShape)
                                    .clickable { icone = idx },
                                contentAlignment = Alignment.Center
                            ) {
                                if (ic != null) {
                                    Icon(ic, contentDescription = "Symbole $idx", modifier = Modifier.size(20.dp))
                                } else {
                                    Text(prenom.firstOrNull()?.uppercase() ?: "A", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                    Text("Le premier symbole = l'initiale du prénom.", color = TexteDoux, fontSize = 11.sp)
                }
            }
        }
        item {
            Text("Objectif", fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(Objectif.values().toList()) { o ->
                    FilterChip(selected = objectif == o, onClick = { objectif = o }, label = { Text(o.label) })
                }
            }
        }
        item {
            Text("Niveau", fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(Niveau.values().toList()) { n ->
                    FilterChip(selected = niveau == n, onClick = { niveau = n }, label = { Text(n.label) })
                }
            }
        }
        item {
            Text("Lieu d'entraînement habituel", fontWeight = FontWeight.Bold)
            Text("C'est le réglage par défaut du profil — tu pourras basculer « sans matériel » juste pour une journée, sans le perdre.", color = TexteDoux, fontSize = 12.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(Equipement.values().toList()) { e ->
                    FilterChip(selected = equipement == e, onClick = { equipement = e }, label = { Text(e.label) })
                }
            }
        }
        item {
            Text("Équipements en plus — à la maison", fontWeight = FontWeight.Bold)
            Text(
                "Coche ce que tu as CHEZ TOI : ces exercices resteront disponibles même les jours « sans matériel ». À la salle complète, le vélo et la barre fixe sont déjà inclus sur place.",
                color = TexteDoux, fontSize = 12.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = veloMaison, onCheckedChange = { veloMaison = it })
                Icon(IconeVelo, contentDescription = null, tint = BleuInfo, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Vélo stationnaire")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = barreMaison, onCheckedChange = { barreMaison = it })
                Icon(IconeBarreFixe, contentDescription = null, tint = VertEnergie, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Barre fixe (tractions)")
            }
        }
        item {
            Text("Jours d'entraînement par semaine", fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items((2..5).toList()) { j ->
                    FilterChip(selected = jours == j, onClick = { jours = j }, label = { Text("$j jours") })
                }
            }
        }
        item {
            Text("Personnalité du Coach-Mentor", fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(com.leoy.moncoach.data.StyleMentor.values().toList()) { s ->
                    FilterChip(
                        selected = styleMentor == s,
                        onClick = { styleMentor = s },
                        label = { Text(s.label) }
                    )
                }
            }
            Text(styleMentor.description, color = TexteDoux, fontSize = 12.sp)
        }
        item {
            Text("Âge et poids (ils servent à calculer les séries et la charge de départ)", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = ageTxt, onValueChange = { ageTxt = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Âge (ans)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = poidsTxt, onValueChange = { poidsTxt = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(6) },
                    label = { Text("Poids (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
            if (estJuniorSaisi) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Moins de 14 ans : le mode Junior s'activera tout seul — pas de barre lourde, charges légères, 2-3 séries, étoiles et badges à gagner, et un adulte à côté.",
                    color = OrangeAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                )
            }
            val err = erreur
            if (err != null) Text(err, color = OrangeAccent, fontSize = 13.sp)
        }
        item {
            BoutonPrincipal(
                texte = if (initial == null) "Créer le profil et son programme" else "Enregistrer",
                onClick = {
                    val age = ageTxt.toIntOrNull()
                    val poids = poidsTxt.replace(',', '.').toDoubleOrNull()
                    when {
                        prenom.isBlank() -> erreur = "Entre un prénom pour reconnaître le profil."
                        age == null || age !in 6..90 -> erreur = "Entre un âge entre 6 et 90 ans."
                        poids == null || poids !in 20.0..200.0 -> erreur = "Entre un poids entre 20 et 200 kg."
                        else -> {
                            erreur = null
                            onValider(
                                Profil(
                                    objectif, niveau, equipement, jours, age, poids,
                                    id = initial?.id ?: "",
                                    prenom = prenom.trim(),
                                    couleurIndex = couleur,
                                    iconeIndex = icone,
                                    veloStationnaire = veloMaison,
                                    barreFixe = barreMaison,
                                    exercicesExclus = initial?.exercicesExclus ?: emptySet(),
                                    limites = initial?.limites ?: emptySet(),
                                    debutCycleMillis = initial?.debutCycleMillis ?: 0L,
                                    styleMentor = styleMentor
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (onAnnuler != null) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onAnnuler, modifier = Modifier.fillMaxWidth()) { Text("Annuler") }
            }
        }
    }
}

@Composable
fun EcranCompletion(profil: Profil, onValider: (Int, Double) -> Unit) {
    var ageTxt by remember { mutableStateOf("") }
    var poidsTxt by remember { mutableStateOf("") }
    var erreur by remember { mutableStateOf<String?>(null) }
    Column(
        // v4.2.2 (insets) : même garde que l'onboarding (hors Scaffold).
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Encore deux infos", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = VertEnergie)
        Text(
            "Entre ton âge et ton poids corporel pour que l'app suggère le bon nombre de séries et ta charge de départ. Ton historique est conservé.",
            color = TexteDoux
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = ageTxt, onValueChange = { ageTxt = it.filter { c -> c.isDigit() }.take(3) },
                label = { Text("Âge (ans)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = poidsTxt, onValueChange = { poidsTxt = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(6) },
                label = { Text("Poids (kg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }
        val err = erreur
        if (err != null) Text(err, color = OrangeAccent, fontSize = 13.sp)
        BoutonPrincipal(
            texte = "Valider et voir mon programme",
            onClick = {
                val age = ageTxt.toIntOrNull()
                val poids = poidsTxt.replace(',', '.').toDoubleOrNull()
                when {
                    age == null || age !in 6..90 -> erreur = "Entre un âge entre 6 et 90 ans."
                    poids == null || poids !in 20.0..200.0 -> erreur = "Entre un poids entre 20 et 200 kg."
                    else -> onValider(age, poids)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Jour « epoch » local (minuit) pour comparer les dates de séances. */
