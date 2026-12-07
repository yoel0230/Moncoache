package com.leoy.moncoach.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.Groupe
import kotlin.math.min

/**
 * ============================================================
 * Composants communs v4.1 — utilisés par TOUS les écrans.
 * CarteMonCoach (20 dp, bordure fine 1 dp, aucun dégradé, aucune
 * ombre lourde), BoutonPrincipal (accent plein, 56-64 dp),
 * BoutonSecondaire, Pastille, Stepper (zones ≥ 48 dp, valeur
 * tabulaire), BarreSegmentee, IconeLigne (trait 2 dp).
 * ============================================================
 */

/** LA carte unique de l'app : surface du thème, rayon 20 dp, bordure fine 1 dp. */
@Composable
fun CarteMonCoach(
    modifier: Modifier = Modifier,
    couleur: Color = Surface,
    rayon: Dp = 20.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .clip(RoundedCornerShape(rayon))
            .background(couleur)
            .border(1.dp, BordureFine, RoundedCornerShape(rayon))
    ) {
        content()
    }
}

/** Alias historique (v2-v4) : même rendu que [CarteMonCoach]. */
@Composable
fun CarteModerne(
    modifier: Modifier = Modifier,
    couleur: Color = Surface,
    content: @Composable () -> Unit
) = CarteMonCoach(modifier = modifier, couleur = couleur, content = content)

/** Bouton principal : aplat accent, texte sombre, hauteur 56-64 dp, rayon 16-18 dp. */
@Composable
fun BoutonPrincipal(
    texte: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hauteur: Dp = 60.dp,
    icone: ImageVector? = null,
    description: String? = null
) {
    Row(
        modifier
            .height(hauteur)
            .clip(RoundedCornerShape(17.dp))
            .background(AccentAplat)
            .clickable { onClick() }
            .semantics { contentDescription = description ?: texte }
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icone != null) {
            Icon(icone, contentDescription = null, tint = TexteSurAccent, modifier = Modifier.size(22.dp))
            Box(Modifier.size(8.dp))
        }
        Text(
            texte, color = TexteSurAccent,
            fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 17.sp,
            textAlign = TextAlign.Center
        )
    }
}

/** Bouton secondaire : fond surface élevée, bordure fine, texte principal. */
@Composable
fun BoutonSecondaire(
    texte: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hauteur: Dp = 52.dp,
    couleurTexte: Color = TextePrincipal
) {
    Box(
        modifier
            .height(hauteur)
            .clip(RoundedCornerShape(16.dp))
            .background(Surface2)
            .border(1.dp, BordureFine, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .semantics { contentDescription = texte }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(texte, color = couleurTexte, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, textAlign = TextAlign.Center)
    }
}

/** Pastille générique (rayon 999 dp) : libellé court, couleur d'accent au choix. */
@Composable
fun Pastille(
    texte: String,
    modifier: Modifier = Modifier,
    couleur: Color = VertEnergie,
    fond: Color = Color.Transparent
) {
    Box(
        modifier
            .clip(CircleShape)
            .background(if (fond == Color.Transparent) couleur.copy(alpha = 0.13f) else fond)
            .border(1.dp, couleur.copy(alpha = 0.55f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(texte, color = couleur, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

/**
 * Stepper − valeur + : zones tactiles de 48 dp, valeur en Space Grotesk
 * tabulaire. [tailleValeur] peut être réduite quand deux steppers se
 * partagent la largeur (Coach : poids + répétitions côte à côte).
 */
@Composable
fun Stepper(
    valeur: String,
    onMoins: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = "",
    tailleValeur: Int = 40
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(
            onClick = onMoins,
            modifier = Modifier.size(48.dp).clip(CircleShape).background(Surface2)
                .border(1.dp, BordureFine, CircleShape)
        ) { Icon(IconeMoins, contentDescription = "Réduire $description", tint = TextePrincipal, modifier = Modifier.size(22.dp)) }
        Text(
            valeur, fontFamily = PoliceTitres, fontWeight = FontWeight.Bold,
            fontSize = tailleValeur.sp, style = StyleTabulaire,
            color = TextePrincipal, textAlign = TextAlign.Center
        )
        IconButton(
            onClick = onPlus,
            modifier = Modifier.size(48.dp).clip(CircleShape).background(Surface2)
                .border(1.dp, BordureFine, CircleShape)
        ) { Icon(Icons.Filled.Add, contentDescription = "Augmenter $description", tint = TextePrincipal, modifier = Modifier.size(22.dp)) }
    }
}

/**
 * Barre segmentée — v4.2 (maquettes) : conteneur arrondi SOMBRE (Surface),
 * segment actif en SURFACE ÉLEVÉE (Surface2) avec texte principal gras ;
 * plus d'aplat accent sur le segment actif.
 */
@Composable
fun BarreSegmentee(
    options: List<String>,
    selection: Int,
    onChoisir: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .border(1.dp, BordureFine, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val choisi = i == selection
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (choisi) Surface2 else Color.Transparent)
                    .clickable { onChoisir(i) }
                    .semantics { contentDescription = label }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    color = if (choisi) TextePrincipal else TexteDoux,
                    maxLines = 1, softWrap = false
                )
            }
        }
    }
}

/**
 * v4.2 — Stepper en CARTE (maquette Séance) : étiquette centrée en
 * secondaire, VALEUR en très grand (≈40 sp tabulaire) centrée, et EN
 * DESSOUS une rangée de deux boutons − / + (fond surface élevée, coins
 * arrondis, ≥ 48 dp). Remplace l'ancien « − valeur + » sur une ligne.
 */
@Composable
fun StepperCarte(
    etiquette: String,
    valeur: String,
    onMoins: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = ""
) {
    CarteMonCoach(modifier = modifier) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(etiquette, color = TexteDoux, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(
                valeur, fontFamily = PoliceTitres, fontWeight = FontWeight.Bold,
                fontSize = 40.sp, style = StyleTabulaire, color = TextePrincipal,
                textAlign = TextAlign.Center, maxLines = 1, softWrap = false
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp))
                        .background(Surface2).border(1.dp, BordureFine, RoundedCornerShape(14.dp))
                        .clickable { onMoins() }
                        .semantics { contentDescription = "Réduire $description" },
                    contentAlignment = Alignment.Center
                ) { Icon(IconeMoins, contentDescription = null, tint = TextePrincipal, modifier = Modifier.size(22.dp)) }
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp))
                        .background(Surface2).border(1.dp, BordureFine, RoundedCornerShape(14.dp))
                        .clickable { onPlus() }
                        .semantics { contentDescription = "Augmenter $description" },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Add, contentDescription = null, tint = TextePrincipal, modifier = Modifier.size(22.dp)) }
            }
        }
    }
}

