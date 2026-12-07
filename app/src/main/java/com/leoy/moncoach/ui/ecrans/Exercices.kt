package com.leoy.moncoach.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.Anatomie
import com.leoy.moncoach.data.Besoin
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Conseils
import com.leoy.moncoach.data.Durees
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Exercice
import com.leoy.moncoach.data.Groupe
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.ModeSeance
import com.leoy.moncoach.data.Moteur
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.SeanceFaite

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EcranExercices(
    equipement: Equipement,
    profil: Profil,
    modeInitial: ModeSeance = profil.modeParDefaut(),
    historique: List<SeanceFaite> = emptyList(),
    onExclure: (String) -> Unit = {}
) {
    var recherche by remember { mutableStateOf("") }
    var groupeFiltre by remember { mutableStateOf<Groupe?>(null) }
    var typeFiltre by remember { mutableStateOf<Boolean?>(null) }
    var detail by remember { mutableStateOf<Exercice?>(null) }
    var montreSheetFiltres by remember { mutableStateOf(false) }
    var lieuFiltre by remember(profil.id, modeInitial) {
        mutableStateOf<ModeSeance?>(
            if (modeInitial == ModeSeance.SANS_MATERIEL) ModeSeance.SANS_MATERIEL else null
        )
    }

    val liste = Bibliotheque.exercices
        .filter { !profil.estJunior() || Bibliotheque.juniorSafe(it) }
        .filter { e ->
            (lieuFiltre == null ||
                (lieuFiltre == ModeSeance.SALLE && e.besoin != Besoin.CORPS) ||
                (lieuFiltre == ModeSeance.SANS_MATERIEL && e.disponible(Equipement.CORPS, profil))) &&
                (groupeFiltre == null || e.groupe == groupeFiltre) &&
                (typeFiltre == null || e.compose == typeFiltre) &&
                (recherche.isBlank() || e.nom.contains(recherche, ignoreCase = true))
        }

    if (detail != null) {
        BackHandler { detail = null }
        val e = detail!!
        val mesSeries = remember(historique, e.id) {
            historique.sortedByDescending { it.dateMillis }
                .flatMap { it.series }
                .filter { it.exerciceId == e.id }
        }
        val derniereSeanceSeries = remember(historique, e.id) {
            Moteur.dernieresSeries(historique, e.id)
        }
        val memoire = remember(historique, e.id, profil.id) {
            Mentor.memoireEpisodique(e, profil, historique)
        }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            PuceFiltreMonCoach(
                texte = "← Retour à la bibliothèque",
                selectionne = false,
                onClick = { detail = null }
            )
            Spacer(Modifier.height(14.dp))
            GifExercice(e, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(14.dp))
            Text(e.nom, style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PuceGroupe(e.groupe)
                Pastille(
                    texte = when (e.besoin) {
                        Besoin.CORPS -> "Poids du corps"
                        Besoin.HALTERES -> "Haltères"
                        Besoin.VELO_STATIONNAIRE -> "Vélo stationnaire"
                        Besoin.BARRE_FIXE -> "Barre fixe"
                        else -> "Salle"
                    },
                    couleur = TexteDoux
                )
                Pastille(
                    texte = if (e.compose) "Composé" else "Isolation",
                    couleur = TexteDoux
                )
            }
            Spacer(Modifier.height(12.dp))

            // Repère personnalisé : privilégie l'historique réel de l'utilisateur s'il existe
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val meilleur = mesSeries.maxByOrNull { Moteur.unRM(it.poidsKg, it.reps) }
                    if (meilleur != null && meilleur.poidsKg > 0.0 && !profil.estJunior()) {
                        val derniere = derniereSeanceSeries.firstOrNull()
                        Text("TON REPÈRE ACTUEL", color = VertEnergie, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(
                            "Record : ${fmtKg(meilleur.poidsKg)}\u00A0kg × ${meilleur.reps}\u00A0reps · 1RM estimé ${fmtKg(Moteur.unRM(meilleur.poidsKg, meilleur.reps))}\u00A0kg",
                            fontWeight = FontWeight.Bold,
                            color = TextePrincipal,
                            fontSize = 15.sp,
                            style = StyleTabulaire
                        )
                        if (derniere != null) {
                            Text(
                                "${mesSeries.size} séries au total · dernière fois : ${fmtKg(derniere.poidsKg)}\u00A0kg × ${derniere.reps}\u00A0reps",
                                color = TexteDoux,
                                fontSize = 13.sp,
                                style = StyleTabulaire
                            )
                        }
                    } else {
                        val depart = Conseils.chargeLabel(e, profil).replace(" kg", "\u00A0kg")
                        Text("REPÈRE DE DÉPART", color = OrangeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(
                            "Charge suggérée pour toi : $depart",
                            fontWeight = FontWeight.Bold,
                            color = TextePrincipal,
                            fontSize = 15.sp
                        )
                        if (mesSeries.isNotEmpty()) {
                            val der = derniereSeanceSeries.firstOrNull()
                            Text(
                                "${mesSeries.size} séries réalisées" + (der?.let { " · dernière fois : ${it.reps} reps" } ?: ""),
                                color = TexteDoux,
                                fontSize = 13.sp
                            )
                        }
                    }
                    val dureeCible = Durees.dureeCibleSec(e, profil)
                    if (dureeCible != null) {
                        Text(
                            if (e.besoin == Besoin.VELO_STATIONNAIRE) "Durée du bloc : ${Durees.format(dureeCible)} (minuteur guidé)"
                            else "Durée cible : ${Durees.format(dureeCible)} par série",
                            fontWeight = FontWeight.SemiBold,
                            color = VertEnergie,
                            fontSize = 13.5.sp
                        )
                    }
                    if (memoire != null) {
                        Text(memoire, color = VertEnergie, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            // Muscles sollicités en FlowRow (zéro coupure à droite sur 360 dp !)
            val contribs = remember(e.id) { Anatomie.contributions(e) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                contribs.forEach { c ->
                    Pastille(
                        texte = if (c.facteur >= 0.99) "${c.groupe.label} (Principal)" else "${c.groupe.label} (${(c.facteur * 100).toInt()}\u00A0%)",
                        couleur = if (c.facteur >= 0.99) VertEnergie else TexteDoux
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            val tempoExo = remember(e.id, profil.objectif) { Mentor.tempoPour(e, profil.objectif) }
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (e.aDuree) "Respiration & Mentor" else "Tempo ${tempoExo.code()} · Conseil du Mentor",
                        fontWeight = FontWeight.Bold, color = VertEnergie, fontSize = 14.sp
                    )
                    Text(tempoExo.souffle, fontSize = 13.5.sp, color = TexteDoux)
                    Text("Astuce : ${tempoExo.pepite}", fontSize = 13.5.sp, color = TextePrincipal, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(Modifier.height(12.dp))
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Exécution pas à pas", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextePrincipal)
                    e.instructions.forEachIndexed { i, etape ->
                        Text("${i + 1}. $etape", fontSize = 14.sp, color = TexteDoux)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Variante équivalente : ${Bibliotheque.parId(e.remplacementId).nom}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = VertEnergie
                    )
                    if (!e.gifReel) {
                        Text(
                            "Animation : schéma vectoriel animé (GIF réel absent pour ce mouvement).",
                            color = OrangeAccent,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            if (e.id in profil.exercicesExclus) {
                Text(
                    "Tu as demandé à ne plus te proposer cet exercice (réversible dans Profil).",
                    color = OrangeAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                )
            } else {
                BoutonSecondaire(
                    texte = "Ne plus me proposer cet exercice",
                    onClick = { onExclure(e.id); detail = null },
                    modifier = Modifier.fillMaxWidth(),
                    hauteur = 48.dp,
                    couleurTexte = OrangeAccent
                )
            }
        }
        return
    }

    val nbFiltresActifs = (if (lieuFiltre != null) 1 else 0) + (if (typeFiltre != null) 1 else 0)

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("Bibliothèque", style = MaterialTheme.typography.headlineLarge)
        Text(
            "${liste.size} exercice${if (liste.size > 1) "s" else ""} animé${if (liste.size > 1) "s" else ""} — " + when (lieuFiltre) {
                ModeSeance.SALLE -> "Salle de sport"
                ModeSeance.SANS_MATERIEL -> "Sans matériel"
                else -> "Tous les lieux"
            } + if (profil.estJunior()) " — Mode Junior" else "",
            color = TexteDoux, fontSize = 13.sp
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = recherche,
            onValueChange = { recherche = it },
            placeholder = { Text("Rechercher un exercice…") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                PuceFiltreMonCoach(
                    texte = if (nbFiltresActifs > 0) "Filtres ($nbFiltresActifs)" else "Filtres ▾",
                    selectionne = nbFiltresActifs > 0,
                    onClick = { montreSheetFiltres = true }
                )
            }
            item {
                PuceFiltreMonCoach(
                    texte = "Tous",
                    selectionne = groupeFiltre == null,
                    onClick = { groupeFiltre = null }
                )
            }
            items(Groupe.values().toList()) { g ->
                PuceFiltreMonCoach(
                    texte = g.label,
                    selectionne = groupeFiltre == g,
                    onClick = { groupeFiltre = if (groupeFiltre == g) null else g }
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        if (liste.isEmpty()) {
            EtatVide(
                titre = "Aucun exercice trouvé",
                phrase = "Essaie un autre mot, ou enlève un filtre pour voir plus d'exercices.",
                icone = IconeHaltere
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            gridItems(liste, key = { it.id }) { e ->
                val repereCourt = remember(e.id, profil) {
                    val brut = Conseils.chargeLabel(e, profil)
                    if (brut.equals("Poids du corps", ignoreCase = true)) "Poids du corps"
                    else "Départ : ${brut.replace(" kg", "\u00A0kg")}"
                }
                CarteModerne(modifier = Modifier.fillMaxWidth().clickable { detail = e }) {
                    Column(Modifier.padding(9.dp)) {
                        GifExercice(e, modifier = Modifier.fillMaxWidth(), compact = true)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            e.nom,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 2,
                            minLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        PuceGroupe(e.groupe)
                        Spacer(Modifier.height(5.dp))
                        Text(
                            if (!e.gifReel) "$repereCourt · Schéma" else repereCourt,
                            color = TexteDoux,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (montreSheetFiltres) {
        ModalBottomSheet(
            onDismissRequest = { montreSheetFiltres = false },
            containerColor = Surface
        ) {
            Column(
                Modifier.padding(horizontal = 16.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Affiner les exercices", style = MaterialTheme.typography.titleMedium)
                Text("Lieu & matériel", color = TexteDoux, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PuceFiltreMonCoach(texte = "Tous lieux", selectionne = lieuFiltre == null, onClick = { lieuFiltre = null })
                    PuceFiltreMonCoach(texte = "Salle", selectionne = lieuFiltre == ModeSeance.SALLE, onClick = { lieuFiltre = ModeSeance.SALLE }, icone = IconeHaltere)
                    PuceFiltreMonCoach(texte = "Sans matériel", selectionne = lieuFiltre == ModeSeance.SANS_MATERIEL, onClick = { lieuFiltre = ModeSeance.SANS_MATERIEL }, icone = Icons.Filled.Home)
                }
                Text("Type de mouvement", color = TexteDoux, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PuceFiltreMonCoach(texte = "Tous types", selectionne = typeFiltre == null, onClick = { typeFiltre = null })
                    PuceFiltreMonCoach(texte = "Composés", selectionne = typeFiltre == true, onClick = { typeFiltre = true })
                    PuceFiltreMonCoach(texte = "Isolation", selectionne = typeFiltre == false, onClick = { typeFiltre = false })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (nbFiltresActifs > 0) {
                        BoutonSecondaire(
                            texte = "Réinitialiser",
                            onClick = { lieuFiltre = null; typeFiltre = null },
                            modifier = Modifier.weight(1f),
                            hauteur = 48.dp
                        )
                    }
                    BoutonPrincipal(
                        texte = "Voir ${liste.size} exercice${if (liste.size > 1) "s" else ""}",
                        onClick = { montreSheetFiltres = false },
                        modifier = Modifier.weight(1f),
                        hauteur = 48.dp
                    )
                }
            }
        }
    }
}
