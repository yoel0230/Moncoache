package com.leoy.moncoach.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Icônes vectorielles maison (material-icons-extended n'est pas dans le dépôt local).
 * Viewport 24x24, style « rempli » cohérent avec les icônes Material de base.
 */

private fun vecteur(nom: String, contenu: ImageVector.Builder.() -> Unit): ImageVector {
    val b = ImageVector.Builder(
        name = nom,
        defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    )
    b.contenu()
    return b.build()
}

private fun ImageVector.Builder.forme(couleur: Color = Color.Black, d: ImageVector.Builder.() -> Unit) { d() }

/** Haltère : deux masses de chaque côté d'une barre centrale. */
val IconeHaltere: ImageVector = vecteur("Haltere") {
    path(fill = SolidColor(Color.Black)) {
        // barre centrale
        moveTo(6.5f, 11.0f); lineTo(17.5f, 11.0f); lineTo(17.5f, 13.0f); lineTo(6.5f, 13.0f); close()
        // masses intérieures
        moveTo(4.5f, 8.5f); lineTo(6.5f, 8.5f); lineTo(6.5f, 15.5f); lineTo(4.5f, 15.5f); close()
        moveTo(17.5f, 8.5f); lineTo(19.5f, 8.5f); lineTo(19.5f, 15.5f); lineTo(17.5f, 15.5f); close()
        // masses extérieures
        moveTo(2.0f, 10.0f); lineTo(4.0f, 10.0f); lineTo(4.0f, 14.0f); lineTo(2.0f, 14.0f); close()
        moveTo(20.0f, 10.0f); lineTo(22.0f, 10.0f); lineTo(22.0f, 14.0f); lineTo(20.0f, 14.0f); close()
    }
}

/** Graphique à barres croissantes (Progrès). */
val IconeGraphique: ImageVector = vecteur("Graphique") {
    path(fill = SolidColor(Color.Black)) {
        moveTo(4.0f, 20.0f); lineTo(7.0f, 20.0f); lineTo(7.0f, 12.0f); lineTo(4.0f, 12.0f); close()
        moveTo(10.0f, 20.0f); lineTo(13.0f, 20.0f); lineTo(13.0f, 8.0f); lineTo(10.0f, 8.0f); close()
        moveTo(16.0f, 20.0f); lineTo(19.0f, 20.0f); lineTo(19.0f, 4.5f); lineTo(16.0f, 4.5f); close()
        moveTo(3.0f, 21.5f); lineTo(21.0f, 21.5f); lineTo(21.0f, 22.5f); lineTo(3.0f, 22.5f); close()
    }
}

/** Flamme (streak). Contour rempli en forme de flamme. */
val IconeFlamme: ImageVector = vecteur("Flamme") {
    path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) {
        moveTo(12.0f, 1.8f)
        curveTo(12.6f, 4.6f, 14.2f, 6.4f, 15.8f, 8.2f)
        curveTo(17.8f, 10.4f, 19.0f, 12.4f, 19.0f, 15.0f)
        curveTo(19.0f, 18.9f, 15.9f, 22.0f, 12.0f, 22.0f)
        curveTo(8.1f, 22.0f, 5.0f, 18.9f, 5.0f, 15.0f)
        curveTo(5.0f, 12.8f, 6.0f, 11.0f, 7.2f, 9.4f)
        curveTo(7.6f, 10.6f, 8.3f, 11.6f, 9.3f, 12.3f)
        curveTo(9.2f, 9.0f, 10.2f, 5.2f, 12.0f, 1.8f)
        close()
    }
}

/** Coche (jour d'entraînement fait). */
val IconeCoche: ImageVector = vecteur("Coche") {
    path(
        fill = null,
        stroke = SolidColor(Color.Black), strokeLineWidth = 2.4f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
    ) {
        moveTo(4.5f, 12.5f); lineTo(9.8f, 17.8f); lineTo(19.5f, 6.5f)
    }
}

