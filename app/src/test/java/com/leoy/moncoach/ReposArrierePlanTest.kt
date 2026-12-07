package com.leoy.moncoach

import com.leoy.moncoach.data.Repos
import org.junit.Assert.assertEquals
import org.junit.Test

/** v4.4 : calcul du repos restant à partir de l'heure de fin (retour au premier plan). */
class ReposArrierePlanTest {

    @Test
    fun restantArrondiAuSuperieur() {
        assertEquals(60, Repos.secondesRestantes(finMillis = 160_000L, maintenantMillis = 100_000L))
        assertEquals(60, Repos.secondesRestantes(finMillis = 159_001L, maintenantMillis = 100_000L))
        assertEquals(1, Repos.secondesRestantes(finMillis = 100_001L, maintenantMillis = 100_000L))
    }

    @Test
    fun jamaisNegatifQuandLeReposEstTermine() {
        assertEquals(0, Repos.secondesRestantes(finMillis = 100_000L, maintenantMillis = 100_000L))
        assertEquals(0, Repos.secondesRestantes(finMillis = 100_000L, maintenantMillis = 400_000L))
    }

    @Test
    fun messageNommeLExerciceEtLaSerie() {
        assertEquals("Prochaine série : Squat barre (3/4)", Repos.message("Squat barre", 3, 4))
    }
}
