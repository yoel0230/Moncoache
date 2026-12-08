package com.leoy.moncoach.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.leoy.moncoach.data.ModeTheme
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.R
import com.leoy.moncoach.data.Groupe

/**
 * ============================================================
 * MonCoach v4.1 — DESIGN SYSTEM (habillage visuel uniquement)
 * ============================================================
 * Style imposé : sombre, net, énergique. AUCUN dégradé décoratif,
 * pas d'ombres lourdes, pas d'emoji dans l'interface, icônes
 * vectorielles à trait de 2 dp.
 *
 * TOKENS (sombre) :
 *  - Fond            #0A0E12
 *  - Surface         #121920
 *  - Surface élevée  #1B232E
 *  - Bordure fine    #1F2A36 (1 dp)
 *  - Séparateur      #2C3947
 *  - Accent UNIQUE   #A3E635 (vert citron), texte sur accent #0F1A05
 *  - Texte principal #F1F5F9, secondaire #9AA7B8, tertiaire #8B98A9
 *  - Orange #FB923C : RÉSERVÉ aux alertes douces (retard, fatigue)
 *    et à la série de jours (streak). Bleu/violet : seulement pour
 *    distinguer les groupes musculaires dans les graphiques.
 *
 * CONTRASTES VÉRIFIÉS (WCAG, fond #0A0E12 / surface #121920) :
 *  - #F1F5F9 sur #0A0E12 ≈ 15,9:1 ; sur #121920 ≈ 14,6:1
 *  - #9AA7B8 sur #0A0E12 ≈ 7,6:1  ; sur #121920 ≈ 7,0:1
 *  - #8B98A9 sur #0A0E12 ≈ 6,1:1  ; sur #121920 ≈ 5,6:1  (≥ 4,5:1 ✔)
 *  - #0F1A05 sur #A3E635 ≈ 10,4:1 (texte sur accent ✔)
 *  - #FB923C sur #0A0E12 ≈ 7,0:1 (alertes/streak, grands éléments)
 * Thème clair (même hiérarchie, suit le réglage système) :
 *  - Fond #F4F6F8, surface #FFFFFF, surface élevée #E9EEF3,
 *    bordure #D8E0E8, texte #10161D (≈15:1), secondaire #44586C (≈7:1),
 *    tertiaire #55697E (≈5,4:1), accent « texte » assombri #4D7C0F
 *    pour rester lisible sur fond clair (les aplats gardent le citron).
 *
 * POLICES EMBARQUÉES (hors-ligne, res/font, licence OFL 1.1 —
 * crédits complets dans assets/credits-polices.txt, embarqué dans l'APK) :
 *  - Space Grotesk 500/600/700 (titres et chiffres), statiques TTF
 *    servies par l'API Google Fonts (fonts.gstatic.com, Inter v20,
 *    Space Grotesk v22 ; sources : github.com/google/fonts,
 *    ofl/inter et ofl/spacegrotesk).
 *  - Inter 400/500/600 (texte courant).
 *  - Chiffres TABULAIRES (« tnum ») pour minuteurs, poids, reps.
 *
 * Les couleurs historiques (Fond, Surface, TexteDoux…) sont des
 * PROPRIÉTÉS `@Composable @ReadOnlyComposable` adossées à
 * [LocalPaletteMonCoach] : aucun état mutable global ne survit hors
 * du graphe Compose.
 */

data class PaletteMonCoach(
    val sombre: Boolean,
    val fond: Color,
    val surface: Color,
    val surface2: Color,
    val bordureFine: Color,
    val separateur: Color,
    val vertEnergie: Color,
    val emeraude: Color,
    val orangeAccent: Color,
    val orangeVif: Color,
    val textePrincipal: Color,
    val texteDoux: Color,
    val texteTertiaire: Color,
    val bleuInfo: Color,
    val violetAccent: Color,
    val roseAccent: Color
)

