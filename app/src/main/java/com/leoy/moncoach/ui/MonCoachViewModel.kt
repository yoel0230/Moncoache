package com.leoy.moncoach.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.leoy.moncoach.data.AccessoireGardien
import com.leoy.moncoach.data.Autocollant
import com.leoy.moncoach.data.CheckInJour
import com.leoy.moncoach.data.Compagnons
import com.leoy.moncoach.data.CouponFamille
import com.leoy.moncoach.data.CouponUtilise
import com.leoy.moncoach.data.CouponsFamille
import com.leoy.moncoach.data.DefiFinisherGroupe
import com.leoy.moncoach.data.EspeceCompagnon
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.ModeSeance
import com.leoy.moncoach.data.ModeTheme
import com.leoy.moncoach.data.Pesee
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.RoutineFavorite
import com.leoy.moncoach.data.SauvegardeJson
import com.leoy.moncoach.data.SeanceEnCours
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.Store
import com.leoy.moncoach.data.StyleMentor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class OngletApp(val label: String) {
    ACCUEIL("Accueil"),
    SEANCE("Séance"),
    EXERCICES("Exercices"),
    PROGRES("Progrès"),
    PROFIL("Profil")
}

data class EtatUiMonCoach(
    val profils: List<Profil> = emptyList(),
    val actifId: String? = null,
    val historique: List<SeanceFaite> = emptyList(),
    val autocollants: Map<String, Autocollant> = emptyMap(),
    val pesees: List<Pesee> = emptyList(),
    val routinesFavorites: List<RoutineFavorite> = emptyList(),
    val intentionPreventionId: String? = null,
    val bonusCoopSemaine: Int = 0,
    val bonusCoopTotal: Int = 0,
    val etoilesBonus: Int = 0,
    val defiSurpriseFaitAujourdhui: Boolean = false,
    val couponsFamille: List<CouponFamille> = CouponsFamille.DEFAUT,
    val couponsUtilises: List<CouponUtilise> = emptyList(),
    val accessoireGardien: AccessoireGardien = AccessoireGardien.AUCUN,
    val groupeFinisher: DefiFinisherGroupe? = null,
    val familleHistoriques: List<Pair<Profil, List<SeanceFaite>>> = emptyList(),
    val modeJour: ModeSeance = ModeSeance.SALLE,
    val checkInJour: CheckInJour = CheckInJour(),
    val coachVocal: Boolean = false,
    val modeTheme: ModeTheme = ModeTheme.SYSTEME,
    val aMotDePasseParental: Boolean = false,
    val enCours: SeanceEnCours? = null,
    val seance: EtatSeance? = null,
    val seanceGroupe: EtatSeanceGroupe? = null,
    val montreSeanceLibre: Boolean = false,
    val onglet: OngletApp = OngletApp.ACCUEIL,
    val sanctuaireToken: Int = 0,
    val selectionFaite: Boolean = false,
    val montreSelection: Boolean = false,
    val enCreation: Boolean = false,
    val enEdition: Profil? = null
) {
    val actif: Profil?
        get() = profils.firstOrNull { it.id == actifId } ?: profils.firstOrNull()
}

class MonCoachViewModel(private val store: Store) : ViewModel() {

    private val _ui = MutableStateFlow(chargerEtatInitial())
    val ui: StateFlow<EtatUiMonCoach> = _ui.asStateFlow()

