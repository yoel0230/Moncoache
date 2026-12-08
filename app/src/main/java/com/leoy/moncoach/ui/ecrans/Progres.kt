package com.leoy.moncoach.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.AccessoireGardien
import com.leoy.moncoach.data.AccessoiresGardien
import com.leoy.moncoach.data.Anatomie
import com.leoy.moncoach.data.Autocollant
import com.leoy.moncoach.data.Autocollants
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.BossTribu
import com.leoy.moncoach.data.BossTribuSemaine
import com.leoy.moncoach.data.Compagnons
import com.leoy.moncoach.data.CouponFamille
import com.leoy.moncoach.data.CouponUtilise
import com.leoy.moncoach.data.CouponsFamille
import com.leoy.moncoach.data.Dates
import com.leoy.moncoach.data.TropheesSpeciaux
import com.leoy.moncoach.data.Durees
import com.leoy.moncoach.data.EspeceCompagnon
import com.leoy.moncoach.data.EtatCompagnon
import com.leoy.moncoach.data.Gamification
import com.leoy.moncoach.data.Groupe
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.Moteur
import com.leoy.moncoach.data.NiveauAutocollant
import com.leoy.moncoach.data.Pesee
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.Stats
import com.leoy.moncoach.data.Tribu
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class Point1RM(
    val dateMillis: Long,
    val unRmKg: Double,
    val meilleurPoidsKg: Double,
    val meilleurReps: Int
)

