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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.EspeceCompagnon
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.StyleMentor

/**
 * Assistant d'onboarding conversationnel en 4 étapes :
 * 1) Identité, âge & poids (avec mode Junior automatique)
 * 2) Objectif & niveau
 * 3) Lieu habituel, équipements maison & fréquence
 * 4) Personnalité du Coach-Mentor & aperçu du programme généré
 */
@Composable
fun EcranOnboarding(initial: Profil?, onValider: (Profil) -> Unit, onAnnuler: (() -> Unit)?) {
    val palette = MonCoachPalette
    var etape by remember { mutableStateOf(0) }
    var prenom by remember { mutableStateOf(initial?.prenom ?: "") }
    var couleur by remember { mutableStateOf(initial?.couleurIndex ?: 0) }
    var icone by remember { mutableStateOf(initial?.iconeIndex ?: 0) }
    var objectif by remember { mutableStateOf(initial?.objectif ?: Objectif.FORME) }
    var niveau by remember { mutableStateOf(initial?.niveau ?: Niveau.DEBUTANT) }
    var equipement by remember { mutableStateOf(initial?.equipement ?: Equipement.SALLE) }
    var veloMaison by remember { mutableStateOf(initial?.veloStationnaire ?: false) }
    var barreMaison by remember { mutableStateOf(initial?.barreFixe ?: false) }
    var jours by remember { mutableStateOf(initial?.joursParSemaine ?: 3) }
    var styleMentor by remember { mutableStateOf(initial?.styleMentor ?: StyleMentor.BIENVEILLANT) }
    var especeCompagnon by remember { mutableStateOf(initial?.especeCompagnon ?: EspeceCompagnon.PYROX) }
    var modeSobre by remember { mutableStateOf(initial?.modeHoloSobriete ?: false) }
    var ageTxt by remember { mutableStateOf(initial?.age?.toString() ?: "") }
    var poidsTxt by remember {
        mutableStateOf(initial?.poidsKg?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "")
    }
    var erreur by remember { mutableStateOf<String?>(null) }

    val ageSaisi = ageTxt.toIntOrNull()
    val estJuniorSaisi = ageSaisi != null && ageSaisi < 14
    val poidsSaisi = poidsTxt.replace(',', '.').toDoubleOrNull()

    BackHandler(enabled = etape > 0 || onAnnuler != null) {
        if (etape > 0) {
            erreur = null
            etape -= 1
        } else {
            onAnnuler?.invoke()
        }
    }

    fun validerEtape1(): Boolean {
        return when {
            prenom.isBlank() -> { erreur = "Entre un prénom pour reconnaître le profil."; false }
            ageSaisi == null || ageSaisi !in 6..90 -> { erreur = "Entre un âge entre 6 et 90 ans."; false }
            poidsSaisi == null || poidsSaisi !in 20.0..200.0 -> { erreur = "Entre un poids entre 20 et 200 kg."; false }
            else -> { erreur = null; true }
        }
    }

    fun profilConstruit(): Profil = Profil(
        objectif = objectif,
        niveau = niveau,
        equipement = equipement,
        joursParSemaine = jours,
        age = ageSaisi,
        poidsKg = poidsSaisi,
        id = initial?.id ?: "",
        prenom = prenom.trim(),
        couleurIndex = couleur,
        iconeIndex = icone,
        veloStationnaire = veloMaison,
        barreFixe = barreMaison,
        exercicesExclus = initial?.exercicesExclus ?: emptySet(),
        limites = initial?.limites ?: emptySet(),
        debutCycleMillis = initial?.debutCycleMillis ?: 0L,
        styleMentor = styleMentor,
        especeCompagnon = especeCompagnon,
        modeHoloSobriete = if (estJuniorSaisi) false else modeSobre
    )

    Column(
        modifier = Modifier.fillMaxSize().background(palette.fond).systemBarsPadding().padding(16.dp)
    ) {
        // En-tête + barre de progression 4 étapes
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("MonCoach", style = MaterialTheme.typography.headlineLarge, color = palette.vertEnergie)
            Text("Étape ${etape + 1} sur 4", color = palette.texteDoux, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, style = StyleTabulaire)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (0..3).forEach { i ->
                Box(
                    Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(999.dp))
                        .background(if (i <= etape) AccentAplat else palette.surface2)
                        .clickable(enabled = initial != null || i < etape) { etape = i }
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        LazyColumn(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (etape) {
                0 -> {
                    item {
                        Text(
                            if (initial == null) "Faisons connaissance" else "Modifier ${initial.nomAffiche()}",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            "Chaque profil garde ses séances, son âge et ses records séparés.",
                            color = palette.texteDoux, fontSize = 13.5.sp
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = prenom, onValueChange = { prenom = it.take(24) },
                            label = { Text("Prénom (ex. Papa, Léo…)") },
                            modifier = Modifier.fillMaxWidth(), singleLine = true
                        )
                    }
                    item {
                        Text("Avatar : couleur et symbole", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            val apercu = Profil(
                                Objectif.FORME, Niveau.DEBUTANT, Equipement.SALLE, 3, 30, 70.0,
                                prenom = prenom.ifBlank { "?" }, couleurIndex = couleur, iconeIndex = icone
                            )
                            AvatarProfil(apercu, taille = 58.dp)
                            Column {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    (if (palette.sombre) CouleursAvatar else CouleursAvatarClair).forEachIndexed { idx, c ->
                                        Box(
                                            Modifier.size(44.dp).clip(CircleShape)
                                                .clickable { couleur = idx }
                                                .semantics {
                                                    role = Role.RadioButton
                                                    contentDescription = "Couleur d'avatar ${idx + 1}"
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                Modifier.size(32.dp).clip(CircleShape).background(c)
                                                    .border(
                                                        if (couleur == idx) 3.dp else 0.dp,
                                                        if (palette.sombre) Color.White else palette.textePrincipal,
                                                        CircleShape
                                                    )
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    (0..5).forEach { idx ->
                                        val ic = iconeAvatar(idx)
                                        Box(
                                            Modifier.size(44.dp).clip(CircleShape)
                                                .background(if (icone == idx) palette.vertEnergie.copy(alpha = 0.25f) else palette.surface2)
                                                .border(1.dp, if (icone == idx) palette.vertEnergie else palette.bordureFine, CircleShape)
                                                .clickable { icone = idx }
                                                .semantics {
                                                    role = Role.RadioButton
                                                    contentDescription = "Symbole ${idx + 1}"
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (ic != null) {
                                                Icon(ic, contentDescription = null, modifier = Modifier.size(20.dp))
                                            } else {
                                                Text(prenom.firstOrNull()?.uppercase() ?: "A", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text("Âge et poids (calculent séries & charges sûres)", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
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
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Moins de 14 ans : le mode Junior s'activera tout seul — pas de barre lourde, charges légères, étoiles et autocollants, avec un adulte à côté.",
                                color = palette.orangeAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    item {
                        SelecteurEspeceCompagnon(
                            selection = especeCompagnon,
                            onChoisir = { especeCompagnon = it },
                            modeSobre = modeSobre,
                            onModeSobreChange = if (!estJuniorSaisi) ({ modeSobre = it }) else null
                        )
                    }
                }
                1 -> {
                    item {
                        Text("Ton objectif & ton niveau", style = MaterialTheme.typography.titleLarge)
                        Text("Ces réglages pilotent tes fourchettes de répétitions et ton volume de départ.", color = palette.texteDoux, fontSize = 13.5.sp)
                    }
                    item {
                        Text("Objectif principal", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Objectif.values().forEach { o ->
                                val sel = objectif == o
                                CarteMonCoach(
                                    modifier = Modifier.fillMaxWidth().clickable { objectif = o },
                                    couleur = if (sel) palette.vertEnergie.copy(alpha = 0.14f) else palette.surface
                                ) {
                                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(o.label, fontWeight = FontWeight.Bold, color = if (sel) palette.vertEnergie else palette.textePrincipal)
                                        if (sel) Pastille("Choisi", couleur = palette.vertEnergie)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text("Niveau d'expérience", fontWeight = FontWeight.Bold, color = palette.textePrincipal)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(Niveau.values().toList()) { n ->
                                PuceFiltreMonCoach(texte = n.label, selectionne = niveau == n, onClick = { niveau = n })
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Text("Lieu & équipements", style = MaterialTheme.typography.titleLarge, color = palette.textePrincipal)
                        Text("Tu pourras toujours basculer en mode « Sans matériel » pour une seule journée depuis l'Accueil.", color = palette.texteDoux, fontSize = 13.5.sp)
                    }
                    item {
                        Text("Lieu habituel", fontWeight = FontWeight.Bold, color = palette.textePrincipal)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(Equipement.values().toList()) { e ->
                                PuceFiltreMonCoach(texte = e.label, selectionne = equipement == e, onClick = { equipement = e })
                            }
                        }
                    }
                    item {
                        Text("Équipements en plus — à la maison", fontWeight = FontWeight.Bold, color = palette.textePrincipal)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = veloMaison, onCheckedChange = { veloMaison = it })
                            Icon(IconeVelo, contentDescription = null, tint = palette.bleuInfo, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Vélo stationnaire", color = palette.textePrincipal)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = barreMaison, onCheckedChange = { barreMaison = it })
                            Icon(IconeBarreFixe, contentDescription = null, tint = palette.vertEnergie, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Barre fixe (tractions)", color = palette.textePrincipal)
                        }
                    }
                    item {
                        Text("Jours d'entraînement par semaine", fontWeight = FontWeight.Bold, color = palette.textePrincipal)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items((2..5).toList()) { j ->
                                PuceFiltreMonCoach(texte = "$j jours", selectionne = jours == j, onClick = { jours = j })
                            }
                        }
                    }
                }
                else -> {
                    item {
                        Text("Ton Coach-Mentor & aperçu", style = MaterialTheme.typography.titleLarge, color = palette.textePrincipal)
                        Text("Choisis la voix de ton mentor, puis vérifie ta semaine type.", color = palette.texteDoux, fontSize = 13.5.sp)
                    }
                    item {
                        if (estJuniorSaisi) {
                            CarteMonCoach(modifier = Modifier.fillMaxWidth(), couleur = palette.surface2) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Capitaine Junior activé", fontWeight = FontWeight.Bold, color = palette.orangeAccent, fontSize = 14.5.sp)
                                    Text(
                                        "Pour les moins de 14 ans, le Capitaine Explorateur guide automatiquement chaque séance : technique ludique, zéro barre lourde et supervision adulte.",
                                        color = palette.texteDoux, fontSize = 13.sp
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                StyleMentor.values().filter { it != StyleMentor.EXPLORATEUR }.forEach { s ->
                                    val sel = styleMentor == s
                                    CarteMonCoach(
                                        modifier = Modifier.fillMaxWidth().clickable { styleMentor = s },
                                        couleur = if (sel) palette.vertEnergie.copy(alpha = 0.14f) else palette.surface
                                    ) {
                                        Row(
                                            Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(s.label, fontWeight = FontWeight.Bold, color = if (sel) palette.vertEnergie else palette.textePrincipal)
                                                Text(s.description, color = palette.texteDoux, fontSize = 12.sp)
                                            }
                                            if (sel) Pastille("Actif", couleur = palette.vertEnergie)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        val apercuProg = remember(objectif, niveau, equipement, jours, ageSaisi, poidsSaisi, veloMaison, barreMaison) {
                            Programme.generer(profilConstruit())
                        }
                        CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("APERÇU DE TON PROGRAMME ($jours JOURS)", color = palette.vertEnergie, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
                                apercuProg.forEach { j ->
                                    Text("• ${j.nom} (${j.exercices.size} exercices)", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = palette.textePrincipal)
                                }
                            }
                        }
                    }
                }
            }

            erreur?.let { msg ->
                item { Text(msg, color = palette.orangeAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (etape > 0) {
                BoutonSecondaire(
                    texte = "Précédent",
                    onClick = { erreur = null; etape -= 1 },
                    modifier = Modifier.weight(1f)
                )
            } else if (onAnnuler != null) {
                BoutonSecondaire(
                    texte = "Annuler",
                    onClick = onAnnuler,
                    modifier = Modifier.weight(1f)
                )
            }
            BoutonPrincipal(
                texte = when {
                    etape < 3 -> "Continuer"
                    initial == null -> "Créer mon programme"
                    else -> "Enregistrer"
                },
                onClick = {
                    when {
                        etape == 0 -> if (validerEtape1()) etape = 1
                        etape < 3 -> etape += 1
                        else -> if (validerEtape1()) onValider(profilConstruit())
                    }
                },
                modifier = Modifier.weight(1.4f),
                hauteur = 56.dp
            )
        }
    }
}

@Composable
fun EcranCompletion(profil: Profil, onValider: (Int, Double) -> Unit) {
    var ageTxt by remember { mutableStateOf("") }
    var poidsTxt by remember { mutableStateOf("") }
    var erreur by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier.fillMaxSize().background(Fond).systemBarsPadding().padding(16.dp),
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
