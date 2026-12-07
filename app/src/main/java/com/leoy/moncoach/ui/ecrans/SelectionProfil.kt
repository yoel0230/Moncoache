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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.TrancheAge

/** Palette d'avatars sombre (néon sur disque sombre) et clair (teintes foncées WCAG >= 4,5:1). */
val CouleursAvatar: List<Color> = listOf(
    Color(0xFF69F0AE), // vert énergie
    Color(0xFFFFAB40), // orange
    Color(0xFFFF6B9D), // rose
    Color(0xFF4FC3F7), // bleu
    Color(0xFFB388FF), // violet
    Color(0xFFFFD54F)  // jaune
)

val CouleursAvatarClair: List<Color> = listOf(
    Color(0xFF0E7A5F), // vert forêt
    Color(0xFFC2510A), // orange brûlé
    Color(0xFFC2274B), // framboise
    Color(0xFF0369A1), // bleu océan
    Color(0xFF6D4FC2), // violet profond
    Color(0xFF9A6700)  // or foncé
)

fun couleurAvatar(index: Int, sombre: Boolean = true): Color {
    val liste = if (sombre) CouleursAvatar else CouleursAvatarClair
    return liste.getOrElse(index) { liste[0] }
}

/** Icônes d'avatar au choix ; null = initiale du prénom (index 0). */
fun iconeAvatar(index: Int): ImageVector? = when (index) {
    1 -> Icons.Filled.Person
    2 -> IconeHaltere
    3 -> IconeFlamme
    4 -> IconeGraphique
    5 -> IconeHorloge
    else -> null
}

/** Avatar rond coloré : icône choisie, sinon initiale du prénom. */
@Composable
fun AvatarProfil(profil: Profil, taille: Dp = 54.dp, modifier: Modifier = Modifier) {
    val palette = MonCoachPalette
    val couleur = couleurAvatar(profil.couleurIndex, palette.sombre)
    val icone = iconeAvatar(profil.iconeIndex)
    // Disque cerclé de la couleur du profil, contraste adapté au thème actif.
    Box(
        modifier.size(taille).clip(CircleShape).background(palette.surface2)
            .border(2.dp, couleur, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (icone != null) {
            Icon(icone, contentDescription = profil.nomAffiche(), tint = couleur, modifier = Modifier.size(taille * 0.58f))
        } else {
            Text(
                profil.nomAffiche().firstOrNull()?.uppercase() ?: "?",
                fontWeight = FontWeight.ExtraBold,
                fontSize = (taille.value * 0.42f).sp,
                color = couleur
            )
        }
    }
}

/**
 * Écran « Qui s'entraîne aujourd'hui ? » — affiché au lancement quand il y a
 * plusieurs profils, et accessible en tout temps (Accueil / Profil).
 * Mode « Gérer » : modifier ou supprimer (confirmation en 2 étapes,
 * suppression du dernier profil impossible).
 */
@Composable
fun EcranSelectionProfils(
    profils: List<Profil>,
    onChoisir: (Profil) -> Unit,
    onAjouter: () -> Unit,
    onModifier: (Profil) -> Unit,
    onSupprimer: (Profil) -> Unit,
    onRetour: (() -> Unit)? = null
) {
    BackHandler(enabled = onRetour != null) { onRetour?.invoke() }
    var gestion by remember { mutableStateOf(false) }
    var aConfirmerSuppression by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Fond).systemBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Qui s'entraîne aujourd'hui ?", style = MaterialTheme.typography.headlineLarge, color = TextePrincipal)
            Text("Chaque profil a son programme, ses séries et ses progrès — rien ne se mélange.", color = TexteDoux, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onRetour != null) {
                    PuceFiltreMonCoach(texte = "← Retour", selectionne = false, onClick = onRetour)
                }
                PuceFiltreMonCoach(
                    texte = if (gestion) "Terminé" else "Gérer les profils",
                    selectionne = gestion,
                    onClick = { gestion = !gestion; aConfirmerSuppression = null }
                )
            }
        }
        items(profils, key = { it.id }) { p ->
            CarteModerne(modifier = Modifier.fillMaxWidth().clickable(enabled = !gestion) { onChoisir(p) }) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AvatarProfil(p, taille = 60.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(p.nomAffiche(), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = TextePrincipal)
                                Pastille(
                                    texte = p.trancheAge().label,
                                    couleur = if (p.trancheAge() == TrancheAge.JUNIOR) OrangeAccent else VertEnergie
                                )
                            }
                            Text(
                                "${p.age?.toString() ?: "—"}\u00A0ans" +
                                    if (p.trancheAge() == TrancheAge.JUNIOR) " · avec un adulte" else "",
                                color = TexteDoux, fontSize = 13.sp
                            )
                            Text(
                                "${p.objectif.label} · ${p.joursParSemaine}\u00A0j/sem. · ${p.equipement.label}",
                                color = TexteDoux, fontSize = 12.sp
                            )
                        }
                    }
                    if (gestion) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BoutonSecondaire(
                                texte = "Modifier",
                                onClick = { onModifier(p) },
                                modifier = Modifier.weight(1f),
                                hauteur = 44.dp
                            )
                            when {
                                profils.size <= 1 -> BoutonSecondaire(
                                    texte = "Dernier profil",
                                    onClick = {},
                                    modifier = Modifier.weight(1f),
                                    hauteur = 44.dp,
                                    couleurTexte = TexteTertiaire
                                )
                                aConfirmerSuppression == p.id -> BoutonSecondaire(
                                    texte = "Confirmer suppression",
                                    onClick = { onSupprimer(p); aConfirmerSuppression = null },
                                    modifier = Modifier.weight(1f),
                                    hauteur = 44.dp,
                                    couleurTexte = OrangeAccent
                                )
                                else -> BoutonSecondaire(
                                    texte = "Supprimer",
                                    onClick = { aConfirmerSuppression = p.id },
                                    modifier = Modifier.weight(1f),
                                    hauteur = 44.dp,
                                    couleurTexte = OrangeAccent
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            BoutonSecondaire(texte = "Ajouter un profil", onClick = onAjouter, modifier = Modifier.fillMaxWidth())
            Text(
                "Astuce : crée un profil pour chaque enfant — son âge active automatiquement le mode Junior (exercices sûrs, charges légères, étoiles à gagner).",
                color = TexteDoux, fontSize = 12.sp
            )
        }
    }
}