    private fun chargerEtatInitial(): EtatUiMonCoach {
        val profils = store.chargerProfils()
        val actifId = store.idActif()
        val actif = profils.firstOrNull { it.id == actifId } ?: profils.firstOrNull()
        val historique = if (actif != null) store.chargerHistorique(actif.id) else emptyList()
        val autocollants = if (actif != null) store.chargerAutocollants(actif.id) else emptyMap()
        val pesees = if (actif != null) store.chargerPesees(actif.id) else emptyList()
        val routines = if (actif != null) store.chargerRoutinesFavorites(actif.id) else emptyList()
        val prevention = if (actif != null) store.intentionPrevention(actif.id) else null
        val modeJour = if (actif != null) store.modeDuJour(actif.id) ?: actif.modeParDefaut() else ModeSeance.SALLE
        val enCours = if (actif != null) store.chargerEnCours(actif.id) else null
        val famille = profils.map { it to store.chargerHistorique(it.id) }
        return EtatUiMonCoach(
            profils = profils,
            actifId = actifId,
            historique = historique,
            autocollants = autocollants,
            pesees = pesees,
            routinesFavorites = routines,
            intentionPreventionId = prevention,
            bonusCoopSemaine = store.bonusCoopSemaine(),
            bonusCoopTotal = store.bonusCoopTotal(),
            etoilesBonus = if (actif != null) store.etoilesBonus(actif.id) else 0,
            defiSurpriseFaitAujourdhui = if (actif != null) store.defiSurpriseFaitAujourdhui(actif.id) else false,
            couponsFamille = store.couponsFamille(),
            couponsUtilises = if (actif != null) store.couponsUtilises(actif.id) else emptyList(),
            accessoireGardien = if (actif != null) store.accessoireGardien(actif.id) else AccessoireGardien.AUCUN,
            familleHistoriques = famille,
            modeJour = modeJour,
            coachVocal = store.coachVocalActif(),
            modeTheme = store.modeTheme(),
            aMotDePasseParental = store.aMotDePasseParental(),
            enCours = enCours
        )
    }

    private fun rechargerFamille(profils: List<Profil>): List<Pair<Profil, List<SeanceFaite>>> =
        profils.map { it to store.chargerHistorique(it.id) }

    fun choisirOnglet(onglet: OngletApp) {
        _ui.update { it.copy(onglet = onglet) }
    }

    fun choisirProfil(p: Profil) {
        store.definirActif(p.id)
        val hist = store.chargerHistorique(p.id)
        val stickers = store.chargerAutocollants(p.id)
        val pesees = store.chargerPesees(p.id)
        val routines = store.chargerRoutinesFavorites(p.id)
        val prevention = store.intentionPrevention(p.id)
        val mode = store.modeDuJour(p.id) ?: p.modeParDefaut()
        val enCours = store.chargerEnCours(p.id)
        _ui.update {
            it.copy(
                actifId = p.id,
                historique = hist,
                autocollants = stickers,
                pesees = pesees,
                routinesFavorites = routines,
                intentionPreventionId = prevention,
                etoilesBonus = store.etoilesBonus(p.id),
                defiSurpriseFaitAujourdhui = store.defiSurpriseFaitAujourdhui(p.id),
                couponsFamille = store.couponsFamille(),
                couponsUtilises = store.couponsUtilises(p.id),
                accessoireGardien = store.accessoireGardien(p.id),
                bonusCoopTotal = store.bonusCoopTotal(),
                modeJour = mode,
                checkInJour = CheckInJour(),
                enCours = enCours,
                seance = null,
                seanceGroupe = null,
                groupeFinisher = null,
                montreSeanceLibre = false,
                onglet = OngletApp.ACCUEIL,
                selectionFaite = true,
                montreSelection = false
            )
        }
    }

    fun ouvrirCreation(ouvert: Boolean) {
        _ui.update { it.copy(enCreation = ouvert) }
    }

    fun ouvrirEdition(profil: Profil?) {
        _ui.update { it.copy(enEdition = profil) }
    }

    fun ouvrirSelectionProfils(ouvert: Boolean) {
        _ui.update { it.copy(montreSelection = ouvert) }
    }

    fun creerProfil(nouveau: Profil) {
        val sauve = store.sauverProfil(nouveau)
        val profils = store.chargerProfils()
        _ui.update {
            it.copy(
                profils = profils,
                familleHistoriques = rechargerFamille(profils),
                enCreation = false
            )
        }
        choisirProfil(sauve)
    }

    fun modifierProfil(maj: Profil) {
        val ancien = _ui.value.profils.firstOrNull { it.id == maj.id }
        store.sauverProfil(maj)
        val profils = store.chargerProfils()
        val actifId = _ui.value.actif?.id
        val modeMaj = if (maj.id == actifId && ancien != null && ancien.equipement != maj.equipement) {
            maj.modeParDefaut()
        } else _ui.value.modeJour
        _ui.update {
            it.copy(
                profils = profils,
                familleHistoriques = rechargerFamille(profils),
                enEdition = null,
                modeJour = modeMaj,
                actifId = if (maj.id == actifId) maj.id else it.actifId
            )
        }
    }

    fun completerProfilHeritage(profil: Profil, age: Int, poids: Double) {
        val maj = profil.copy(age = age, poidsKg = poids)
        store.sauverProfil(maj)
        val profils = store.chargerProfils()
        _ui.update {
            it.copy(
                profils = profils,
                familleHistoriques = rechargerFamille(profils),
                onglet = OngletApp.ACCUEIL
            )
        }
    }

