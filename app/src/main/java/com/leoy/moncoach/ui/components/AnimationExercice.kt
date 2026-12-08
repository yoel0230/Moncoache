package com.leoy.moncoach.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leoy.moncoach.data.AnimationPattern
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Pose du personnage bâton, en coordonnées normalisées (0..1). */
private data class Pose(
    val head: Offset, val shoulder: Offset, val hip: Offset,
    val elbow: Offset, val hand: Offset,
    val knee: Offset, val ankle: Offset,
    val elbow2: Offset? = null, val hand2: Offset? = null,
    val knee2: Offset? = null, val ankle2: Offset? = null
)

private fun lerp(a: Offset, b: Offset, k: Float) =
    Offset(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k)

private fun lerpPose(a: Pose, b: Pose, k: Float) = Pose(
    lerp(a.head, b.head, k), lerp(a.shoulder, b.shoulder, k), lerp(a.hip, b.hip, k),
    lerp(a.elbow, b.elbow, k), lerp(a.hand, b.hand, k),
    lerp(a.knee, b.knee, k), lerp(a.ankle, b.ankle, k),
    if (a.elbow2 != null && b.elbow2 != null) lerp(a.elbow2, b.elbow2, k) else null,
    if (a.hand2 != null && b.hand2 != null) lerp(a.hand2, b.hand2, k) else null,
    if (a.knee2 != null && b.knee2 != null) lerp(a.knee2, b.knee2, k) else null,
    if (a.ankle2 != null && b.ankle2 != null) lerp(a.ankle2, b.ankle2, k) else null
)

private val DEBOUT = Pose(
    head = Offset(0.50f, 0.17f), shoulder = Offset(0.50f, 0.27f), hip = Offset(0.50f, 0.53f),
    elbow = Offset(0.54f, 0.40f), hand = Offset(0.54f, 0.54f),
    knee = Offset(0.51f, 0.69f), ankle = Offset(0.51f, 0.86f)
)

