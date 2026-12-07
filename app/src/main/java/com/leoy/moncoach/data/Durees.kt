package com.leoy.moncoach.data

/**
 * v3.1 — Logique du TIMER d'exercice, en Kotlin pur (testable sur JVM).
 *
 * Deux modes dans le Coach :
 * - Exercice classique (reps) : CHRONOMÈTRE libre qui démarre tout seul quand
 *   l'exercice commence (pause pendant le repos), avec Pause/Reprendre/Reset.
 * - Exercice À DURÉE ([Exercice.aDuree]) : COMPTE À REBOURS sur la durée cible
 *   de la série calculée ici, anneau de progression, son + vibration à la fin.
 *
 * Durées cibles (secondes, par série — sauf vélo : bloc unique, series = 1) :
 * - Planche : Junior 20 s, Ado 30 s, Adulte 30/45/60 s selon niveau.
 * - Suspension à la barre : Junior 15 s, Ado 20 s, Adulte 30/40/60 s selon niveau.
 * - Vélo endurance (bloc total) : Junior 5 min (mode jeu), Ado 10 min,
 *   Adulte 10/15/20 min selon niveau, 20 min si objectif Perte de poids.
 * - Vélo intervalles (bloc total) : cycles de 90 s (30 s vite / 60 s lent) —
 *   Junior 4 cycles, Ado 5, Adulte 6, Adulte avancé 8.
 */
object Durees {

    const val EFFORT_SEC = 30   // phase « vite » d'un intervalle vélo
    const val LENT_SEC = 60     // phase « lent » d'un intervalle vélo
    const val CYCLE_SEC = EFFORT_SEC + LENT_SEC

    /** Durée cible d'une série (ou du bloc vélo) pour cet exercice et ce profil ; null si pas un exercice à durée. */
    fun dureeCibleSec(e: Exercice, p: Profil): Int? {
        if (!e.aDuree) return null
        val tranche = p.trancheAge()
        return when (e.id) {
            "planche" -> when (tranche) {
                TrancheAge.JUNIOR -> 20
                TrancheAge.ADO -> 30
                TrancheAge.ADULTE -> when (p.niveau) {
                    Niveau.DEBUTANT -> 30; Niveau.INTERMEDIAIRE -> 45; Niveau.AVANCE -> 60
                }
            }
            "suspension-barre" -> when (tranche) {
                TrancheAge.JUNIOR -> 15
                TrancheAge.ADO -> 20
                TrancheAge.ADULTE -> when (p.niveau) {
                    Niveau.DEBUTANT -> 30; Niveau.INTERMEDIAIRE -> 40; Niveau.AVANCE -> 60
                }
            }
            "velo-endurance" -> when (tranche) {
                TrancheAge.JUNIOR -> 5 * 60
                TrancheAge.ADO -> 10 * 60
                TrancheAge.ADULTE -> if (p.objectif == Objectif.PERTE) 20 * 60 else when (p.niveau) {
                    Niveau.DEBUTANT -> 10 * 60; Niveau.INTERMEDIAIRE -> 15 * 60; Niveau.AVANCE -> 20 * 60
                }
            }
            "velo-intervalles" -> cyclesIntervalles(p) * CYCLE_SEC
            "gainage-lateral" -> when (tranche) {
                TrancheAge.JUNIOR -> 20
                TrancheAge.ADO -> 25
                TrancheAge.ADULTE -> when (p.niveau) {
                    Niveau.DEBUTANT -> 30; Niveau.INTERMEDIAIRE -> 40; Niveau.AVANCE -> 45
                }
            }
            else -> 30
        }
    }

    /** Nombre de cycles effort/repos d'une séance de vélo intervalles. */
    fun cyclesIntervalles(p: Profil): Int = when (p.trancheAge()) {
        TrancheAge.JUNIOR -> 4
        TrancheAge.ADO -> 5
        TrancheAge.ADULTE -> if (p.niveau == Niveau.AVANCE) 8 else 6
    }

    /** Phase d'intervalle en cours à [ecouleSec] secondes du bloc. */
    data class Phase(
        val effort: Boolean,           // true = « vite », false = « lent »
        val restantesDansPhase: Int,   // secondes avant le changement de phase
        val cycle: Int,                // cycle en cours, 1-based
        val cyclesTotal: Int
    )

    fun phaseIntervalles(e: Exercice, p: Profil, ecouleSec: Int): Phase? {
        if (!e.intervalles) return null
        val total = cyclesIntervalles(p)
        val ecoule = ecouleSec.coerceAtLeast(0)
        val cycle = minOf(total, ecoule / CYCLE_SEC + 1)
        val dansCycle = ecoule % CYCLE_SEC
        return if (dansCycle < EFFORT_SEC) {
            Phase(effort = true, restantesDansPhase = EFFORT_SEC - dansCycle, cycle = cycle, cyclesTotal = total)
        } else {
            Phase(effort = false, restantesDansPhase = CYCLE_SEC - dansCycle, cycle = cycle, cyclesTotal = total)
        }
    }

    /** « 1:05 » — format d'affichage des chronos et comptes à rebours. */
    fun format(sec: Int): String {
        val s = sec.coerceAtLeast(0)
        return "%d:%02d".format(s / 60, s % 60)
    }
}