    fun supprimerProfil(p: Profil) {
        val supprimeActif = p.id == _ui.value.actifId
        store.supprimerProfil(p.id)
        val profils = store.chargerProfils()
        if (supprimeActif) {
            val nouveauActifId = store.idActif()
            val nouveauActif = profils.firstOrNull { it.id == nouveauActifId }
            _ui.update {
                it.copy(
                    profils = profils,
                    familleHistoriques = rechargerFamille(profils),
                    actifId = nouveauActifId,
                    historique = nouveauActifId?.let { id -> store.chargerHistorique(id) } ?: emptyList(),
                    autocollants = nouveauActifId?.let { id -> store.chargerAutocollants(id) } ?: emptyMap(),
                    pesees = nouveauActifId?.let { id -> store.chargerPesees(id) } ?: emptyList(),
                    routinesFavorites = nouveauActifId?.let { id -> store.chargerRoutinesFavorites(id) } ?: emptyList(),
                    intentionPreventionId = nouveauActifId?.let { id -> store.intentionPrevention(id) },
                    etoilesBonus = nouveauActifId?.let { id -> store.etoilesBonus(id) } ?: 0,
                    defiSurpriseFaitAujourdhui = nouveauActifId?.let { id -> store.defiSurpriseFaitAujourdhui(id) } ?: false,
                    couponsUtilises = nouveauActifId?.let { id -> store.couponsUtilises(id) } ?: emptyList(),
                    accessoireGardien = nouveauActifId?.let { id -> store.accessoireGardien(id) } ?: AccessoireGardien.AUCUN,
                    modeJour = nouveauActif?.let { a -> store.modeDuJour(a.id) ?: a.modeParDefaut() } ?: ModeSeance.SALLE,
                    checkInJour = CheckInJour(),
                    enCours = nouveauActifId?.let { id -> store.chargerEnCours(id) },
                    seance = null,
                    seanceGroupe = null,
                    groupeFinisher = null
                )
            }
        } else {
            _ui.update {
                it.copy(
                    profils = profils,
                    familleHistoriques = rechargerFamille(profils),
                    seanceGroupe = null,
                    groupeFinisher = null
                )
            }
        }
    }

    fun changerModeJour(mode: ModeSeance) {
        val p = _ui.value.actif ?: return
        store.sauverModeDuJour(p.id, mode)
        _ui.update { it.copy(modeJour = mode) }
    }

    fun majCheckIn(checkIn: CheckInJour) {
        _ui.update { it.copy(checkInJour = checkIn) }
    }

    fun demarrerSeance(jour: JourProgramme) {
        val p = _ui.value.actif ?: return
        store.effacerEnCours(p.id)
        val etat = EtatSeance(jour)
        etat.autocollants = _ui.value.autocollants
        if (jour.exercices.isNotEmpty()) {
            etat.reps = jour.exercices.first().repsCible
            etat.poids = jour.exercices.first().chargeSuggereeKg ?: 0.0
        }
        _ui.update {
            it.copy(
                enCours = null,
                seance = etat,
                onglet = OngletApp.SEANCE
            )
        }
    }

    fun reprendreSeance(jourEnCours: JourProgramme?) {
        val p = _ui.value.actif ?: return
        val snap = _ui.value.enCours
        val etat = if (snap != null && jourEnCours != null) EtatSeance.restaurer(jourEnCours, snap, p) else null
        if (etat == null) {
            store.effacerEnCours(p.id)
            _ui.update { it.copy(enCours = null) }
        } else {
            etat.autocollants = _ui.value.autocollants
            _ui.update {
                it.copy(
                    seance = etat,
                    onglet = OngletApp.SEANCE
                )
            }
        }
    }

    fun abandonnerEnCours() {
        val p = _ui.value.actif ?: return
        store.effacerEnCours(p.id)
        _ui.update { it.copy(enCours = null) }
    }

