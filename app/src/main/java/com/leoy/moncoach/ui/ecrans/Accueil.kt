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
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.AccessoireGardien
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.BossTribu
import com.leoy.moncoach.data.CheckInJour
import com.leoy.moncoach.data.Compagnons
import com.leoy.moncoach.data.Conseils
import com.leoy.moncoach.data.Dates
import com.leoy.moncoach.data.DefiFinisherGroupe
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Gamification
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.ModeSeance
import com.leoy.moncoach.data.Moteur
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.RoutineFavorite
import com.leoy.moncoach.data.SeanceEnCours
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.Stats
import com.leoy.moncoach.data.Tribu
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
@ReadOnlyComposable
internal fun pastilleAjustement(explication: String): Pair<String, Color> {
    if (explication.startsWith("Contrat Prévention", ignoreCase = true)) return "Prévention" to VertEnergie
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
        .replace(Regex("""^Contrat Prévention\s*:\s*""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""^[+\-−][0-9]+(?:[.,][0-9]+)?\s*(?:kg|%|s|rep)\s*:\s*""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""^Une série de moins\s*:\s*""", RegexOption.IGNORE_CASE), "")
        .trim()
        .replaceFirstChar { it.lowercase() }
}

internal fun jourEpoch(millis: Long): Long = Dates.jourEpochLocal(millis)

