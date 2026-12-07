package com.leoy.moncoach

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.leoy.moncoach.data.Compagnons
import com.leoy.moncoach.data.Equipement
import com.leoy.moncoach.data.EspeceCompagnon
import com.leoy.moncoach.data.ExercicePlan
import com.leoy.moncoach.data.JourProgramme
import com.leoy.moncoach.data.Mentor
import com.leoy.moncoach.data.ModeSeance
import com.leoy.moncoach.data.Niveau
import com.leoy.moncoach.data.Objectif
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.SeanceFaite
import com.leoy.moncoach.data.SerieFaite
import com.leoy.moncoach.ui.CarteCelebrationEvolution
import com.leoy.moncoach.ui.CarteSouvenirBitmap
import com.leoy.moncoach.ui.EcranAccueil
import com.leoy.moncoach.ui.EcranProgres
import com.leoy.moncoach.ui.Fond
import com.leoy.moncoach.ui.MonCoachTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-night-xxhdpi")
class CapturesV8Test {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun jourRelatif(offsetJours: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("America/Toronto"))
        cal.set(Calendar.HOUR_OF_DAY, 18)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, offsetJours)
        return cal.timeInMillis
    }

    private fun dossierCaptures(): File {
        val dir = File(System.getProperty("moncoach.captures.dir") ?: "build/captures")
        dir.mkdirs()
        return dir
    }

    private fun sauverDecor(nom: String) {
        composeRule.mainClock.advanceTimeBy(1200L, false)
        composeRule.runOnUiThread { }
        val decor = composeRule.activity.window.decorView
        var bitmap: Bitmap? = null
        composeRule.runOnUiThread {
            val b = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
            decor.draw(Canvas(b))
            bitmap = b
        }
        val b = requireNotNull(bitmap)
        File(dossierCaptures(), "$nom.png").outputStream().use { out ->
            check(b.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        println("CAPTURE_V8 $nom : ${b.width}x${b.height}")
    }

    private val papa = Profil(
        objectif = Objectif.FORCE, niveau = Niveau.INTERMEDIAIRE, equipement = Equipement.SALLE,
        joursParSemaine = 3, age = 36, poidsKg = 78.0, id = "papa", prenom = "Papa",
        especeCompagnon = EspeceCompagnon.TERROK
    )

    private val leo = Profil(
        objectif = Objectif.FORME, niveau = Niveau.DEBUTANT, equipement = Equipement.CORPS,
        joursParSemaine = 2, age = 9, poidsKg = 30.0, id = "leo", prenom = "Léo",
        especeCompagnon = EspeceCompagnon.PYROX
    )

    private val maya = Profil(
        objectif = Objectif.FORME, niveau = Niveau.DEBUTANT, equipement = Equipement.CORPS,
        joursParSemaine = 2, age = 7, poidsKg = 24.0, id = "maya", prenom = "Maya",
        especeCompagnon = EspeceCompagnon.AQUALYS
    )

    private fun historiqueDense(): List<SeanceFaite> = (0..13).flatMap { sem ->
        listOf(
            SeanceFaite(jourRelatif(-sem * 7 - 5), "Push", 2100, listOf(SerieFaite("dev-couche-barre", 8, 70.0))),
            SeanceFaite(jourRelatif(-sem * 7 - 3), "Pull", 2100, listOf(SerieFaite("rowing-barre", 8, 65.0))),
            SeanceFaite(jourRelatif(-sem * 7 - 1), "Legs", 2100, listOf(SerieFaite("squat-barre", 8, 85.0)))
        )
    }

    @Test
    fun v8_01_accueilAvecGardienEtFamille() {
        val histPapa = historiqueDense()
        val jourPush = JourProgramme("Push", listOf(ExercicePlan("dev-couche-halteres", 3, 10, "10 reps", 90, 22.0)))
        val famille = listOf(papa to histPapa, leo to histPapa.take(10), maya to histPapa.take(3))
        composeRule.setContent {
            MonCoachTheme {
                Box(Modifier.fillMaxSize().background(Fond)) {
                    EcranAccueil(
                        profil = papa,
                        programme = listOf(jourPush),
                        historique = histPapa,
                        profils = listOf(papa, leo, maya),
                        modeJour = ModeSeance.SALLE,
                        equipementJour = Equipement.SALLE,
                        onModeChange = {},
                        onChoisirProfil = {},
                        onDemarrer = {},
                        familleHistoriques = famille,
                        bonusCoopSemaine = 1
                    )
                }
            }
        }
        sauverDecor("v8_01_accueil_gardien")
    }

    @Test
    fun v8_02_sanctuaireHoloGardiens() {
        val histPapa = historiqueDense()
        val famille = listOf(papa to histPapa, leo to histPapa.take(10), maya to histPapa.take(3))
        composeRule.setContent {
            MonCoachTheme {
                Column(Modifier.fillMaxSize().background(Fond)) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        EcranProgres(
                            historique = histPapa,
                            profilActif = papa,
                            famille = famille,
                            ouvrirSanctuaireToken = 1,
                            bonusCoopSemaine = 1
                        )
                    }
                    // Simulation de la NavigationBar (76 dp) présente dans MainActivity
                    Box(Modifier.fillMaxWidth().height(76.dp).background(com.leoy.moncoach.ui.Surface))
                }
            }
        }
        sauverDecor("v8_02_sanctuaire_holo")
    }

    @Test
    fun v8_03_celebrationEvolutionDialogue() {
        val stades = Compagnons.tousLesStades(EspeceCompagnon.PYROX)
        composeRule.setContent {
            MonCoachTheme {
                Box(
                    Modifier.fillMaxSize().background(Fond).padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CarteCelebrationEvolution(
                        espece = EspeceCompagnon.PYROX,
                        ancien = stades[1],
                        nouveau = stades[3],
                        prenom = "Léo",
                        animer = false,
                        onContinuer = {}
                    )
                }
            }
        }
        sauverDecor("v8_03_bilan_evolution")
    }

    @Test
    fun v8_04_carteSouvenirBitmapAvecPortrait3D() {
        val histPapa = historiqueDense()
        val seance = histPapa.first()
        val bilan = Mentor.analyserFinSeance(seance, histPapa.drop(1), papa)
        val bmp = CarteSouvenirBitmap.generer(
            seance = seance,
            profil = papa,
            bilan = bilan,
            historiqueComplet = histPapa.drop(1),
            context = composeRule.activity,
            couronneTribu = true
        )
        File(dossierCaptures(), "v8_04_carte_souvenir_v8.png").outputStream().use { out ->
            check(bmp.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
    }
}