/** Moins (absent du jeu d'icônes de base) : simple barre horizontale épaisse. */
val IconeMoins: ImageVector = vecteur("Moins") {
    path(
        fill = null,
        stroke = SolidColor(Color.Black), strokeLineWidth = 3f,
        strokeLineCap = StrokeCap.Round
    ) {
        moveTo(5.0f, 12.0f); lineTo(19.0f, 12.0f)
    }
}

/** Vélo stationnaire (v3.1) : deux roues, cadre et selle, en traits épais. */
val IconeVelo: ImageVector = vecteur("Velo") {
    path(
        fill = null,
        stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
    ) {
        // roues
        moveTo(2.2f, 17.5f); curveTo(2.2f, 15.6f, 3.7f, 14.2f, 5.5f, 14.2f); curveTo(7.3f, 14.2f, 8.8f, 15.6f, 8.8f, 17.5f); curveTo(8.8f, 19.4f, 7.3f, 20.8f, 5.5f, 20.8f); curveTo(3.7f, 20.8f, 2.2f, 19.4f, 2.2f, 17.5f); close()
        moveTo(15.2f, 17.5f); curveTo(15.2f, 15.6f, 16.7f, 14.2f, 18.5f, 14.2f); curveTo(20.3f, 14.2f, 21.8f, 15.6f, 21.8f, 17.5f); curveTo(21.8f, 19.4f, 20.3f, 20.8f, 18.5f, 20.8f); curveTo(16.7f, 20.8f, 15.2f, 19.4f, 15.2f, 17.5f); close()
        // cadre : roue arrière -> pédalier -> tube -> selle ; pédalier -> fourche -> guidon
        moveTo(5.5f, 17.5f); lineTo(11.0f, 17.5f); lineTo(9.2f, 9.5f)
        moveTo(11.0f, 17.5f); lineTo(15.8f, 8.8f); lineTo(18.5f, 17.5f)
        moveTo(9.2f, 9.5f); lineTo(13.5f, 9.5f); lineTo(15.8f, 8.8f)
        // selle et guidon
        moveTo(7.6f, 6.8f); lineTo(11.0f, 6.8f)
        moveTo(15.2f, 5.5f); lineTo(18.2f, 5.5f)
    }
}

/** Trophée (v3.1, autocollants / collection) : coupe avec anses et pied. */
val IconeTrophee: ImageVector = vecteur("Trophee") {
    path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) {
        moveTo(6.0f, 2.5f); lineTo(18.0f, 2.5f); lineTo(18.0f, 4.0f)
        curveTo(19.8f, 4.2f, 21.5f, 5.2f, 21.5f, 7.5f)
        curveTo(21.5f, 10.4f, 19.2f, 12.2f, 16.9f, 12.6f)
        curveTo(15.9f, 14.3f, 14.4f, 15.4f, 13.2f, 15.8f); lineTo(13.2f, 18.5f)
        lineTo(16.5f, 18.5f); lineTo(16.5f, 21.0f); lineTo(7.5f, 21.0f); lineTo(7.5f, 18.5f)
        lineTo(10.8f, 18.5f); lineTo(10.8f, 15.8f)
        curveTo(9.6f, 15.4f, 8.1f, 14.3f, 7.1f, 12.6f)
        curveTo(4.8f, 12.2f, 2.5f, 10.4f, 2.5f, 7.5f)
        curveTo(2.5f, 5.2f, 4.2f, 4.2f, 6.0f, 4.0f); close()
        moveTo(6.0f, 6.2f); curveTo(5.0f, 6.4f, 4.3f, 6.9f, 4.3f, 7.6f)
        curveTo(4.3f, 9.0f, 5.3f, 10.1f, 6.4f, 10.6f)
        curveTo(6.2f, 9.4f, 6.0f, 7.9f, 6.0f, 6.2f); close()
        moveTo(18.0f, 6.2f); curveTo(18.0f, 7.9f, 17.8f, 9.4f, 17.6f, 10.6f)
        curveTo(18.7f, 10.1f, 19.7f, 9.0f, 19.7f, 7.6f)
        curveTo(19.7f, 6.9f, 19.0f, 6.4f, 18.0f, 6.2f); close()
    }
}