@Composable
fun BasculeurMode(mode: ModeSeance, onChange: (ModeSeance) -> Unit) {
    Column {
        Text("Lieu d'entraînement aujourd'hui", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        BarreSegmentee(
            options = listOf(ModeSeance.SALLE.label, ModeSeance.SANS_MATERIEL.label),
            selection = if (mode == ModeSeance.SALLE) 0 else 1,
            onChoisir = { onChange(if (it == 0) ModeSeance.SALLE else ModeSeance.SANS_MATERIEL) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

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
                    val palette = MonCoachPalette
                    Canvas(Modifier.size(38.dp)) {
                        drawCircle(
                            color = palette.texteTertiaire,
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
    enCours: SeanceEnCours? = null,
    jourEnCours: JourProgramme? = null,
    onReprendre: () -> Unit = {},
    onAbandonnerEnCours: () -> Unit = {},
    checkIn: CheckInJour = CheckInJour(),
    onCheckInChange: (CheckInJour) -> Unit = {},
    onOuvrirSeanceLibre: () -> Unit = {},
    onDemarrerDuo: (Profil) -> Unit = {},
    onDemarrerGroupe: (List<Profil>) -> Unit = { partenaires ->
        partenaires.firstOrNull()?.let { onDemarrerDuo(it) }
    },
    // v7.0 / v7.1 : Routines favorites, Contrat Prévention 1-Tap & Finisher Synchro Duo/Trio
    routinesFavorites: List<RoutineFavorite> = emptyList(),
    intentionPreventionId: String? = null,
    groupeFinisher: DefiFinisherGroupe? = null,
    onValiderFinisherGroupe: () -> Unit = {},
    onFermerFinisherGroupe: () -> Unit = {},
    // v8.0 : Gardien Évolutif & Couronne Tribu
    familleHistoriques: List<Pair<Profil, List<SeanceFaite>>> = emptyList(),
    bonusCoopSemaine: Int = 0,
    onOuvrirSanctuaire: () -> Unit = {},
    etoilesBonus: Int = 0,
    accessoireGardien: AccessoireGardien = AccessoireGardien.AUCUN
) {
    var montreSheetBio by remember { mutableStateOf(false) }
    var montreChoixDuo by remember { mutableStateOf(false) }
    val indexAujourdhui = Programme.indexJourAujourdhui(profil) ?: Programme.indexJourSuggere(profil, historique)
    val debutSemaineMillis = Dates.debutSemaineLundiMillis()
    val seancesSemaine = historique.count { it.dateMillis >= debutSemaineMillis }
    val lundiEpochSemaine = Dates.jourEpochLocal(debutSemaineMillis)
    val streak = Stats.streakJours(historique)
    val volumeTotal = historique.sumOf { it.volumeKg }
    val modeAdapte = modeJour != profil.modeParDefaut()
    val joursFaits = historique.map { jourEpoch(it.dateMillis) }.toSet()
    val aujourdhuiEpoch = jourEpoch(System.currentTimeMillis())
    val initiales = listOf("L", "M", "M", "J", "V", "S", "D")
    val dateAujourdhui = SimpleDateFormat("EEEE d MMMM", Locale.CANADA_FRENCH)
        .format(Calendar.getInstance().time).replaceFirstChar { it.uppercase() }
    val etatCycle = remember(profil, historique.size) { Mentor.etatCycle(profil, historique) }
    val echauffementVelo = Programme.echauffementVelo(profil, equipementJour)
    val couronneTribu = remember(familleHistoriques, bonusCoopSemaine) {
        familleHistoriques.size >= 2 && (bonusCoopSemaine > 0 || Tribu.queteSemaine(familleHistoriques, bonusCoopSemaine = bonusCoopSemaine).fraction >= 1f)
    }
    val etatCompagnon = remember(profil, historique.size, couronneTribu) {
        Compagnons.calculer(profil, historique, couronneTribu)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = Espacements.Moyen),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(Modifier.height(2.dp)) }
        // ---------- En-tête : zéro doublon d'avatar en multi-profils ----------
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
                        }
                        if (profils.size <= 1) {
                            Spacer(Modifier.width(10.dp))
                            AvatarProfil(profil, taille = 52.dp)
                        }
                    }
                    if (profils.size > 1) {
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(profils, key = { it.id }) { autre ->
                                val estActif = autre.id == profil.id
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (estActif) VertEnergie.copy(alpha = 0.14f) else Surface)
                                        .border(
                                            if (estActif) 1.5.dp else 1.dp,
                                            if (estActif) AccentAplat else BordureFine,
                                            CircleShape
                                        )
                                        .clickable { onChoisirProfil(autre) }
                                        .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    AvatarProfil(autre, taille = 34.dp)
                                    Text(
                                        autre.nomAffiche(),
                                        fontSize = 12.5.sp,
                                        fontWeight = if (estActif) FontWeight.Bold else FontWeight.Medium,
                                        color = if (estActif) VertEnergie else TexteDoux
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---------- Carte Compagnon Évolutif v8.0 ----------
        item {
            EntreeCascade(1) {
                val colEspece = Color(etatCompagnon.espece.couleurHex)
                CarteMonCoach(modifier = Modifier.fillMaxWidth().clickable { onOuvrirSanctuaire() }) {
                    Row(
                        Modifier.padding(12.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PortraitCompagnon(etat = etatCompagnon, taille = 74.dp, accessoire = accessoireGardien)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    etatCompagnon.stade.nom,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.5.sp,
                                    color = TextePrincipal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Pastille(
                                    texte = "Stade ${etatCompagnon.stade.niveau}/5",
                                    couleur = colEspece
                                )
                            }
                            Text(
                                Compagnons.messageEncouragement(etatCompagnon, profil),
                                color = TexteDoux,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                Modifier.fillMaxWidth().height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Surface2)
                            ) {
                                Box(
                                    Modifier.fillMaxWidth(etatCompagnon.progressionVersSuivant.coerceAtLeast(0.06f))
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colEspece)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------- Carte Semaine + Boussole de Mésocycle 4 semaines ----------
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
                        Spacer(Modifier.height(10.dp))
                        // Boussole de Cycle 4 semaines (v7.0)
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Surface2)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                for (s in 0..3) {
                                    val c = when {
                                        s == etatCycle.semaineIndex && etatCycle.enDecharge -> OrangeAccent
                                        s <= etatCycle.semaineIndex -> AccentAplat
                                        else -> Separateur
                                    }
                                    Box(Modifier.width(12.dp).height(5.dp).clip(CircleShape).background(c))
                                }
                            }
                            Text(
                                etatCycle.phaseCourt,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (etatCycle.enDecharge) OrangeAccent else VertEnergie,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (seancesSemaine >= profil.joursParSemaine && profil.joursParSemaine > 0) {
                                Spacer(Modifier.weight(1f))
                                Text("Objectif atteint ✓", color = VertEnergie, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        // ---------- Séance en cours (prioritaire si existante) ----------
        val aSeanceEnPause = enCours != null && jourEnCours != null
        if (enCours != null && jourEnCours != null) {
            item {
                EntreeCascade(2) {
                    CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Séance en pause", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextePrincipal)
                                Pastille("À reprendre", couleur = VertEnergie)
                            }
                            Spacer(Modifier.height(4.dp))
                            val exoNum = minOf(enCours.indexExo + 1, jourEnCours.exercices.size)
                            val nSeries = enCours.logs.size
                            Text(
                                "${enCours.nomJour} · exercice $exoNum sur ${jourEnCours.exercices.size} · $nSeries série${if (nSeries > 1) "s" else ""} faite${if (nSeries > 1) "s" else ""}",
                                color = TexteDoux, fontSize = 13.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                BoutonPrincipal(texte = "Reprendre la séance", onClick = onReprendre, hauteur = 52.dp, modifier = Modifier.weight(1f))
                                BoutonSecondaire(texte = "Abandonner", onClick = onAbandonnerEnCours, hauteur = 52.dp)
                            }
                        }
                    }
                }
            }
        }

        // ---------- GRANDE CARTE Séance du jour (unifiée avec Bio-Mentor & Contrat Prévention) ----------
        if (indexAujourdhui != null && indexAujourdhui < programme.size) {
            val (jourBio, noteBioMentor) = Mentor.adapterSeance(programme[indexAujourdhui], checkIn, profil, equipementJour)
            val jour = Mentor.appliquerIntentionPrevention(jourBio, intentionPreventionId, profil, equipementJour, historique)
            val dureeEstimeeMin = (jour.exercices.sumOf { it.series * (it.reposSec + 40) } / 60).coerceAtLeast(10)
            val totalSeries = jour.exercices.sumOf { it.series }
            val muscles = jour.exercices.map { Bibliotheque.parId(it.exerciceId).groupe.label }.distinct()
            item {
                EntreeCascade(4) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                                .background(AccentAplat)
                                .padding(20.dp)
                        ) {
                            Column {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        if (aSeanceEnPause) "AU PROGRAMME" else "SÉANCE DU JOUR",
                                        color = TexteSurAccent.copy(alpha = 0.8f),
                                        fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.2.sp,
                                        maxLines = 1, softWrap = false
                                    )
                                    Text(
                                        "JOUR ${indexAujourdhui + 1} SUR ${programme.size}",
                                        color = TexteSurAccent.copy(alpha = 0.8f),
                                        fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.2.sp,
                                        maxLines = 1, softWrap = false
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    jour.nom,
                                    fontFamily = PoliceTitres, fontWeight = FontWeight.Bold,
                                    fontSize = 42.sp, lineHeight = 44.sp, color = TexteSurAccent
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    muscles.joinToString(", ") { it.lowercase() }
                                        .replaceFirstChar { it.uppercase() },
                                    color = TexteSurAccent, fontWeight = FontWeight.Medium, fontSize = 15.5.sp
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("$dureeEstimeeMin\u00A0min", color = TexteSurAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, style = StyleTabulaire, maxLines = 1, softWrap = false)
                                        Text("${jour.exercices.size}\u00A0exos", color = TexteSurAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, style = StyleTabulaire, maxLines = 1, softWrap = false)
                                        Text("$totalSeries\u00A0sér.", color = TexteSurAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, style = StyleTabulaire, maxLines = 1, softWrap = false)
                                    }
                                    Box(
                                        Modifier.clip(CircleShape)
                                            .background(TexteSurAccent.copy(alpha = 0.14f))
                                            .clickable { montreSheetBio = true }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            if (checkIn.isNeutre()) "Forme & Durée ⇄" else "Adapté ⇄",
                                            color = TexteSurAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                                            maxLines = 1, softWrap = false
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    Modifier.fillMaxWidth().height(58.dp)
                                        .clip(RoundedCornerShape(17.dp))
                                        .background(if (aSeanceEnPause) TexteSurAccent.copy(alpha = 0.86f) else TexteSurAccent)
                                        .clickable { onDemarrer(jour) }
                                        .padding(horizontal = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = AccentAplat, modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (aSeanceEnPause) "Démarrer une nouvelle séance" else "Démarrer la séance",
                                        color = AccentAplat,
                                        fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 17.sp
                                    )
                                }
                            }
                        }
                        if (noteBioMentor.isNotBlank()) {
                            Box(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(VertEnergie.copy(alpha = 0.12f))
                                    .border(1.dp, VertEnergie.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .clickable { montreSheetBio = true }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(noteBioMentor, color = TextePrincipal, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // ---------- Carte coach : ajustements réels du moteur ----------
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
                            val ajustements = jour.exercices
                                .filter { it.explication.isNotBlank() }
                                .sortedByDescending { it.explication.startsWith("Contrat Prévention") }
                                .take(3)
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
                                            Modifier.width(82.dp).clip(RoundedCornerShape(9.dp))
                                                .background(couleurPastille.copy(alpha = 0.14f))
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                textePastille, color = couleurPastille,
                                                fontWeight = FontWeight.Bold, fontSize = 12.sp,
                                                style = StyleTabulaire, maxLines = 1, softWrap = false
                                            )
                                        }
                                        Text(
                                            "${exoA.nom} : ${nettoyerExplicationPastille(planA.explication)}",
                                            color = TextePrincipal, fontSize = 13.5.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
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

        // ---------- Actions rapides & Routines Favorites ----------
        item {
            EntreeCascade(6) {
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
                            texte = if (profils.size >= 3) "Séance Duo ou Trio en famille (1 téléphone)"
                            else "Séance Duo à 2 (1 téléphone)",
                            onClick = { montreChoixDuo = true },
                            modifier = Modifier.fillMaxWidth(),
                            hauteur = 48.dp
                        )
                    }
                    if (routinesFavorites.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(routinesFavorites, key = { it.id }) { r ->
                                PuceFiltreMonCoach(
                                    texte = "★ ${r.nom} (${r.exerciceIds.size})",
                                    selectionne = false,
                                    onClick = {
                                        val exos = r.exerciceIds.mapNotNull { Bibliotheque.parIdOuNull(it) }
                                            .filter { !profil.estJunior() || Bibliotheque.juniorSafe(it) }
                                        if (exos.isNotEmpty()) {
                                            val plans = exos.map { exo ->
                                                val base = Programme.planPour(exo, profil)
                                                if (historique.isEmpty()) base else Moteur.appliquer(base, profil, historique)
                                            }
                                            onDemarrer(JourProgramme(r.nom, plans))
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------- Lieu du jour ----------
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
                                Text("Échauffement vélo — ${echauffementVelo.dureeCibleSec?.div(60)}\u00A0min", style = MaterialTheme.typography.titleMedium)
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

        // ---------- Statistiques compactes sans casse de ligne + Série Protégée ----------
        item {
            EntreeCascade(9) {
                val cibleSem = if (profil.estJunior()) minOf(profil.joursParSemaine, 3) else profil.joursParSemaine
                val serieProt = remember(historique, cibleSem) { Stats.serieProtegee(historique, cibleSem) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatCarteV2("Séances", "${historique.size}", VertEnergie, Modifier.weight(1f))
                        if (profil.estJunior()) {
                            StatCarteV2("Étoiles", "${Gamification.etoiles(historique) + etoilesBonus}", OrangeAccent, Modifier.weight(1f))
                            StatCarteV2("Série", "${serieProt.semainesConsecutives}\u00A0sem.", RoseAccent, Modifier.weight(1f))
                        } else {
                            StatCarteV2("Volume", fmtTonnageCompact(volumeTotal), OrangeAccent, Modifier.weight(1f))
                            StatCarteV2("Records", "${Stats.records(historique).size}", RoseAccent, Modifier.weight(1f))
                        }
                    }
                    Text(
                        if (serieProt.semaineValidee) "Série protégée : ${serieProt.semainesConsecutives} sem. d'affilée · objectif semaine atteint (${serieProt.seancesCetteSemaine}/${serieProt.cibleSemaine})"
                        else "Série protégée : ${serieProt.semainesConsecutives} sem. · ${serieProt.seancesCetteSemaine}/${serieProt.cibleSemaine} cette semaine (jours de repos protégés)",
                        color = TexteDoux,
                        fontSize = 12.sp
                    )
                    if (familleHistoriques.size >= 2) {
                        val boss = remember(familleHistoriques, bonusCoopSemaine) {
                            BossTribu.etatSemaine(familleHistoriques, bonusCoopSemaine)
                        }
                        Text(
                            if (boss.vaincu) "Boss de la Tribu : ${boss.nom} vaincu !"
                            else "Boss de la Tribu : ${boss.nom} · ${boss.pvRestants}/${boss.pvMax} PV",
                            color = if (boss.vaincu) VertEnergie else OrangeAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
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
                    noteAdaptation = noteSheet,
                    initialementOuvert = true
                )
            }
        }
    }

    if (montreChoixDuo) {
        val autres = profils.filter { it.id != profil.id }
        var choisisIds by remember(autres) {
            mutableStateOf(autres.take(2).map { it.id }.toSet())
        }
        val partenairesChoisis = autres.filter { it.id in choisisIds }
        val totalGroupe = 1 + partenairesChoisis.size
        val titreMode = when {
            autres.size >= 2 -> "Séance Duo ou Trio en famille"
            else -> "Séance Duo à 2"
        }
        AlertDialog(
            onDismissRequest = { montreChoixDuo = false },
            title = { Text(titreMode, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (autres.size >= 2)
                            "Coche 1 ou 2 membres qui s'entraînent avec ${profil.nomAffiche()} (Duo à 2 ou Trio à 3). Chacun garde son programme, ses charges/étoiles et son chrono."
                        else
                            "Avec qui t'entraînes-tu aujourd'hui ? Chacun garde ses charges, son chrono et ses récompenses.",
                        fontSize = 13.sp,
                        color = TexteDoux
                    )
                    autres.forEach { autre ->
                        val coche = autre.id in choisisIds
                        CarteMonCoach(
                            modifier = Modifier.fillMaxWidth().clickable {
                                choisisIds = when {
                                    coche -> choisisIds - autre.id
                                    choisisIds.size < 2 -> choisisIds + autre.id
                                    else -> choisisIds.drop(1).toSet() + autre.id
                                }
                            },
                            couleur = if (coche) VertEnergie.copy(alpha = 0.14f) else Surface2
                        ) {
                            Row(
                                Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AvatarProfil(autre, taille = 40.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(autre.nomAffiche(), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextePrincipal)
                                    Text("${autre.trancheAge().label} · ${autre.objectif.label}", fontSize = 12.sp, color = TexteDoux)
                                }
                                Box(
                                    Modifier.size(28.dp).clip(CircleShape)
                                        .background(if (coche) AccentAplat else Surface)
                                        .border(1.dp, if (coche) AccentAplat else BordureFine, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        if (coche) "✓" else "+",
                                        color = if (coche) TexteSurAccent else TexteDoux,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = partenairesChoisis.isNotEmpty(),
                    onClick = {
                        if (partenairesChoisis.isNotEmpty()) {
                            montreChoixDuo = false
                            onDemarrerGroupe(partenairesChoisis)
                        }
                    }
                ) {
                    Text(
                        when (partenairesChoisis.size) {
                            0 -> "Choisis 1 ou 2 profils"
                            1 -> "Lancer en Duo ($totalGroupe)"
                            else -> "Lancer en Trio ($totalGroupe)"
                        },
                        fontWeight = FontWeight.Bold,
                        color = if (partenairesChoisis.isNotEmpty()) VertEnergie else TexteTertiaire
                    )
                }
            },
            dismissButton = { TextButton(onClick = { montreChoixDuo = false }) { Text("Annuler") } }
        )
    }

    // ---------- v7.0 / v7.1 : Défi Finisher Coopératif Synchro en fin de séance Duo / Trio ----------
    val finisher = groupeFinisher
    if (finisher != null) {
        val dureeMax = finisher.participants.maxOfOrNull { it.dureeSec } ?: 45
        var lance by remember(finisher) { mutableStateOf(false) }
        var ecoule by remember(finisher) { mutableStateOf(0) }
        LaunchedEffect(lance) {
            if (lance) {
                while (ecoule < dureeMax) {
                    delay(1000)
                    ecoule += 1
                }
            }
        }
        AlertDialog(
            onDismissRequest = onFermerFinisherGroupe,
            title = { Text(finisher.titre, fontWeight = FontWeight.Bold, color = VertEnergie) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(finisher.description, fontSize = 13.sp, color = TexteDoux)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        finisher.participants.forEach { part ->
                            val rest = (part.dureeSec - ecoule).coerceAtLeast(0)
                            CarteMonCoach(modifier = Modifier.weight(1f), couleur = Surface2) {
                                Column(
                                    Modifier.padding(horizontal = 6.dp, vertical = 10.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val histPart = familleHistoriques.firstOrNull { it.first.id == part.profil.id }?.second ?: emptyList()
                                    val etatPart = Compagnons.calculer(part.profil, histPart, couronneTribu = true)
                                    PortraitCompagnon(etat = etatPart, taille = 54.dp, animer = false)
                                    Text(
                                        part.profil.nomAffiche(),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        if (rest == 0 && lance) "Bravo ✓" else "${rest}\u00A0s",
                                        fontFamily = PoliceTitres,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (finisher.participants.size >= 3) 17.sp else 20.sp,
                                        color = if (rest == 0 && lance) VertEnergie else OrangeAccent,
                                        style = StyleTabulaire,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (!lance) {
                    TextButton(onClick = { lance = true }) { Text("Lancer le chrono synchro") }
                } else {
                    TextButton(onClick = onValiderFinisherGroupe) { Text("Valider +${finisher.bonusUnite} Bonus Tribu ✓") }
                }
            },
            dismissButton = {
                TextButton(onClick = onFermerFinisherGroupe) { Text("Plus tard") }
            }
        )
    }
}

@Composable
fun CarteJour(jour: JourProgramme, profil: Profil, onDemarrer: () -> Unit) {
    var deplie by remember { mutableStateOf(false) }
    val dureeMin = (jour.exercices.sumOf { it.series * (it.reposSec + 40) } / 60).coerceAtLeast(10)
    val totalSeries = jour.exercices.sumOf { it.series }

    CarteMonCoach(modifier = Modifier.fillMaxWidth().clickable { onDemarrer() }) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (jour.exercices.isNotEmpty()) {
                    Box(Modifier.size(64.dp)) {
                        GifExercice(Bibliotheque.parId(jour.exercices.first().exerciceId), compact = true)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(jour.nom, style = MaterialTheme.typography.titleMedium, color = TextePrincipal)
                    Text(
                        "${jour.exercices.size}\u00A0exos · $totalSeries\u00A0séries · ~$dureeMin\u00A0min",
                        fontSize = 12.5.sp,
                        color = TexteDoux,
                        style = StyleTabulaire
                    )
                }
                Box(
                    Modifier.clip(CircleShape)
                        .background(AccentAplat)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("Go →", color = TexteSurAccent, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            }

            val affiches = if (deplie) jour.exercices else jour.exercices.take(3)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                affiches.forEach { plan ->
                    val exo = Bibliotheque.parId(plan.exerciceId)
                    val chargeTxt = when {
                        plan.dureeCibleSec != null -> plan.repsLabel
                        plan.chargeSuggereeKg != null -> "${plan.series}×${plan.repsCible} · ${fmtKg(plan.chargeSuggereeKg)}\u00A0kg" +
                            if (profil.estJunior()) " (léger)" else ""
                        else -> "${plan.series}×${plan.repsCible} · ${Conseils.chargeLabel(exo, profil)}"
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "• ${exo.nom}",
                            fontSize = 12.5.sp,
                            color = TextePrincipal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Text(
                            chargeTxt,
                            fontSize = 12.sp,
                            color = TexteDoux,
                            style = StyleTabulaire,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                if (jour.exercices.size > 3) {
                    val restants = jour.exercices.size - 3
                    Text(
                        if (deplie) "▴ Réduire la liste"
                        else "▾ Voir $restants autre${if (restants > 1) "s" else ""} exercice${if (restants > 1) "s" else ""}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = VertEnergie,
                        modifier = Modifier.clickable { deplie = !deplie }.padding(top = 2.dp)
                    )
                }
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