/** Icône « ligne » : icône vectorielle maison (trait 2 dp), description obligatoire. */
@Composable
fun IconeLigne(icone: ImageVector, description: String, modifier: Modifier = Modifier, couleur: Color = TexteDoux) {
    Icon(icone, contentDescription = description, tint = couleur, modifier = modifier)
}

/** Apparition en cascade légère : fondu + glissement, décalage ~30 ms par rang. */
@Composable
fun EntreeCascade(rang: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        anim.animateTo(1f, animationSpec = tween(durationMillis = 240, delayMillis = rang * 30))
    }
    Box(
        modifier.graphicsLayer {
            alpha = anim.value
            translationY = (1f - anim.value) * 26f
        }
    ) { content() }
}

/** Anneau de progression circulaire avec contenu centré (pourcentage, minuteur…). */
@Composable
fun AnneauProgression(
    fraction: Float,
    modifier: Modifier = Modifier,
    taille: Dp = 120.dp,
    epaisseur: Dp = 11.dp,
    couleur: Color = VertEnergie,
    contenu: @Composable BoxScope.() -> Unit
) {
    Box(modifier.size(taille), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(taille)) {
            val trait = epaisseur.toPx()
            val diametre = min(size.width, size.height) - trait
            val coin = Offset((size.width - diametre) / 2f, (size.height - diametre) / 2f)
            val dim = Size(diametre, diametre)
            drawArc(
                color = Separateur, startAngle = -90f, sweepAngle = 360f,
                useCenter = false, topLeft = coin, size = dim,
                style = Stroke(width = trait, cap = StrokeCap.Round)
            )
            drawArc(
                color = couleur, startAngle = -90f,
                sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                useCenter = false, topLeft = coin, size = dim,
                style = Stroke(width = trait, cap = StrokeCap.Round)
            )
        }
        contenu()
    }
}

/** Pastille colorée identifiant un groupe musculaire. */
@Composable
fun PuceGroupe(groupe: Groupe, modifier: Modifier = Modifier) {
    Pastille(texte = groupe.label, couleur = couleurGroupe(groupe), modifier = modifier)
}

/** Ancien bouton « dégradé » : devenu un alias PLAT de [BoutonPrincipal] (v4.1, plus aucun dégradé). */
@Composable
fun BoutonDegrade(
    texte: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icone: @Composable (() -> Unit)? = null
) {
    BoutonPrincipal(texte = texte, onClick = onClick, modifier = modifier)
}

/**
 * Pastille streak (série de jours) — v3.1.1, restylée v4.1.
 * Hauteur FIXE (34 dp), largeur intrinsèque, texte sur UNE ligne :
 * elle ne peut ni s'étirer ni se replier (bug de la capsule verticale).
 * Orange réservé au streak, comme imposé par la direction v4.1.
 */
