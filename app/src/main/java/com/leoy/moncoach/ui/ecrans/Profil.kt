package com.leoy.moncoach.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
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
import com.leoy.moncoach.data.StyleMentor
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
fun EcranProfil(
    profil: Profil,
    historique: List<SeanceFaite>,
    autocollants: Map<String, Autocollant>,
    plusieursProfils: Boolean,
    onModifier: () -> Unit,
    onChangerProfil: () -> Unit,
    onAjouterProfil: () -> Unit,
    onEffacerHistorique: () -> Unit,
    // v4.0 : limites déclarées et restauration d'exclusions
    onLimitesChange: (Set<String>) -> Unit = {},
    onRestaurerExclusion: (String) -> Unit = {},
    // v5.0 : personnalité du Coach-Mentor
    onStyleMentorChange: (StyleMentor) -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val versionNom = remember(context) {
        try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "5.0.0"
        } catch (_: Exception) { "5.0.0" }
    }
    var confirmeEffacement by remember { mutableStateOf(false) }
    var montreAPropos by remember { mutableStateOf(false) }
    var montreCalculsMoteur by remember { mutableStateOf(false) }
    var montreSecuriteAge by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Profil et réglages", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AvatarProfil(profil, taille = 64.dp)
                Column {
                    Text(profil.nomAffiche(), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                    Text(
                        "${profil.age?.toString() ?: "—"} ans — ${profil.trancheAge().label}",
                        color = TexteDoux, fontSize = 14.sp
                    )
                    if (profil.estJunior()) {
                        Text(
                            "★ ${Gamification.etoiles(historique)} étoiles — niveau ${Gamification.niveauJunior(Gamification.etoiles(historique))}",
                            color = OrangeAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp
                        )
                    }
                }
            }
        }
        item {
            CarteModerne(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Objectif : ${profil.objectif.label}")
                    Text("Niveau : ${profil.niveau.label}")
                    Text("Lieu habituel : ${profil.equipement.label}")
                    Text(
                        "Équipements à la maison : " + listOfNotNull(
                            if (profil.veloStationnaire) "vélo stationnaire" else null,
                            if (profil.barreFixe) "barre fixe" else null
                        ).joinToString(", ").ifBlank { "aucun" } +
                            if (profil.equipement == Equipement.SALLE) " (vélo et barre fixe inclus à la salle)" else ""
                    )
                    Text("Fréquence : ${profil.joursParSemaine} jours par semaine")
                    Text("Âge : ${profil.age?.toString() ?: "—"} ans")
                    Text("Poids corporel : ${profil.poidsKg?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "—"} kg")
                }
            }
        }
        item {
            CarteModerne(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Personnalité du Coach-Mentor", fontWeight = FontWeight.Bold, color = VertEnergie)
                    if (profil.estJunior()) {
                        Text(
                            "Mode Junior actif : Capitaine Explorateur veille automatiquement sur tes séances (technique d'abord, encouragements ludiques).",
                            color = TexteDoux, fontSize = 13.sp
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(StyleMentor.values().toList()) { s ->
                                FilterChip(
                                    selected = profil.styleMentor == s,
                                    onClick = { onStyleMentorChange(s) },
                                    label = { Text(s.label) }
                                )
                            }
                        }
                        Text(profil.styleMentor.description, color = TexteDoux, fontSize = 13.sp)
                    }
                }
            }
        }
        item {
            CarteModerne(modifier = Modifier.fillMaxWidth().clickable { montreCalculsMoteur = !montreCalculsMoteur }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Comment le moteur calcule tes séances", fontWeight = FontWeight.Bold, color = VertEnergie)
                        Text(if (montreCalculsMoteur) "Masquer" else "Voir", color = TexteDoux, fontSize = 12.5.sp)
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
            CarteModerne(modifier = Modifier.fillMaxWidth().clickable { montreSecuriteAge = !montreSecuriteAge }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Sécurité par âge, Junior & minuteurs", fontWeight = FontWeight.Bold, color = VertEnergie)
                        Text(if (montreSecuriteAge) "Masquer" else "Voir", color = TexteDoux, fontSize = 12.5.sp)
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
        // v4.0 : limites / blessures déclarées
        item {
            CarteModerne(modifier = Modifier.fillMaxWidth()) {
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
        // v4.0 : exercices exclus par l'utilisateur (« Ne plus proposer »), réversibles ici
        if (profil.exercicesExclus.isNotEmpty()) {
            item {
                CarteModerne(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Exercices que tu ne veux plus voir", fontWeight = FontWeight.Bold, color = VertEnergie)
                        profil.exercicesExclus.forEach { exoId ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(Bibliotheque.nomOuInconnu(exoId), fontSize = 14.sp)
                                OutlinedButton(onClick = { onRestaurerExclusion(exoId) }) { Text("Reproposer") }
                            }
                        }
                    }
                }
            }
        }
        // v3.1 : album d'autocollants virtualisé dans le profil des Junior/Ado
        if (Autocollants.concerne(profil)) {
            sectionAlbum(profil, autocollants)
        }
        item {
            BoutonPrincipal(
                texte = if (plusieursProfils) "Changer de profil" else "Voir les profils",
                onClick = onChangerProfil, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            BoutonSecondaire(texte = "Ajouter un profil", onClick = onAjouterProfil, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            BoutonSecondaire(texte = "Modifier ce profil", onClick = onModifier, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            if (!confirmeEffacement) {
                BoutonSecondaire(
                    texte = "Effacer l'historique de CE profil",
                    onClick = { confirmeEffacement = true }, modifier = Modifier.fillMaxWidth(),
                    couleurTexte = OrangeAccent
                )
            } else {
                Button(onClick = { onEffacerHistorique(); confirmeEffacement = false }, modifier = Modifier.fillMaxWidth()) {
                    Text("Confirmer l'effacement")
                }
                OutlinedButton(onClick = { confirmeEffacement = false }, modifier = Modifier.fillMaxWidth()) { Text("Annuler") }
            }
            Spacer(Modifier.height(8.dp))
            BoutonSecondaire(texte = "À propos", onClick = { montreAPropos = !montreAPropos }, modifier = Modifier.fillMaxWidth())
            if (montreAPropos) {
                Spacer(Modifier.height(8.dp))
                CarteModerne(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
    }
}
