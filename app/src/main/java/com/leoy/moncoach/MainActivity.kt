package com.leoy.moncoach

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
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
import com.leoy.moncoach.data.SeanceEnCours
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
import com.leoy.moncoach.ui.EcranAccueil
import com.leoy.moncoach.ui.EcranChoisirSeance
import com.leoy.moncoach.ui.EcranCompletion
import com.leoy.moncoach.ui.EcranOnboarding
import com.leoy.moncoach.ui.EcranProfil
import com.leoy.moncoach.ui.EcranCoach
import com.leoy.moncoach.ui.EcranExercices
import com.leoy.moncoach.ui.EcranProgres
import com.leoy.moncoach.ui.EcranSelectionProfils
import com.leoy.moncoach.ui.EtatSeance
import com.leoy.moncoach.ui.Fond
import com.leoy.moncoach.ui.GifExercice
import com.leoy.moncoach.ui.GrilleAlbum
import com.leoy.moncoach.ui.IconeBarreFixe
import com.leoy.moncoach.ui.IconeCoche
import com.leoy.moncoach.ui.IconeGraphique
import com.leoy.moncoach.ui.IconeGrille
import com.leoy.moncoach.ui.IconeHaltere
import com.leoy.moncoach.ui.IconeHorloge
import com.leoy.moncoach.ui.IconeVelo
import com.leoy.moncoach.ui.MonCoachTheme
import com.leoy.moncoach.ui.OrangeAccent
import com.leoy.moncoach.ui.PastilleStreak
import com.leoy.moncoach.ui.StatCarteV2
import com.leoy.moncoach.ui.Surface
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

private enum class Onglet(val label: String, val icone: ImageVector) {
    ACCUEIL("Accueil", Icons.Filled.Home),
    SEANCE("Séance", Icons.Filled.PlayArrow),
    EXERCICES("Exercices", IconeGrille), // v4.2 (maquette) : grille 4 carrés, pas l'haltère
    PROGRES("Progrès", IconeGraphique),
    PROFIL("Profil", Icons.Filled.Person)
}