@Composable
fun EcranProgres(
    historique: List<SeanceFaite>,
    profilActif: Profil,
    famille: List<Pair<Profil, List<SeanceFaite>>> = emptyList(),
    autocollants: Map<String, Autocollant> = emptyMap(),
    pesees: List<Pesee> = emptyList(),
    onAjouterPesee: (Double) -> Unit = {},
    // v7.0 : Contrat Prévention 1-Tap, Bonus Coopératif Duo & Session Replay relançable
    intentionPreventionId: String? = null,
    onProgrammerPrevention: (String?) -> Unit = {},
    bonusCoopSemaine: Int = 0,
    onRelancerSeance: ((JourProgramme) -> Unit)? = null,
    ouvrirSanctuaireToken: Int = 0,
    onChangerCompagnon: ((EspeceCompagnon, Boolean) -> Unit)? = null,
    etoilesBonus: Int = 0,
    bonusCoopTotal: Int = 0,
    couponsFamille: List<CouponFamille> = CouponsFamille.DEFAUT,
    couponsUtilises: List<CouponUtilise> = emptyList(),
    accessoireGardien: AccessoireGardien = AccessoireGardien.AUCUN,
    aMotDePasseParental: Boolean = false,
    onChoisirAccessoire: ((AccessoireGardien) -> Unit)? = null,
    onEncaisserCoupon: ((CouponFamille, String?) -> Boolean)? = null,
    onAjouterCoupon: ((String, Int, String?) -> Boolean)? = null,
    onSupprimerCoupon: ((String, String?) -> Boolean)? = null
) {
    val fmt = remember { SimpleDateFormat("EEE d MMM, HH:mm", Locale.CANADA_FRENCH) }
    val volumeTotal = historique.sumOf { it.volumeKg }
    val records = Stats.records(historique)
    val scores = Stats.scoresParGroupe(historique)
    val maxScore = (scores.values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    val junior = profilActif.estJunior()
    var dernierTokenSanctuaire by rememberSaveable { mutableStateOf(0) }
    var sousOnglet by rememberSaveable(junior) {
        mutableStateOf(if (ouvrirSanctuaireToken > 0) (if (junior) 0 else 2) else 0)
    }
    val listState = rememberLazyListState()
    var montreAjoutPesee by remember { mutableStateOf(false) }
    var seanceReplayDate by remember { mutableStateOf<Long?>(null) }
    val couronneTribu = remember(famille, bonusCoopSemaine) {
        famille.size >= 2 && (bonusCoopSemaine > 0 || Tribu.queteSemaine(famille, bonusCoopSemaine = bonusCoopSemaine).fraction >= 1f)
    }

    LaunchedEffect(ouvrirSanctuaireToken, junior) {
        if (ouvrirSanctuaireToken > dernierTokenSanctuaire) {
            dernierTokenSanctuaire = ouvrirSanctuaireToken
            sousOnglet = if (junior) 0 else 2
            listState.scrollToItem(0)
        }
    }

    if (montreAjoutPesee) {
        var txt by remember { mutableStateOf(profilActif.poidsKg?.let { fmtKg(it) } ?: "") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { montreAjoutPesee = false },
            title = { Text("Nouvelle pesée") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = txt,
                        onValueChange = { txt = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(6) },
                        label = { Text("Poids actuel (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    err?.let { Text(it, color = OrangeAccent, fontSize = 12.5.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = txt.replace(',', '.').toDoubleOrNull()
                    if (v == null || v !in 20.0..250.0) {
                        err = "Entre un poids entre 20 et 250 kg."
                    } else {
                        onAjouterPesee(v)
                        montreAjoutPesee = false
                    }
                }) { Text("Enregistrer") }
            },
            dismissButton = {
                TextButton(onClick = { montreAjoutPesee = false }) { Text("Annuler") }
            }
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Progrès", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(10.dp))
            BarreSegmentee(
                options = if (junior) listOf("Gardiens", "Album", "Tribu", "Journal")
                else listOf("Force", "Corps", "Gardiens", "Journal"),
                selection = sousOnglet,
                onChoisir = { sousOnglet = it },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!junior && sousOnglet == 0) {
            if (historique.isNotEmpty()) {
                item {
                    GraphiquesForceEtVolume(
                        historique = historique,
                        profilActif = profilActif,
                        intentionPreventionId = intentionPreventionId,
                        onProgrammerPrevention = onProgrammerPrevention
                    )
                }
            }
            item {
                val cibleSem = if (profilActif.estJunior()) minOf(profilActif.joursParSemaine, 3) else profilActif.joursParSemaine
                val serieProt = remember(historique, cibleSem) { Stats.serieProtegee(historique, cibleSem) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCarteV2("Séances", "${historique.size}", VertEnergie, Modifier.weight(1f))
                    StatCarteV2("Volume total", fmtTonnageCompact(volumeTotal), OrangeAccent, Modifier.weight(1f))
                    StatCarteV2("Série protégée", "${serieProt.semainesConsecutives}\u00A0sem.", RoseAccent, Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                val n7j = historique.count { it.dateMillis >= System.currentTimeMillis() - 7 * 86_400_000L }
                Text(
                    "7 derniers jours : $n7j séance${if (n7j > 1) "s" else ""} · Cette semaine : ${serieProt.seancesCetteSemaine}/${serieProt.cibleSemaine} (repos intelligents protégés)",
                    color = TexteDoux,
                    fontSize = 12.5.sp
                )
            }
            item {
                val groupesPonderes = remember(scores) {
                    Groupe.values().filter { g ->
                        g !in setOf(Groupe.ABDOS, Groupe.CARDIO, Groupe.MOBILITE) || (scores[g] ?: 0.0) > 0.0
                    }
                }
                CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column {
                            Text("Score de force par groupe", style = MaterialTheme.typography.titleSmall)
                            Text("Somme de tes charges records par exercice (kg).", color = TexteDoux, fontSize = 12.sp)
                        }
                        if (scores.isEmpty()) {
                            Text("Aucune charge enregistrée pour le moment.", color = TexteDoux, fontSize = 13.sp)
                        } else {
                            groupesPonderes.forEach { g ->
                                val sc = scores[g] ?: 0.0
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(g.label, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                        Text(
                                            if (sc == 0.0) "—" else "${fmtKg(sc)}\u00A0pts",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = couleurGroupe(g),
                                            style = StyleTabulaire
                                        )
                                    }
                                    Box(
                                        Modifier.fillMaxWidth().height(8.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Surface2)
                                    ) {
                                        Box(
                                            Modifier.fillMaxWidth((sc / maxScore).toFloat().coerceIn(0f, 1f))
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(couleurGroupe(g))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Records personnels (charge max)", style = MaterialTheme.typography.titleSmall)
                        if (records.isEmpty()) {
                            Text("Aucun record pondéré pour le moment.", color = TexteDoux, fontSize = 13.sp)
                        } else {
                            records.entries.sortedByDescending { it.value }.forEach { (id, poids) ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(Bibliotheque.nomOuInconnu(id), fontSize = 13.5.sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
                                    Text(
                                        "${fmtKg(poids)}\u00A0kg",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = OrangeAccent,
                                        style = StyleTabulaire,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (!junior && sousOnglet == 1) {
            item {
                val maintenant = System.currentTimeMillis()
                val correctifTirage = remember(profilActif) {
                    Mentor.suggestionCorrectiveTirage(profilActif, profilActif.equipement)
                }
                CarteJumeauAnatomique(
                    fraicheur = Anatomie.fraicheurParGroupe(historique, maintenant),
                    volumeEffectif = Anatomie.volumeEffectifSemaine(historique, maintenant),
                    equilibre = Anatomie.equilibrePostural(historique, maintenant),
                    historique = historique,
                    exoCorrectifTirage = correctifTirage,
                    preventionActiveId = intentionPreventionId,
                    onProgrammerPrevention = onProgrammerPrevention
                )
            }
            item {
                val poidsActuel = pesees.firstOrNull()?.poidsKg ?: profilActif.poidsKg
                val paliers = Stats.scoreForceRelatif(historique, poidsActuel)
                CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Suivi poids corporel", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    poidsActuel?.let { "${fmtKg(it)}\u00A0kg actuel" } ?: "Non renseigné",
                                    color = VertEnergie, fontWeight = FontWeight.Bold, fontSize = 16.sp, style = StyleTabulaire
                                )
                            }
                            BoutonSecondaire(texte = "+ Pesée", onClick = { montreAjoutPesee = true }, hauteur = 42.dp)
                        }
                        if (pesees.size >= 2) {
                            val diff = pesees.first().poidsKg - pesees.last().poidsKg
                            Text(
                                "Évolution sur ${pesees.size} pesées : ${if (diff >= 0) "+" else "−"}${fmtKg(kotlin.math.abs(diff))}\u00A0kg",
                                color = TexteDoux, fontSize = 12.5.sp
                            )
                        }
                        if (paliers.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text("FORCE RELATIVE (× POIDS DU CORPS · BARRE & HALTÈRES)", color = TexteTertiaire, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            paliers.forEach { pal ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(Bibliotheque.nomOuInconnu(pal.exerciceId), fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    Pastille(
                                        texte = "${"%.2f".format(Locale.FRENCH, pal.ratioPC)}× PC · ${pal.niveauLabel}",
                                        couleur = if (pal.niveauLabel == "Débutant") TexteDoux else VertEnergie
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (historique.isNotEmpty()) {
                item { CarteRegulariteEtComparaison(historique) }
            }
            if (Autocollants.concerne(profilActif)) {
                sectionAlbum(profilActif, autocollants)
            }
        } else if ((!junior && sousOnglet == 2) || (junior && sousOnglet == 0)) {
            sectionSanctuaireGardiens(
                profilActif = profilActif,
                historique = historique,
                famille = famille,
                couronneTribu = couronneTribu,
                onChangerCompagnon = onChangerCompagnon,
                accessoireGardien = accessoireGardien,
                bonusCoopTotal = bonusCoopTotal,
                onChoisirAccessoire = onChoisirAccessoire
            )
        } else if (junior && sousOnglet == 1) {
            val totalEtoiles = CouponsFamille.etoilesTotales(historique, etoilesBonus)
            val etoilesDispo = CouponsFamille.etoilesDisponibles(historique, etoilesBonus, couponsUtilises)
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCarteV2("Séances", "${historique.size}", VertEnergie, Modifier.weight(1f))
                    StatCarteV2("Étoiles dispo", "★ $etoilesDispo", OrangeAccent, Modifier.weight(1f))
                    StatCarteV2("Streak", "${Stats.streakJours(historique)}\u00A0j", RoseAccent, Modifier.weight(1f))
                }
            }
            val niveau = Gamification.niveauJunior(totalEtoiles)
            val prochain = Gamification.prochainNiveau(totalEtoiles)
            item {
                CarteModerne(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (etoilesDispo == totalEtoiles) "Tes étoiles : ★ $totalEtoiles"
                            else "Étoiles : ★ $etoilesDispo dispo ($totalEtoiles au total)",
                            fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = OrangeAccent
                        )
                        Text("Niveau : $niveau", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            if (prochain != null) {
                                val s = if (prochain.second > 1) "s" else ""
                                "Plus que ${prochain.second} étoile$s pour devenir ${prochain.first} !"
                            } else "Niveau maximum atteint, champion !",
                            color = TexteDoux, fontSize = 13.sp
                        )
                    }
                }
            }
            item { Text("Tes badges", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp) }
            items(Gamification.badges(historique, profilActif.joursParSemaine)) { b ->
                CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(b.nom, fontWeight = FontWeight.SemiBold, color = if (b.obtenu) VertEnergie else TexteDoux)
                            Text(b.description, color = TexteDoux, fontSize = 12.sp)
                        }
                        Text(if (b.obtenu) "★" else "☆", fontSize = 20.sp, color = if (b.obtenu) OrangeAccent else TexteDoux)
                    }
                }
            }
            sectionTropheesSpeciaux(
                trophees = TropheesSpeciaux.calculer(
                    profil = profilActif,
                    hist = historique,
                    autocollants = autocollants,
                    etoilesBonus = etoilesBonus,
                    bonusCoopTotal = bonusCoopTotal
                )
            )
            sectionCoffretCoupons(
                etoilesDispo = etoilesDispo,
                couponsFamille = couponsFamille,
                couponsUtilises = couponsUtilises,
                aMotDePasseParental = aMotDePasseParental,
                onEncaisserCoupon = onEncaisserCoupon,
                onAjouterCoupon = onAjouterCoupon,
                onSupprimerCoupon = onSupprimerCoupon
            )
            sectionAlbum(profilActif, autocollants)
        } else if (junior && sousOnglet == 2) {
            if (famille.size >= 2) {
                item { CarteQueteTribu(Tribu.queteSemaine(famille, bonusCoopSemaine = bonusCoopSemaine)) }
                item { CarteBossTribu(BossTribu.etatSemaine(famille, bonusCoopSemaine = bonusCoopSemaine)) }
                items(famille, key = { it.first.id }) { (membre, histMembre) ->
                    CarteMembreTribu(membre, histMembre, membre.id == profilActif.id)
                }
            } else {
                item { EtatVide(titre = "Profil individuel", phrase = "Ajoute un autre membre dans Profil pour activer la Quête de la Tribu.", icone = IconeTrophee) }
            }
        } else {
            // Onglet 2 : Tribu & Historique complet avec Session Replay dépliable
            if (famille.size >= 2 && !junior) {
                item {
                    Text("Tribu & Famille", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                    Text("On additionne nos séances pour la quête commune — jamais les charges des enfants.", color = TexteDoux, fontSize = 12.sp)
                }
                item { CarteQueteTribu(Tribu.queteSemaine(famille, bonusCoopSemaine = bonusCoopSemaine)) }
                item { CarteBossTribu(BossTribu.etatSemaine(famille, bonusCoopSemaine = bonusCoopSemaine)) }
                items(famille, key = { it.first.id }) { (membre, histMembre) ->
                    CarteMembreTribu(membre, histMembre, membre.id == profilActif.id)
                }
            }
            item {
                Column {
                    Text("Historique des séances", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    if (historique.isNotEmpty()) {
                        Text("Touche une séance pour revoir ses séries et la relancer.", color = TexteDoux, fontSize = 12.sp)
                    }
                }
            }
            if (historique.isEmpty()) {
                item { EtatVide(titre = "Aucune séance pour le moment", phrase = "Termine ta première séance et reviens voir tes progrès ici.", icone = IconeGraphique) }
            } else {
                itemsIndexed(historique, key = { idx, s -> "${idx}_${s.dateMillis}_${s.nomJour}" }) { _, s ->
                    val ouvert = seanceReplayDate == s.dateMillis
                    CarteModerne(
                        modifier = Modifier.fillMaxWidth().clickable {
                            seanceReplayDate = if (ouvert) null else s.dateMillis
                        }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(s.nomJour, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                                    val volPart = if (!junior && s.volumeKg > 0) " · ${fmtTonnageCompact(s.volumeKg)}" else ""
                                    Text(
                                        "${fmt.format(Date(s.dateMillis))} · ${(s.dureeSec / 60).coerceAtLeast(1)}\u00A0min$volPart · ${s.series.size} série${if (s.series.size > 1) "s" else ""}",
                                        color = TexteDoux, fontSize = 12.sp
                                    )
                                }
                                Pastille(
                                    texte = if (ouvert) "▴ Fermer" else "▾ Détail",
                                    couleur = if (ouvert) VertEnergie else TexteDoux
                                )
                            }

                            AnimatedVisibility(visible = ouvert) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val parExo = s.series.groupBy { it.exerciceId }
                                    parExo.forEach { (exoId, seriesExo) ->
                                        val nomExo = Bibliotheque.nomOuInconnu(exoId)
                                        val exoObj = Bibliotheque.parIdOuNull(exoId)
                                        val detailSeries = seriesExo.joinToString("  ·  ") { sf ->
                                            when {
                                                exoObj?.aDuree == true -> Durees.format(sf.reps)
                                                !junior && sf.poidsKg > 0.0 -> "${fmtKg(sf.poidsKg)}×${sf.reps}"
                                                else -> "${sf.reps} reps"
                                            }
                                        }
                                        val ress = s.ressentis[exoId]
                                        val dureeExo = s.dureesParExercice[exoId]
                                        Box(
                                            Modifier.fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Surface2)
                                                .padding(10.dp)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(
                                                    Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(nomExo, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                                    if (ress != null) {
                                                        val labelR = when (ress) {
                                                            Moteur.RESSENTI_FACILE -> "Facile"
                                                            Moteur.RESSENTI_DUR -> "Dur"
                                                            else -> "Parfait"
                                                        }
                                                        Text(
                                                            labelR,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (ress == Moteur.RESSENTI_DUR) OrangeAccent else VertEnergie
                                                        )
                                                    }
                                                }
                                                Text(detailSeries, color = TexteDoux, fontSize = 12.sp, style = StyleTabulaire)
                                                if (dureeExo != null && dureeExo > 0) {
                                                    Text("Temps passé : ${Durees.format(dureeExo)}", color = TexteTertiaire, fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }

                                    if (onRelancerSeance != null) {
                                        val exosRejouables = s.series.map { it.exerciceId }.distinct()
                                            .mapNotNull { Bibliotheque.parIdOuNull(it) }
                                            .filter { !junior || Bibliotheque.juniorSafe(it) }
                                        if (exosRejouables.isNotEmpty()) {
                                            BoutonSecondaire(
                                                texte = "▶ Relancer cette séance (${exosRejouables.size} exos)",
                                                onClick = {
                                                    val plans = exosRejouables.map { exo ->
                                                        val base = Programme.planPour(exo, profilActif)
                                                        Moteur.appliquer(base, profilActif, historique)
                                                    }
                                                    onRelancerSeance(JourProgramme(s.nomJour, plans))
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                hauteur = 44.dp,
                                                couleurTexte = VertEnergie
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

@Composable
private fun CarteMembreTribu(membre: Profil, histMembre: List<SeanceFaite>, estActif: Boolean) {
    val nSem = Stats.seancesCetteSemaine(histMembre)
    CarteModerne(modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvatarProfil(membre, taille = 46.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    membre.nomAffiche() + if (estActif) " (toi)" else "",
                    fontWeight = FontWeight.Bold, fontSize = 15.sp
                )
                Text(
                    "$nSem séance${if (nSem > 1) "s" else ""} cette sem. · streak ${Stats.streakJours(histMembre)}\u00A0j · ${histMembre.size} au total",
                    color = TexteDoux, fontSize = 12.sp
                )
            }
            if ((membre.age ?: 18) < 18) {
                Text(
                    "★ ${Gamification.etoiles(histMembre)}",
                    fontWeight = FontWeight.ExtraBold,
                    color = OrangeAccent,
                    fontSize = 16.sp,
                    maxLines = 1,
                    softWrap = false
                )
            } else {
                Text(
                    fmtTonnageCompact(histMembre.sumOf { it.volumeKg }),
                    fontWeight = FontWeight.ExtraBold,
                    color = VertEnergie,
                    fontSize = 14.sp,
                    style = StyleTabulaire,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun couleurNiveauAutocollant(n: NiveauAutocollant?): Color {
    val sombre = MonCoachPalette.sombre
    return when (n) {
        NiveauAutocollant.BRONZE -> if (sombre) Color(0xFFD08A4E) else Color(0xFF9A5518)
        NiveauAutocollant.ARGENT -> if (sombre) Color(0xFFC7D0D9) else Color(0xFF4B5B6B)
        NiveauAutocollant.OR -> if (sombre) Color(0xFFFFC93C) else Color(0xFF9A6700)
        NiveauAutocollant.LEGENDE -> RoseAccent
        null -> TexteDoux
    }
}

fun LazyListScope.sectionAlbum(profil: Profil, collection: Map<String, Autocollant>) {
    val possibles = Autocollants.album(profil)
    val gagnes = Autocollants.nbGagnes(collection, profil)
    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(IconeTrophee, contentDescription = "Album", tint = OrangeAccent)
                Text("Mon album d'autocollants", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
            }
            Text(
                "$gagnes / ${possibles.size} autocollants — termine un exercice au complet dans le Coach pour gagner le sien !",
                color = TexteDoux, fontSize = 13.sp
            )
            if (Autocollants.collectionComplete(collection, profil)) {
                CarteModerne(modifier = Modifier.fillMaxWidth(), couleur = Surface2) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(IconeTrophee, contentDescription = "Trophée", tint = OrangeAccent, modifier = Modifier.padding(2.dp))
                        Column {
                            Text("COLLECTION COMPLÈTE !", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = OrangeAccent)
                            Text("Tu as gagné tous les autocollants au moins en Bronze. Champion !", color = TexteDoux, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
    items(possibles.chunked(3), key = { rangee -> rangee.joinToString("|") { it.id } }) { rangee ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            rangee.forEach { e ->
                val a = collection[e.id]
                val niveau = NiveauAutocollant.pour(a?.compteur ?: 0)
                CarteModerne(modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(8.dp)) {
                        Box(if (a == null) Modifier.alpha(0.30f) else Modifier) {
                            GifExercice(e, modifier = Modifier.fillMaxWidth(), compact = true)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(e.nom, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 2)
                        Spacer(Modifier.height(4.dp))
                        if (a != null && niveau != null) {
                            Text(
                                "${niveau.label} · ×${a.compteur}",
                                fontWeight = FontWeight.ExtraBold, fontSize = 12.sp,
                                color = couleurNiveauAutocollant(niveau)
                            )
                            val prochain = NiveauAutocollant.prochainSeuil(a.compteur)
                            Text(
                                if (prochain != null) "Plus que ${prochain - a.compteur} pour monter" else "Niveau max !",
                                color = TexteDoux, fontSize = 10.sp
                            )
                        } else {
                            Text("À gagner", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TexteDoux)
                            Text("Termine cet exercice !", color = TexteDoux, fontSize = 10.sp)
                        }
                    }
                }
            }
            repeat(3 - rangee.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
fun GraphiquesForceEtVolume(
    historique: List<SeanceFaite>,
    profilActif: Profil,
    intentionPreventionId: String? = null,
    onProgrammerPrevention: ((String?) -> Unit)? = null
) {
    val jourMs = 86_400_000L
    val maintenant = System.currentTimeMillis()
    var periodeIndex by remember { mutableStateOf(0) }
    val semainesPeriode = listOf(8, 26, 52)[periodeIndex]
    val histPeriode = historique.filter { it.dateMillis >= maintenant - semainesPeriode * 7 * jourMs }
    val fmtCourt = remember { SimpleDateFormat("d MMM", Locale.CANADA_FRENCH) }

    BarreSegmentee(
        options = listOf("8 semaines", "6 mois", "1 an"),
        selection = periodeIndex,
        onChoisir = { periodeIndex = it },
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(12.dp))

    val exosAvecCharge = histPeriode.flatMap { it.series }.filter { it.poidsKg > 0 }
        .map { it.exerciceId }.distinct()
    if (exosAvecCharge.isNotEmpty()) {
        var choixSaisi by remember { mutableStateOf(exosAvecCharge.first()) }
        val choix = if (choixSaisi in exosAvecCharge) choixSaisi else exosAvecCharge.first()
        val points = histPeriode.sortedBy { it.dateMillis }.mapNotNull { seance ->
            val dedans = seance.series.filter { it.exerciceId == choix && it.poidsKg > 0 }
            if (dedans.isEmpty()) null
            else {
                val meilleur = dedans.maxBy { Moteur.unRM(it.poidsKg, it.reps) }
                Point1RM(seance.dateMillis, Moteur.unRM(meilleur.poidsKg, meilleur.reps), meilleur.poidsKg, meilleur.reps)
            }
        }
        var indexInspecte by remember(choix, periodeIndex) { mutableStateOf<Int?>(null) }

        CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${Bibliotheque.nomOuInconnu(choix)} · force estimée",
                        style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f)
                    )
                    if (exosAvecCharge.size > 1) {
                        Box(
                            Modifier.clip(CircleShape).background(Surface2)
                                .border(1.dp, BordureFine, CircleShape)
                                .clickable {
                                    val idx = exosAvecCharge.indexOf(choix)
                                    choixSaisi = exosAvecCharge[(idx + 1) % exosAvecCharge.size]
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Changer ⇄", color = VertEnergie, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text("1RM estimé", color = TexteTertiaire, fontSize = 12.5.sp)
                    }
                }
                if (points.isNotEmpty()) {
                    val actifIdx = indexInspecte?.takeIf { it in points.indices }
                    val pointAffiche = actifIdx?.let { points[it] } ?: points.last()
                    val premier = points.first().unRmKg
                    val variationKg = pointAffiche.unRmKg - premier
                    val chiffreAnime by androidx.compose.animation.core.animateIntAsState(
                        targetValue = pointAffiche.unRmKg.toInt(),
                        animationSpec = androidx.compose.animation.core.tween(450),
                        label = "compteur1RM"
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("$chiffreAnime kg", style = styleGrosChiffre(44), color = TextePrincipal)
                            if (points.size >= 2) {
                                Text(
                                    "${if (variationKg >= 0) "+" else "−"}${fmtKg(kotlin.math.abs(variationKg))} kg",
                                    color = if (variationKg >= 0) VertEnergie else OrangeAccent,
                                    fontWeight = FontWeight.Bold, fontSize = 15.sp, style = StyleTabulaire
                                )
                            }
                        }
                        if (actifIdx != null) {
                            Text(
                                "${fmtCourt.format(Date(pointAffiche.dateMillis))} · ${fmtKg(pointAffiche.meilleurPoidsKg)}×${pointAffiche.meilleurReps}",
                                color = VertEnergie, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, style = StyleTabulaire
                            )
                        }
                    }
                }
                if (points.size >= 2) {
                    val vals = points.map { it.unRmKg }
                    val maxY = (vals.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
                    val minY = (vals.minOrNull() ?: 0.0)
                    val plage = (maxY - minY * 0.9).coerceAtLeast(1.0)
                    val palette = MonCoachPalette
                    Canvas(
                        Modifier.fillMaxWidth().height(130.dp)
                            .pointerInput(points.size) {
                                detectTapGestures { offset ->
                                    val idx = ((offset.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                                        .toInt().coerceIn(0, points.lastIndex)
                                    indexInspecte = if (indexInspecte == idx) null else idx
                                }
                            }
                    ) {
                        val couleurLigne = palette.texteTertiaire.copy(alpha = 0.25f)
                        listOf(0.08f, 0.5f, 0.92f).forEach { f ->
                            drawLine(couleurLigne, Offset(0f, size.height * f), Offset(size.width, size.height * f), strokeWidth = 1f)
                        }
                        val pasX = size.width / (points.size - 1).coerceAtLeast(1)
                        val coords = points.mapIndexed { i, pt ->
                            Offset(
                                x = i * pasX,
                                y = size.height - ((pt.unRmKg - minY * 0.9) / plage).toFloat() * (size.height - 20f) - 8f
                            )
                        }
                        val aire = Path().apply {
                            moveTo(coords.first().x, size.height)
                            coords.forEach { lineTo(it.x, it.y) }
                            lineTo(coords.last().x, size.height)
                            close()
                        }
                        drawPath(
                            path = aire,
                            brush = Brush.verticalGradient(
                                colors = listOf(palette.vertEnergie.copy(alpha = 0.28f), Color.Transparent),
                                startY = 0f,
                                endY = size.height
                            )
                        )
                        for (i in 1 until coords.size) {
                            drawLine(palette.vertEnergie, coords[i - 1], coords[i], strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                        }
                        coords.forEachIndexed { idx, pt ->
                            val sel = indexInspecte == idx
                            drawCircle(
                                if (sel) AccentAplat else palette.vertEnergie,
                                radius = if (sel) 6.dp.toPx() else 3.2.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                    val idxLabels = listOf(0, points.size / 2, points.size - 1).distinct()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        idxLabels.forEach { idx ->
                            Text(fmtCourt.format(Date(points[idx].dateMillis)), color = TexteTertiaire, fontSize = 11.sp, style = StyleTabulaire)
                        }
                    }
                } else {
                    Text("Fais au moins 2 séances avec cet exercice pour voir sa courbe.", fontSize = 13.sp, color = TexteDoux)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    val cible = Moteur.cibleSeriesParGroupe(profilActif)
    val seriesParGroupe = mutableMapOf<Groupe, Int>()
    historique.filter { it.dateMillis >= maintenant - 7 * jourMs }.forEach { seance ->
        seance.series.forEach { serie ->
            val g = Bibliotheque.parIdOuNull(serie.exerciceId)?.groupe ?: return@forEach
            seriesParGroupe[g] = (seriesParGroupe[g] ?: 0) + 1
        }
    }
    if (seriesParGroupe.isNotEmpty()) {
        val echelle = maxOf(cible.last, seriesParGroupe.values.maxOrNull() ?: 0, 1).toFloat()
        val retards = Groupe.values().filter { g ->
            val n = seriesParGroupe[g] ?: 0
            n in 1 until cible.first
        }
        CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Volume cette semaine", style = MaterialTheme.typography.titleSmall)
                    Text("séries · zone cible claire", color = TexteTertiaire, fontSize = 11.5.sp)
                }
                val ordreVolume = listOf(
                    Groupe.PECTORAUX, Groupe.DOS, Groupe.EPAULES, Groupe.BRAS,
                    Groupe.JAMBES, Groupe.ABDOS, Groupe.CARDIO, Groupe.MOBILITE
                )
                ordreVolume.forEach { g ->
                    val n = seriesParGroupe[g] ?: 0
                    if (n == 0 && g != Groupe.PECTORAUX && g != Groupe.DOS && g != Groupe.JAMBES) return@forEach
                    val enRetard = n in 1 until cible.first
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(g.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(76.dp), color = if (enRetard) OrangeAccent else TextePrincipal)
                        Box(
                            Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(6.dp)).background(Surface2)
                        ) {
                            Row(Modifier.fillMaxWidth().height(16.dp)) {
                                if (cible.first > 0) Spacer(Modifier.weight(cible.first.toFloat()))
                                Box(
                                    Modifier.weight((cible.last - cible.first).coerceAtLeast(1).toFloat())
                                        .height(16.dp)
                                        .background(AccentAplat.copy(alpha = 0.18f))
                                )
                                val reste = echelle - cible.last
                                if (reste > 0f) Spacer(Modifier.weight(reste))
                            }
                            Box(
                                Modifier.fillMaxWidth((n / echelle).coerceIn(0f, 1f)).height(16.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (enRetard) OrangeAccent else AccentAplat)
                            )
                        }
                        Text("$n", fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 13.sp, style = StyleTabulaire, color = if (enRetard) OrangeAccent else TextePrincipal)
                    }
                }
                if (retards.size == 1) {
                    val g = retards.first()
                    Text(
                        "${g.label} en retard : pense à cibler les ${g.label.lowercase()} à la prochaine séance.",
                        color = OrangeAccent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold
                    )
                } else if (retards.size > 1) {
                    Text(
                        retards.joinToString(", ") { it.label } + " en retard : vise au moins ${cible.first} séries par groupe cette semaine.",
                        color = OrangeAccent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold
                    )
                }

                // v7.0 : Action 1-Tap pour rattraper le premier groupe en retard
                if (retards.isNotEmpty() && onProgrammerPrevention != null) {
                    val exoRetard = Mentor.suggestionCorrectiveGroupe(retards.first(), profilActif, profilActif.equipement)
                    if (exoRetard != null) {
                        val deja = intentionPreventionId == exoRetard.id
                        Box(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (deja) VertEnergie.copy(alpha = 0.14f) else Surface2)
                                .border(1.dp, if (deja) VertEnergie else BordureFine, RoundedCornerShape(10.dp))
                                .clickable { onProgrammerPrevention(if (deja) null else exoRetard.id) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (deja) "✓ Rattrapage programmé : +2 séries ${exoRetard.nom} (toucher pour annuler)"
                                else "+ Programmer +2 séries de ${exoRetard.nom} à ma prochaine séance",
                                color = VertEnergie,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CarteRegulariteEtComparaison(historique: List<SeanceFaite>) {
    val jourMs = 86_400_000L
    val maintenant = System.currentTimeMillis()
    val joursEpoch = historique.map { Dates.jourEpochLocal(it.dateMillis) }.groupingBy { it }.eachCount()
    val aujourdhuiEpoch = Dates.jourEpochLocal(maintenant)
    val seances4Semaines = historique.count { it.dateMillis >= maintenant - 28 * jourMs }
    val lundiEpoch = Dates.jourEpochLocal(Dates.debutSemaineLundiMillis(maintenant))
    var vue12Semaines by remember { mutableStateOf(false) }
    val initiales = listOf("L", "M", "M", "J", "V", "S", "D")

    CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("$seances4Semaines", style = styleGrosChiffre(44), color = TextePrincipal)
                    Text("séances en 4 semaines", color = TexteDoux, fontSize = 13.sp)
                }
                Box(
                    Modifier.clip(CircleShape).background(Surface2)
                        .border(1.dp, BordureFine, CircleShape)
                        .clickable { vue12Semaines = !vue12Semaines }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        if (vue12Semaines) "Vue 4 sem." else "Vue 12 sem.",
                        color = VertEnergie, fontSize = 12.sp, fontWeight = FontWeight.Bold
                    )
                }
            }

            // En-têtes L M M J V S D centrés sur toute la largeur de la carte
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                initiales.forEach { lettre ->
                    Box(Modifier.width(34.dp), contentAlignment = Alignment.Center) {
                        Text(lettre, color = TexteTertiaire, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            val nbSemaines = if (vue12Semaines) 11 else 3
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (semaine in nbSemaines downTo 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        for (jour in 0..6) {
                            val epoch = lundiEpoch - semaine * 7 + jour
                            val nb = joursEpoch[epoch] ?: 0
                            val formeCarre = RoundedCornerShape(7.dp)
                            when {
                                epoch > aujourdhuiEpoch -> {
                                    val palette = MonCoachPalette
                                    Box(Modifier.width(34.dp).height(22.dp)) {
                                        Canvas(Modifier.fillMaxSize()) {
                                            drawRoundRect(
                                                color = palette.texteTertiaire,
                                                style = Stroke(
                                                    width = 1.2.dp.toPx(),
                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                                                ),
                                                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                                            )
                                        }
                                    }
                                }
                                else -> Box(
                                    Modifier.width(34.dp).height(22.dp).clip(formeCarre)
                                        .background(
                                            when {
                                                nb >= 3 -> AccentAplat
                                                nb == 2 -> VertEnergie.copy(alpha = 0.75f)
                                                nb == 1 -> VertEnergie.copy(alpha = 0.42f)
                                                else -> Surface2
                                            }
                                        )
                                        .then(
                                            if (epoch == aujourdhuiEpoch)
                                                Modifier.border(2.dp, AccentAplat, formeCarre)
                                            else Modifier
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))

    val volCetteSemaine = historique.filter { it.dateMillis >= maintenant - 7 * jourMs }.sumOf { it.volumeKg }
    val volSemainePrec = historique.filter { it.dateMillis in (maintenant - 14 * jourMs) until (maintenant - 7 * jourMs) }.sumOf { it.volumeKg }
    val nbCetteSemaine = historique.count { it.dateMillis >= maintenant - 7 * jourMs }
    val nbSemainePrec = historique.count { it.dateMillis in (maintenant - 14 * jourMs) until (maintenant - 7 * jourMs) }
    fun ecart(actuel: Double, precedent: Double): String {
        if (precedent <= 0.0) return if (actuel > 0) "(nouveau)" else ""
        val pct = ((actuel - precedent) / precedent * 100).toInt()
        return if (pct >= 0) "(+$pct % vs 7 j préc.)" else "($pct % vs 7 j préc.)"
    }
    CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("7 derniers jours vs 7 précédents", style = MaterialTheme.typography.titleSmall)
            Text("Séances : $nbCetteSemaine vs $nbSemainePrec", fontSize = 14.sp, style = StyleTabulaire)
            Text(
                "Volume : ${formatMilliers(volCetteSemaine)}\u00A0kg vs ${formatMilliers(volSemainePrec)}\u00A0kg ${ecart(volCetteSemaine, volSemainePrec)}",
                fontSize = 13.5.sp,
                style = StyleTabulaire
            )
        }
    }
}

private fun LazyListScope.sectionSanctuaireGardiens(
    profilActif: Profil,
    historique: List<SeanceFaite>,
    famille: List<Pair<Profil, List<SeanceFaite>>>,
    couronneTribu: Boolean,
    onChangerCompagnon: ((EspeceCompagnon, Boolean) -> Unit)?,
    accessoireGardien: AccessoireGardien,
    bonusCoopTotal: Int,
    onChoisirAccessoire: ((AccessoireGardien) -> Unit)?
) {
    val etatActif = Compagnons.calculer(profilActif, historique, couronneTribu)
    val stades = Compagnons.tousLesStades(profilActif.especeCompagnon)
    val couleurEspece = Color(profilActif.especeCompagnon.couleurHex)
    val debloques = AccessoiresGardien.debloques(historique, etatActif, bonusCoopTotal)

    item {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Sanctuaire des Gardiens", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text(
                "Glisse horizontalement sur la carte · Zéro régression",
                color = TexteDoux,
                fontSize = 12.sp
            )
        }
    }

    item {
        CarteCompagnonHolo(
            etat = etatActif,
            profil = profilActif,
            animer = true,
            accessoire = if (accessoireGardien in debloques) accessoireGardien else AccessoireGardien.AUCUN
        )
    }

    if (onChoisirAccessoire != null) {
        item {
            CarteAccessoiresGardien(
                selection = accessoireGardien,
                debloques = debloques,
                onChoisir = onChoisirAccessoire
            )
        }
    }

    item {
        Text(
            "Évolution de la lignée ${etatActif.espece.label}",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.5.sp
        )
    }

    items(stades.chunked(2), key = { paire -> paire.joinToString("|") { it.niveau.toString() } }) { paire ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            paire.forEach { st ->
                val debloque = etatActif.stade.niveau >= st.niveau
                val courant = etatActif.stade.niveau == st.niveau
                val etatApercu = EtatCompagnon(
                    espece = etatActif.espece,
                    stade = st,
                    prochainStade = null,
                    semainesXp = st.palierSemaines,
                    progressionVersSuivant = 1f,
                    affinite = etatActif.affinite,
                    humeur = com.leoy.moncoach.data.HumeurCompagnon.EN_FORME,
                    chromatique = false,
                    semainesConsecutives = 0,
                    couronneTribu = false,
                    modeSobre = false,
                    xpPoints = 0
                )
                CarteMonCoach(
                    modifier = Modifier.weight(1f),
                    couleur = if (courant) couleurEspece.copy(alpha = 0.14f) else Surface
                ) {
                    Column(
                        Modifier.padding(10.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(if (debloque) Modifier else Modifier.alpha(0.28f)) {
                            PortraitCompagnon(etat = etatApercu, taille = 78.dp, animer = false)
                        }
                        Text(
                            if (debloque) st.nom else "Stade ${st.niveau}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (courant) couleurEspece else TextePrincipal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (st.niveau == 0) "Semaine 0" else "Sem. ${st.palierSemaines.toInt()}+",
                            fontSize = 11.5.sp,
                            color = if (debloque) VertEnergie else TexteDoux,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            if (paire.size == 1) Spacer(Modifier.weight(1f))
        }
    }

    if (famille.size >= 2) {
        item {
            Spacer(Modifier.height(4.dp))
            Text("Escouade Familiale", fontWeight = FontWeight.ExtraBold, fontSize = 16.5.sp)
        }
        items(famille, key = { "esc_${it.first.id}" }) { (membre, histM) ->
            val etatM = Compagnons.calculer(membre, histM, couronneTribu)
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(12.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PortraitCompagnon(etat = etatM, taille = 54.dp, animer = false)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${membre.nomAffiche()} · ${etatM.stade.nom}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TextePrincipal
                        )
                        Text(
                            "Lignée ${etatM.espece.label} · Stade ${etatM.stade.niveau}/5" +
                                if (etatM.chromatique) " · Chroma ✨" else "",
                            fontSize = 12.sp,
                            color = TexteDoux
                        )
                    }
                    if (couronneTribu) {
                        Pastille("♛ Tribu", couleur = Color(0xFFFACC15))
                    }
                }
            }
        }
    }

    if (onChangerCompagnon != null) {
        item {
            Spacer(Modifier.height(4.dp))
            CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.padding(14.dp)) {
                    SelecteurEspeceCompagnon(
                        selection = profilActif.especeCompagnon,
                        onChoisir = { onChangerCompagnon(it, profilActif.modeHoloSobriete) },
                        modeSobre = profilActif.modeHoloSobriete,
                        onModeSobreChange = if (!profilActif.estJunior()) ({ onChangerCompagnon(profilActif.especeCompagnon, it) }) else null
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CarteAccessoiresGardien(
    selection: AccessoireGardien,
    debloques: Set<AccessoireGardien>,
    onChoisir: (AccessoireGardien) -> Unit
) {
    val palette = MonCoachPalette
    CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Accessoires du Gardien", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = palette.vertEnergie)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccessoireGardien.values().forEach { acc ->
                    val ok = acc in debloques
                    val sel = acc == selection
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) AccentAplat else palette.surface2)
                            .border(1.dp, if (sel) AccentAplat else palette.bordureFine, RoundedCornerShape(12.dp))
                            .clickable(enabled = ok) { onChoisir(acc) }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Column {
                            Text(
                                if (ok) acc.label else "🔒 ${acc.label}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) TexteSurAccent else if (ok) palette.textePrincipal else palette.texteTertiaire
                            )
                            Text(
                                acc.conditionLabel,
                                fontSize = 10.sp,
                                color = if (sel) TexteSurAccent.copy(alpha = 0.85f) else palette.texteDoux
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.sectionTropheesSpeciaux(
    trophees: List<com.leoy.moncoach.data.TropheeSpecial>
) {
    item {
        Spacer(Modifier.height(4.dp))
        Text("Salle des Trophées Spéciaux", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
    }
    items(trophees, key = { it.id }) { t ->
        CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(12.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        if (t.obtenu) "🏆 ${t.titre}" else t.titre,
                        fontWeight = FontWeight.Bold,
                        color = if (t.obtenu) VertEnergie else TextePrincipal,
                        fontSize = 14.sp
                    )
                    Text(t.description, color = TexteDoux, fontSize = 12.sp)
                }
                Pastille(
                    texte = t.progres,
                    couleur = if (t.obtenu) VertEnergie else TexteTertiaire
                )
            }
        }
    }
}

private fun LazyListScope.sectionCoffretCoupons(
    etoilesDispo: Int,
    couponsFamille: List<CouponFamille>,
    couponsUtilises: List<CouponUtilise>,
    aMotDePasseParental: Boolean,
    onEncaisserCoupon: ((CouponFamille, String?) -> Boolean)?,
    onAjouterCoupon: ((String, Int, String?) -> Boolean)?,
    onSupprimerCoupon: ((String, String?) -> Boolean)?
) {
    if (onEncaisserCoupon == null) return
    item {
        var couponAReclamer by remember { mutableStateOf<CouponFamille?>(null) }
        var couponASupprimer by remember { mutableStateOf<CouponFamille?>(null) }
        var montreAjoutCoupon by remember { mutableStateOf(false) }
        var statutCoupon by remember { mutableStateOf<String?>(null) }

        couponAReclamer?.let { cible ->
            var mdp by remember { mutableStateOf("") }
            var err by remember { mutableStateOf<String?>(null) }
            AlertDialog(
                onDismissRequest = { couponAReclamer = null },
                title = { Text("Valider ce coupon ?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${cible.titre} — coût : ★ ${cible.coutEtoiles}", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Tes séances enregistrées restent intactes : seules tes étoiles disponibles diminuent.",
                            color = TexteDoux,
                            fontSize = 12.sp
                        )
                        if (aMotDePasseParental) {
                            OutlinedTextField(
                                value = mdp,
                                onValueChange = { mdp = it.take(32); err = null },
                                label = { Text("Mot de passe parental") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        err?.let { Text(it, color = OrangeAccent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (onEncaisserCoupon(cible, if (aMotDePasseParental) mdp else null)) {
                            statutCoupon = "Coupon « ${cible.titre} » débloqué !"
                            couponAReclamer = null
                        } else {
                            err = if (aMotDePasseParental) "Mot de passe incorrect ou étoiles insuffisantes." else "Étoiles insuffisantes."
                        }
                    }) { Text("Valider") }
                },
                dismissButton = {
                    TextButton(onClick = { couponAReclamer = null }) { Text("Annuler") }
                }
            )
        }

        couponASupprimer?.let { cible ->
            var mdp by remember { mutableStateOf("") }
            var err by remember { mutableStateOf<String?>(null) }
            AlertDialog(
                onDismissRequest = { couponASupprimer = null },
                title = { Text("Retirer « ${cible.titre} » ?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (aMotDePasseParental) {
                            OutlinedTextField(
                                value = mdp,
                                onValueChange = { mdp = it.take(32); err = null },
                                label = { Text("Mot de passe parental") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text("Ce coupon sera retiré de la liste familiale.", color = TexteDoux, fontSize = 13.sp)
                        }
                        err?.let { Text(it, color = OrangeAccent, fontSize = 12.5.sp) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val ok = onSupprimerCoupon?.invoke(cible.id, if (aMotDePasseParental) mdp else null) ?: false
                        if (ok) couponASupprimer = null else err = "Mot de passe incorrect."
                    }) { Text("Supprimer") }
                },
                dismissButton = {
                    TextButton(onClick = { couponASupprimer = null }) { Text("Annuler") }
                }
            )
        }

        if (montreAjoutCoupon && onAjouterCoupon != null) {
            var titre by remember { mutableStateOf("") }
            var coutTxt by remember { mutableStateOf("5") }
            var mdp by remember { mutableStateOf("") }
            var err by remember { mutableStateOf<String?>(null) }
            AlertDialog(
                onDismissRequest = { montreAjoutCoupon = false },
                title = { Text("Nouveau coupon famille") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = titre,
                            onValueChange = { titre = it.take(40); err = null },
                            label = { Text("Récompense (ex. Soirée crêpes)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = coutTxt,
                            onValueChange = { coutTxt = it.filter { c -> c.isDigit() }.take(2); err = null },
                            label = { Text("Coût en étoiles (1 à 50)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (aMotDePasseParental) {
                            OutlinedTextField(
                                value = mdp,
                                onValueChange = { mdp = it.take(32); err = null },
                                label = { Text("Mot de passe parental") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        err?.let { Text(it, color = OrangeAccent, fontSize = 12.5.sp) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val cout = coutTxt.toIntOrNull()
                        when {
                            titre.isBlank() -> err = "Entre un titre de récompense."
                            cout == null || cout !in 1..50 -> err = "Coût entre 1 et 50 étoiles."
                            !onAjouterCoupon(titre, cout, if (aMotDePasseParental) mdp else null) -> err = "Mot de passe parental incorrect."
                            else -> {
                                montreAjoutCoupon = false
                                statutCoupon = "Coupon ajouté !"
                            }
                        }
                    }) { Text("Ajouter") }
                },
                dismissButton = {
                    TextButton(onClick = { montreAjoutCoupon = false }) { Text("Annuler") }
                }
            )
        }

        CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Coffret Coupons Famille", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = OrangeAccent)
                    Pastille("★ $etoilesDispo dispo", couleur = OrangeAccent)
                }
                Text(
                    "Échange tes étoiles contre de vraies récompenses validées par tes parents.",
                    color = TexteDoux,
                    fontSize = 12.sp
                )
                statutCoupon?.let {
                    Text(it, color = VertEnergie, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
                if (couponsFamille.isEmpty()) {
                    Text("Aucun coupon configuré pour l'instant.", color = TexteDoux, fontSize = 12.5.sp)
                } else {
                    couponsFamille.forEach { coupon ->
                        val assez = etoilesDispo >= coupon.coutEtoiles
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Surface2)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(coupon.titre, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Text("★ ${coupon.coutEtoiles} étoiles", color = OrangeAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (onSupprimerCoupon != null) {
                                TextButton(onClick = { couponASupprimer = coupon }) {
                                    Text("×", color = TexteTertiaire, fontSize = 16.sp)
                                }
                            }
                            BoutonSecondaire(
                                texte = if (assez) "Échanger" else "★ ${coupon.coutEtoiles}",
                                onClick = { if (assez) couponAReclamer = coupon },
                                hauteur = 40.dp,
                                couleurTexte = if (assez) VertEnergie else TexteTertiaire
                            )
                        }
                    }
                }
                if (onAjouterCoupon != null) {
                    BoutonSecondaire(
                        texte = "+ Ajouter un coupon (parents)",
                        onClick = { montreAjoutCoupon = true },
                        modifier = Modifier.fillMaxWidth(),
                        hauteur = 42.dp
                    )
                }
                if (couponsUtilises.isNotEmpty()) {
                    Text(
                        "Dernier coupon débloqué : ${couponsUtilises.first().titre} (${couponsUtilises.size} au total)",
                        color = VertEnergie,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CarteBossTribu(boss: BossTribuSemaine) {
    CarteMonCoach(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("BOSS DE LA TRIBU", color = RoseAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(boss.nom, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = TextePrincipal)
                }
                Pastille(
                    texte = if (boss.vaincu) "Vaincu !" else "${boss.pvRestants}/${boss.pvMax} PV",
                    couleur = if (boss.vaincu) VertEnergie else RoseAccent
                )
            }
            Text(boss.sousTitre, color = TexteDoux, fontSize = 12.sp)
            Box(
                Modifier.fillMaxWidth().height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Surface2)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(if (boss.vaincu) 1f else boss.fractionVie.coerceAtLeast(0.04f))
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (boss.vaincu) VertEnergie else RoseAccent)
                )
            }
            Text(boss.message, color = if (boss.vaincu) VertEnergie else TexteDoux, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}