    fun terminerSeance(faite: SeanceFaite) {
        val p = _ui.value.actif ?: return
        store.ajouterSeance(p.id, faite)
        store.effacerEnCours(p.id)
        val hist = store.chargerHistorique(p.id)
        val prevId = _ui.value.intentionPreventionId
        if (prevId != null && faite.series.any { it.exerciceId == prevId }) {
            store.definirIntentionPrevention(p.id, null)
        }
        val nouveauMaxStade = Compagnons.calculer(p, hist).stade.niveau
        val majCycle = if (p.debutCycleMillis == 0L) faite.dateMillis else p.debutCycleMillis
        val majStade = maxOf(p.meilleurStadeCompagnon, nouveauMaxStade)
        if (majCycle != p.debutCycleMillis || majStade != p.meilleurStadeCompagnon) {
            store.sauverProfil(p.copy(debutCycleMillis = majCycle, meilleurStadeCompagnon = majStade))
        }
        val profils = store.chargerProfils()
        _ui.update {
            it.copy(
                profils = profils,
                historique = hist,
                familleHistoriques = rechargerFamille(profils),
                intentionPreventionId = store.intentionPrevention(p.id),
                enCours = null,
                seance = null,
                checkInJour = CheckInJour(),
                onglet = OngletApp.ACCUEIL
            )
        }
    }

    fun abandonnerSeanceActive() {
        val p = _ui.value.actif ?: return
        store.effacerEnCours(p.id)
        _ui.update { it.copy(enCours = null, seance = null, onglet = OngletApp.ACCUEIL) }
    }

    fun mettreEnPauseSeance() {
        val p = _ui.value.actif ?: return
        val enCours = store.chargerEnCours(p.id)
        _ui.update { it.copy(enCours = enCours, seance = null, onglet = OngletApp.ACCUEIL) }
    }

    fun sauverInstantane(snap: SeanceEnCours) {
        val p = _ui.value.actif ?: return
        store.sauverEnCours(p.id, snap)
    }

    fun majAutocollants(nouvelle: Map<String, Autocollant>) {
        val p = _ui.value.actif ?: return
        store.sauverAutocollants(p.id, nouvelle)
        _ui.update { it.copy(autocollants = nouvelle) }
    }

    fun exclureExercice(exoId: String) {
        val p = _ui.value.actif ?: return
        val maj = p.copy(exercicesExclus = p.exercicesExclus + exoId)
        store.sauverProfil(maj)
        val profils = store.chargerProfils()
        _ui.update { it.copy(profils = profils, familleHistoriques = rechargerFamille(profils)) }
    }

    fun restaurerExclusion(exoId: String) {
        val p = _ui.value.actif ?: return
        val maj = p.copy(exercicesExclus = p.exercicesExclus - exoId)
        store.sauverProfil(maj)
        val profils = store.chargerProfils()
        _ui.update { it.copy(profils = profils, familleHistoriques = rechargerFamille(profils)) }
    }

    fun majLimites(nouvelles: Set<String>) {
        val p = _ui.value.actif ?: return
        val maj = p.copy(limites = nouvelles)
        store.sauverProfil(maj)
        val profils = store.chargerProfils()
        _ui.update { it.copy(profils = profils, familleHistoriques = rechargerFamille(profils)) }
    }

    fun majStyleMentor(style: StyleMentor) {
        val p = _ui.value.actif ?: return
        val maj = p.copy(styleMentor = style)
        store.sauverProfil(maj)
        val profils = store.chargerProfils()
        _ui.update { it.copy(profils = profils, familleHistoriques = rechargerFamille(profils)) }
    }

    fun majCompagnon(espece: EspeceCompagnon, modeSobre: Boolean) {
        val p = _ui.value.actif ?: return
        val maj = p.copy(especeCompagnon = espece, modeHoloSobriete = modeSobre)
        store.sauverProfil(maj)
        val profils = store.chargerProfils()
        _ui.update { it.copy(profils = profils, familleHistoriques = rechargerFamille(profils)) }
    }

    fun ouvrirSanctuaireGardiens() {
        _ui.update {
            it.copy(
                onglet = OngletApp.PROGRES,
                sanctuaireToken = it.sanctuaireToken + 1
            )
        }
    }

    fun effacerHistoriqueProtege(motDePasse: String?): Boolean {
        if (!store.verifierMotDePasseParental(motDePasse.orEmpty())) return false
        effacerHistorique()
        return true
    }

    fun definirMotDePasseParental(nouveau: String, ancien: String? = null): Boolean {
        val ok = store.definirMotDePasseParental(nouveau, ancien)
        if (ok) _ui.update { it.copy(aMotDePasseParental = store.aMotDePasseParental()) }
        return ok
    }

