package com.leoy.moncoach

import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.Programme
import com.leoy.moncoach.data.SerieFaite
import com.leoy.moncoach.ui.EtatSeance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** v4.3 : EtatSeance <-> instantané (reconstruction d'une séance à la reprise). */
class RepriseSeanceEtatTest {

    private val profil = Profil(Objectif.MASSE, Niveau.INTERMEDIAIRE, Equipement.SALLE, 4, 30, 75.0, id = "profil-1", prenom = "Moi")
    private val jour = Programme.generer(profil).first()

    @Test
    fun instantaneEtRestaurationConservent_l_avancement() {
        val etat = EtatSeance(jour, debutMillis = 1_000_000L)
        etat.indexExo = 1
        etat.indexSerie = 2
        etat.logs.add(SerieFaite(jour.exercices[0].exerciceId, 10, 60.0))
        etat.logs.add(SerieFaite(jour.exercices[1].exerciceId, 8, 40.0))
        etat.dureesExo[jour.exercices[0].exerciceId] = 180
        etat.ressentis[jour.exercices[0].exerciceId] = "FACILE"

        val snap = etat.instantane(maintenantMillis = 1_600_000L)
        // Reprise 3 h plus tard : la durée écoulée reste celle de la dernière sauvegarde (10 min).
        val maintenant = 1_600_000L + 3 * 3_600_000L
        val restaure = EtatSeance.restaurer(jour, snap, profil, maintenant)!!

        assertEquals(1, restaure.indexExo)
        assertEquals(2, restaure.indexSerie)
        assertEquals(etat.logs.toList(), restaure.logs.toList())
        assertEquals(etat.dureesExo.toMap(), restaure.dureesExo.toMap())
        assertEquals(etat.ressentis.toMap(), restaure.ressentis.toMap())
        assertEquals(600_000L, maintenant - restaure.debutMillis)
        // Dernière charge saisie sur l'exercice en cours : reprise de là.
        assertEquals(40.0, restaure.poids, 0.001)
        assertEquals(8, restaure.reps)
    }

    @Test
    fun exerciceRemplaceEstRetrouve() {
        val etat = EtatSeance(jour, debutMillis = 0L)
        val original = jour.exercices[0].exerciceId
        val alt = com.leoy.moncoach.data.Bibliotheque.exercices.first { it.id != original && it.groupe == com.leoy.moncoach.data.Bibliotheque.parId(original).groupe }
        etat.plans[0] = com.leoy.moncoach.ui.planRemplace(etat.plans[0], alt, profil)
        etat.logs.add(SerieFaite(alt.id, 10, 20.0))

        val restaure = EtatSeance.restaurer(jour, etat.instantane(1_000L), profil, 2_000L)!!
        assertEquals(alt.id, restaure.plans[0].exerciceId)
    }

    @Test
    fun instantaneIncoherentEstRejete() {
        val etat = EtatSeance(jour, debutMillis = 0L)
        etat.logs.add(SerieFaite(jour.exercices[0].exerciceId, 10, 20.0))
        val snap = etat.instantane(1_000L)
        assertNull(EtatSeance.restaurer(jour, snap.copy(indexExo = jour.exercices.size + 1), profil, 2_000L))
        assertNull(EtatSeance.restaurer(jour, snap.copy(remplacements = mapOf(99 to "squat-barre")), profil, 2_000L))
        assertNull(EtatSeance.restaurer(jour, snap.copy(remplacements = mapOf(0 to "exercice-inexistant")), profil, 2_000L))
        assertNotNull(EtatSeance.restaurer(jour, snap, profil, 2_000L))
    }
}
