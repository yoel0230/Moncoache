package com.leoy.moncoach

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.ExercicePlan
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.ModeSeance
import com.leoy.moncoach.data.Moteur
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.SerieFaite
import com.leoy.moncoach.ui.EcranAccueil
import com.leoy.moncoach.ui.EcranCoach
import com.leoy.moncoach.ui.EcranExercices
import com.leoy.moncoach.ui.EcranProgres
import com.leoy.moncoach.ui.EtatSeance
import com.leoy.moncoach.ui.Fond
import com.leoy.moncoach.ui.IconeGraphique
import com.leoy.moncoach.ui.IconeGrille
import com.leoy.moncoach.ui.MonCoachTheme
import com.leoy.moncoach.ui.Surface
import com.leoy.moncoach.ui.TexteDoux
import com.leoy.moncoach.ui.VertEnergie
import java.io.File
import java.util.Calendar
import java.util.TimeZone
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * v4.2.1 — BANC DE CAPTURES D'ÉCRAN (Robolectric, graphique NATIVE).
 *
 * Rend les 4 écrans principaux avec des DONNÉES D'EXEMPLE proches des
 * prototypes de référence et écrit les PNG dans
 * ~/workspace/your_files/moncoach/captures/ (accueil.png, seance.png,
 * fin-exercice.png, progres.png). Sert à comparer visuellement l'app aux
 * prototypes SANS téléphone : c'est l'agent qui regarde les rendus.
 *
 * Régénération (une seule commande, depuis ~/workspace/moncoach) :
 *   ~/workspace/tools/build-moncoach-nodaemon.sh \
 *     ":app:testDebugUnitTest --tests com.leoy.moncoach.CapturesEcransTest"
 *
 * Dates RELATIVES au jour d'exécution : sous Robolectric,
 * System.currentTimeMillis() n'est PAS intercepté (il suit l'horloge
 * réelle — vérifié par sonde), donc impossible de figer la date. Les
 * données d'exemple sont construites par offsets de jours autour
 * d'aujourd'hui (streak = 6 jours finissant hier, volumes = séances
 * d'il y a 1-2 jours, courbe = -55…-2 jours) : les captures sont
 * structurellement identiques quel que soit le jour d'exécution, seuls
 * les libellés de dates changent. Viewport 360×800 dp, densité xxhdpi
 * (3,0), thème sombre (qualifier « night »).
 *
 * Approximations assumées :
 * - La barre de navigation du bas est RÉPLIQUÉE à l'identique du code de
 *   MainActivity (v4.2.2 : conteneur à navigationBarsPadding + NavigationBar
 *   76 dp sans insets internes, mêmes icônes/couleurs, pastille
 *   transparente) — l'écran de sélection d'onglet de MainActivity n'est
 *   pas composable isolément sans le Store.
 * - v4.2.2 : capture « accueil-insets » = même Accueil avec une FAUSSE
 *   barre système de 52 dp dessinée SOUS la barre de l'app (bande noire +
 *   glyphes ||| ○ <), dans le même viewport 360×800 dp. Elle prouve que la
 *   barre de l'app reste entière et lisible au-dessus de la zone système.
 *   Limite : simulation dessinée, pas une vraie barre système — Robolectric
 *   ne fournit aucun WindowInsets réel (l'inset vaut 0 dans toutes les
 *   captures, le navigationBarsPadding n'y ajoute donc rien).
 * - v4.2.2 : capture « squat-bulgare » = le Coach sur le Squat bulgare
 *   (preuve du GIF réel intégré en v4.2.2, sans badge « Schéma animé », et
 *   du pavé OBJECTIF « 5 reps · Poids du corps » affiché en entier).
 * - Les GIFs sont figés sur une image (ou remplacés par le schéma animé
 *   si ImageDecoder échoue sous Robolectric) : le rendu logiciel ne
 *   valide ni l'animation ni la fluidité.
 * - Le chrono de séance repart de 0 (les prototypes affichaient des
 *   valeurs fictives) : écart de DONNÉE, pas de structure.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-night-xxhdpi")
class CapturesEcransTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    companion object {
        private val TZ: TimeZone = TimeZone.getTimeZone("America/Toronto")

        /** Millis d'il y a [offsetJours] jours (négatif = passé), à [heure] h, heure de Toronto. */
        fun jourRelatif(offsetJours: Int, heure: Int = 18): Long {
            val cal = Calendar.getInstance(TZ)
            cal.set(Calendar.HOUR_OF_DAY, heure)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.DAY_OF_YEAR, offsetJours)
            return cal.timeInMillis
        }

        /** 0 = lundi … 6 = dimanche, pour aujourd'hui. */
        fun lundi0(): Int {
            val cal = Calendar.getInstance(TZ)
            return (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        }

        val PROFIL = Profil(
            objectif = Objectif.MASSE,
            niveau = Niveau.INTERMEDIAIRE,
            equipement = Equipement.SALLE,
            joursParSemaine = 4,
            age = 32,
            poidsKg = 78.0,
            id = "demo",
            prenom = "Léo",
            couleurIndex = 0,
            iconeIndex = 0
        )

        /** Jour « Push » des prototypes : 5 exercices, 16 séries. */
        fun jourPush(): JourProgramme = JourProgramme(
            "Push",
            listOf(
                ExercicePlan(
                    exerciceId = "dev-couche-halteres", series = 3, repsCible = 10,
                    repsLabel = "10 reps", reposSec = 90, chargeSuggereeKg = 62.5,
                    explication = "+2,5 kg : tu as validé 3×10 à 60 kg lundi. Cap sur 62,5 kg."
                ),
                ExercicePlan(
                    exerciceId = "dev-incline-halteres", series = 3, repsCible = 10,
                    repsLabel = "10 reps", reposSec = 90, chargeSuggereeKg = 24.0
                ),
                ExercicePlan(
                    exerciceId = "ecarte-halteres", series = 3, repsCible = 12,
                    repsLabel = "12 reps", reposSec = 60, chargeSuggereeKg = 12.0,
                    explication = "Une série de moins : tu avais signalé « trop dur » mercredi."
                ),
                ExercicePlan(
                    exerciceId = "dev-epaules-halteres", series = 3, repsCible = 10,
                    repsLabel = "10 reps", reposSec = 90, chargeSuggereeKg = 18.0
                ),
                ExercicePlan(
                    exerciceId = "extension-halteres", series = 4, repsCible = 12,
                    repsLabel = "12 reps", reposSec = 60, chargeSuggereeKg = 10.0
                )
            )
        )

        fun programmeDemo(): List<JourProgramme> = listOf(
            JourProgramme(
                "Pull",
                listOf(
                    ExercicePlan("rowing-halteres", 4, 10, "10 reps", 90, 32.0),
                    ExercicePlan("tirage-vertical", 3, 10, "10 reps", 90, 55.0),
                    ExercicePlan("curl-halteres", 3, 12, "12 reps", 60, 14.0)
                )
            ),
            JourProgramme(
                "Legs",
                listOf(
                    ExercicePlan("goblet-squat", 4, 10, "10 reps", 90, 24.0),
                    ExercicePlan("fentes-halteres", 3, 10, "10 reps", 90, 16.0),
                    ExercicePlan("mollets-halteres", 3, 15, "15 reps", 60, 20.0)
                )
            ),
            jourPush(),
            JourProgramme(
                "Full body",
                listOf(
                    ExercicePlan("pompes", 3, 15, "15 reps", 60, null),
                    ExercicePlan("rowing-halteres", 3, 10, "10 reps", 90, 30.0),
                    ExercicePlan("goblet-squat", 3, 10, "10 reps", 90, 24.0)
                )
            )
        )

        private fun seance(date: Long, nom: String, vararg series: SerieFaite): SeanceFaite =
            SeanceFaite(date, nom, 3600, series.toList())

        private fun series(id: String, n: Int, reps: Int, poids: Double): Array<SerieFaite> =
            Array(n) { SerieFaite(id, reps, poids) }

        /**
         * Accueil : streak de 6 jours — une séance par jour sur les 6 jours
         * finissant HIER (relatif au jour d'exécution). Les disques de la
         * semaine en cours affichent « fait » pour ces jours-là.
         */
        fun historiqueAccueil(): List<SeanceFaite> =
            (1..6).map { i ->
                seance(jourRelatif(-i), "Push", *series("pompes", 3, 15, 0.0))
            }

        /** Séance précédente (le lundi le plus récent) : développé couché haltères 60 kg · 10 10 9. */
        fun historiqueCoach(): List<SeanceFaite> {
            val l0 = lundi0()
            val offsetLundi = if (l0 == 0) -7 else -l0
            return listOf(
                seance(
                    jourRelatif(offsetLundi), "Push",
                    SerieFaite("dev-couche-halteres", 10, 60.0),
                    SerieFaite("dev-couche-halteres", 10, 60.0),
                    SerieFaite("dev-couche-halteres", 9, 60.0)
                )
            )
        }

        /**
         * Progrès (dates relatives) : courbe 1RM du développé couché barre
         * sur 8 semaines (-55, -42, -28, -14, -2 jours), volumes des 7
         * derniers jours portés par les séances de -2 et -1 jours
         * (Pec 14, Dos 12, Épaules 10, Bras 10, Jambes 6 — cible MASSE
         * 10..16, jambes en retard), et 13 séances sur les 28 derniers
         * jours (les séances de remplissage sont à -8…-26 jours : dans la
         * fenêtre régularité, hors de la fenêtre volume de 7 jours).
         */
        fun historiqueProgres(): List<SeanceFaite> = listOf(
            seance(jourRelatif(-55), "Push", *series("dev-couche-barre", 3, 10, 50.0)),
            seance(jourRelatif(-42), "Push", *series("dev-couche-barre", 3, 10, 55.0)),
            seance(jourRelatif(-28), "Push", *series("dev-couche-barre", 3, 10, 57.5)),
            seance(jourRelatif(-26), "Pull", *series("pompes", 3, 15, 0.0)),
            seance(jourRelatif(-24), "Legs", *series("squat-poids-corps", 3, 15, 0.0)),
            seance(jourRelatif(-21), "Pull", *series("pompes", 3, 15, 0.0)),
            seance(jourRelatif(-19), "Legs", *series("squat-poids-corps", 3, 15, 0.0)),
            seance(jourRelatif(-17), "Legs", *series("squat-poids-corps", 3, 15, 0.0)),
            seance(jourRelatif(-15), "Push", *series("pompes", 3, 15, 0.0)),
            seance(jourRelatif(-14), "Push", *series("dev-couche-barre", 3, 10, 60.0)),
            seance(jourRelatif(-12), "Pull", *series("pompes", 3, 15, 0.0)),
            seance(jourRelatif(-10), "Pull", *series("pompes", 3, 15, 0.0)),
            seance(jourRelatif(-8), "Legs", *series("squat-poids-corps", 3, 15, 0.0)),
            // Fenêtre volume (7 jours) — séance A (il y a 2 jours)
            seance(
                jourRelatif(-2), "Push",
                *series("dev-couche-barre", 4, 10, 62.5),
                *series("dev-incline-halteres", 4, 10, 20.0),
                *series("rowing-halteres", 6, 10, 30.0),
                *series("dev-epaules-halteres", 5, 10, 18.0),
                *series("curl-halteres", 5, 12, 14.0),
                *series("goblet-squat", 3, 10, 24.0)
            ),
            // Fenêtre volume — séance B (hier)
            seance(
                jourRelatif(-1), "Pull",
                *series("dev-couche-halteres", 6, 10, 30.0),
                *series("tirage-vertical", 6, 10, 55.0),
                *series("elevations-laterales", 5, 12, 8.0),
                *series("curl-marteau", 5, 12, 12.0),
                *series("fentes-halteres", 3, 10, 16.0)
            )
        )
    }

    @Before
    fun preparer() {
        TimeZone.setDefault(TZ)
        // Locale fr-CA : semaine du LUNDI (Calendar) comme sur le téléphone
        // de l'utilisateur — en en-US, « lundi » tomberait la semaine suivante.
        java.util.Locale.setDefault(java.util.Locale.CANADA_FRENCH)
        // Horloge Compose manuelle : on avance à la main pour terminer les
        // animations d'entrée sans jamais attendre un « idle » complet
        // (le Coach a des boucles de chrono infinies).
        composeRule.mainClock.autoAdvance = false
    }

    // ---------- Cadre : thème + Scaffold + barre du bas répliquée ----------

    @Composable
    private fun CadreCapture(ongletActif: Int?, insetSimule: Boolean = false, contenu: @Composable () -> Unit) {
        MonCoachTheme {
            if (insetSimule) {
                // v4.2.2 : viewport inchangé (360×800 dp) — le Scaffold occupe
                // l'espace restant et la fausse barre système prend les
                // derniers 52 dp, comme sur le téléphone de l'utilisateur.
                Column(Modifier.fillMaxSize().background(Color.Black)) {
                    Box(Modifier.weight(1f)) { ScaffoldCapture(ongletActif, contenu) }
                    BandeSystemeSimulee()
                }
            } else {
                ScaffoldCapture(ongletActif, contenu)
            }
        }
    }

    @Composable
    private fun ScaffoldCapture(ongletActif: Int?, contenu: @Composable () -> Unit) {
        Scaffold(
            containerColor = Fond,
            bottomBar = { if (ongletActif != null) BarreNavCapture(ongletActif) }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).background(Fond)) { contenu() }
        }
    }

    /**
     * v4.2.2 — FAUSSE barre système Android (simulation pour la capture
     * « accueil-insets ») : bande noire de 52 dp avec les trois glyphes
     * façon Samsung (||| ○ <) en gris clair. Ce n'est PAS une vraie barre
     * système : Robolectric ne fournit aucun inset réel, on dessine donc
     * l'équivalent visuel pour vérifier que la barre de l'app reste
     * entière, lisible et SÉPARÉE de cette zone.
     */
    @Composable
    private fun BandeSystemeSimulee() {
        Row(
            Modifier.fillMaxWidth().height(52.dp).background(Color.Black),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("|||", "○", "‹").forEach { glyphe ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(glyphe, color = Color(0xFFB8BCC0), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    /**
     * Réplique fidèle de la barre du bas de MainActivity, structure v4.2.2 :
     * conteneur fond Surface + navigationBarsPadding() (inset consommé une
     * seule fois) autour d'une NavigationBar 76 dp avec windowInsets = 0.
     * Sous Robolectric l'inset réel vaut 0 : le rendu égale celui de la v4.2.
     */
    @Composable
    private fun BarreNavCapture(actif: Int) {
        val items: List<Triple<String, ImageVector, Int>> = listOf(
            Triple("Accueil", Icons.Filled.Home, 0),
            Triple("Exercices", IconeGrille, 1),
            Triple("Progrès", IconeGraphique, 2),
            Triple("Profil", Icons.Filled.Person, 3)
        )
        Box(Modifier.fillMaxWidth().background(Surface).navigationBarsPadding()) {
            NavigationBar(
                containerColor = Surface,
                windowInsets = WindowInsets(0, 0, 0, 0),
                modifier = Modifier.height(76.dp)
            ) {
                items.forEach { (label, icone, idx) ->
                    NavigationBarItem(
                        selected = actif == idx,
                        onClick = {},
                        icon = { Icon(icone, contentDescription = label) },
                        label = { Text(label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = VertEnergie,
                            selectedTextColor = VertEnergie,
                            indicatorColor = Color.Transparent,
                            unselectedIconColor = TexteDoux,
                            unselectedTextColor = TexteDoux
                        )
                    )
                }
            }
        }
    }

    /** Dessine la fenêtre entière dans un PNG du dossier de captures. */
    private fun capturer(nom: String) {
        // Laisser les animations d'entrée (cascade 240 ms + délais) et le
        // compteur 1RM animé (600 ms) se terminer.
        composeRule.mainClock.advanceTimeBy(1600L, false)
        composeRule.runOnUiThread { }
        val decor = composeRule.activity.window.decorView
        var bitmap: Bitmap? = null
        composeRule.runOnUiThread {
            val b = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
            decor.draw(Canvas(b))
            bitmap = b
        }
        val b = requireNotNull(bitmap) { "Bitmap de capture null pour $nom" }
        val dir = File(
            System.getProperty("moncoach.captures.dir")
                ?: "/home/hatch/workspace/your_files/moncoach/captures"
        )
        dir.mkdirs()
        File(dir, "$nom.png").outputStream().use { flux ->
            check(b.compress(Bitmap.CompressFormat.PNG, 100, flux)) { "Écriture PNG échouée pour $nom" }
        }
        println("CAPTURE $nom : ${b.width}x${b.height} px")
    }

    // ---------- Les captures ----------

    /** Contenu Accueil partagé par captureAccueil et captureAccueilInsets. */
    @Composable
    private fun ContenuAccueilCapture() {
        // L'écran choisit la séance du jour selon le jour de semaine réel :
        // on adapte le profil et le programme au jour d'exécution pour que
        // le jour « Push » soit TOUJOURS celui d'aujourd'hui (joursParSemaine
        // étendu en fin de semaine, sinon l'écran afficherait « repos »).
        val l0 = lundi0()
        val joursParSem = maxOf(4, l0 + 1)
        val profil = PROFIL.copy(joursParSemaine = joursParSem)
        val base = programmeDemo()
        val programme = (0 until joursParSem).map { i ->
            when {
                i == l0 -> jourPush()
                i < base.size -> base[i]
                else -> base[i % base.size]
            }
        }
        EcranAccueil(
            profil = profil,
            programme = programme,
            historique = historiqueAccueil(),
            profils = listOf(profil),
            modeJour = ModeSeance.SALLE,
            equipementJour = Equipement.SALLE,
            onModeChange = {},
            onChoisirProfil = {},
            onDemarrer = {}
        )
    }

    @Test
    fun captureAccueil() {
        composeRule.setContent {
            CadreCapture(ongletActif = 0) { ContenuAccueilCapture() }
        }
        capturer("accueil")
    }

    /**
     * v4.2.2 — preuve du correctif INSETS : le même Accueil avec une fausse
     * barre système de 52 dp sous la barre de l'app. La barre de l'app
     * (icônes + libellés) doit y être ENTIÈRE et lisible, nettement séparée
     * de la bande noire système — l'inverse de la capture du S22 où les
     * deux barres se mélangeaient.
     */
    @Test
    fun captureAccueilInsets() {
        composeRule.setContent {
            CadreCapture(ongletActif = 0, insetSimule = true) { ContenuAccueilCapture() }
        }
        capturer("accueil-insets")
    }

    /**
     * v4.2.2 — preuve GIF du Squat bulgare (l'exercice de la capture
     * utilisateur) : le Coach doit afficher une VRAIE frame du GIF intégré
     * (pied arrière sur banc), SANS badge « Schéma animé », et le pavé
     * OBJECTIF doit afficher « 5 reps · Poids du corps » EN ENTIER
     * (correctif de la troncature « Poids du c… »).
     */
    @Test
    fun captureSquatBulgare() {
        val jour = JourProgramme(
            "Legs",
            listOf(
                ExercicePlan(
                    exerciceId = "squat-bulgare", series = 3, repsCible = 5,
                    repsLabel = "5 reps", reposSec = 180, chargeSuggereeKg = null,
                    explication = "Pied arrière surélevé : buste droit, descente verticale."
                ),
                ExercicePlan(
                    exerciceId = "goblet-squat", series = 3, repsCible = 10,
                    repsLabel = "10 reps", reposSec = 90, chargeSuggereeKg = 24.0
                )
            )
        )
        val etat = EtatSeance(jour).apply {
            reps = 5
            poids = 0.0
        }
        composeRule.setContent {
            CadreCapture(ongletActif = null) {
                EcranCoach(
                    etat = etat,
                    equipement = Equipement.SALLE,
                    profil = PROFIL,
                    historique = emptyList(),
                    onTerminee = {},
                    onAbandon = {}
                )
            }
        }
        capturer("squat-bulgare")
    }

    @Test
    fun captureSeance() {
        val etat = EtatSeance(jourPush()).apply {
            logs.add(SerieFaite("dev-couche-halteres", 10, 62.5))
            indexSerie = 1
            reps = 10
            poids = 62.5
        }
        composeRule.setContent {
            CadreCapture(ongletActif = null) {
                EcranCoach(
                    etat = etat,
                    equipement = Equipement.SALLE,
                    profil = PROFIL,
                    historique = historiqueCoach(),
                    onTerminee = {},
                    onAbandon = {}
                )
            }
        }
        capturer("seance")
    }

    @Test
    fun captureFinExercice() {
        val etat = EtatSeance(jourPush()).apply {
            logs.add(SerieFaite("dev-couche-halteres", 10, 62.5))
            logs.add(SerieFaite("dev-couche-halteres", 10, 62.5))
            logs.add(SerieFaite("dev-couche-halteres", 9, 62.5))
            indexSerie = 3
            finExerciceIndex = 0
            ressentis["dev-couche-halteres"] = Moteur.RESSENTI_OK
        }
        composeRule.setContent {
            CadreCapture(ongletActif = null) {
                EcranCoach(
                    etat = etat,
                    equipement = Equipement.SALLE,
                    profil = PROFIL,
                    historique = historiqueCoach(),
                    onTerminee = {},
                    onAbandon = {}
                )
            }
        }
        capturer("fin-exercice")
    }

    /**
     * v4.2.3 — Bibliothèque filtrée sur « Jumping » : la carte qui posait
     * problème sur la capture utilisateur (schéma étiqueté « Mollets »).
     * Elle doit montrer le nouveau patron dédié (saut écarté, bras en V)
     * avec l'étiquette « Saut écarté » — et, autour, la grille valide le
     * correctif v2.0.1 (chaque vignette porte le GIF de SON exercice).
     */
    @Test
    fun captureBibliotheque() {
        composeRule.setContent {
            CadreCapture(ongletActif = 1) {
                EcranExercices(equipement = Equipement.SALLE, profil = PROFIL)
            }
        }
        composeRule.mainClock.advanceTimeBy(600L, false)
        composeRule.onNode(hasSetTextAction()).performTextInput("Jumping")
        capturer("bibliotheque")
    }

    @Test
    fun captureProgres() {
        composeRule.setContent {
            CadreCapture(ongletActif = 2) {
                EcranProgres(
                    historique = historiqueProgres(),
                    profilActif = PROFIL,
                    famille = emptyList(),
                    autocollants = emptyMap()
                )
            }
        }
        capturer("progres")
    }
}
