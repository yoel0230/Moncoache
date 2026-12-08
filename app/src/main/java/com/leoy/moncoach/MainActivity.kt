package com.leoy.moncoach

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.MigrationProfil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.Store
import com.leoy.moncoach.data.Tribu
import com.leoy.moncoach.ui.AccentAplat
import com.leoy.moncoach.ui.AvatarProfil
import com.leoy.moncoach.ui.CoachVocal
import com.leoy.moncoach.ui.EcranAccueil
import com.leoy.moncoach.ui.EcranChoisirSeance
import com.leoy.moncoach.ui.EcranCoach
import com.leoy.moncoach.ui.EcranCompletion
import com.leoy.moncoach.ui.EcranExercices
import com.leoy.moncoach.ui.EcranOnboarding
import com.leoy.moncoach.ui.EcranProfil
import com.leoy.moncoach.ui.EcranProgres
import com.leoy.moncoach.ui.EcranSeanceLibre
import com.leoy.moncoach.ui.EcranSelectionProfils
import com.leoy.moncoach.ui.IconeGraphique
import com.leoy.moncoach.ui.IconeGrille
import com.leoy.moncoach.ui.MonCoachPalette
import com.leoy.moncoach.ui.MonCoachTheme
import com.leoy.moncoach.ui.MonCoachViewModel
import com.leoy.moncoach.ui.MonCoachViewModelFactory
import com.leoy.moncoach.ui.OngletApp
import com.leoy.moncoach.ui.TexteSurAccent

