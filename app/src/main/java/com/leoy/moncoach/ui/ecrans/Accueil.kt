package com.leoy.moncoach.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.CheckInJour
import com.leoy.moncoach.data.Conseils
import com.leoy.moncoach.data.Dates
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Gamification
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.ModeSeance
import com.leoy.moncoach.data.Moteur
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.SeanceEnCours
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.Stats
import com.leoy.moncoach.data.TrancheAge
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * v4.2 — Pastille courte d'un ajustement du moteur, EXTRAITE de son
 * explication réelle (aucun chiffre inventé) : « +2,5 kg » / « +1 rep »
 * en accent ; « −1 série » / « −5 % » / « Baisse » en gris clair (TexteDoux).
 */
internal fun pastilleAjustement(explication: String): Pair<String, Color> {
    val plusKg = Regex("""\+([0-9]+(?:[.,][0-9]+)?)\s*kg""").find(explication)
    if (plusKg != null) return "+${plusKg.groupValues[1]} kg" to VertEnergie
    if (explication.contains("+1 rep")) return "+1 rep" to VertEnergie
    if (explication.contains("série de moins")) return "−1 série" to TexteDoux
    if (explication.contains("-5 %") || explication.contains("−5 %")) return "−5 %" to TexteDoux
    if (explication.contains("baisse", ignoreCase = true)) return "Baisse" to TexteDoux
    if (explication.contains("décharge", ignoreCase = true)) return "Décharge" to TexteDoux
    return "Adapté" to VertEnergie
}

internal fun nettoyerExplicationPastille(explication: String): String {
    return explication
        .replace(Regex("""^[+\-−][0-9]+(?:[.,][0-9]+)?\s*(?:kg|%|s|rep)\s*:\s*""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""^Une série de moins\s*:\s*""", RegexOption.IGNORE_CASE), "")
        .trim()
        .replaceFirstChar { it.lowercase() }
}

internal fun jourEpoch(millis: Long): Long = Dates.jourEpochLocal(millis)