@Composable
fun PastilleStreak(streak: Int, modifier: Modifier = Modifier, libelleComplet: Boolean = false) {
    Row(
        modifier
            .height(if (libelleComplet) 36.dp else 34.dp)
            .clip(CircleShape)
            .background(OrangeAccent.copy(alpha = 0.14f))
            .border(1.dp, OrangeAccent.copy(alpha = 0.5f), CircleShape)
            .padding(horizontal = if (libelleComplet) 12.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(IconeFlamme, contentDescription = "Série de jours", tint = OrangeAccent, modifier = Modifier.size(17.dp))
        Text(
            // v4.2 (maquette Accueil) : libellé complet « N jours de suite »
            // dans la carte semaine ; forme courte « N j » ailleurs.
            if (libelleComplet) "$streak jour${if (streak > 1) "s" else ""} de suite" else "$streak j",
            fontWeight = FontWeight.ExtraBold, color = OrangeAccent, fontSize = 14.sp,
            fontFamily = PoliceTitres, style = StyleTabulaire,
            maxLines = 1, softWrap = false
        )
    }
}

/** Carte statistique : très gros chiffre (Space Grotesk) sur 1 ligne auto-ajustée + libellé discret. */
@Composable
fun StatCarteV2(titre: String, valeur: String, couleur: Color = VertEnergie, modifier: Modifier = Modifier) {
    var tailleSp by remember(valeur) {
        mutableStateOf(
            when {
                valeur.length >= 9 -> 19.sp
                valeur.length >= 7 -> 22.sp
                else -> 26.sp
            }
        )
    }
    CarteMonCoach(modifier = modifier.heightIn(min = 74.dp)) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                valeur,
                fontFamily = PoliceTitres,
                fontWeight = FontWeight.Bold,
                fontSize = tailleSp,
                style = StyleTabulaire,
                color = couleur,
                maxLines = 1,
                softWrap = false,
                onTextLayout = { res ->
                    if (res.hasVisualOverflow && tailleSp > 13.sp) {
                        tailleSp = (tailleSp.value - 1.5f).sp
                    }
                }
            )
            Text(titre, color = TexteDoux, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
        }
    }
}

/** v7.0 : Puce de sélection unifiée du Design System MonCoach (zéro violet Material3 par défaut). */
@Composable
fun PuceFiltreMonCoach(
    texte: String,
    selectionne: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icone: ImageVector? = null,
    couleurActive: Color = AccentAplat,
    texteSurActif: Color = TexteSurAccent
) {
    Row(
        modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selectionne) couleurActive else Surface2)
            .border(1.dp, if (selectionne) couleurActive else BordureFine, RoundedCornerShape(11.dp))
            .clickable { onClick() }
            .semantics { contentDescription = texte }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icone != null) {
            Icon(
                icone,
                contentDescription = null,
                tint = if (selectionne) texteSurActif else TexteDoux,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            texte,
            color = if (selectionne) texteSurActif else TextePrincipal,
            fontSize = 12.5.sp,
            fontWeight = if (selectionne) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** v7.0 : Formatage compact d'un tonnage cumulé (évite les casses « 2101 / 5 kg » sur 360 dp). */
internal fun fmtTonnageCompact(kg: Double): String {
    if (kg >= 10_000.0) {
        val tonnes = "%.1f".format(java.util.Locale.FRENCH, kg / 1000.0)
        val propre = if (tonnes.endsWith(",0")) tonnes.dropLast(2) else tonnes
        return "$propre\u00A0t"
    }
    return "${formatMilliers(kg)}\u00A0kg"
}

/** v7.0 : Formatage fidèle des disques olympiques (préserve 1,25 kg au lieu d'arrondir à 1,3). */
internal fun fmtDisqueKg(kg: Double): String {
    val centiemes = kotlin.math.round(kg * 100.0).toInt()
    return when {
        centiemes % 100 == 0 -> "${centiemes / 100}"
        centiemes % 10 == 0 -> "%.1f".format(java.util.Locale.FRENCH, kg)
        else -> "%.2f".format(java.util.Locale.FRENCH, kg)
    }
}

/** État vide soigné : pastille d'icône simple, une phrase, un bouton optionnel. */
@Composable
fun EtatVide(
    titre: String,
    phrase: String,
    modifier: Modifier = Modifier,
    icone: ImageVector = IconeHaltere,
    bouton: String? = null,
    onBouton: (() -> Unit)? = null
) {
    Column(
        modifier.padding(24.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(Surface2)
                .border(1.dp, BordureFine, CircleShape),
            contentAlignment = Alignment.Center
        ) { Icon(icone, contentDescription = null, tint = TexteTertiaire, modifier = Modifier.size(30.dp)) }
        Text(titre, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextePrincipal, textAlign = TextAlign.Center)
        Text(phrase, color = TexteDoux, fontSize = 13.sp, textAlign = TextAlign.Center)
        if (bouton != null && onBouton != null) {
            BoutonPrincipal(texte = bouton, onClick = onBouton)
        }
    }
}