private fun iconePour(onglet: OngletApp): ImageVector = when (onglet) {
    OngletApp.ACCUEIL -> Icons.Filled.Home
    OngletApp.SEANCE -> Icons.Filled.PlayArrow
    OngletApp.EXERCICES -> IconeGrille
    OngletApp.PROGRES -> IconeGraphique
    OngletApp.PROFIL -> Icons.Filled.Person
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(this)
        setContent {
            val vm: MonCoachViewModel = viewModel(factory = MonCoachViewModelFactory(store))
            val ui by vm.ui.collectAsState()
            MonCoachTheme(modeTheme = ui.modeTheme) {
                val palette = MonCoachPalette
                val actif = ui.actif
                val edition = ui.enEdition
                val groupe = ui.seanceGroupe
                val haptiqueGroupe = LocalHapticFeedback.current
                val membresPrets = remember(groupe) { mutableStateMapOf<String, Boolean>() }
                val contextApp = LocalContext.current
                val vocalPartage = remember(ui.coachVocal) {
                    if (ui.coachVocal) CoachVocal(contextApp) else null
                }
                DisposableEffect(vocalPartage) {
                    onDispose { vocalPartage?.fermer() }
                }

                // v7.1 / v8.1 : Minuteurs de repos en arrière-plan + alerte haptique & badge « Prêt ! » en Duo/Trio
                LaunchedEffect(groupe) {
                    if (groupe != null) {
                        while (true) {
                            delay(1000)
                            groupe.etats.forEachIndexed { idx, et ->
                                val membreId = groupe.participants[idx].id
                                if (idx != groupe.indexActif) {
                                    et.reposRestant?.let { r ->
                                        if (r <= 1) {
                                            et.reposRestant = null
                                            membresPrets[membreId] = true
                                            haptiqueGroupe.performHapticFeedback(HapticFeedbackType.LongPress)
                                        } else {
                                            et.reposRestant = r - 1
                                        }
                                    }
                                } else if (et.reposRestant != null) {
                                    membresPrets[membreId] = false
                                }
                            }
                        }
                    }
                }

                when {
                    ui.enCreation || ui.profils.isEmpty() -> EcranOnboarding(
                        initial = null,
                        onValider = { vm.creerProfil(it) },
                        onAnnuler = if (ui.profils.isEmpty()) null else ({ vm.ouvrirCreation(false) })
                    )
                    edition != null -> EcranOnboarding(
                        initial = edition,
                        onValider = { vm.modifierProfil(it) },
                        onAnnuler = { vm.ouvrirEdition(null) }
                    )
                    actif != null && MigrationProfil.doitCompleter(actif) && (ui.profils.size == 1 || ui.selectionFaite) ->
                        EcranCompletion(
                            profil = actif,
                            onValider = { age, poids -> vm.completerProfilHeritage(actif, age, poids) }
                        )
                    ui.montreSelection || (ui.profils.size > 1 && !ui.selectionFaite) -> EcranSelectionProfils(
                        profils = ui.profils,
                        onChoisir = { vm.choisirProfil(it) },
                        onAjouter = { vm.ouvrirCreation(true) },
                        onModifier = { vm.ouvrirEdition(it) },
                        onSupprimer = { vm.supprimerProfil(it) },
                        onRetour = if (ui.selectionFaite && actif != null) ({ vm.ouvrirSelectionProfils(false) }) else null
                    )
                    actif == null -> EcranOnboarding(
                        initial = null,
                        onValider = { vm.creerProfil(it) },
                        onAnnuler = null
                    )
                    ui.montreSeanceLibre -> EcranSeanceLibre(
                        profil = actif,
                        equipementJour = actif.equipementPour(ui.modeJour),
                        historique = ui.historique,
                        onLancer = { jour ->
                            vm.ouvrirSeanceLibre(false)
                            vm.demarrerSeance(jour)
                        },
                        onFermer = { vm.ouvrirSeanceLibre(false) },
                        routinesFavorites = ui.routinesFavorites,
                        onSauverRoutine = { nom, ids -> vm.ajouterRoutineFavorite(nom, ids) },
                        onSupprimerRoutine = { id -> vm.supprimerRoutineFavorite(id) }
                    )
                    else -> {
                        val p = actif
                        val equipEffectif = p.equipementPour(ui.modeJour)
                        val programme = remember(p, equipEffectif, ui.historique) {
                            Programme.generer(p, equipEffectif, ui.historique)
                        }
                        val jourEnCours = ui.enCours?.let { snap ->
                            val base = Programme.jourParNom(programme, snap.nomJour, p)
                            when {
                                base != null && snap.plansIds.size > base.exercices.size -> {
                                    val ajouts = snap.plansIds.drop(base.exercices.size).mapNotNull { id ->
                                        com.leoy.moncoach.data.Bibliotheque.parIdOuNull(id)?.let { ex -> Programme.planPour(ex, p) }
                                    }
                                    base.copy(exercices = base.exercices + ajouts)
                                }
                                base != null -> base
                                snap.plansIds.isNotEmpty() -> com.leoy.moncoach.data.JourProgramme(
                                    snap.nomJour,
                                    snap.plansIds.mapNotNull { id ->
                                        com.leoy.moncoach.data.Bibliotheque.parIdOuNull(id)?.let { ex -> Programme.planPour(ex, p) }
                                    }
                                )
                                else -> null
                            }
                        }
                        val enSeancePleine = ui.seance != null || groupe != null

                        Scaffold(
                            containerColor = palette.fond,
                            bottomBar = {
                                Box(
                                    Modifier.fillMaxWidth()
                                        .background(if (!enSeancePleine) palette.surface else palette.fond)
                                        .navigationBarsPadding()
                                ) {
                                    if (!enSeancePleine) {
                                        NavigationBar(
                                            containerColor = palette.surface,
                                            windowInsets = WindowInsets(0, 0, 0, 0),
                                            modifier = Modifier.height(76.dp)
                                        ) {
                                            OngletApp.values().filter { it != OngletApp.SEANCE }.forEach { o ->
                                                NavigationBarItem(
                                                    selected = ui.onglet == o,
                                                    onClick = { vm.choisirOnglet(o) },
                                                    icon = { Icon(iconePour(o), contentDescription = o.label) },
                                                    label = { Text(o.label, fontSize = 10.sp) },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = palette.vertEnergie,
                                                        selectedTextColor = palette.vertEnergie,
                                                        indicatorColor = Color.Transparent,
                                                        unselectedIconColor = palette.texteDoux,
                                                        unselectedTextColor = palette.texteDoux
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        ) { padding ->
                            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                                Column(Modifier.fillMaxWidth().widthIn(max = 560.dp).fillMaxHeight()) {
                                    AnimatedContent(
                                        targetState = ui.onglet,
                                        label = "transitionOnglet",
                                        transitionSpec = {
                                            (fadeIn(tween(220)) +
                                                slideInHorizontally(tween(220)) { it / 14 }) togetherWith
                                                fadeOut(tween(180))
                                        }
                                    ) { ongletActuel ->
                                        when (ongletActuel) {
                                            OngletApp.ACCUEIL -> EcranAccueil(
                                                profil = p,
                                                programme = programme,
                                                historique = ui.historique,
                                                profils = ui.profils,
                                                modeJour = ui.modeJour,
                                                equipementJour = equipEffectif,
                                                onModeChange = { vm.changerModeJour(it) },
                                                onChoisirProfil = { vm.choisirProfil(it) },
                                                onDemarrer = { vm.demarrerSeance(it) },
                                                enCours = if (jourEnCours != null) ui.enCours else null,
                                                jourEnCours = jourEnCours,
                                                onReprendre = { vm.reprendreSeance(jourEnCours) },
                                                onAbandonnerEnCours = { vm.abandonnerEnCours() },
                                                checkIn = ui.checkInJour,
                                                onCheckInChange = { vm.majCheckIn(it) },
                                                onOuvrirSeanceLibre = { vm.ouvrirSeanceLibre(true) },
                                                onDemarrerGroupe = { partenaires ->
                                                    val idxA = Programme.indexJourAujourdhui(p) ?: Programme.indexJourSuggere(p, ui.historique) ?: 0
                                                    val jourBaseA = programme.getOrNull(idxA) ?: programme.first()
                                                    var jourA = if (!ui.checkInJour.isNeutre()) {
                                                        Mentor.adapterSeance(jourBaseA, ui.checkInJour, p, equipEffectif).first
                                                    } else jourBaseA
                                                    val prevExo = ui.intentionPreventionId?.let { Bibliotheque.parIdOuNull(it) }
                                                    if (prevExo != null && jourA.exercices.none { it.exerciceId == prevExo.id }) {
                                                        jourA = jourA.copy(exercices = jourA.exercices + Programme.planPour(prevExo, p))
                                                    }
                                                    val membresEtJours = listOf(p to jourA) + partenaires.map { part ->
                                                        val histPart = vm.historiquePour(part.id)
                                                        val equipPart = part.equipementPour(ui.modeJour)
                                                        val progPart = Programme.generer(part, equipPart, histPart)
                                                        val idxPart = Programme.indexJourAujourdhui(part)
                                                            ?: Programme.indexJourSuggere(part, histPart)
                                                            ?: 0
                                                        val jourPart = progPart.getOrNull(idxPart) ?: progPart.first()
                                                        part to jourPart
                                                    }
                                                    vm.demarrerSeanceGroupe(membresEtJours)
                                                },
                                                routinesFavorites = ui.routinesFavorites,
                                                intentionPreventionId = ui.intentionPreventionId,
                                                groupeFinisher = ui.groupeFinisher,
                                                onValiderFinisherGroupe = { vm.validerFinisherGroupe() },
                                                onFermerFinisherGroupe = { vm.fermerFinisherGroupe() },
                                                familleHistoriques = ui.familleHistoriques,
                                                bonusCoopSemaine = ui.bonusCoopSemaine,
                                                onOuvrirSanctuaire = { vm.ouvrirSanctuaireGardiens() },
                                                etoilesBonus = ui.etoilesBonus,
                                                accessoireGardien = ui.accessoireGardien
                                            )
                                            OngletApp.SEANCE -> {
                                                if (groupe != null) {
                                                    val profilCourant = groupe.profilCourant
                                                    val etatCourant = groupe.etatCourant
                                                    val suivantPair = groupe.prochainParticipant()
                                                    val couronneTribuActuelle = remember(ui.familleHistoriques, ui.bonusCoopSemaine) {
                                                        ui.familleHistoriques.size >= 2 && (
                                                            ui.bonusCoopSemaine > 0 ||
                                                                Tribu.queteSemaine(ui.familleHistoriques, bonusCoopSemaine = ui.bonusCoopSemaine).fraction >= 1f
                                                            )
                                                    }
                                                    val estDernierGroupe = groupe.participants.count { !groupe.estTermine(it.id) } <= 1
                                                    androidx.compose.runtime.key(profilCourant.id) {
                                                    EcranCoach(
                                                        etat = etatCourant,
                                                        equipement = profilCourant.equipementPour(ui.modeJour),
                                                        profil = profilCourant,
                                                        historique = vm.historiquePour(profilCourant.id),
                                                        onTerminee = { faite -> vm.terminerSeanceGroupePour(profilCourant.id, faite) },
                                                        onAbandon = { vm.abandonnerSeanceGroupe() },
                                                        onAutocollantsMaj = { vm.majAutocollantsPour(profilCourant.id, it) },
                                                        coachVocalActif = ui.coachVocal,
                                                        onBasculerCoachVocal = { vm.basculerCoachVocal() },
                                                        prochainMembreRelais = suivantPair?.second?.nomAffiche(),
                                                        onPasserRelaisSuivant = if (suivantPair != null) ({
                                                            membresPrets[suivantPair.second.id] = false
                                                            groupe.basculerSuivant()
                                                        }) else null,
                                                        couronneTribu = couronneTribuActuelle,
                                                        estDernierParticipant = estDernierGroupe,
                                                        vocalPartage = vocalPartage,
                                                        defiSurpriseFaitAujourdhui = ui.defiSurpriseFaitAujourdhui,
                                                        onValiderDefiSurprise = if (profilCourant.id == p.id) ({ vm.validerDefiSurprise() }) else null,
                                                        accessoireGardien = if (profilCourant.id == p.id) ui.accessoireGardien else com.leoy.moncoach.data.AccessoireGardien.AUCUN,
                                                        duoBanner = {
                                                            Column(
                                                                Modifier.fillMaxWidth()
                                                                    .background(palette.surface)
                                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                Row(
                                                                    Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Row(
                                                                        Modifier.weight(1f),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                                    ) {
                                                                        AvatarProfil(profilCourant, taille = 28.dp)
                                                                        Text(
                                                                            "${groupe.labelMode} · Tour de ${profilCourant.nomAffiche()}",
                                                                            fontWeight = FontWeight.Bold,
                                                                            fontSize = 13.sp,
                                                                            color = palette.vertEnergie,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis
                                                                        )
                                                                    }
                                                                    if (suivantPair != null) {
                                                                        val (idxSuiv, profSuiv) = suivantPair
                                                                        val repSuiv = groupe.etats[idxSuiv].reposRestant
                                                                        val pretSuiv = membresPrets[profSuiv.id] == true && repSuiv == null
                                                                        Box(
                                                                            Modifier.defaultMinSize(minHeight = 48.dp)
                                                                                .clip(RoundedCornerShape(999.dp))
                                                                                .background(AccentAplat)
                                                                                .clickable {
                                                                                    membresPrets[profSuiv.id] = false
                                                                                    groupe.basculerSuivant()
                                                                                }
                                                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                                                            contentAlignment = Alignment.Center
                                                                        ) {
                                                                            Text(
                                                                                when {
                                                                                    pretSuiv -> "⇄ ${profSuiv.nomAffiche()} · Prêt !"
                                                                                    !groupe.estTrio && repSuiv != null -> "⇄ ${profSuiv.nomAffiche()} (${repSuiv}s)"
                                                                                    else -> "⇄ ${profSuiv.nomAffiche()}"
                                                                                },
                                                                                color = TexteSurAccent,
                                                                                fontWeight = FontWeight.Bold,
                                                                                fontSize = 12.sp,
                                                                                maxLines = 1,
                                                                                softWrap = false
                                                                            )
                                                                        }
                                                                    }
                                                                }

                                                                // Barre des 3 membres en mode Trio : changement direct en 1 tap + alerte Prêt !
                                                                if (groupe.estTrio) {
                                                                    Row(
                                                                        Modifier.fillMaxWidth(),
                                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                                    ) {
                                                                        groupe.participants.forEachIndexed { idx, membre ->
                                                                            val estActifM = idx == groupe.indexActif
                                                                            val estFiniM = groupe.estTermine(membre.id)
                                                                            val repM = groupe.etats[idx].reposRestant
                                                                            val alertePret = !estFiniM && !estActifM && membresPrets[membre.id] == true && repM == null
                                                                            val sousStatut = when {
                                                                                estFiniM -> "✓"
                                                                                estActifM -> "Actif"
                                                                                alertePret -> "Prêt !"
                                                                                repM != null -> "${repM}s"
                                                                                else -> "Prêt"
                                                                            }
                                                                            Box(
                                                                                Modifier.weight(1f)
                                                                                    .defaultMinSize(minHeight = 48.dp)
                                                                                    .clip(RoundedCornerShape(10.dp))
                                                                                    .background(
                                                                                        when {
                                                                                            alertePret -> AccentAplat
                                                                                            estActifM -> palette.vertEnergie.copy(alpha = 0.16f)
                                                                                            else -> palette.surface2
                                                                                        }
                                                                                    )
                                                                                    .border(
                                                                                        1.dp,
                                                                                        if (estActifM || alertePret) AccentAplat else palette.bordureFine,
                                                                                        RoundedCornerShape(10.dp)
                                                                                    )
                                                                                    .clickable(enabled = !estFiniM && !estActifM) {
                                                                                        membresPrets[membre.id] = false
                                                                                        groupe.choisirParticipant(idx)
                                                                                    }
                                                                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                                                                contentAlignment = Alignment.Center
                                                                            ) {
                                                                                Text(
                                                                                    "${membre.nomAffiche()} · $sousStatut",
                                                                                    fontSize = 11.5.sp,
                                                                                    fontWeight = if (estActifM || alertePret) FontWeight.Bold else FontWeight.Medium,
                                                                                    color = when {
                                                                                        alertePret -> TexteSurAccent
                                                                                        estFiniM -> palette.texteTertiaire
                                                                                        estActifM -> palette.vertEnergie
                                                                                        repM != null -> palette.orangeAccent
                                                                                        else -> palette.textePrincipal
                                                                                    },
                                                                                    maxLines = 1,
                                                                                    overflow = TextOverflow.Ellipsis
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    )
                                                    }
                                                } else {
                                                    val s = ui.seance
                                                    if (s == null) {
                                                        EcranChoisirSeance(programme, p) { vm.demarrerSeance(it) }
                                                    } else {
                                                        val couronneSolo = remember(ui.familleHistoriques, ui.bonusCoopSemaine) {
                                                            ui.familleHistoriques.size >= 2 && (
                                                                ui.bonusCoopSemaine > 0 ||
                                                                    Tribu.queteSemaine(ui.familleHistoriques, bonusCoopSemaine = ui.bonusCoopSemaine).fraction >= 1f
                                                                )
                                                        }
                                                        EcranCoach(
                                                            etat = s,
                                                            equipement = equipEffectif,
                                                            profil = p,
                                                            historique = ui.historique,
                                                            onTerminee = { vm.terminerSeance(it) },
                                                            onAbandon = { vm.abandonnerSeanceActive() },
                                                            onPause = { vm.mettreEnPauseSeance() },
                                                            onInstantane = { vm.sauverInstantane(it) },
                                                            onAutocollantsMaj = { vm.majAutocollants(it) },
                                                            coachVocalActif = ui.coachVocal,
                                                            onBasculerCoachVocal = { vm.basculerCoachVocal() },
                                                            couronneTribu = couronneSolo,
                                                            estDernierParticipant = true,
                                                            vocalPartage = vocalPartage,
                                                            defiSurpriseFaitAujourdhui = ui.defiSurpriseFaitAujourdhui,
                                                            onValiderDefiSurprise = { vm.validerDefiSurprise() },
                                                            accessoireGardien = ui.accessoireGardien
                                                        )
                                                    }
                                                }
                                            }
                                            OngletApp.EXERCICES -> EcranExercices(
                                                equipement = p.equipement,
                                                profil = p,
                                                modeInitial = ui.modeJour,
                                                historique = ui.historique,
                                                onExclure = { vm.exclureExercice(it) }
                                            )
                                            OngletApp.PROGRES -> EcranProgres(
                                                historique = ui.historique,
                                                profilActif = p,
                                                famille = ui.familleHistoriques,
                                                autocollants = ui.autocollants,
                                                pesees = ui.pesees,
                                                onAjouterPesee = { vm.ajouterPesee(it) },
                                                intentionPreventionId = ui.intentionPreventionId,
                                                onProgrammerPrevention = { vm.programmerPrevention(it) },
                                                bonusCoopSemaine = ui.bonusCoopSemaine,
                                                onRelancerSeance = { vm.demarrerSeance(it) },
                                                ouvrirSanctuaireToken = ui.sanctuaireToken,
                                                onChangerCompagnon = { esp, sobre -> vm.majCompagnon(esp, sobre) },
                                                etoilesBonus = ui.etoilesBonus,
                                                bonusCoopTotal = ui.bonusCoopTotal,
                                                couponsFamille = ui.couponsFamille,
                                                couponsUtilises = ui.couponsUtilises,
                                                accessoireGardien = ui.accessoireGardien,
                                                aMotDePasseParental = ui.aMotDePasseParental,
                                                onChoisirAccessoire = { vm.choisirAccessoireGardien(it) },
                                                onEncaisserCoupon = { c, mdp -> vm.encaisserCouponFamille(c, mdp) },
                                                onAjouterCoupon = { t, cout, mdp -> vm.ajouterCouponFamille(t, cout, mdp) },
                                                onSupprimerCoupon = { cid, mdp -> vm.supprimerCouponFamille(cid, mdp) }
                                            )
                                            OngletApp.PROFIL -> EcranProfil(
                                                profil = p,
                                                historique = ui.historique,
                                                autocollants = ui.autocollants,
                                                plusieursProfils = ui.profils.size > 1,
                                                onModifier = { vm.ouvrirEdition(p) },
                                                onChangerProfil = { vm.ouvrirSelectionProfils(true) },
                                                onAjouterProfil = { vm.ouvrirCreation(true) },
                                                onEffacerHistorique = { vm.effacerHistorique() },
                                                onLimitesChange = { vm.majLimites(it) },
                                                onRestaurerExclusion = { vm.restaurerExclusion(it) },
                                                onStyleMentorChange = { vm.majStyleMentor(it) },
                                                onCompagnonChange = { esp, sobre -> vm.majCompagnon(esp, sobre) },
                                                onExporterJson = { vm.exporterJson() },
                                                onImporterJson = { vm.importerJson(it) },
                                                modeTheme = ui.modeTheme,
                                                onModeThemeChange = { vm.definirModeTheme(it) },
                                                aMotDePasseParental = ui.aMotDePasseParental,
                                                onDefinirMotDePasseParental = { nouveau, ancien ->
                                                    vm.definirMotDePasseParental(nouveau, ancien)
                                                },
                                                onSupprimerMotDePasseParental = { ancien ->
                                                    vm.supprimerMotDePasseParental(ancien)
                                                },
                                                onEffacerHistoriqueProtege = { mdp ->
                                                    vm.effacerHistoriqueProtege(mdp)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
