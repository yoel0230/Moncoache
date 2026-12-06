package com.leoy.moncoach

import com.leoy.moncoach.data.Bibliotheque
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v2.0 : chaque exercice déclare un asset GIF réel (exercices/<id>.gif)
 * et le fichier correspondant existe dans app/src/main/assets, avec un
 * en-tête GIF valide et une taille plausible pour une animation multi-images.
 */
class GifAssetsTest {

    private fun dossierAssets(): File {
        val candidats = listOf(
            File("src/main/assets"),                 // répertoire de travail = module app
            File("app/src/main/assets"),             // répertoire de travail = racine projet
            File("../app/src/main/assets")
        )
        return candidats.firstOrNull { it.isDirectory }
            ?: error("Dossier assets introuvable depuis ${File(".").absolutePath}")
    }

    @Test
    fun chaqueExerciceAUnGifDeclareEtPresent() {
        val assets = dossierAssets()
        // v4.0 : seuls les exercices gifReel=true doivent avoir un fichier GIF ;
        // les exercices « schéma » (gifReel=false) sont déclarés comme tels et
        // l'UI les affiche avec le patron animé + badge « Schéma ».
        for (e in Bibliotheque.exercices.filter { it.gifReel }) {
            assertTrue("gifAsset doit suivre la convention exercices/<id>.gif pour ${e.id}",
                e.gifAsset == "exercices/${e.id}.gif")
            val f = File(assets, e.gifAsset)
            assertTrue("GIF manquant pour ${e.id} : ${f.path}", f.isFile)
            assertTrue("GIF trop petit pour ${e.id} (${f.length()} o)", f.length() > 10_000)
            assertTrue("GIF trop gros pour ${e.id} (${f.length()} o)", f.length() < 1_500_000)
            val tete = f.inputStream().use { it.readNBytes(6) }
            val signature = String(tete, Charsets.US_ASCII)
            assertTrue("En-tête GIF invalide pour ${e.id} : $signature",
                signature == "GIF89a" || signature == "GIF87a")
            // Animation = plusieurs images : le séparateur d'image 0x2C doit apparaître plusieurs fois
            val octets = f.readBytes()
            var images = 0
            for (i in 1 until octets.size - 9) {
                if (octets[i] == 0x2C.toByte() && octets[i - 1] == 0x00.toByte()) images++
            }
            assertTrue("GIF non animé pour ${e.id} ($images images détectées)", images >= 2)
        }
    }