class MainActivity : ComponentActivity() {
    // v4.4 : permission de notification (Android 13+), demandée UNE fois, au premier
    // démarrage de séance — pour la notification « Repos terminé ».
    private val demandeNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private fun demanderNotificationsSiBesoin() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        val prefs = getSharedPreferences("moncoach", MODE_PRIVATE)
        if (prefs.getBoolean("notif_demandee", false)) return
        prefs.edit().putBoolean("notif_demandee", true).apply()
        demandeNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(this)
        setContent {
            MonCoachTheme {
                // ---- État global v3 : profils multiples, chacun avec SES données ----
                var profils by remember { mutableStateOf(store.chargerProfils()) }
                var actifId by remember { mutableStateOf(store.idActif()) }
                var historique by remember { mutableStateOf(store.chargerHistorique()) }
                // v3.1 : collection d'autocollants du profil actif (namespacée par profil)
                var autocollants by remember {
                    mutableStateOf(
                        store.chargerProfil()?.let { store.chargerAutocollants(it.id) } ?: emptyMap<String, Autocollant>()
                    )
                }
                var onglet by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(Onglet.ACCUEIL) } // v4.0 : état conservé (navigation maison, voir rapport)
                var seance by remember { mutableStateOf<EtatSeance?>(null) }
                var selectionFaite by remember { mutableStateOf(false) }
                var montreSelection by remember { mutableStateOf(false) }
                var enCreation by remember { mutableStateOf(false) }
                var enEdition by remember { mutableStateOf<Profil?>(null) }

                val actif = profils.firstOrNull { it.id == actifId } ?: profils.firstOrNull()

                fun choisirProfil(p: Profil) {
                    store.definirActif(p.id)
                    actifId = p.id
                    historique = store.chargerHistorique(p.id)
                    autocollants = store.chargerAutocollants(p.id)
                    seance = null
                    onglet = Onglet.ACCUEIL
                    selectionFaite = true
                    montreSelection = false
                }

                val edition = enEdition
                when {
                    // Création d'un nouveau profil (premier lancement ou « + Ajouter »)
                    enCreation || profils.isEmpty() -> EcranOnboarding(
                        initial = null,
                        onValider = { nouveau ->
                            val sauve = store.sauverProfil(nouveau)
                            profils = store.chargerProfils()
                            enCreation = false
                            choisirProfil(sauve)
                        },
                        onAnnuler = if (profils.isEmpty()) null else ({ enCreation = false })
                    )
                    // Édition d'un profil existant
                    edition != null -> EcranOnboarding(
                        initial = edition,
                        onValider = { maj ->
                            store.sauverProfil(maj)
                            profils = store.chargerProfils()
                            enEdition = null
                            if (maj.id == actif?.id) actifId = maj.id
                        },
                        onAnnuler = { enEdition = null }
                    )
                    // Profil hérité (v1/v2) sans âge/poids : complétion, historique intact
                    actif != null && MigrationProfil.doitCompleter(actif) && (profils.size == 1 || selectionFaite) ->
                        EcranCompletion(
                            profil = actif,
                            onValider = { age, poids ->
                                val maj = actif.copy(age = age, poidsKg = poids)
                                store.sauverProfil(maj)
                                profils = store.chargerProfils()
                                onglet = Onglet.ACCUEIL
                            }
                        )
                    // « Qui s'entraîne aujourd'hui ? » : au lancement si plusieurs profils,
                    // ou à la demande (Accueil / Profil → Changer de profil)
                    montreSelection || (profils.size > 1 && !selectionFaite) -> EcranSelectionProfils(
                        profils = profils,
                        onChoisir = { choisirProfil(it) },
                        onAjouter = { enCreation = true },
                        onModifier = { enEdition = it },
                        onSupprimer = { p ->
                            store.supprimerProfil(p.id)
                            profils = store.chargerProfils()
                            if (p.id == actifId) {
                                actifId = store.idActif()
                                historique = actifId?.let { store.chargerHistorique(it) } ?: emptyList()
                                seance = null
                            }
                        },
                        onRetour = if (selectionFaite && actif != null) ({ montreSelection = false }) else null
                    )
                    actif == null -> EcranOnboarding(
                        initial = null,
                        onValider = { nouveau ->
                            val sauve = store.sauverProfil(nouveau)
                            profils = store.chargerProfils()
                            choisirProfil(sauve)
                        },
                        onAnnuler = null
                    )
                    else -> {
                        val p = actif
                        // Mode du jour (salle / sans matériel), propre à CE profil et à CETTE date
                        var modeJour by remember(p.id) {
                            mutableStateOf(store.modeDuJour(p.id) ?: p.modeParDefaut())
                        }
                        val equipEffectif = p.equipementPour(modeJour)
                        val programme = remember(p, equipEffectif, historique) { Programme.generer(p, equipEffectif, historique) }

                        // v4.3 : séance mise en pause ou interrompue (processus tué) — lue au
                        // lancement et à chaque changement de profil ; null = rien à reprendre.
                        var enCours by remember(p.id) { mutableStateOf(store.chargerEnCours(p.id)) }
                        // Instantané incohérent avec le programme du jour (jour disparu, exercice
                        // retiré…) : on l'oublie plutôt que de proposer une reprise qui échouerait.
                        val jourEnCours = enCours?.let { Programme.jourParNom(programme, it.nomJour) }
                        fun terminerEnCours() { store.effacerEnCours(p.id); enCours = null }
                        androidx.compose.runtime.LaunchedEffect(seance != null) {
                            if (seance != null) demanderNotificationsSiBesoin()
                        }

                        Scaffold(
                            bottomBar = {
                                // v4.2.2 — CORRECTIF INSETS (bug « pied de page
                                // mélangé » signalé sur le S22 de l'utilisateur) :
                                // targetSdk 35 = edge-to-edge forcé sous
                                // Android 15, et RIEN ne consommait l'inset de
                                // la barre de navigation système : la barre de
                                // l'app se dessinait DERRIÈRE les boutons
                                // Android (||| ○ <), icônes et libellés à
                                // moitié masqués. Le banc Robolectric ne le
                                // voyait pas (aucune barre système simulée).
                                // Correctif : le conteneur ci-dessous applique
                                // navigationBarsPadding() UNE SEULE FOIS. Son
                                // fond couvre aussi la zone système (Surface
                                // quand la barre est visible, Fond pendant le
                                // Coach) et Scaffold mesure la hauteur TOTALE
                                // du conteneur pour le padding du contenu :
                                // en mode Coach (barre masquée, v4.1), le
                                // conteneur se réduit à la bande d'inset, donc
                                // le Coach, le Repos et la Fin d'exercice
                                // gardent aussi leurs boutons au-dessus de la
                                // zone système — sans double padding.
                                // windowInsets = 0 sur la NavigationBar : son
                                // padding d'insets interne (défaut M3) ferait
                                // double emploi avec le conteneur.
                                Box(
                                    Modifier.fillMaxWidth()
                                        .background(if (seance == null) Surface else Fond)
                                        .navigationBarsPadding()
                                ) {
                                    // v4.1 : barre du bas à 4 entrées (la séance se lance
                                    // depuis l'Accueil, pas depuis un onglet) et MASQUÉE
                                    // pendant une séance (plein focus, écran du Coach seul).
                                    if (seance == null) {
                                        NavigationBar(
                                            containerColor = Surface,
                                            windowInsets = WindowInsets(0, 0, 0, 0),
                                            modifier = Modifier.height(76.dp)
                                        ) {
                                            Onglet.values().filter { it != Onglet.SEANCE }.forEach { o ->
                                                NavigationBarItem(
                                                    selected = onglet == o,
                                                    onClick = { onglet = o },
                                                    icon = { Icon(o.icone, contentDescription = o.label) },
                                                    label = { Text(o.label, fontSize = 10.sp) },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = VertEnergie,
                                                        selectedTextColor = VertEnergie,
                                                        // v4.2 (maquettes) : AUCUNE pastille derrière l'actif,
                                                        // seul l'accent (icône + libellé) marque la sélection.
                                                        indicatorColor = Color.Transparent,
                                                        unselectedIconColor = TexteDoux,
                                                        unselectedTextColor = TexteDoux
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        ) { padding ->
                            // v4.1 : colonne centrée de 560 dp max (tablette / paysage).
                            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                            Column(Modifier.fillMaxWidth().widthIn(max = 560.dp).fillMaxHeight()) {
                                // v4.0 : transition douce entre onglets (Crossfade) —
                                // navigation MAISON à état conservé : Navigation
                                // Compose n'est pas dans le dépôt Maven local et le
                                // build est 100 % hors-ligne (écart documenté).
                                // v4.1 : transition entre onglets — fondu + léger glissement (220 ms).
                                androidx.compose.animation.AnimatedContent(
                                    targetState = onglet, label = "transitionOnglet",
                                    transitionSpec = {
                                        (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) +
                                            androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(220)) { it / 14 }) togetherWith
                                            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180))
                                    }
                                ) { ongletActuel ->
                                when (ongletActuel) {
                                    Onglet.ACCUEIL -> EcranAccueil(
                                        profil = p, programme = programme, historique = historique,
                                        profils = profils, modeJour = modeJour,
                                        equipementJour = equipEffectif,
                                        onModeChange = { m ->
                                            modeJour = m
                                            store.sauverModeDuJour(p.id, m)
                                        },
                                        onChoisirProfil = { choisirProfil(it) },
                                        enCours = if (jourEnCours != null) enCours else null,
                                        jourEnCours = jourEnCours,
                                        onReprendre = {
                                            val snap = enCours
                                            val etat = if (snap != null && jourEnCours != null)
                                                EtatSeance.restaurer(jourEnCours, snap, p) else null
                                            if (etat == null) {
                                                terminerEnCours() // instantané inutilisable : on l'oublie
                                            } else {
                                                etat.autocollants = autocollants
                                                seance = etat
                                                onglet = Onglet.SEANCE
                                            }
                                        },
                                        onAbandonnerEnCours = { terminerEnCours() },
                                        onDemarrer = { jour ->
                                            terminerEnCours() // nouvelle séance : l'ancien instantané est caduc
                                            val etat = EtatSeance(jour)
                                            etat.autocollants = autocollants
                                            if (jour.exercices.isNotEmpty()) {
                                                etat.reps = jour.exercices.first().repsCible
                                                etat.poids = jour.exercices.first().chargeSuggereeKg ?: 0.0
                                            }
                                            seance = etat
                                            onglet = Onglet.SEANCE
                                        }
                                    )
                                    Onglet.SEANCE -> {
                                        val s = seance
                                        if (s == null) {
                                            EcranChoisirSeance(programme, p) { jour ->
                                                terminerEnCours()
                                                val etat = EtatSeance(jour)
                                                etat.autocollants = autocollants
                                                if (jour.exercices.isNotEmpty()) {
                                                    etat.reps = jour.exercices.first().repsCible
                                                    etat.poids = jour.exercices.first().chargeSuggereeKg ?: 0.0
                                                }
                                                seance = etat
                                            }
                                        } else {
                                            EcranCoach(
                                                etat = s, equipement = equipEffectif, profil = p,
                                                historique = historique,
                                                onTerminee = { faite ->
                                                    store.ajouterSeance(p.id, faite)
                                                    terminerEnCours()
                                                    historique = store.chargerHistorique(p.id)
                                                    seance = null
                                                    onglet = Onglet.ACCUEIL
                                                },
                                                onAbandon = { terminerEnCours(); seance = null },
                                                // v4.3 : pause = on garde l'instantané déjà sauvegardé
                                                onPause = {
                                                    enCours = store.chargerEnCours(p.id)
                                                    seance = null
                                                    onglet = Onglet.ACCUEIL
                                                },
                                                onInstantane = { snap -> store.sauverEnCours(p.id, snap) },
                                                onAlarmeRepos = { fin, message ->
                                                    if (fin == null) NotificationsRepos.annuler(this@MainActivity)
                                                    else NotificationsRepos.programmer(this@MainActivity, fin, message)
                                                },
                                                onAutocollantsMaj = { nouvelle ->
                                                    autocollants = nouvelle
                                                    store.sauverAutocollants(p.id, nouvelle)
                                                }
                                            )
                                        }
                                    }
                                    Onglet.EXERCICES -> EcranExercices(p.equipement, p, modeJour, historique = historique,
                                        onExclure = { exoId ->
                                            val maj = p.copy(exercicesExclus = p.exercicesExclus + exoId)
                                            store.sauverProfil(maj); profils = store.chargerProfils()
                                        })
                                    Onglet.PROGRES -> EcranProgres(
                                        historique = historique,
                                        profilActif = p,
                                        famille = profils.map { it to store.chargerHistorique(it.id) },
                                        autocollants = autocollants
                                    )
                                    Onglet.PROFIL -> EcranProfil(
                                        profil = p,
                                        historique = historique,
                                        autocollants = autocollants,
                                        plusieursProfils = profils.size > 1,
                                        onModifier = { enEdition = p },
                                        onChangerProfil = { montreSelection = true },
                                        onAjouterProfil = { enCreation = true },
                                        onLimitesChange = { nouvelles ->
                                            val maj = p.copy(limites = nouvelles)
                                            store.sauverProfil(maj); profils = store.chargerProfils()
                                        },
                                        onRestaurerExclusion = { exoId ->
                                            val maj = p.copy(exercicesExclus = p.exercicesExclus - exoId)
                                            store.sauverProfil(maj); profils = store.chargerProfils()
                                        },
                                        onEffacerHistorique = {
                                            store.effacerHistorique(p.id)
                                            historique = emptyList()
                                        }
                                    )
                                }
                                } // fin transition onglets
                            }
                            }
                        }
                    }
                }
            }
        }
    }
}