/** Barre fixe (v3.1) : barre horizontale sur deux montants, athlète suspendu. */
val IconeBarreFixe: ImageVector = vecteur("BarreFixe") {
    path(
        fill = null,
        stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
    ) {
        moveTo(2.5f, 3.5f); lineTo(21.5f, 3.5f)      // barre
        moveTo(4.5f, 3.5f); lineTo(4.5f, 21.0f)      // montant gauche
        moveTo(19.5f, 3.5f); lineTo(19.5f, 21.0f)    // montant droit
        moveTo(12.0f, 3.5f); lineTo(12.0f, 8.0f)     // bras / suspension
        moveTo(12.0f, 11.5f); lineTo(9.8f, 17.5f)    // jambe gauche
        moveTo(12.0f, 11.5f); lineTo(14.2f, 17.5f)   // jambe droite
    }
    path(fill = SolidColor(Color.Black)) {
        // tête de l'athlète suspendu
        moveTo(12.0f, 6.6f)
        curveTo(10.9f, 6.6f, 10.1f, 7.5f, 10.1f, 8.6f)
        curveTo(10.1f, 9.7f, 10.9f, 10.6f, 12.0f, 10.6f)
        curveTo(13.1f, 10.6f, 13.9f, 9.7f, 13.9f, 8.6f)
        curveTo(13.9f, 7.5f, 13.1f, 6.6f, 12.0f, 6.6f)
        close()
    }
}

/** Grille 4 carrés (onglet Exercices, v4.2 — maquette : PAS l'haltère). */
val IconeGrille: ImageVector = vecteur("Grille") {
    path(fill = SolidColor(Color.Black)) {
        // 4 carrés arrondis (tracés en rectangles simples, remplis)
        moveTo(3.5f, 3.5f); lineTo(10.0f, 3.5f); lineTo(10.0f, 10.0f); lineTo(3.5f, 10.0f); close()
        moveTo(14.0f, 3.5f); lineTo(20.5f, 3.5f); lineTo(20.5f, 10.0f); lineTo(14.0f, 10.0f); close()
        moveTo(3.5f, 14.0f); lineTo(10.0f, 14.0f); lineTo(10.0f, 20.5f); lineTo(3.5f, 20.5f); close()
        moveTo(14.0f, 14.0f); lineTo(20.5f, 14.0f); lineTo(20.5f, 20.5f); lineTo(14.0f, 20.5f); close()
    }
}

/** Étincelle à 4 pointes (carte coach, v4.2). */
val IconeEtincelle: ImageVector = vecteur("Etincelle") {
    path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) {
        moveTo(12.0f, 2.0f)
        curveTo(12.9f, 7.6f, 14.4f, 9.9f, 17.5f, 11.3f)
        curveTo(19.0f, 12.0f, 20.5f, 12.4f, 22.0f, 12.6f)
        curveTo(16.5f, 13.5f, 13.4f, 16.5f, 12.6f, 22.0f)
        curveTo(11.5f, 16.6f, 8.5f, 13.5f, 2.5f, 12.6f)
        curveTo(8.5f, 11.6f, 11.0f, 8.0f, 12.0f, 2.0f)
        close()
    }
}

/** Remplacer (double flèche horizontale ⇄, v4.2 — bouton du haut du Coach). */
val IconeRemplacer: ImageVector = vecteur("Remplacer") {
    path(
        fill = null,
        stroke = SolidColor(Color.Black), strokeLineWidth = 2.1f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
    ) {
        // flèche du haut : vers la droite
        moveTo(3.5f, 7.5f); lineTo(18.0f, 7.5f)
        moveTo(14.5f, 4.0f); lineTo(18.2f, 7.5f); lineTo(14.5f, 11.0f)
        // flèche du bas : vers la gauche
        moveTo(20.5f, 16.5f); lineTo(6.0f, 16.5f)
        moveTo(9.5f, 13.0f); lineTo(5.8f, 16.5f); lineTo(9.5f, 20.0f)
    }
}