    fun supprimerMotDePasseParental(ancien: String): Boolean {
        val ok = store.supprimerMotDePasseParental(ancien)
        if (ok) _ui.update { it.copy(aMotDePasseParental = store.aMotDePasseParental()) }
        return ok
    }

    fun effacerHistorique() {
        val p = _ui.value.actif ?: return
        store.effacerHistorique(p.id)
        store.effacerEnCours(p.id)
        if (p.debutCycleMillis != 0L || p.meilleurStadeCompagnon != 0) {
            store.sauverProfil(p.copy(debutCycleMillis = 0L, meilleurStadeCompagnon = 0))
        }
        val profils = store.chargerProfils()
        _ui.update {
            it.copy(
                profils = profils,
                historique = emptyList(),
                enCours = null,
                familleHistoriques = rechargerFamille(profils)
            )
        }
    }

    fun ajouterPesee(poidsKg: Double) {
        val p = _ui.value.actif ?: return
        val pesee = Pesee(System.currentTimeMillis(), poidsKg)
        store.ajouterPesee(p.id, pesee)
        val majProfil = p.copy(poidsKg = poidsKg)
        store.sauverProfil(majProfil)
        val profils = store.chargerProfils()
        _ui.update {
            it.copy(
                profils = profils,
                pesees = store.chargerPesees(p.id),
                familleHistoriques = rechargerFamille(profils)
            )
        }
    }

    fun basculerCoachVocal() {
        val nouveau = !_ui.value.coachVocal
        store.definirCoachVocal(nouveau)
        _ui.update { it.copy(coachVocal = nouveau) }
    }

    fun definirModeTheme(mode: ModeTheme) {
        store.definirModeTheme(mode)
        _ui.update { it.copy(modeTheme = mode) }
    }

    fun ouvrirSeanceLibre(ouvert: Boolean) {
        _ui.update { it.copy(montreSeanceLibre = ouvert) }
    }

    fun demarrerSeanceGroupe(membresEtJours: List<Pair<Profil, JourProgramme>>) {
        if (membresEtJours.size < 2) return
        val actifId = _ui.value.actif?.id
        val etats = membresEtJours.map { (membre, jour) ->
            val etat = EtatSeance(jour).apply {
                autocollants = if (membre.id == actifId) _ui.value.autocollants else store.chargerAutocollants(membre.id)
                if (jour.exercices.isNotEmpty()) {
                    reps = jour.exercices.first().repsCible
                    poids = jour.exercices.first().chargeSuggereeKg ?: 0.0
                }
            }
            membre to etat
        }
        _ui.update {
            it.copy(
                seance = null,
                seanceGroupe = EtatSeanceGroupe(etats),
                groupeFinisher = null,
                onglet = OngletApp.SEANCE
            )
        }
    }

    fun historiquePour(profilId: String): List<SeanceFaite> =
        _ui.value.familleHistoriques.firstOrNull { it.first.id == profilId }?.second
            ?: store.chargerHistorique(profilId)

    fun majAutocollantsPour(profilId: String, nouvelle: Map<String, Autocollant>) {
        store.sauverAutocollants(profilId, nouvelle)
        if (_ui.value.actif?.id == profilId) {
            _ui.update { it.copy(autocollants = nouvelle) }
        }
    }

    fun terminerSeanceGroupePour(profilId: String, faite: SeanceFaite) {
        val groupe = _ui.value.seanceGroupe ?: return
        if (groupe.estTermine(profilId)) return
        val cible = groupe.participants.firstOrNull { it.id == profilId } ?: return
        store.ajouterSeance(profilId, faite)
        val histCible = store.chargerHistorique(profilId)
        val nouveauMaxStade = Compagnons.calculer(cible, histCible).stade.niveau
        val majCycle = if (cible.debutCycleMillis == 0L) faite.dateMillis else cible.debutCycleMillis
        val majStade = maxOf(cible.meilleurStadeCompagnon, nouveauMaxStade)
        if (majCycle != cible.debutCycleMillis || majStade != cible.meilleurStadeCompagnon) {
            store.sauverProfil(cible.copy(debutCycleMillis = majCycle, meilleurStadeCompagnon = majStade))
        }
        val toutFini = groupe.marquerTermine(profilId)

        val profils = store.chargerProfils()
        val actifId = _ui.value.actif?.id
        val histActif = if (actifId != null) store.chargerHistorique(actifId) else emptyList()

        if (toutFini) {
            val defi = Mentor.defiFinisherGroupe(groupe.participants)
            _ui.update {
                it.copy(
                    profils = profils,
                    historique = histActif,
                    familleHistoriques = rechargerFamille(profils),
                    seanceGroupe = null,
                    groupeFinisher = defi,
                    onglet = OngletApp.ACCUEIL
                )
            }
        } else {
            _ui.update {
                it.copy(
                    profils = profils,
                    historique = histActif,
                    familleHistoriques = rechargerFamille(profils)
                )
            }
        }
    }