    /**
     * v2.0.1 — correspondance sémantique figée : le nom de l'exercice source du
     * dataset (Bibliotheque.nomsDatasetGif) doit contenir le mot-clé du mouvement
     * attendu. C'est le garde-fou contre le bug de la capture : « Squat à la barre »
     * doit pointer vers un squat, pas vers un développé couché.
     */
    @Test
    fun correspondanceDatasetCoherentePourLesExercicesSensibles() {
        // Couverture : chaque exercice AVEC GIF réel a une entrée de correspondance.
        assertEquals(
            "nomsDatasetGif doit couvrir tous les exercices avec GIF réel (les exercices schéma de la v4.0 sont exclus, déclarés gifReel=false)",
            Bibliotheque.exercices.filter { it.gifReel }.map { it.id }.toSet(),
            Bibliotheque.nomsDatasetGif.keys
        )
        val attendus = mapOf(
            "squat-barre" to "squat",
            "goblet-squat" to "goblet squat",
            "squat-poids-corps" to "squat",
            "dev-couche-barre" to "bench press",
            "dev-couche-halteres" to "bench press",
            "pompes" to "push-up",
            "dev-epaules-halteres" to "shoulder press",
            "dev-militaire-barre" to "military press",
            // v3.1 : nouveaux exercices vélo / barre fixe
            "velo-endurance" to "stationary bike",
            "velo-intervalles" to "stationary bike",
            "chin-up" to "chin-up",
            "suspension-barre" to "pull-up",
            "releve-jambes-suspendu" to "hanging leg raise",
            "traction-negative" to "pull-up",
            // v4.2.2 : exercices v4.0 qui reçoivent enfin leur GIF réel
            "squat-bulgare" to "split squat",
            "souleve-roumain-barre" to "romanian deadlift",
            "good-morning" to "good morning",
            "tirage-vertical-serre" to "pulldown",
            "pompes-diamant" to "diamond",
            "pompes-declinees" to "decline push-up",
            "dips-barre-fixe" to "dip",
            "dead-bug" to "dead bug",
            "burpees" to "burpee",
            "mountain-climbers" to "mountain climber",
            "crunch-inverse" to "reverse crunch",
            "fentes-marchees" to "walking lunge",
            "gainage-lateral" to "side bridge",
            "curl-incline" to "incline curl",
            "curl-concentration" to "concentration curl",
            // v4.2.3 : tour complet + rattrapage des schémas
            "tirage-vertical" to "pulldown",
            "mobilite-epaules" to "shoulder stretch",
            "hip-thrust" to "hip thrust",
            "face-pull" to "face pull",
            "chat-vache" to "cat stretch"
        )
        for ((id, motCle) in attendus) {
            val nomDataset = Bibliotheque.nomsDatasetGif[id]
                ?: error("Correspondance dataset manquante pour $id")
            assertTrue(
                "Le dataset de $id doit contenir « $motCle » (actuel : $nomDataset)",
                nomDataset.contains(motCle, ignoreCase = true)
            )
            // Et le fichier GIF associé reste bien celui de CET exercice.
            val e = Bibliotheque.parId(id)
            assertEquals("exercices/$id.gif", e.gifAsset)
        }
        // Garde-fou croisé : le squat ne doit jamais pointer vers un développé couché, et inversement.
        assertTrue(Bibliotheque.nomsDatasetGif.getValue("squat-barre").contains("squat"))
        assertTrue(!Bibliotheque.nomsDatasetGif.getValue("squat-barre").contains("bench"))
        assertTrue(!Bibliotheque.nomsDatasetGif.getValue("goblet-squat").contains("bench"))
        assertTrue(!Bibliotheque.nomsDatasetGif.getValue("dev-couche-barre").contains("squat"))
        // v4.2.2 : le squat bulgare doit pointer vers un SPLIT SQUAT (pied
        // arrière surélevé), jamais vers un squat classique ni un développé.
        assertTrue(Bibliotheque.nomsDatasetGif.getValue("squat-bulgare").contains("split squat"))
        assertTrue(!Bibliotheque.nomsDatasetGif.getValue("squat-bulgare").contains("bench"))
        // v4.2.3 (tour complet) : le tirage vertical avait en réalité le GIF du
        // « cross-over lateral pulldown » (debout, deux poulies) — interdit.
        assertTrue(!Bibliotheque.nomsDatasetGif.getValue("tirage-vertical").contains("cross-over"))
        assertTrue(Bibliotheque.nomsDatasetGif.getValue("tirage-vertical").contains("pro lat bar"))
    }

    /**
     * v4.2.3 — les animations PHOTO 2 POSITIONS (free-exercise-db) sont
     * exactement les 3 déclarées : de vrais exercices avec animation réelle
     * (gifReel = true, fichier présent — couvert par le test d'assets), mais
     * signalées comme photos alternées, pas comme des GIF © Gym visual.
     */
    @Test
    fun animationsPhotoFreedbSontDeclareesEtReelles() {
        assertEquals(
            setOf("hip-thrust", "face-pull", "chat-vache"),
            Bibliotheque.animationsPhotoFreedb
        )
        for (id in Bibliotheque.animationsPhotoFreedb) {
            assertTrue("$id doit être un exercice avec animation réelle", Bibliotheque.parId(id).gifReel)
            assertTrue(
                "La source de $id doit nommer free-exercise-db",
                Bibliotheque.nomsDatasetGif.getValue(id).contains("free-exercise-db")
            )
        }
    }

    /**
     * v4.2.2, révisée v4.2.3 — la liste des exercices SANS animation réelle
     * est figée : exactement les 5 pour lesquels AUCUNE source honnête
     * n'existe (revérifiés en v4.2.3 dans hasaneyldrm ET free-exercise-db,
     * sous tous les noms plausibles — voir le détail dans
     * Bibliotheque.nomsDatasetGif). Si un exercice passe en schéma — ou en
     * reçoit une — sans mettre cette liste à jour, le test échoue :
     * l'inventaire reste une vérité vérifiée, pas une surprise.
     * Le test [chaqueExerciceAUnGifDeclareEtPresent] couvre l'autre sens :
     * tout exercice déclaré gifReel=true DOIT avoir son fichier présent.
     */
    @Test
    fun listeDesExercicesRestesEnSchemaEstFigee() {
        assertEquals(
            setOf(
                "bird-dog", "jumping-jacks", "mobilite-hanches",
                "etirement-quadriceps", "etirement-pectoraux"
            ),
            Bibliotheque.exercices.filter { !it.gifReel }.map { it.id }.toSet()
        )
        assertEquals(71, Bibliotheque.exercices.count { it.gifReel })
        assertEquals(76, Bibliotheque.exercices.size)
    }
}