val PaletteSombre = PaletteMonCoach(
    sombre = true,
    fond = Color(0xFF0A0E12),
    surface = Color(0xFF121920),
    surface2 = Color(0xFF1B232E),
    bordureFine = Color(0xFF1F2A36),
    separateur = Color(0xFF2C3947),
    vertEnergie = Color(0xFFA3E635),
    emeraude = Color(0xFF34D399),
    orangeAccent = Color(0xFFFB923C),
    orangeVif = Color(0xFFF97316),
    textePrincipal = Color(0xFFF1F5F9),
    texteDoux = Color(0xFF9AA7B8),
    texteTertiaire = Color(0xFF8B98A9),
    bleuInfo = Color(0xFF38BDF8),
    violetAccent = Color(0xFFA78BFA),
    roseAccent = Color(0xFFFB7185)
)

val PaletteClaire = PaletteMonCoach(
    sombre = false,
    fond = Color(0xFFF4F6F8),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFE9EEF3),
    bordureFine = Color(0xFFD8E0E8),
    separateur = Color(0xFFC3CEDA),
    vertEnergie = Color(0xFF4D7C0F),
    emeraude = Color(0xFF0E7A5F),
    orangeAccent = Color(0xFFC2510A),
    orangeVif = Color(0xFFC2510A),
    textePrincipal = Color(0xFF10161D),
    texteDoux = Color(0xFF44586C),
    texteTertiaire = Color(0xFF55697E),
    bleuInfo = Color(0xFF0369A1),
    violetAccent = Color(0xFF6D4FC2),
    roseAccent = Color(0xFFC2274B)
)

val LocalPaletteMonCoach = staticCompositionLocalOf { PaletteSombre }

val MonCoachPalette: PaletteMonCoach
    @Composable
    @ReadOnlyComposable
    get() = LocalPaletteMonCoach.current

val Fond: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.fond
val Surface: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.surface
val Surface2: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.surface2
/** Bordure fine 1 dp des cartes. */
val BordureFine: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.bordureFine
/** Séparateur plus marqué. */
val Separateur: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.separateur

val VertEnergie: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.vertEnergie
val Emeraude: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.emeraude
val OrangeAccent: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.orangeAccent
val OrangeVif: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.orangeVif
val TextePrincipal: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.textePrincipal
val TexteDoux: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.texteDoux
val TexteTertiaire: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.texteTertiaire
/** Texte posé sur l'accent citron (toujours sombre, l'aplat reste citron dans les deux thèmes). */
val TexteSurAccent: Color = Color(0xFF0F1A05)
/** Aplat accent, identique dans les deux thèmes (boutons, disques, anneaux). */
val AccentAplat: Color = Color(0xFFA3E635)
val BleuInfo: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.bleuInfo
val VioletAccent: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.violetAccent
val RoseAccent: Color @Composable @ReadOnlyComposable get() = LocalPaletteMonCoach.current.roseAccent

/** Couleur par groupe musculaire — réservée aux puces et aux graphiques. */
@Composable
@ReadOnlyComposable
fun couleurGroupe(g: Groupe): Color {
    val p = LocalPaletteMonCoach.current
    return when (g) {
        Groupe.PECTORAUX -> p.bleuInfo
        Groupe.DOS -> p.violetAccent
        Groupe.JAMBES -> p.vertEnergie
        Groupe.EPAULES -> p.orangeAccent
        Groupe.BRAS -> p.roseAccent
        Groupe.ABDOS -> p.emeraude
        Groupe.CARDIO -> p.bleuInfo
        Groupe.MOBILITE -> p.bleuInfo
    }
}

/** Espacements sur une grille de 4 dp. */
object Espacements {
    val TresPetit = 4.dp
    val Petit = 8.dp
    val Moyen = 16.dp
    val Grand = 24.dp
    val Enorme = 32.dp
}

// ---------- Polices embarquées ----------
val PoliceTitres = FontFamily(
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold)
)
val PoliceTexte = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold)
)