/** Pose interpolée pour un patron : k = amplitude 0..1, m = oscillation signée -1..1. */
private fun posePour(pattern: AnimationPattern, k: Float, m: Float): Pose = when (pattern) {
    AnimationPattern.SQUAT -> lerpPose(DEBOUT, Pose(
        head = Offset(0.60f, 0.27f), shoulder = Offset(0.57f, 0.37f), hip = Offset(0.42f, 0.65f),
        elbow = Offset(0.70f, 0.44f), hand = Offset(0.83f, 0.44f),
        knee = Offset(0.63f, 0.71f), ankle = Offset(0.52f, 0.86f)), k)
    AnimationPattern.HINGE -> lerpPose(DEBOUT, Pose(
        head = Offset(0.69f, 0.27f), shoulder = Offset(0.63f, 0.34f), hip = Offset(0.38f, 0.52f),
        elbow = Offset(0.65f, 0.47f), hand = Offset(0.65f, 0.65f),
        knee = Offset(0.49f, 0.69f), ankle = Offset(0.50f, 0.86f)), k)
    AnimationPattern.PUSH_HORIZONTAL -> lerpPose( // développé couché sur banc
        Pose(head = Offset(0.17f, 0.48f), shoulder = Offset(0.28f, 0.49f), hip = Offset(0.56f, 0.49f),
            elbow = Offset(0.30f, 0.34f), hand = Offset(0.30f, 0.18f),
            knee = Offset(0.70f, 0.49f), ankle = Offset(0.70f, 0.78f)),
        Pose(head = Offset(0.17f, 0.48f), shoulder = Offset(0.28f, 0.49f), hip = Offset(0.56f, 0.49f),
            elbow = Offset(0.41f, 0.36f), hand = Offset(0.30f, 0.33f),
            knee = Offset(0.70f, 0.49f), ankle = Offset(0.70f, 0.78f)), k)
    AnimationPattern.PUSH_VERTICAL -> lerpPose(DEBOUT.copy(elbow = Offset(0.40f, 0.38f), hand = Offset(0.46f, 0.30f)),
        DEBOUT.copy(elbow = Offset(0.46f, 0.15f), hand = Offset(0.48f, 0.03f)), k)
    AnimationPattern.PULL_HORIZONTAL -> lerpPose( // rowing penché : le coude recule
        Pose(head = Offset(0.70f, 0.25f), shoulder = Offset(0.63f, 0.32f), hip = Offset(0.38f, 0.51f),
            elbow = Offset(0.62f, 0.47f), hand = Offset(0.71f, 0.66f),
            knee = Offset(0.49f, 0.68f), ankle = Offset(0.50f, 0.86f)),
        Pose(head = Offset(0.70f, 0.25f), shoulder = Offset(0.63f, 0.32f), hip = Offset(0.38f, 0.51f),
            elbow = Offset(0.36f, 0.42f), hand = Offset(0.52f, 0.53f),
            knee = Offset(0.49f, 0.68f), ankle = Offset(0.50f, 0.86f)), k)
    AnimationPattern.PULL_VERTICAL -> lerpPose( // traction : le corps monte vers la barre
        Pose(head = Offset(0.50f, 0.31f), shoulder = Offset(0.50f, 0.39f), hip = Offset(0.50f, 0.63f),
            elbow = Offset(0.50f, 0.26f), hand = Offset(0.50f, 0.12f),
            knee = Offset(0.52f, 0.77f), ankle = Offset(0.52f, 0.91f)),
        Pose(head = Offset(0.50f, 0.17f), shoulder = Offset(0.50f, 0.25f), hip = Offset(0.50f, 0.49f),
            elbow = Offset(0.35f, 0.29f), hand = Offset(0.50f, 0.12f),
            knee = Offset(0.52f, 0.64f), ankle = Offset(0.52f, 0.79f)), k)
    AnimationPattern.LUNGE -> lerpPose(
        Pose(head = Offset(0.48f, 0.13f), shoulder = Offset(0.48f, 0.23f), hip = Offset(0.48f, 0.46f),
            elbow = Offset(0.53f, 0.35f), hand = Offset(0.53f, 0.49f),
            knee = Offset(0.63f, 0.59f), ankle = Offset(0.65f, 0.86f),
            knee2 = Offset(0.33f, 0.63f), ankle2 = Offset(0.24f, 0.86f)),
        Pose(head = Offset(0.48f, 0.26f), shoulder = Offset(0.48f, 0.36f), hip = Offset(0.48f, 0.59f),
            elbow = Offset(0.53f, 0.48f), hand = Offset(0.53f, 0.62f),
            knee = Offset(0.65f, 0.65f), ankle = Offset(0.65f, 0.86f),
            knee2 = Offset(0.33f, 0.79f), ankle2 = Offset(0.24f, 0.86f)), k)
    AnimationPattern.CURL -> lerpPose(DEBOUT,
        DEBOUT.copy(elbow = Offset(0.54f, 0.40f), hand = Offset(0.63f, 0.29f)), k)
    AnimationPattern.EXTENSION_TRICEPS -> lerpPose(
        DEBOUT.copy(elbow = Offset(0.58f, 0.16f), hand = Offset(0.45f, 0.14f)),
        DEBOUT.copy(elbow = Offset(0.58f, 0.16f), hand = Offset(0.60f, 0.02f)), k)
    AnimationPattern.ELEVATION_LATERALE -> lerpPose( // vue de face, les deux bras
        Pose(head = Offset(0.50f, 0.16f), shoulder = Offset(0.50f, 0.27f), hip = Offset(0.50f, 0.54f),
            elbow = Offset(0.37f, 0.35f), hand = Offset(0.31f, 0.52f),
            knee = Offset(0.46f, 0.69f), ankle = Offset(0.44f, 0.86f),
            elbow2 = Offset(0.63f, 0.35f), hand2 = Offset(0.69f, 0.52f),
            knee2 = Offset(0.54f, 0.69f), ankle2 = Offset(0.56f, 0.86f)),
        Pose(head = Offset(0.50f, 0.16f), shoulder = Offset(0.50f, 0.27f), hip = Offset(0.50f, 0.54f),
            elbow = Offset(0.28f, 0.25f), hand = Offset(0.13f, 0.23f),
            knee = Offset(0.46f, 0.69f), ankle = Offset(0.44f, 0.86f),
            elbow2 = Offset(0.72f, 0.25f), hand2 = Offset(0.87f, 0.23f),
            knee2 = Offset(0.54f, 0.69f), ankle2 = Offset(0.56f, 0.86f)), k)
    AnimationPattern.FLY -> lerpPose( // écarté couché : le bras s'ouvre en arc
        Pose(head = Offset(0.17f, 0.48f), shoulder = Offset(0.28f, 0.49f), hip = Offset(0.56f, 0.49f),
            elbow = Offset(0.33f, 0.32f), hand = Offset(0.30f, 0.16f),
            knee = Offset(0.70f, 0.49f), ankle = Offset(0.70f, 0.78f)),
        Pose(head = Offset(0.17f, 0.48f), shoulder = Offset(0.28f, 0.49f), hip = Offset(0.56f, 0.49f),
            elbow = Offset(0.49f, 0.42f), hand = Offset(0.60f, 0.40f),
            knee = Offset(0.70f, 0.49f), ankle = Offset(0.70f, 0.78f)), k)
    AnimationPattern.DIP -> lerpPose(
        Pose(head = Offset(0.50f, 0.15f), shoulder = Offset(0.50f, 0.25f), hip = Offset(0.50f, 0.49f),
            elbow = Offset(0.39f, 0.36f), hand = Offset(0.31f, 0.43f),
            knee = Offset(0.59f, 0.65f), ankle = Offset(0.61f, 0.86f)),
        Pose(head = Offset(0.50f, 0.25f), shoulder = Offset(0.50f, 0.35f), hip = Offset(0.50f, 0.59f),
            elbow = Offset(0.33f, 0.30f), hand = Offset(0.31f, 0.43f),
            knee = Offset(0.64f, 0.71f), ankle = Offset(0.59f, 0.86f)), k)
    AnimationPattern.CRUNCH -> lerpPose(
        Pose(head = Offset(0.17f, 0.57f), shoulder = Offset(0.28f, 0.61f), hip = Offset(0.55f, 0.63f),
            elbow = Offset(0.23f, 0.49f), hand = Offset(0.15f, 0.45f),
            knee = Offset(0.66f, 0.43f), ankle = Offset(0.81f, 0.63f)),
        Pose(head = Offset(0.26f, 0.41f), shoulder = Offset(0.36f, 0.47f), hip = Offset(0.55f, 0.63f),
            elbow = Offset(0.31f, 0.35f), hand = Offset(0.23f, 0.31f),
            knee = Offset(0.66f, 0.43f), ankle = Offset(0.81f, 0.63f)), k)
    AnimationPattern.PLANCHE -> { // statique : légère oscillation de respiration
        val dy = m * 0.012f
        Pose(head = Offset(0.16f, 0.38f + dy), shoulder = Offset(0.27f, 0.40f + dy), hip = Offset(0.58f, 0.44f + dy),
            elbow = Offset(0.27f, 0.58f), hand = Offset(0.38f, 0.58f),
            knee = Offset(0.74f, 0.50f + dy), ankle = Offset(0.91f, 0.57f))
    }
    AnimationPattern.LEG_RAISE -> lerpPose(
        Pose(head = Offset(0.15f, 0.59f), shoulder = Offset(0.25f, 0.61f), hip = Offset(0.47f, 0.63f),
            elbow = Offset(0.29f, 0.67f), hand = Offset(0.39f, 0.69f),
            knee = Offset(0.66f, 0.63f), ankle = Offset(0.85f, 0.63f)),
        Pose(head = Offset(0.15f, 0.59f), shoulder = Offset(0.25f, 0.61f), hip = Offset(0.47f, 0.63f),
            elbow = Offset(0.29f, 0.67f), hand = Offset(0.39f, 0.69f),
            knee = Offset(0.55f, 0.37f), ankle = Offset(0.59f, 0.14f)), k)
    AnimationPattern.ETIREMENT -> lerpPose(DEBOUT, Pose(
        head = Offset(0.58f, 0.24f), shoulder = Offset(0.55f, 0.33f), hip = Offset(0.44f, 0.55f),
        elbow = Offset(0.66f, 0.42f), hand = Offset(0.78f, 0.46f),
        knee = Offset(0.50f, 0.70f), ankle = Offset(0.50f, 0.86f)), k)
    AnimationPattern.TWIST -> { // assis : les mains balayent à gauche et à droite (m signé)
        val dx = m * 0.19f
        Pose(head = Offset(0.50f, 0.19f), shoulder = Offset(0.50f, 0.29f), hip = Offset(0.50f, 0.55f),
            elbow = Offset(0.45f + dx * 0.4f, 0.41f), hand = Offset(0.50f + dx, 0.43f),
            knee = Offset(0.40f, 0.65f), ankle = Offset(0.38f, 0.86f),
            elbow2 = Offset(0.55f + dx * 0.4f, 0.41f), hand2 = Offset(0.50f + dx, 0.43f),
            knee2 = Offset(0.60f, 0.65f), ankle2 = Offset(0.62f, 0.86f))
    }
    AnimationPattern.SUPERMAN -> lerpPose(
        Pose(head = Offset(0.15f, 0.57f), shoulder = Offset(0.25f, 0.59f), hip = Offset(0.52f, 0.61f),
            elbow = Offset(0.13f, 0.55f), hand = Offset(0.03f, 0.53f),
            knee = Offset(0.68f, 0.62f), ankle = Offset(0.87f, 0.61f)),
        Pose(head = Offset(0.15f, 0.45f), shoulder = Offset(0.25f, 0.47f), hip = Offset(0.52f, 0.59f),
            elbow = Offset(0.13f, 0.43f), hand = Offset(0.03f, 0.39f),
            knee = Offset(0.68f, 0.53f), ankle = Offset(0.87f, 0.43f)), k)
    AnimationPattern.MOLLETS -> { // tout le corps monte sur la pointe des pieds
        val dy = -0.05f * k
        DEBOUT.copy(
            head = DEBOUT.head.copy(y = DEBOUT.head.y + dy),
            shoulder = DEBOUT.shoulder.copy(y = DEBOUT.shoulder.y + dy),
            hip = DEBOUT.hip.copy(y = DEBOUT.hip.y + dy),
            elbow = DEBOUT.elbow.copy(y = DEBOUT.elbow.y + dy),
            hand = DEBOUT.hand.copy(y = DEBOUT.hand.y + dy),
            knee = DEBOUT.knee.copy(y = DEBOUT.knee.y + dy * 0.6f)
        )
    }
    AnimationPattern.BIRD_DOG -> lerpPose( // à quatre pattes : bras avant + jambe opposée tendue
        Pose(head = Offset(0.15f, 0.28f), shoulder = Offset(0.27f, 0.34f), hip = Offset(0.56f, 0.36f),
            elbow = Offset(0.27f, 0.51f), hand = Offset(0.27f, 0.67f),
            knee = Offset(0.56f, 0.53f), ankle = Offset(0.57f, 0.67f),
            elbow2 = Offset(0.31f, 0.51f), hand2 = Offset(0.31f, 0.67f),
            knee2 = Offset(0.60f, 0.53f), ankle2 = Offset(0.61f, 0.67f)),
        Pose(head = Offset(0.15f, 0.28f), shoulder = Offset(0.27f, 0.34f), hip = Offset(0.56f, 0.36f),
            elbow = Offset(0.15f, 0.26f), hand = Offset(0.04f, 0.20f),
            knee = Offset(0.56f, 0.53f), ankle = Offset(0.57f, 0.67f),
            elbow2 = Offset(0.31f, 0.51f), hand2 = Offset(0.31f, 0.67f),
            knee2 = Offset(0.73f, 0.38f), ankle2 = Offset(0.91f, 0.34f)), k)
    AnimationPattern.JUMPING_JACK -> lerpPose( // vue de face : fermé (pieds joints, bras bas) -> ouvert (écarté, bras en V)
        Pose(head = Offset(0.50f, 0.16f), shoulder = Offset(0.50f, 0.27f), hip = Offset(0.50f, 0.54f),
            elbow = Offset(0.42f, 0.38f), hand = Offset(0.40f, 0.53f),
            knee = Offset(0.47f, 0.69f), ankle = Offset(0.47f, 0.86f),
            elbow2 = Offset(0.58f, 0.38f), hand2 = Offset(0.60f, 0.53f),
            knee2 = Offset(0.53f, 0.69f), ankle2 = Offset(0.53f, 0.86f)),
        Pose(head = Offset(0.50f, 0.16f), shoulder = Offset(0.50f, 0.27f), hip = Offset(0.50f, 0.54f),
            elbow = Offset(0.33f, 0.18f), hand = Offset(0.26f, 0.03f),
            knee = Offset(0.36f, 0.69f), ankle = Offset(0.28f, 0.86f),
            elbow2 = Offset(0.67f, 0.18f), hand2 = Offset(0.74f, 0.03f),
            knee2 = Offset(0.64f, 0.69f), ankle2 = Offset(0.72f, 0.86f)), k)
    AnimationPattern.VELO -> // assis, les jambes pédalent en alternance (repli bâton — le GIF réel prime)
        lerpPose(
            Pose(head = Offset(0.42f, 0.14f), shoulder = Offset(0.44f, 0.25f), hip = Offset(0.46f, 0.50f),
                elbow = Offset(0.56f, 0.36f), hand = Offset(0.64f, 0.30f),
                knee = Offset(0.64f, 0.52f), ankle = Offset(0.66f, 0.72f),
                knee2 = Offset(0.58f, 0.66f), ankle2 = Offset(0.52f, 0.82f)),
            Pose(head = Offset(0.42f, 0.14f), shoulder = Offset(0.44f, 0.25f), hip = Offset(0.46f, 0.50f),
                elbow = Offset(0.56f, 0.36f), hand = Offset(0.64f, 0.30f),
                knee = Offset(0.58f, 0.66f), ankle = Offset(0.52f, 0.82f),
                knee2 = Offset(0.64f, 0.52f), ankle2 = Offset(0.66f, 0.72f)), k)
}