    fun abandonnerSeanceGroupe() {
        _ui.update { it.copy(seanceGroupe = null, groupeFinisher = null, onglet = OngletApp.ACCUEIL) }
    }

    fun ajouterRoutineFavorite(nom: String, exerciceIds: List<String>) {
        val p = _ui.value.actif ?: return
        store.ajouterRoutineFavorite(p.id, nom, exerciceIds)
        _ui.update { it.copy(routinesFavorites = store.chargerRoutinesFavorites(p.id)) }
    }

    fun supprimerRoutineFavorite(routineId: String) {
        val p = _ui.value.actif ?: return
        store.supprimerRoutineFavorite(p.id, routineId)
        _ui.update { it.copy(routinesFavorites = store.chargerRoutinesFavorites(p.id)) }
    }

    fun programmerPrevention(exerciceId: String?) {
        val p = _ui.value.actif ?: return
        store.definirIntentionPrevention(p.id, exerciceId)
        _ui.update { it.copy(intentionPreventionId = store.intentionPrevention(p.id)) }
    }

    fun validerFinisherGroupe() {
        val pts = _ui.value.groupeFinisher?.bonusUnite ?: 1
        store.enregistrerBonusCoopDuo(points = pts)
        _ui.update {
            it.copy(
                groupeFinisher = null,
                bonusCoopSemaine = store.bonusCoopSemaine(),
                bonusCoopTotal = store.bonusCoopTotal()
            )
        }
    }

    fun fermerFinisherGroupe() {
        _ui.update { it.copy(groupeFinisher = null) }
    }

    fun validerDefiSurprise(): Boolean {
        val p = _ui.value.actif ?: return false
        val ok = store.validerDefiSurprise(p.id)
        if (ok) {
            _ui.update {
                it.copy(
                    etoilesBonus = store.etoilesBonus(p.id),
                    defiSurpriseFaitAujourdhui = true
                )
            }
        }
        return ok
    }

    fun choisirAccessoireGardien(acc: AccessoireGardien) {
        val p = _ui.value.actif ?: return
        store.definirAccessoireGardien(p.id, acc)
        _ui.update { it.copy(accessoireGardien = acc) }
    }

    fun encaisserCouponFamille(coupon: CouponFamille, motDePasse: String?): Boolean {
        val p = _ui.value.actif ?: return false
        if (!store.verifierMotDePasseParental(motDePasse.orEmpty())) return false
        val ok = store.encaisserCoupon(p.id, coupon)
        if (ok) {
            _ui.update { it.copy(couponsUtilises = store.couponsUtilises(p.id)) }
        }
        return ok
    }

    fun ajouterCouponFamille(titre: String, cout: Int, motDePasse: String?): Boolean {
        if (!store.verifierMotDePasseParental(motDePasse.orEmpty())) return false
        store.ajouterCouponFamille(titre, cout)
        _ui.update { it.copy(couponsFamille = store.couponsFamille()) }
        return true
    }

    fun supprimerCouponFamille(couponId: String, motDePasse: String?): Boolean {
        if (!store.verifierMotDePasseParental(motDePasse.orEmpty())) return false
        store.supprimerCouponFamille(couponId)
        _ui.update { it.copy(couponsFamille = store.couponsFamille()) }
        return true
    }

    fun exporterJson(): String = SauvegardeJson.exporter(store.registre)

    fun importerJson(json: String): Result<Int> {
        val res = SauvegardeJson.importer(store.registre, json)
        if (res.isSuccess) {
            _ui.value = chargerEtatInitial().copy(selectionFaite = true)
        }
        return res
    }
}

class MonCoachViewModelFactory(private val store: Store) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MonCoachViewModel::class.java)) {
            return MonCoachViewModel(store) as T
        }
        throw IllegalArgumentException("Classe ViewModel inconnue : ${modelClass.name}")
    }
}