/** Horloge (minuteur / durée). */
val IconeHorloge: ImageVector = vecteur("Horloge") {
    path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
        moveTo(12.0f, 2.0f)
        curveTo(6.5f, 2.0f, 2.0f, 6.5f, 2.0f, 12.0f)
        curveTo(2.0f, 17.5f, 6.5f, 22.0f, 12.0f, 22.0f)
        curveTo(17.5f, 22.0f, 22.0f, 17.5f, 22.0f, 12.0f)
        curveTo(22.0f, 6.5f, 17.5f, 2.0f, 12.0f, 2.0f)
        close()
        moveTo(12.5f, 7.0f); lineTo(10.5f, 7.0f); lineTo(10.5f, 13.2f)
        lineTo(16.0f, 16.2f); lineTo(16.9f, 14.6f); lineTo(12.5f, 12.1f); close()
    }
}

/** Haut-parleur actif (Coach Vocal). */
val IconeSon: ImageVector = vecteur("Son") {
    path(fill = SolidColor(Color.Black)) {
        moveTo(3.0f, 9.0f); lineTo(7.0f, 9.0f); lineTo(12.0f, 4.5f); lineTo(12.0f, 19.5f)
        lineTo(7.0f, 15.0f); lineTo(3.0f, 15.0f); close()
    }
    path(
        fill = null, stroke = SolidColor(Color.Black),
        strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round
    ) {
        moveTo(15.5f, 8.5f); curveTo(17.0f, 10.0f, 17.0f, 14.0f, 15.5f, 15.5f)
        moveTo(18.5f, 6.0f); curveTo(21.2f, 9.2f, 21.2f, 14.8f, 18.5f, 18.0f)
    }
}

/** Haut-parleur coupé. */
val IconeSonCoupe: ImageVector = vecteur("SonCoupe") {
    path(fill = SolidColor(Color.Black)) {
        moveTo(3.0f, 9.0f); lineTo(7.0f, 9.0f); lineTo(12.0f, 4.5f); lineTo(12.0f, 19.5f)
        lineTo(7.0f, 15.0f); lineTo(3.0f, 15.0f); close()
    }
    path(
        fill = null, stroke = SolidColor(Color.Black),
        strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round
    ) {
        moveTo(16.0f, 9.0f); lineTo(21.0f, 15.0f)
        moveTo(21.0f, 9.0f); lineTo(16.0f, 15.0f)
    }
}

/** Duo / deux profils. */
val IconeDuo: ImageVector = vecteur("Duo") {
    path(fill = SolidColor(Color.Black)) {
        // Personne gauche
        moveTo(9.0f, 6.0f); curveTo(7.3f, 6.0f, 6.0f, 7.3f, 6.0f, 9.0f)
        curveTo(6.0f, 10.7f, 7.3f, 12.0f, 9.0f, 12.0f); curveTo(10.7f, 12.0f, 12.0f, 10.7f, 12.0f, 9.0f)
        curveTo(12.0f, 7.3f, 10.7f, 6.0f, 9.0f, 6.0f); close()
        moveTo(3.5f, 18.5f); curveTo(3.5f, 15.6f, 6.0f, 14.0f, 9.0f, 14.0f)
        curveTo(12.0f, 14.0f, 14.5f, 15.6f, 14.5f, 18.5f); lineTo(14.5f, 20.0f); lineTo(3.5f, 20.0f); close()
        // Personne droite
        moveTo(16.5f, 7.0f); curveTo(15.1f, 7.0f, 14.0f, 8.1f, 14.0f, 9.5f)
        curveTo(14.0f, 10.9f, 15.1f, 12.0f, 16.5f, 12.0f); curveTo(17.9f, 12.0f, 19.0f, 10.9f, 19.0f, 9.5f)
        curveTo(19.0f, 8.1f, 17.9f, 7.0f, 16.5f, 7.0f); close()
        moveTo(15.2f, 14.3f); curveTo(18.0f, 14.6f, 20.5f, 16.0f, 20.5f, 18.5f)
        lineTo(20.5f, 20.0f); lineTo(16.0f, 20.0f); lineTo(16.0f, 18.0f); close()
    }
}
