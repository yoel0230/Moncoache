package com.leoy.moncoach.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.Autocollant
import com.leoy.moncoach.data.Autocollants
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Compagnons
import com.leoy.moncoach.data.EspeceCompagnon
import com.leoy.moncoach.data.Gamification
import com.leoy.moncoach.data.ModeTheme
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.SauvegardeJson
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.StyleMentor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun TuileIdentite(etiquette: String, valeur: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Surface2)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(etiquette.uppercase(), color = TexteTertiaire, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Text(valeur, color = TextePrincipal, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
fun EcranProfil(
    profil: Profil,
    historique: List<SeanceFaite>,
    autocollants: Map<String, Autocollant>,
    plusieursProfils: Boolean,
    onModifier: () -> Unit,
    onChangerProfil: () -> Unit,
    onAjouterProfil: () -> Unit,
    onEffacerHistorique: () -> Unit,
    onLimitesChange: (Set<String>) -> Unit = {},
    onRestaurerExclusion: (String) -> Unit = {},
    onStyleMentorChange: (StyleMentor) -> Unit = {},
    onCompagnonChange: (EspeceCompagnon, Boolean) -> Unit = { _, _ -> },
    onExporterJson: () -> String = { "" },
    onImporterJson: (String) -> Result<Int> = { Result.success(0) },
    modeTheme: ModeTheme = ModeTheme.SYSTEME,
    onModeThemeChange: (ModeTheme) -> Unit = {},
    aMotDePasseParental: Boolean = false,
    onDefinirMotDePasseParental: (nouveau: String, ancien: String?) -> Boolean = { _, _ -> false },
    onSupprimerMotDePasseParental: (ancien: String) -> Boolean = { false },
    onEffacerHistoriqueProtege: (motDePasse: String?) -> Boolean = { onEffacerHistorique(); true }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val versionNom = remember(context) {
        try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "8.2.0"
        } catch (_: Exception) { "8.2.0" }
    }
    var montreChoixGardien by remember { mutableStateOf(false) }
    var confirmeEffacement by remember { mutableStateOf(false) }
    var montreAPropos by remember { mutableStateOf(false) }
    var montreCalculsMoteur by remember { mutableStateOf(false) }
    var montreSecuriteAge by remember { mutableStateOf(false) }
    var statutSauvegarde by remember { mutableStateOf<String?>(null) }
    var importEnAttente by remember { mutableStateOf<Pair<String, SauvegardeJson.ApercuSauvegarde>?>(null) }
    var dialogueMdpMode by remember { mutableStateOf<String?>(null) }
    var mdpEffacement by remember { mutableStateOf("") }
    var errEffacement by remember { mutableStateOf<String?>(null) }
    var statutMdp by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = onExporterJson()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Impossible d'ouvrir le fichier")
                    }
                }
                statutSauvegarde = if (res.isSuccess) {
                    "Sauvegarde JSON exportée avec succès !"
                } else {
                    "Échec de l'export : ${res.exceptionOrNull()?.message ?: "erreur inconnue"}"
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val contenu = context.contentResolver.openInputStream(uri)?.use {
                            it.bufferedReader(Charsets.UTF_8).readText()
                        } ?: error("Fichier vide")
                        val apercu = SauvegardeJson.apercu(contenu).getOrThrow()
                        contenu to apercu
                    }
                }
                res.onSuccess { importEnAttente = it }
                    .onFailure { e -> statutSauvegarde = "Fichier invalide : ${e.message ?: "format incorrect"}" }
            }
        }
    }

    importEnAttente?.let { (contenuJson, apercu) ->
        AlertDialog(
            onDismissRequest = { importEnAttente = null },
            title = { Text("Importer cette sauvegarde ?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Version ${apercu.version} · ${apercu.nbProfils} profil${if (apercu.nbProfils > 1) "s" else ""}")
                    Text("Profils : ${apercu.nomsProfils.joinToString(", ")}", color = TexteDoux, fontSize = 13.sp)
                    Text("${apercu.nbSeances} séance${if (apercu.nbSeances > 1) "s" else ""} et ${apercu.nbBonusCoop} bonus Tribu.", color = TexteDoux, fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    importEnAttente = null
                    onImporterJson(contenuJson)
                        .onSuccess { nb ->
                            val s = if (nb > 1) "s" else ""
                            statutSauvegarde = "$nb profil$s et historique$s restauré$s !"
                        }
                        .onFailure { e -> statutSauvegarde = "Import annulé : ${e.message ?: "format incorrect"}" }
                }) { Text("Confirmer") }
            },
            dismissButton = {
                TextButton(onClick = { importEnAttente = null }) { Text("Annuler") }
            }
        )
    }

    dialogueMdpMode?.let { modeMdp ->
        var ancien by remember(modeMdp) { mutableStateOf("") }
        var nouveau by remember(modeMdp) { mutableStateOf("") }
        var confirmation by remember(modeMdp) { mutableStateOf("") }
        var erreurMdp by remember(modeMdp) { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { dialogueMdpMode = null },
            title = {
                Text(
                    when (modeMdp) {
                        "definir" -> "Définir un mot de passe parental"
                        "modifier" -> "Modifier le mot de passe parental"
                        else -> "Retirer la protection parentale"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Ce mot de passe protège la suppression de l'historique d'entraînement.",
                        color = TexteDoux,
                        fontSize = 12.5.sp
                    )
                    if (modeMdp == "modifier" || modeMdp == "retirer") {
                        OutlinedTextField(
                            value = ancien,
                            onValueChange = { ancien = it.take(32); erreurMdp = null },
                            label = { Text("Mot de passe actuel") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (modeMdp == "definir" || modeMdp == "modifier") {
                        OutlinedTextField(
                            value = nouveau,
                            onValueChange = { nouveau = it.take(32); erreurMdp = null },
                            label = { Text("Nouveau mot de passe (min. 4 caractères)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmation,
                            onValueChange = { confirmation = it.take(32); erreurMdp = null },
                            label = { Text("Confirmer le mot de passe") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    erreurMdp?.let { Text(it, color = OrangeAccent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when (modeMdp) {
                        "retirer" -> {
                            if (onSupprimerMotDePasseParental(ancien)) {
                                dialogueMdpMode = null
                                statutMdp = "Protection parentale retirée."
                            } else {
                                erreurMdp = "Mot de passe actuel incorrect."
                            }
                        }
                        else -> {
                            val propre = nouveau.trim()
                            when {
                                propre.length < 4 -> erreurMdp = "Minimum 4 caractères requis."
                                nouveau != confirmation -> erreurMdp = "Les deux saisies ne correspondent pas."
                                !onDefinirMotDePasseParental(propre, if (modeMdp == "modifier") ancien else null) ->
                                    erreurMdp = "Mot de passe actuel incorrect."
                                else -> {
                                    dialogueMdpMode = null
                                    statutMdp = "Mot de passe parental enregistré !"
                                }
                            }
                        }
                    }
                }) { Text("Valider") }
            },
            dismissButton = {
                TextButton(onClick = { dialogueMdpMode = null }) { Text("Annuler") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Profil et réglages", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(10.dp))
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AvatarProfil(profil, taille = 60.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(profil.nomAffiche(), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = TextePrincipal)
                            val poidsStr = profil.poidsKg?.let { "${fmtKg(it)}\u00A0kg" } ?: "—"
                            Text(
                                "${profil.age?.toString() ?: "—"}\u00A0ans · ${profil.trancheAge().label} · $poidsStr",
                                color = TexteDoux,
                                fontSize = 13.5.sp
                            )
                            if (profil.estJunior()) {
                                val nbEtoiles = Gamification.etoiles(historique)
                                Text(
                                    "★ $nbEtoiles étoile${if (nbEtoiles > 1) "s" else ""} · ${Gamification.niveauJunior(nbEtoiles)}",
                                    color = OrangeAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        PuceFiltreMonCoach(texte = "Éditer", selectionne = false, onClick = onModifier)
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TuileIdentite("Objectif", profil.objectif.label, Modifier.weight(1f))
                        TuileIdentite("Niveau", profil.niveau.label, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TuileIdentite("Fréquence", "${profil.joursParSemaine} j / semaine", Modifier.weight(1f))
                        TuileIdentite("Lieu habituel", profil.equipement.label, Modifier.weight(1f))
                    }
                    val equipMaison = listOfNotNull(
                        if (profil.veloStationnaire) "vélo stationnaire" else null,
                        if (profil.barreFixe) "barre fixe" else null
                    )
                    if (equipMaison.isNotEmpty()) {
                        Text(
                            "Équipements maison actifs : ${equipMaison.joinToString(", ")}",
                            color = VertEnergie,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        item {
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Personnalité du Coach-Mentor", fontWeight = FontWeight.Bold, color = VertEnergie)
                    if (profil.estJunior()) {
                        Text(
                            "Mode Junior actif : Capitaine Explorateur veille automatiquement sur tes séances (technique d'abord, encouragements ludiques).",
                            color = TexteDoux,
                            fontSize = 13.sp
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StyleMentor.values().filter { it != StyleMentor.EXPLORATEUR }.forEach { s ->
                                val sel = profil.styleMentor == s
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) VertEnergie.copy(alpha = 0.14f) else Surface2)
                                        .clickable { onStyleMentorChange(s) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            s.label,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = if (sel) VertEnergie else TextePrincipal
                                        )
                                        Text(s.description, color = TexteDoux, fontSize = 12.sp)
                                    }
                                    if (sel) {
                                        Pastille("Actif", couleur = VertEnergie)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            val etatComp = remember(profil, historique.size) { Compagnons.calculer(profil, historique) }
            CarteMonCoach(modifier = Modifier.fillMaxWidth().clickable { montreChoixGardien = !montreChoixGardien }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PortraitCompagnon(etat = etatComp, taille = 60.dp, animer = false)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Mon Gardien Évolutif", fontWeight = FontWeight.Bold, color = VertEnergie)
                            Text(
                                "${etatComp.stade.nom} · Lignée ${etatComp.espece.label} (Stade ${etatComp.stade.niveau}/5)",
                                color = TextePrincipal,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Pastille(
                            texte = if (montreChoixGardien) "▴ Fermer" else "Changer",
                            couleur = if (montreChoixGardien) VertEnergie else TexteDoux
                        )
                    }
                    AnimatedVisibility(visible = montreChoixGardien) {
                        SelecteurEspeceCompagnon(
                            selection = profil.especeCompagnon,
                            onChoisir = { onCompagnonChange(it, profil.modeHoloSobriete) },
                            modeSobre = profil.modeHoloSobriete,
                            onModeSobreChange = if (!profil.estJunior()) ({ onCompagnonChange(profil.especeCompagnon, it) }) else null
                        )
                    }
                }
            }
        }

        item {
            CarteMonCoach(modifier = Modifier.fillMaxWidth().clickable { montreCalculsMoteur = !montreCalculsMoteur }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Comment le moteur calcule tes séances",
                            fontWeight = FontWeight.Bold,
                            color = VertEnergie,
                            modifier = Modifier.weight(1f)
                        )
                        Pastille(
                            texte = if (montreCalculsMoteur) "▴ Fermer" else "▾ Voir",
                            couleur = if (montreCalculsMoteur) VertEnergie else TexteDoux
                        )
                    }
                    AnimatedVisibility(visible = montreCalculsMoteur) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("• Double progression : quand tu valides le haut de la fourchette sur toutes tes séries, la charge monte (+2,5 kg haut / +5 kg bas, plafonnée à +10 %).", fontSize = 13.sp, color = TexteDoux)
                            Text("• Autorégulation : ton ressenti de fin d'exercice ajuste la séance suivante (-5 % et -1 série si trop dur).", fontSize = 13.sp, color = TexteDoux)
                            Text("• Périodisation : cycles de 4 semaines (semaine 4 en décharge) et rotation des isolations toutes les 5 semaines.", fontSize = 13.sp, color = TexteDoux)
                            Text("• Check-in Bio-Mentor : adapte en direct le volume, les charges ou les exercices selon ton énergie, ton temps et une gêne articulaire.", fontSize = 13.sp, color = TexteDoux)
                        }
                    }
                }
            }
        }

        item {
            CarteMonCoach(modifier = Modifier.fillMaxWidth().clickable { montreSecuriteAge = !montreSecuriteAge }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Sécurité par âge, Junior & minuteurs",
                            fontWeight = FontWeight.Bold,
                            color = VertEnergie,
                            modifier = Modifier.weight(1f)
                        )
                        Pastille(
                            texte = if (montreSecuriteAge) "▴ Fermer" else "▾ Voir",
                            couleur = if (montreSecuriteAge) VertEnergie else TexteDoux
                        )
                    }
                    AnimatedVisibility(visible = montreSecuriteAge) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("• Profils isolés : l'âge et le poids d'un profil ne servent jamais à un autre.", fontSize = 13.sp, color = TexteDoux)
                            Text("• Junior (< 14 ans) : aucune barre lourde, charges plafonnées à 10 % du poids corporel, supervision adulte, étoiles et autocollants.", fontSize = 13.sp, color = TexteDoux)
                            Text("• Ado (14-17 ans) : charges prudentes (×0,6) et accent technique.", fontSize = 13.sp, color = TexteDoux)
                            Text("• Adulte : repères par âge (40+, 50+, 60+) sur le volume et les temps de repos.", fontSize = 13.sp, color = TexteDoux)
                        }
                    }
                }
            }
        }

        item {
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Mes limites (à éviter)", fontWeight = FontWeight.Bold, color = VertEnergie)
                    Text("Coche ce qui te gêne : le coach évitera les mouvements concernés et les remplacera, en te disant pourquoi.", fontSize = 12.sp, color = TexteDoux)
                    listOf("dos" to "Dos fragile", "genoux" to "Genoux fragiles", "epaules" to "Épaules fragiles", "poignets" to "Poignets fragiles").forEach { (cle, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = cle in profil.limites, onCheckedChange = { coche ->
                                onLimitesChange(if (coche) profil.limites + cle else profil.limites - cle)
                            })
                            Text(label, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        if (profil.exercicesExclus.isNotEmpty()) {
            item {
                CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Exercices que tu ne veux plus voir", fontWeight = FontWeight.Bold, color = VertEnergie)
                        profil.exercicesExclus.forEach { exoId ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(Bibliotheque.nomOuInconnu(exoId), fontSize = 14.sp, modifier = Modifier.weight(1f))
                                PuceFiltreMonCoach(
                                    texte = "Reproposer",
                                    selectionne = false,
                                    onClick = { onRestaurerExclusion(exoId) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (Autocollants.concerne(profil)) {
            sectionAlbum(profil, autocollants)
        }

        item {
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Apparence", fontWeight = FontWeight.Bold, color = VertEnergie)
                    BarreSegmentee(
                        options = ModeTheme.values().map { it.label },
                        selection = modeTheme.ordinal,
                        onChoisir = { idx -> ModeTheme.values().getOrNull(idx)?.let(onModeThemeChange) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sauvegarde souveraine (JSON)", fontWeight = FontWeight.Bold, color = VertEnergie)
                    Text("Exporte ou restaure tous tes profils, routines et historiques en un fichier local, sans compte ni serveur.", fontSize = 12.5.sp, color = TexteDoux)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BoutonSecondaire(
                            texte = "Exporter",
                            onClick = { exportLauncher.launch("moncoach-sauvegarde.json") },
                            modifier = Modifier.weight(1f),
                            hauteur = 46.dp
                        )
                        BoutonSecondaire(
                            texte = "Importer",
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f),
                            hauteur = 46.dp
                        )
                    }
                    statutSauvegarde?.let {
                        Text(it, color = VertEnergie, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Profils de la famille", fontWeight = FontWeight.Bold, color = TextePrincipal)
                    BoutonPrincipal(
                        texte = if (plusieursProfils) "Changer de profil" else "Gérer les profils",
                        onClick = onChangerProfil,
                        modifier = Modifier.fillMaxWidth(),
                        hauteur = 54.dp
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BoutonSecondaire(
                            texte = "+ Ajouter un profil",
                            onClick = onAjouterProfil,
                            modifier = Modifier.weight(1f),
                            hauteur = 46.dp
                        )
                        BoutonSecondaire(
                            texte = "À propos",
                            onClick = { montreAPropos = !montreAPropos },
                            modifier = Modifier.weight(0.8f),
                            hauteur = 46.dp
                        )
                    }
                }
            }
        }

        if (montreAPropos) {
            item {
                CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("MonCoach $versionNom", fontWeight = FontWeight.Bold, color = VertEnergie)
                        Text("MonCoach fonctionne 100 % hors-ligne : aucun compte, aucun envoi de données. Chaque profil (parents et enfants) garde ses données séparées, sur l'appareil seulement.", fontSize = 13.sp)
                        Text(
                            "Animations © Gym visual (via ExerciseDB / exercises-dataset) — usage personnel non commercial",
                            fontSize = 13.sp, color = TexteDoux
                        )
                        Text(
                            "GIF animés tirés du dépôt public hasaneyldrm/exercises-dataset (données MIT). Trois animations (hip thrust, face pull, chat-vache) sont des photos réelles début/fin alternées, tirées du dépôt public yuhonas/free-exercise-db (licence libre). Cinq exercices sans source honnête restent en schéma animé, avec un badge « Schéma » — jamais avec l'animation d'un autre mouvement.",
                            fontSize = 12.sp, color = TexteDoux
                        )
                        Text(
                            "Avertissement : MonCoach n'est pas un avis médical. En cas de douleur, de blessure ou de doute, arrête l'exercice et consulte un professionnel de santé. Les enfants s'entraînent toujours sous la supervision d'un adulte.",
                            fontSize = 12.sp, color = OrangeAccent, fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item {
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Zone sensible", fontWeight = FontWeight.Bold, color = OrangeAccent, fontSize = 13.5.sp)
                        if (aMotDePasseParental) {
                            Pastille("Protégé par mot de passe", couleur = VertEnergie)
                        }
                    }
                    if (!aMotDePasseParental) {
                        BoutonSecondaire(
                            texte = "Définir un mot de passe parental",
                            onClick = { dialogueMdpMode = "definir"; statutMdp = null },
                            modifier = Modifier.fillMaxWidth(),
                            hauteur = 44.dp
                        )
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BoutonSecondaire(
                                texte = "Modifier le mot de passe",
                                onClick = { dialogueMdpMode = "modifier"; statutMdp = null },
                                modifier = Modifier.weight(1f),
                                hauteur = 44.dp
                            )
                            BoutonSecondaire(
                                texte = "Retirer",
                                onClick = { dialogueMdpMode = "retirer"; statutMdp = null },
                                modifier = Modifier.weight(0.65f),
                                hauteur = 44.dp,
                                couleurTexte = OrangeAccent
                            )
                        }
                    }
                    statutMdp?.let {
                        Text(it, color = VertEnergie, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }

                    if (!confirmeEffacement) {
                        BoutonSecondaire(
                            texte = "Effacer l'historique de ${profil.nomAffiche()}",
                            onClick = { confirmeEffacement = true; mdpEffacement = ""; errEffacement = null },
                            modifier = Modifier.fillMaxWidth(),
                            hauteur = 46.dp,
                            couleurTexte = OrangeAccent
                        )
                    } else {
                        Text(
                            "Cette action supprimera uniquement les séances enregistrées de ${profil.nomAffiche()}.",
                            color = TexteDoux,
                            fontSize = 12.5.sp
                        )
                        if (aMotDePasseParental) {
                            OutlinedTextField(
                                value = mdpEffacement,
                                onValueChange = { mdpEffacement = it.take(32); errEffacement = null },
                                label = { Text("Mot de passe parental requis") },
                                singleLine = true,
                                isError = errEffacement != null,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth()
                            )
                            errEffacement?.let {
                                Text(it, color = OrangeAccent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Text(
                                "Astuce : définis un mot de passe parental ci-dessus pour empêcher un enfant d'effacer son historique.",
                                color = TexteTertiaire,
                                fontSize = 12.sp
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BoutonSecondaire(
                                texte = "Confirmer",
                                onClick = {
                                    if (onEffacerHistoriqueProtege(if (aMotDePasseParental) mdpEffacement else null)) {
                                        confirmeEffacement = false
                                        mdpEffacement = ""
                                        errEffacement = null
                                    } else {
                                        errEffacement = "Mot de passe incorrect."
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                hauteur = 46.dp,
                                couleurTexte = OrangeAccent
                            )
                            BoutonSecondaire(
                                texte = "Annuler",
                                onClick = { confirmeEffacement = false; mdpEffacement = ""; errEffacement = null },
                                modifier = Modifier.weight(1f),
                                hauteur = 46.dp
                            )
                        }
                    }
                }
            }
        }
    }
}