/** Basculeur du mode du jour, restylé v4.1 sur la BarreSegmentee commune. */
@Composable
fun BasculeurMode(mode: ModeSeance, onChange: (ModeSeance) -> Unit) {
    Column {
        Text("Aujourd'hui", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        BarreSegmentee(
            options = listOf(ModeSeance.SALLE.label, ModeSeance.SANS_MATERIEL.label),
            selection = if (mode == ModeSeance.SALLE) 0 else 1,
            onChoisir = { onChange(if (it == 0) ModeSeance.SALLE else ModeSeance.SANS_MATERIEL) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * v4.2 (maquette Accueil) — un jour du bandeau semaine : la LETTRE est
 * AU-DESSUS du disque. fait = disque accent plein + coche sombre ;
 * repos (jour passé sans séance) = disque neutre avec le mot « repos »
 * en petit à l'intérieur ; aujourd'hui = cercle à bordure accent (vide) ;
 * à venir = cercle POINTILLÉ.
 */
@Composable
private fun JourSemaine(initiale: String, fait: Boolean, aujourdhui: Boolean, futur: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            initiale, fontSize = 12.sp,
            color = if (aujourdhui) VertEnergie else TexteTertiaire,
            fontWeight = if (aujourdhui) FontWeight.Bold else FontWeight.Medium
        )
        Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
            when {
                fait -> {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(AccentAplat),
                        contentAlignment = Alignment.Center
                    ) { Icon(IconeCoche, contentDescription = "Séance faite", tint = TexteSurAccent, modifier = Modifier.size(20.dp)) }
                }
                aujourdhui -> {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape)
                            .border(2.dp, AccentAplat, CircleShape)
                    )
                }
                futur -> {
                    Canvas(Modifier.size(38.dp)) {
                        drawCircle(
                            color = TexteTertiaire,
                            style = Stroke(width = 1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f), 0f))
                        )
                    }
                }
                else -> {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(Surface2),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("repos", fontWeight = FontWeight.Medium, fontSize = 10.sp, color = TexteDoux)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranAccueil(
    profil: Profil,
    programme: List<JourProgramme>,
    historique: List<SeanceFaite>,
    profils: List<Profil>,
    modeJour: ModeSeance,
    equipementJour: Equipement,
    onModeChange: (ModeSeance) -> Unit,
    onChoisirProfil: (Profil) -> Unit,
    onDemarrer: (JourProgramme) -> Unit,
    // v4.3 : séance mise en pause / interrompue, à reprendre (valeurs par défaut = rien à reprendre).
    enCours: SeanceEnCours? = null,
    jourEnCours: JourProgramme? = null,
    onReprendre: () -> Unit = {},
    onAbandonnerEnCours: () -> Unit = {},
    // v5.0 / v6.0 : check-in bio-mentor, séance libre, séance duo
    checkIn: CheckInJour = CheckInJour(),
    onCheckInChange: (CheckInJour) -> Unit = {},
    onOuvrirSeanceLibre: () -> Unit = {},
    onDemarrerDuo: (Profil) -> Unit = {}
) {
    var montreSheetBio by remember { mutableStateOf(false) }
    var montreChoixDuo by remember { mutableStateOf(false) }
    // Logique inchangée (v4.0) : repos calendaire + séances manquées →
    // prochaine séance LOGIQUE de la rotation, jamais d'empilement.
    val indexAujourdhui = Programme.indexJourAujourdhui(profil) ?: Programme.indexJourSuggere(profil, historique)
    val debutSemaineMillis = Dates.debutSemaineLundiMillis()
    val seancesSemaine = historique.count { it.dateMillis >= debutSemaineMillis }
    val lundiEpochSemaine = Dates.jourEpochLocal(debutSemaineMillis)
    val fractionSemaine = if (profil.joursParSemaine == 0) 0f else seancesSemaine.toFloat() / profil.joursParSemaine
    val streak = Stats.streakJours(historique)
    val volumeTotal = historique.sumOf { it.volumeKg }
    val modeAdapte = modeJour != profil.modeParDefaut()
    val joursFaits = historique.map { jourEpoch(it.dateMillis) }.toSet()
    val aujourdhuiEpoch = jourEpoch(System.currentTimeMillis())
    val initiales = listOf("L", "M", "M", "J", "V", "S", "D")
    val dateAujourdhui = SimpleDateFormat("EEEE d MMMM", Locale.CANADA_FRENCH)
        .format(Calendar.getInstance().time).replaceFirstChar { it.uppercase() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = Espacements.Moyen),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(Modifier.height(2.dp)) }
        // ---------- En-tête : date, « Salut {prénom} » 30 sp, avatar à droite ----------
        item {
            EntreeCascade(0) {
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(dateAujourdhui, color = TexteTertiaire, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                            Text(
                                "Salut ${profil.nomAffiche()}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextePrincipal
                            )
                            // v4.2.1 (captures vs prototype) : la ligne
                            // secondaire « objectif — niveau — j/sem. » sous
                            // le salut n'existe pas dans le prototype et
                            // poussait la carte héros hors du premier écran —
                            // retirée (infos toujours visibles dans Profil).
                        }
                        Spacer(Modifier.width(10.dp))
                        AvatarProfil(profil, taille = 52.dp)
                    }
                    if (profils.size > 1) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            profils.forEach { autre ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable { onChoisirProfil(autre) }
                                ) {
                                    Box(
                                        Modifier.clip(CircleShape)
                                            .border(
                                                if (autre.id == profil.id) 2.5.dp else 0.dp,
                                                if (autre.id == profil.id) AccentAplat else Color.Transparent,
                                                CircleShape
                                            )
                                    ) { AvatarProfil(autre, taille = 44.dp) }
                                    Text(
                                        autre.nomAffiche(), fontSize = 11.sp,
                                        fontWeight = if (autre.id == profil.id) FontWeight.Bold else FontWeight.Normal,
                                        color = if (autre.id == profil.id) VertEnergie else TexteDoux
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---------- v4.2 : CARTE SEMAINE (maquette) ----------
        // Ligne 1 : « Cette semaine · X sur Y » + pastille streak orange à
        // libellé COMPLET (« N jours de suite »), DANS la carte, en haut à droite.
        // Ligne 2 : les 7 jours (lettre au-dessus du disque).
        item {
            EntreeCascade(1) {
                CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Cette semaine · $seancesSemaine sur ${profil.joursParSemaine}",
                                fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, color = TexteDoux,
                                style = StyleTabulaire
                            )
                            PastilleStreak(streak, libelleComplet = true)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            for (i in 0..6) {
                                val epochJour = lundiEpochSemaine + i
                                JourSemaine(
                                    initiale = initiales[i],
                                    fait = epochJour in joursFaits,
                                    aujourdhui = epochJour == aujourdhuiEpoch,
                                    futur = epochJour > aujourdhuiEpoch
                                )
                            }
                        }
                        if (seancesSemaine >= profil.joursParSemaine && profil.joursParSemaine > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text("Objectif semaine atteint, bravo !", color = VertEnergie, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // ---------- v4.3 : SÉANCE EN COURS à reprendre ----------
        if (enCours != null && jourEnCours != null) {
            item {
                EntreeCascade(2) {
                    CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Séance en cours", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextePrincipal)
                            Spacer(Modifier.height(2.dp))
                            val exoNum = minOf(enCours.indexExo + 1, jourEnCours.exercices.size)
                            val nSeries = enCours.logs.size
                            Text(
                                "${enCours.nomJour} · exercice $exoNum sur ${jourEnCours.exercices.size} · $nSeries série${if (nSeries > 1) "s" else ""} faite${if (nSeries > 1) "s" else ""}",
                                color = TexteDoux, fontSize = 13.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                BoutonPrincipal(texte = "Reprendre", onClick = onReprendre, hauteur = 52.dp, modifier = Modifier.weight(1f))
                                BoutonSecondaire(texte = "Abandonner", onClick = onAbandonnerEnCours)
                            }
                        }
                    }
                }
            }
        }

        // v4.2.1 (captures vs prototype) : le basculeur du jour et la carte
        // « Échauffement vélo » étaient ENTRE la carte semaine et la carte
        // héros — le prototype enchaîne semaine → héros → coach, et les deux
        // blocs repoussaient le bouton « Démarrer » hors du premier écran.
        // Ils sont maintenant APRÈS la carte coach (voir plus bas), toujours
        // accessibles au défilement. La déclaration reste ici.
        val echauffementVelo = Programme.echauffementVelo(profil, equipementJour)

        // ---------- GRANDE CARTE Séance du jour : aplat accent, texte sombre ----------
        if (indexAujourdhui != null && indexAujourdhui < programme.size) {
            val (jour, noteBioMentor) = Mentor.adapterSeance(programme[indexAujourdhui], checkIn, profil, equipementJour)
            val dureeEstimeeMin = (jour.exercices.sumOf { it.series * (it.reposSec + 40) } / 60).coerceAtLeast(10)
            val totalSeries = jour.exercices.sumOf { it.series }
            val muscles = jour.exercices.map { Bibliotheque.parId(it.exerciceId).groupe.label }.distinct()
            item {
                EntreeCascade(4) {
                    Column {
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                                .background(AccentAplat)
                                .padding(20.dp)
                        ) {
                            Column {
                                // v4.2 (maquette) : « SÉANCE DU JOUR » à gauche,
                                // « JOUR X SUR Y » à droite, sur la même ligne.
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        "SÉANCE DU JOUR",
                                        color = TexteSurAccent.copy(alpha = 0.8f),
                                        fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.2.sp
                                    )
                                    Text(
                                        "JOUR ${indexAujourdhui + 1} SUR ${programme.size}",
                                        color = TexteSurAccent.copy(alpha = 0.8f),
                                        fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.2.sp
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    jour.nom,
                                    fontFamily = PoliceTitres, fontWeight = FontWeight.Bold,
                                    fontSize = 44.sp, lineHeight = 44.sp, color = TexteSurAccent
                                )
                                Spacer(Modifier.height(8.dp))
                                // Groupes en une ligne, minuscules après la première lettre (maquette).
                                Text(
                                    muscles.joinToString(", ") { it.lowercase() }
                                        .replaceFirstChar { it.uppercase() },
                                    color = TexteSurAccent, fontWeight = FontWeight.Medium, fontSize = 15.5.sp
                                )
                                Spacer(Modifier.height(10.dp))
                                // « 52 min · 5 exos · 16 séries » + pilule « Forme ⇄ » (0 dp de hauteur en plus)
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Text("$dureeEstimeeMin min", color = TexteSurAccent, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, style = StyleTabulaire)
                                        Text("${jour.exercices.size} exos", color = TexteSurAccent, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, style = StyleTabulaire)
                                        Text("$totalSeries séries", color = TexteSurAccent, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, style = StyleTabulaire)
                                    }
                                    Box(
                                        Modifier.clip(CircleShape)
                                            .background(TexteSurAccent.copy(alpha = 0.14f))
                                            .clickable { montreSheetBio = true }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            if (checkIn.isNeutre()) "Forme ⇄" else "Adapté ⇄",
                                            color = TexteSurAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                // Bouton SOMBRE sur l'aplat accent
                                Row(
                                    Modifier.fillMaxWidth().height(60.dp)
                                        .clip(RoundedCornerShape(17.dp))
                                        .background(TexteSurAccent)
                                        .clickable { onDemarrer(jour) }
                                        .padding(horizontal = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = AccentAplat, modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Démarrer la séance", color = AccentAplat,
                                        fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 17.sp
                                    )
                                }
                            }
                        }
                        // v4.2.1 : le lien « séance express » n'est plus
                        // collé sous la carte héros (absent du prototype) —
                        // il suit la carte coach, plus bas.
                    }
                }
            }
            // ---------- Carte coach (v4.2, maquette) ----------
            // Étincelle + titre accent, puis UNE LIGNE PAR AJUSTEMENT RÉEL du
            // moteur (jusqu'à 3) : pastille courte à gauche (« +2,5 kg » en
            // accent, « −1 série » en gris clair), phrase d'explication à
            // droite. Aucun chiffre inventé : pastille et phrase viennent de
            // l'explication du moteur pour CET exercice.
            item {
                EntreeCascade(5) {
                    CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(IconeEtincelle, contentDescription = null, tint = VertEnergie, modifier = Modifier.size(19.dp))
                                Text(
                                    "Le coach a adapté ta séance",
                                    color = VertEnergie, fontWeight = FontWeight.Bold, fontSize = 15.sp
                                )
                            }
                            val ajustements = jour.exercices.filter { it.explication.isNotBlank() }.take(3)
                            if (ajustements.isEmpty()) {
                                Text(
                                    Moteur.messageCoach(jour, profil, historique),
                                    color = TextePrincipal, fontSize = 14.sp
                                )
                            } else {
                                ajustements.forEach { planA ->
                                    val exoA = Bibliotheque.parId(planA.exerciceId)
                                    val (textePastille, couleurPastille) = pastilleAjustement(planA.explication)
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            Modifier.width(76.dp).clip(RoundedCornerShape(9.dp))
                                                .background(couleurPastille.copy(alpha = 0.14f))
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                textePastille, color = couleurPastille,
                                                fontWeight = FontWeight.Bold, fontSize = 12.5.sp,
                                                style = StyleTabulaire, maxLines = 1, softWrap = false
                                            )
                                        }
                                        Text(
                                            "${exoA.nom} : ${nettoyerExplicationPastille(planA.explication)}",
                                            color = TextePrincipal, fontSize = 14.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // ---------- Check-in Bio-Mentor (v5.0) ----------
            item {
                EntreeCascade(6) {
                    CarteCheckInBioMentor(
                        checkIn = checkIn,
                        onChange = onCheckInChange,
                        noteAdaptation = noteBioMentor
                    )
                }
            }
        } else {
            item {
                EntreeCascade(4) {
                    CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Aujourd'hui, c'est repos", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Récupération active conseillée : 5 min de mobilité douce pour entretenir tes articulations et ton streak.",
                                color = TexteDoux, fontSize = 13.sp
                            )
                            BoutonPrincipal(
                                texte = "Routine Mobilité 5 min",
                                onClick = { onDemarrer(Programme.routineMobilite(profil)) },
                                hauteur = 50.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // ---------- v6.0 : Actions rapides (Séance libre · Mobilité · Séance Duo) ----------
        item {
            EntreeCascade(7) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BoutonSecondaire(
                            texte = "Séance libre",
                            onClick = onOuvrirSeanceLibre,
                            modifier = Modifier.weight(1f),
                            hauteur = 48.dp
                        )
                        if (indexAujourdhui != null) {
                            BoutonSecondaire(
                                texte = "Mobilité 5 min",
                                onClick = { onDemarrer(Programme.routineMobilite(profil)) },
                                modifier = Modifier.weight(1f),
                                hauteur = 48.dp
                            )
                        }
                    }
                    if (profils.size >= 2) {
                        BoutonSecondaire(
                            texte = "Séance Duo à 2 (1 téléphone)",
                            onClick = { montreChoixDuo = true },
                            modifier = Modifier.fillMaxWidth(),
                            hauteur = 48.dp
                        )
                    }
                }
            }
        }

        // ---------- v4.2.1 : blocs déplacés SOUS la carte coach ----------
        // Ordre du premier écran désormais identique au prototype :
        // en-tête → semaine → héros → coach. Le reste suit au défilement.
        val jourHeros = indexAujourdhui?.let { programme.getOrNull(it) }
        if (jourHeros != null) {
            item {
                EntreeCascade(6) {
                    // Lien discret : séance express (était sous la carte héros)
                    TextButton(onClick = { onDemarrer(Programme.versionExpress(jourHeros)) }) {
                        Text("Pas le temps ? Séance express 30 min", color = TexteDoux, fontSize = 13.sp)
                    }
                }
            }
        }
        item {
            EntreeCascade(7) {
                Column {
                    BasculeurMode(modeJour, onModeChange)
                    if (modeAdapte) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Séance d'aujourd'hui adaptée en mode « ${modeJour.label} » — ton programme habituel (${profil.equipement.label}) est conservé.",
                            color = TexteDoux, fontSize = 12.5.sp
                        )
                    }
                    if (profil.estJunior()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Mode Junior : exercices sûrs et charges légères — à faire avec un adulte à côté.",
                            color = OrangeAccent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (modeJour == ModeSeance.SANS_MATERIEL && (profil.veloStationnaire || profil.barreFixe)) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "À la maison, tu gardes : " + listOfNotNull(
                                if (profil.veloStationnaire) "ton vélo stationnaire" else null,
                                if (profil.barreFixe) "ta barre fixe" else null
                            ).joinToString(" et ") + " — leurs exercices restent au programme aujourd'hui.",
                            color = VertEnergie, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        if (echauffementVelo != null) {
            item {
                EntreeCascade(8) {
                    CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IconeLigne(IconeVelo, "Vélo stationnaire", Modifier.size(36.dp), BleuInfo)
                            Column(Modifier.weight(1f)) {
                                Text("Échauffement vélo — ${echauffementVelo.dureeCibleSec?.div(60)} min", style = MaterialTheme.typography.titleMedium)
                                Text("Optionnel : pédale tranquillement avant ta séance, le minuteur s'occupe du reste.", color = TexteDoux, fontSize = 12.5.sp)
                            }
                            BoutonPrincipal(
                                texte = "Go",
                                onClick = { onDemarrer(JourProgramme("Échauffement vélo", listOf(echauffementVelo))) },
                                hauteur = 48.dp
                            )
                        }
                    }
                }
            }
        }

        // ---------- Statistiques ----------
        item {
            EntreeCascade(9) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCarteV2("Séances", "${historique.size}", VertEnergie, Modifier.weight(1f))
                    if (profil.estJunior()) {
                        StatCarteV2("Étoiles", "${Gamification.etoiles(historique)}", OrangeAccent, Modifier.weight(1f))
                    } else {
                        StatCarteV2("Volume", "${"%.0f".format(volumeTotal)} kg", OrangeAccent, Modifier.weight(1f))
                    }
                    StatCarteV2("Records", "${Stats.records(historique).size}", RoseAccent, Modifier.weight(1f))
                }
            }
        }

        item { Text("Programme de la semaine", style = MaterialTheme.typography.titleLarge) }
        items(programme, key = { j -> j.nom + "|" + j.exercices.joinToString(",") { it.exerciceId } }) { jour ->
            CarteJour(jour, profil, onDemarrer = { onDemarrer(jour) })
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    if (montreSheetBio) {
        val noteSheet = if (indexAujourdhui != null && indexAujourdhui < programme.size) {
            Mentor.adapterSeance(programme[indexAujourdhui], checkIn, profil, equipementJour).second
        } else ""
        ModalBottomSheet(
            onDismissRequest = { montreSheetBio = false },
            containerColor = Surface
        ) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                CarteCheckInBioMentor(
                    checkIn = checkIn,
                    onChange = onCheckInChange,
                    noteAdaptation = noteSheet
                )
            }
        }
    }

    if (montreChoixDuo) {
        val autres = profils.filter { it.id != profil.id }
        AlertDialog(
            onDismissRequest = { montreChoixDuo = false },
            title = { Text("Séance Duo à 2") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Avec qui t'entraînes-tu aujourd'hui ? Chacun garde ses charges, son chrono et ses récompenses.", fontSize = 13.sp, color = TexteDoux)
                    autres.forEach { autre ->
                        CarteMonCoach(
                            modifier = Modifier.fillMaxWidth().clickable {
                                montreChoixDuo = false
                                onDemarrerDuo(autre)
                            },
                            couleur = Surface2
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AvatarProfil(autre, taille = 40.dp)
                                Column {
                                    Text(autre.nomAffiche(), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextePrincipal)
                                    Text("${autre.trancheAge().label} · ${autre.objectif.label}", fontSize = 12.sp, color = TexteDoux)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { montreChoixDuo = false }) { Text("Annuler") } }
        )
    }
}

@Composable
fun CarteJour(jour: JourProgramme, profil: Profil, onDemarrer: () -> Unit) {
    CarteMonCoach(modifier = Modifier.fillMaxWidth().clickable { onDemarrer() }) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (jour.exercices.isNotEmpty()) {
                Box(Modifier.width(84.dp)) {
                    GifExercice(Bibliotheque.parId(jour.exercices.first().exerciceId), compact = true)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(jour.nom, style = MaterialTheme.typography.titleMedium)
                jour.exercices.forEach { plan ->
                    val exo = Bibliotheque.parId(plan.exerciceId)
                    val chargeTxt = when {
                        plan.dureeCibleSec != null -> "Durée"
                        plan.chargeSuggereeKg != null -> "${fmtKg(plan.chargeSuggereeKg)} kg" + if (profil.estJunior()) " (léger)" else ""
                        else -> Conseils.chargeLabel(exo, profil)
                    }
                    Text("${exo.nom} — ${plan.series} × ${plan.repsLabel} — $chargeTxt", fontSize = 12.5.sp, color = TexteDoux)
                }
                Spacer(Modifier.height(4.dp))
                Text("Touche pour démarrer", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = VertEnergie)
            }
        }
    }
}

@Composable
fun EcranChoisirSeance(programme: List<JourProgramme>, profil: Profil, onChoisir: (JourProgramme) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = Espacements.Moyen),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }
        item {
            Text("Choisir une séance", style = MaterialTheme.typography.headlineLarge)
            Text("Sélectionne un jour de ton programme pour lancer le coach guidé.", color = TexteDoux, fontSize = 13.sp)
        }
        items(programme, key = { j -> j.nom + "|" + j.exercices.joinToString(",") { it.exerciceId } }) { jour ->
            CarteJour(jour, profil, onDemarrer = { onChoisir(jour) })
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}