/** Style « très gros chiffre » tabulaire (40-44 sp, Space Grotesk). */
fun styleGrosChiffre(taille: Int = 42): TextStyle = TextStyle(
    fontFamily = PoliceTitres, fontWeight = FontWeight.Bold,
    fontSize = taille.sp, fontFeatureSettings = "tnum"
)
/** Style tabulaire pour minuteurs, poids et reps (dans le corps de texte). */
val StyleTabulaire = TextStyle(fontFeatureSettings = "tnum")

/**
 * Échelle typographique v4.1 :
 *  - titre d'écran 30 sp (headlineLarge), nom de séance 44 sp (displayLarge),
 *  - très gros chiffre 40-44 sp (displayMedium, Space Grotesk, tabulaire),
 *  - titre de carte 15-17 sp semi-gras (titleMedium/titleSmall),
 *  - corps 14 sp (bodyMedium, Inter), légende 12-13 sp (bodySmall/labelMedium).
 */
val TypographieMonCoach = Typography(
    displayLarge = TextStyle(fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 46.sp),
    displayMedium = TextStyle(fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 42.sp, fontFeatureSettings = "tnum"),
    headlineLarge = TextStyle(fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = PoliceTitres, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = PoliceTitres, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = PoliceTitres, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontFamily = PoliceTexte, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontFamily = PoliceTexte, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontFamily = PoliceTexte, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = PoliceTexte, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = PoliceTexte, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = PoliceTexte, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = PoliceTexte, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = PoliceTexte, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 15.sp)
)

/** Formes v4.1 : cartes 20 dp, bloc d'action 24 dp, boutons 16-18 dp. */
val FormesMonCoach = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private val SchemeClair = lightColorScheme(
    primary = Color(0xFF4D7C0F),
    onPrimary = Color.White,
    secondary = Color(0xFFC2510A),
    onSecondary = Color.White,
    tertiary = Color(0xFF0369A1),
    background = Color(0xFFF4F6F8),
    onBackground = Color(0xFF10161D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF10161D),
    surfaceVariant = Color(0xFFE9EEF3),
    onSurfaceVariant = Color(0xFF44586C),
    outline = Color(0xFFD8E0E8)
)

private val SchemeSombre = darkColorScheme(
    primary = Color(0xFFA3E635),
    onPrimary = Color(0xFF0F1A05),
    secondary = Color(0xFFFB923C),
    onSecondary = Color(0xFF1A0E02),
    tertiary = Color(0xFF38BDF8),
    background = Color(0xFF0A0E12),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF121920),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1B232E),
    onSurfaceVariant = Color(0xFF9AA7B8),
    outline = Color(0xFF1F2A36)
)

/**
 * Thème v4.1 : suit le réglage système (sombre/clair), MÊME hiérarchie
 * dans les deux thèmes. Plus de couleurs dynamiques Material You :
 * la palette imposée (accent unique) doit rester identique partout.
 */
@Composable
fun MonCoachTheme(
    modeTheme: ModeTheme = ModeTheme.SYSTEME,
    content: @Composable () -> Unit
) {
    val sombre = when (modeTheme) {
        ModeTheme.SYSTEME -> isSystemInDarkTheme()
        ModeTheme.SOMBRE -> true
        ModeTheme.CLAIR -> false
    }
    val palette = if (sombre) PaletteSombre else PaletteClaire
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val ctrl = WindowCompat.getInsetsController(window, view)
            ctrl.isAppearanceLightStatusBars = !sombre
            ctrl.isAppearanceLightNavigationBars = !sombre
        }
    }
    CompositionLocalProvider(
        LocalPaletteMonCoach provides palette,
        LocalContentColor provides palette.textePrincipal
    ) {
        MaterialTheme(
            colorScheme = if (sombre) SchemeSombre else SchemeClair,
            typography = TypographieMonCoach,
            shapes = FormesMonCoach,
            content = content
        )
    }
}