private fun DrawScope.dessinerScene(pattern: AnimationPattern, phase: Float, palette: PaletteMonCoach) {
    val w = size.width; val h = size.height
    fun pt(o: Offset) = Offset(o.x * w, o.y * h)
    val trait = 5.dp.toPx()
    val traitFin = 3.dp.toPx()
    val k = ((1 - cos(2 * PI * phase)) / 2).toFloat() // aller-retour fluide 0->1->0
    val m = sin(2 * PI * phase).toFloat()
    val pose = posePour(pattern, k, m)
    val decor = palette.texteDoux.copy(alpha = 0.55f)

    // ---- Décor selon le patron ----
    when (pattern) {
        AnimationPattern.PULL_VERTICAL ->
            drawLine(decor, pt(Offset(0.12f, 0.10f)), pt(Offset(0.88f, 0.10f)), 6.dp.toPx(), StrokeCap.Round)
        AnimationPattern.PUSH_HORIZONTAL, AnimationPattern.FLY -> {
            drawLine(decor, pt(Offset(0.12f, 0.54f)), pt(Offset(0.74f, 0.54f)), 6.dp.toPx(), StrokeCap.Round) // banc
            drawLine(decor, pt(Offset(0.68f, 0.54f)), pt(Offset(0.68f, 0.86f)), traitFin, StrokeCap.Round)
        }
        AnimationPattern.DIP -> {
            drawLine(decor, pt(Offset(0.24f, 0.43f)), pt(Offset(0.38f, 0.43f)), 6.dp.toPx(), StrokeCap.Round) // appui mains
            drawLine(decor, pt(Offset(0.31f, 0.43f)), pt(Offset(0.31f, 0.88f)), traitFin, StrokeCap.Round)
        }
        AnimationPattern.CRUNCH, AnimationPattern.PLANCHE, AnimationPattern.LEG_RAISE, AnimationPattern.SUPERMAN,
        AnimationPattern.BIRD_DOG ->
            drawLine(decor, pt(Offset(0.05f, 0.66f)), pt(Offset(0.95f, 0.66f)), traitFin, StrokeCap.Round) // tapis
        AnimationPattern.MOLLETS ->
            drawLine(decor, pt(Offset(0.34f, 0.88f)), pt(Offset(0.72f, 0.88f)), 6.dp.toPx(), StrokeCap.Round) // marche
        else ->
            drawLine(decor, pt(Offset(0.05f, 0.88f)), pt(Offset(0.95f, 0.88f)), traitFin, StrokeCap.Round) // sol
    }

    // ---- Personnage bâton ----
    val corps = palette.vertEnergie
    val corpsLoin = palette.vertEnergie.copy(alpha = 0.4f)
    fun segment(a: Offset, b: Offset, couleur: androidx.compose.ui.graphics.Color) =
        drawLine(couleur, pt(a), pt(b), trait, StrokeCap.Round)

    // Jambe / bras éloignés d'abord (si définis)
    if (pose.knee2 != null && pose.ankle2 != null) {
        segment(pose.hip, pose.knee2, corpsLoin); segment(pose.knee2, pose.ankle2, corpsLoin)
    }
    if (pose.elbow2 != null && pose.hand2 != null) {
        segment(pose.shoulder, pose.elbow2, corpsLoin); segment(pose.elbow2, pose.hand2, corpsLoin)
    }
    // Jambe proche, torse, bras proche
    segment(pose.hip, pose.knee, corps); segment(pose.knee, pose.ankle, corps)
    segment(pose.hip, pose.shoulder, corps)
    segment(pose.shoulder, pose.elbow, corps); segment(pose.elbow, pose.hand, corps)
    // Tête
    drawCircle(corps, radius = size.minDimension * 0.055f, center = pt(pose.head), style = Stroke(width = traitFin))

    // ---- Charge dans les mains (haltère orange), sauf poids du corps pur ----
    val avecCharge = pattern !in listOf(
        AnimationPattern.PLANCHE, AnimationPattern.CRUNCH, AnimationPattern.LEG_RAISE,
        AnimationPattern.TWIST, AnimationPattern.SUPERMAN, AnimationPattern.PULL_VERTICAL,
        AnimationPattern.BIRD_DOG, AnimationPattern.JUMPING_JACK // v4.2.3 : poids du corps, pas d'haltère orange
    )
    if (avecCharge) {
        val r = size.minDimension * 0.032f
        drawCircle(palette.orangeAccent, radius = r, center = pt(pose.hand))
        pose.hand2?.let { drawCircle(palette.orangeAccent, radius = r, center = pt(it)) }
        if (pattern == AnimationPattern.SQUAT) { // barre sur les épaules
            drawLine(palette.orangeAccent, pt(pose.shoulder.copy(x = pose.shoulder.x - 0.16f)), pt(pose.shoulder.copy(x = pose.shoulder.x + 0.16f)), traitFin, StrokeCap.Round)
        }
        if (pattern == AnimationPattern.PUSH_HORIZONTAL) { // barre au-dessus de la poitrine
            drawLine(palette.orangeAccent, pt(pose.hand.copy(y = pose.hand.y - 0.05f)), pt(pose.hand.copy(y = pose.hand.y + 0.05f)), traitFin, StrokeCap.Round)
        }
    }
}

/**
 * Animation en boucle d'un exercice (personnage bâton, Canvas).
 * Grand format dans la fiche et le coach ; miniature animée (compact) dans la liste.
 */
@Composable
fun AnimationExercice(
    pattern: AnimationPattern,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    var enLecture by remember { mutableStateOf(true) }
    val transition = rememberInfiniteTransition(label = "anim-$pattern")
    val phaseAnimee by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart),
        label = "phase-$pattern"
    )
    val phase = if (enLecture) phaseAnimee else 0.25f

    val palette = MonCoachPalette
    Column(modifier) {
        Box(
            Modifier.fillMaxWidth()
                .aspectRatio(if (compact) 1f else 1.55f)
                .background(palette.surface2, RoundedCornerShape(14.dp))
        ) {
            Canvas(Modifier.fillMaxSize().padding(6.dp)) { dessinerScene(pattern, phase, palette) }
            Box(
                Modifier.align(Alignment.TopStart).padding(6.dp)
                    .background(Surface.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(pattern.label, fontSize = 10.sp, color = TexteDoux)
            }
        }
        if (!compact) {
            TextButton(onClick = { enLecture = !enLecture }) {
                Text(if (enLecture) "Pause" else "Reprendre l'animation")
            }
        }
    }
}
