package com.leoy.moncoach

import com.leoy.moncoach.data.Entrepot
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.RegistreProfils
import com.leoy.moncoach.data.SeanceEnCours
import com.leoy.moncoach.data.SerieFaite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v4.3 : instantané de séance en cours (reprise après pause ou arrêt du processus). */
class RepriseSeanceDonneesTest {

    private class FauxEntrepot : Entrepot {
        val map = mutableMapOf<String, String>()
        override fun lire(cle: String): String? = map[cle]
        override fun ecrire(cle: String, valeur: String) { map[cle] = valeur }
        override fun supprimer(cle: String) { map.remove(cle) }
    }

    private fun profil(prenom: String) =
        Profil(Objectif.MASSE, Niveau.INTERMEDIAIRE, Equipement.SALLE, 4, 30, 75.0, prenom = prenom)

    private fun instantane(maj: Long = 1_000_000L, nom: String = "Haut du corps A") = SeanceEnCours(
        nomJour = nom,
        debutMillis = maj - 600_000L,
        majMillis = maj,
        indexExo = 1,
        indexSerie = 2,
        logs = listOf(
            SerieFaite("squat-barre", 10, 62.5),
            SerieFaite("squat-barre", 9, 62.5),
            SerieFaite("planche", 30, 0.0)
        ),
        dureesExo = mapOf("squat-barre" to 240),
        ressentis = mapOf("squat-barre" to "OK"),
        remplacements = mapOf(2 to "goblet-squat")
    )

    @Test
    fun allerRetourComplet() {
        val r = RegistreProfils(FauxEntrepot())
        val p = r.sauverProfil(profil("Moi"))
        val snap = instantane()
        r.sauverEnCours(p.id, snap)
        assertEquals(snap, r.enCours(p.id, maintenantMillis = snap.majMillis + 1_000L))
    }

    @Test
    fun nomDeJourAvecSeparateursSurvitAuxAllerRetours() {
        val r = RegistreProfils(FauxEntrepot())
        val p = r.sauverProfil(profil("Moi"))
        val snap = instantane(nom = "A|B,C=D;E — Express 30 min")
        r.sauverEnCours(p.id, snap)
        assertEquals(snap.nomJour, r.enCours(p.id, snap.majMillis)!!.nomJour)
    }

    @Test
    fun instantanePerimeApresDouzeHeures() {
        val r = RegistreProfils(FauxEntrepot())
        val p = r.sauverProfil(profil("Moi"))
        val snap = instantane()
        r.sauverEnCours(p.id, snap)
        val limite = snap.majMillis + RegistreProfils.VALIDITE_EN_COURS_MS
        assertNotNull("Pile à la limite : encore valide", r.enCours(p.id, limite))
        assertNull("Une milliseconde de plus : périmé", r.enCours(p.id, limite + 1))
    }

    @Test
    fun horlogeReculeeNeRessuscitePas() {
        val r = RegistreProfils(FauxEntrepot())
        val p = r.sauverProfil(profil("Moi"))
        val snap = instantane()
        r.sauverEnCours(p.id, snap)
        assertNull(r.enCours(p.id, snap.majMillis - 1))
    }

    @Test
    fun donneesIllisiblesDonnentNullSansPlanter() {
        val e = FauxEntrepot()
        val r = RegistreProfils(e)
        val p = r.sauverProfil(profil("Moi"))
        e.ecrire(RegistreProfils.cleEnCours(p.id), "pas|un|instantane")
        assertNull(r.enCours(p.id))
        e.ecrire(RegistreProfils.cleEnCours(p.id), "")
        assertNull(r.enCours(p.id))
    }

    @Test
    fun instantanesIsolesEntreProfilsEtEffacables() {
        val r = RegistreProfils(FauxEntrepot())
        val a = r.sauverProfil(profil("A"))
        val b = r.sauverProfil(profil("B"))
        val snap = instantane()
        r.sauverEnCours(a.id, snap)
        assertNull("B ne voit pas la séance de A", r.enCours(b.id, snap.majMillis))
        r.effacerEnCours(a.id)
        assertNull(r.enCours(a.id, snap.majMillis))
    }

    @Test
    fun supprimerUnProfilEffaceSonInstantane() {
        val e = FauxEntrepot()
        val r = RegistreProfils(e)
        val a = r.sauverProfil(profil("A"))
        val b = r.sauverProfil(profil("B"))
        r.sauverEnCours(b.id, instantane())
        assertTrue(r.supprimerProfil(b.id))
        assertNull(e.lire(RegistreProfils.cleEnCours(b.id)))
        assertNotNull(r.profils().firstOrNull { it.id == a.id })
    }

    @Test
    fun jourParNomRetrouveJourEtVersionExpress() {
        val p = profil("Moi")
        val programme = Programme.generer(p)
        val base = programme.first()
        assertEquals(base, Programme.jourParNom(programme, base.nom))
        val express = Programme.versionExpress(base)
        assertEquals(express, Programme.jourParNom(programme, express.nom))
        assertNull(Programme.jourParNom(programme, "Jour qui n'existe pas"))
        assertNull(Programme.jourParNom(programme, "Jour inconnu — Express 30 min"))
    }
}
