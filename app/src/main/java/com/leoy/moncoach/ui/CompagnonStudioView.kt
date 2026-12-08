package com.leoy.moncoach.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.leoy.moncoach.data.AccessoireGardien
import com.leoy.moncoach.data.Compagnons
import com.leoy.moncoach.data.EspeceCompagnon
import com.leoy.moncoach.data.EtatCompagnon
import com.leoy.moncoach.data.HumeurCompagnon
import com.leoy.moncoach.data.Profil
import com.leoy.moncoach.data.StadeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

object CompagnonAssets {
    private val cache = object : LruCache<String, ImageBitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width * value.height * 4).coerceAtLeast(1)
    }

    private fun bucketPx(tailleMaxPx: Int): Int = when {
        tailleMaxPx <= 0 -> 0
        tailleMaxPx <= 128 -> 128
        tailleMaxPx <= 256 -> 256
        else -> 512
    }

    private fun cleCache(assetNom: String, tailleMaxPx: Int): String =
        "$assetNom|${bucketPx(tailleMaxPx)}"

    fun chargerBitmap(context: Context, assetNom: String, tailleMaxPx: Int = 0): Bitmap? = try {
        val cible = bucketPx(tailleMaxPx)
        if (cible > 0) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open("compagnons/$assetNom").use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var inSample = 1
            if (bounds.outWidth > cible && bounds.outHeight > cible) {
                val halfW = bounds.outWidth / 2
                val halfH = bounds.outHeight / 2
                while ((halfW / inSample) >= cible && (halfH / inSample) >= cible) {
                    inSample *= 2
                }
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = inSample }
            context.assets.open("compagnons/$assetNom").use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        } else {
            context.assets.open("compagnons/$assetNom").use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    } catch (_: Exception) {
        null
    }

    fun obtenirEnCache(assetNom: String, tailleMaxPx: Int = 0): ImageBitmap? =
        cache.get(cleCache(assetNom, tailleMaxPx))

    fun chargerImageBitmap(context: Context, assetNom: String, tailleMaxPx: Int = 0): ImageBitmap? {
        val cle = cleCache(assetNom, tailleMaxPx)
        cache.get(cle)?.let { return it }
        val bmp = chargerBitmap(context, assetNom, tailleMaxPx) ?: return null
        val img = bmp.asImageBitmap()
        cache.put(cle, img)
        return img
    }
}

@Composable
private fun rememberCompagnonImage(assetNom: String, tailleDp: Dp): ImageBitmap? {
    val context = LocalContext.current
    val taillePx = with(LocalDensity.current) { tailleDp.roundToPx() }
    val state = produceState<ImageBitmap?>(
        initialValue = CompagnonAssets.obtenirEnCache(assetNom, taillePx),
        assetNom,
        taillePx
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                CompagnonAssets.chargerImageBitmap(context, assetNom, taillePx)
            }
        }
    }
    return state.value
}

private val MATRICE_REPOS = ColorMatrix().apply { setToSaturation(0.42f) }
private val MATRICE_VARIANTE_STADE = ColorMatrix(
    floatArrayOf(
        0.72f, 0.24f, 0.04f, 0f, 0f,
        0.06f, 1.08f, 0.14f, 0f, 6f,
        0.18f, 0.22f, 0.88f, 0f, 10f,
        0f, 0f, 0f, 1f, 0f
    )
)
private val MATRICE_CHROMA = ColorMatrix(
    floatArrayOf(
        1.14f, 0.08f, -0.04f, 0f, 8f,
        -0.02f, 1.10f, 0.14f, 0f, 4f,
        0.10f, -0.04f, 1.18f, 0f, 12f,
        0f, 0f, 0f, 1f, 0f
    )
)

@Composable
fun PortraitCompagnon(
    etat: EtatCompagnon,
    taille: Dp = 84.dp,
    animer: Boolean = true,
    modifier: Modifier = Modifier,
    accessoire: AccessoireGardien = AccessoireGardien.AUCUN
) {
    val img = rememberCompagnonImage(etat.stade.assetNom, taille)
    val couleurEspece = Color(etat.espece.couleurHex)

    val phaseFlottement: Float
    val phaseParticules: Float
    if (animer) {
        val transition = rememberInfiniteTransition(label = "compagnonVie")
        val f1 by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flottement"
        )
        val f2 by transition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbite"
        )
        phaseFlottement = f1
        phaseParticules = f2
    } else {
        phaseFlottement = 0.5f
        phaseParticules = 0.9f
    }

    val colorFilter = when {
        etat.chromatique -> ColorFilter.colorMatrix(MATRICE_CHROMA)
        etat.humeur == HumeurCompagnon.REPOS -> ColorFilter.colorMatrix(MATRICE_REPOS)
        etat.stade.varianteVisuelle -> ColorFilter.colorMatrix(MATRICE_VARIANTE_STADE)
        else -> null
    }

    val coins = if (taille >= 140.dp) 22.dp else 16.dp
    Box(
        modifier = modifier
            .size(taille)
            .clip(RoundedCornerShape(coins))
            .background(Color(0xFF0A0E12))
            .border(
                width = if (etat.chromatique) 2.dp else 1.5.dp,
                color = if (etat.chromatique) Color(0xFFE879F9) else couleurEspece.copy(alpha = 0.55f),
                shape = RoundedCornerShape(coins)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (etat.modeSobre) {
            // Mode Emblème Athlétique Sobre (adultes préférant un visuel minimaliste type montre GPS)
            Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                val stroke = Stroke(width = size.minDimension * 0.08f, cap = StrokeCap.Round)
                drawArc(
                    color = couleurEspece.copy(alpha = 0.20f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = couleurEspece,
                    startAngle = -90f,
                    sweepAngle = 360f * etat.progressionVersSuivant.coerceAtLeast(0.16f),
                    useCenter = false,
                    style = stroke
                )
            }
            if (img != null) {
                Image(
                    bitmap = img,
                    contentDescription = etat.stade.nom,
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .size(taille * 0.68f)
                        .clip(CircleShape)
                )
            }
        } else {
            // Rendu Studio 3D + respiration douce
            if (img != null) {
                val echelleStade = when (etat.stade.niveau) {
                    2, 4 -> 1.07f
                    else -> 1.0f
                }
                val decalageY = if (animer) (phaseFlottement - 0.5f) * 4f else 0f
                Image(
                    bitmap = img,
                    contentDescription = "${etat.espece.label} — ${etat.stade.nom}",
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = echelleStade
                            scaleY = echelleStade
                            translationY = decalageY
                        }
                )
            }

            // Surcouche Canvas : anneaux orbitaux + particules élémentaires légères
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val rayonBase = size.minDimension * 0.44f

                if (etat.stade.anneauxOrbitaux >= 1) {
                    drawCircle(
                        color = couleurEspece.copy(alpha = 0.42f),
                        radius = rayonBase,
                        style = Stroke(
                            width = 1.6.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), phaseParticules * 12f)
                        )
                    )
                }
                if (etat.stade.anneauxOrbitaux >= 2) {
                    drawCircle(
                        color = Color(0xFFA3E635).copy(alpha = 0.38f),
                        radius = rayonBase * 0.78f,
                        style = Stroke(
                            width = 1.3.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 10f), -phaseParticules * 10f)
                        )
                    )
                }

                val nbParticules = when {
                    etat.humeur == HumeurCompagnon.REPOS -> 3
                    etat.chromatique -> 8
                    etat.humeur == HumeurCompagnon.RAYONNANT -> 7
                    else -> 5
                }
                for (i in 0 until nbParticules) {
                    val angle = phaseParticules + i * (Math.PI * 2.0 / nbParticules).toFloat()
                    val dist = rayonBase * (0.68f + (i % 3) * 0.14f)
                    val px = cx + cos(angle) * dist
                    val py = cy + sin(angle) * dist * 0.86f
                    val colP = when {
                        etat.humeur == HumeurCompagnon.REPOS -> Color(0xFF94A3B8).copy(alpha = 0.55f)
                        etat.chromatique && i % 2 == 0 -> Color(0xFFFACC15).copy(alpha = 0.85f)
                        else -> couleurEspece.copy(alpha = 0.72f)
                    }
                    drawCircle(
                        color = colP,
                        radius = if (taille >= 140.dp) 3.dp.toPx() else 1.8.dp.toPx(),
                        center = Offset(px, py)
                    )
                }

                // Surcouche Accessoires débloqués (100 % vectoriel par-dessus le rendu 3D)
                when (accessoire) {
                    AccessoireGardien.AUCUN -> Unit
                    AccessoireGardien.HALO_ARC_EN_CIEL -> {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color(0xFFFB7185), Color(0xFFFACC15),
                                    Color(0xFFA3E635), Color(0xFF38BDF8),
                                    Color(0xFFA78BFA), Color(0xFFFB7185)
                                ),
                                center = Offset(cx, cy)
                            ),
                            radius = size.minDimension * 0.47f,
                            style = Stroke(width = if (taille >= 120.dp) 2.8.dp.toPx() else 1.8.dp.toPx())
                        )
                    }
                    AccessoireGardien.CAPE_HERO -> {
                        val cape = Brush.verticalGradient(
                            colors = listOf(Color(0xFFFACC15).copy(alpha = 0.55f), couleurEspece.copy(alpha = 0.08f))
                        )
                        drawArc(
                            brush = cape,
                            startAngle = 145f,
                            sweepAngle = 250f,
                            useCenter = false,
                            style = Stroke(width = if (taille >= 120.dp) 4.dp.toPx() else 2.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    AccessoireGardien.COURONNE_ETOILES -> {
                        val wC = size.width * 0.34f
                        val hC = size.height * 0.14f
                        val topY = size.height * 0.055f
                        val couronne = Path().apply {
                            moveTo(cx - wC / 2f, topY + hC)
                            lineTo(cx - wC * 0.36f, topY + hC * 0.25f)
                            lineTo(cx - wC * 0.14f, topY + hC * 0.65f)
                            lineTo(cx, topY)
                            lineTo(cx + wC * 0.14f, topY + hC * 0.65f)
                            lineTo(cx + wC * 0.36f, topY + hC * 0.25f)
                            lineTo(cx + wC / 2f, topY + hC)
                            close()
                        }
                        drawPath(couronne, color = Color(0xFFFACC15).copy(alpha = 0.92f))
                        drawPath(couronne, color = Color(0xFFFEF08A), style = Stroke(width = 1.2.dp.toPx()))
                    }
                    AccessoireGardien.LUNETTES_COOL -> {
                        val wV = size.width * 0.17f
                        val hV = size.height * 0.10f
                        val yV = size.height * 0.21f
                        drawRoundRect(
                            color = Color(0xFF0F172A).copy(alpha = 0.88f),
                            topLeft = Offset(cx - wV - 3f, yV),
                            size = androidx.compose.ui.geometry.Size(wV, hV),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                        )
                        drawRoundRect(
                            color = Color(0xFF0F172A).copy(alpha = 0.88f),
                            topLeft = Offset(cx + 3f, yV),
                            size = androidx.compose.ui.geometry.Size(wV, hV),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                        )
                        drawLine(Color(0xFF38BDF8), Offset(cx - 3f, yV + hV * 0.4f), Offset(cx + 3f, yV + hV * 0.4f), 2.dp.toPx())
                        drawRoundRect(
                            color = Color(0xFF38BDF8),
                            topLeft = Offset(cx - wV - 3f, yV),
                            size = androidx.compose.ui.geometry.Size(wV, hV),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFF38BDF8),
                            topLeft = Offset(cx + 3f, yV),
                            size = androidx.compose.ui.geometry.Size(wV, hV),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                }
            }
        }

        if (etat.couronneTribu) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0A0E12).copy(alpha = 0.85f))
                    .border(1.dp, Color(0xFFFACC15), CircleShape)
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text("♛", fontSize = if (taille >= 120.dp) 13.sp else 9.5.sp, color = Color(0xFFFACC15))
            }
        }
        if (etat.humeur == HumeurCompagnon.REPOS && taille >= 70.dp) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0A0E12).copy(alpha = 0.82f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text("Zzz", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
            }
        }
    }
}

fun couleurEspeceLisible(espece: EspeceCompagnon, sombre: Boolean): Color {
    if (sombre) return Color(espece.couleurHex)
    return when (espece) {
        EspeceCompagnon.PYROX -> Color(0xFFC2410C)
        EspeceCompagnon.VOLTIX -> Color(0xFF4D7C0F)
        EspeceCompagnon.TERROK -> Color(0xFF047857)
        EspeceCompagnon.AQUALYS -> Color(0xFF0369A1)
    }
}

@Composable
fun CarteCompagnonHolo(
    etat: EtatCompagnon,
    profil: Profil,
    animer: Boolean = true,
    modifier: Modifier = Modifier,
    accessoire: AccessoireGardien = AccessoireGardien.AUCUN
) {
    val pHolo = PaletteSombre
    val couleurEspece = couleurEspeceLisible(etat.espece, sombre = true)
    val density = LocalDensity.current.density
    var dragX by remember { mutableStateOf(0f) }

    val rotY by animateFloatAsState(
        targetValue = (dragX / 16f).coerceIn(-11f, 11f),
        animationSpec = spring(stiffness = 280f),
        label = "holoRotY"
    )
    val rotX by animateFloatAsState(
        targetValue = if (dragX != 0f) -2.5f else 0f,
        animationSpec = spring(stiffness = 280f),
        label = "holoRotX"
    )

    val foilBrush = remember(rotX, rotY, etat.chromatique, couleurEspece) {
        val shift = (rotY + 12f) / 24f
        Brush.linearGradient(
            colors = if (etat.chromatique) {
                listOf(
                    Color(0x28FACC15),
                    Color(0x3838BDF8),
                    Color(0x38E879F9),
                    Color(0x28A3E635)
                )
            } else {
                listOf(
                    Color.Transparent,
                    couleurEspece.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.08f + shift * 0.08f),
                    Color.Transparent
                )
            },
            start = Offset(shift * 220f, 0f),
            end = Offset(600f + shift * 220f, 700f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationX = rotX
                rotationY = rotY
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0E141B))
            .background(foilBrush)
            .border(
                width = if (etat.chromatique) 1.8.dp else 1.dp,
                color = if (etat.chromatique) Color(0xFFE879F9) else couleurEspece.copy(alpha = 0.55f),
                shape = RoundedCornerShape(22.dp)
            )
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { dragX = 0f },
                    onDragCancel = { dragX = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragX = (dragX + dragAmount).coerceIn(-180f, 180f)
                    }
                )
            }
            .padding(13.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // En-tête lignée + Chroma + Stade
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier.weight(1f).padding(end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Pastille(etat.espece.element, couleur = couleurEspece)
                    if (etat.chromatique) {
                        Pastille("Chroma", couleur = Color(0xFFE879F9))
                    }
                }
                Pastille("Stade ${etat.stade.niveau} / 5", couleur = pHolo.vertEnergie)
            }

            // Portrait 3D Studio proportionné pour rester entièrement visible à l'écran
            PortraitCompagnon(
                etat = etat,
                taille = 148.dp,
                animer = animer,
                accessoire = accessoire
            )

            // Identité & XP
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        etat.stade.nom,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = pHolo.textePrincipal
                    )
                    Text(
                        "Lignée ${etat.espece.label} · ${etat.humeur.label}",
                        color = pHolo.texteDoux,
                        fontSize = 12.5.sp
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("AURA", color = pHolo.texteTertiaire, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${etat.xpPoints} XP",
                        color = pHolo.vertEnergie,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        style = StyleTabulaire
                    )
                }
            }

            // Barre de progression hebdo sans régression
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "${fmtSemainesXp(etat.semainesXp)} sem. validées",
                        color = pHolo.texteDoux,
                        fontSize = 12.sp,
                        style = StyleTabulaire
                    )
                    val suivant = etat.prochainStade
                    Text(
                        if (suivant != null) "Prochain : ${suivant.nom} (${suivant.palierSemaines.toInt()} sem.)"
                        else "Stade Légende atteint",
                        color = couleurEspece,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(pHolo.surface2)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(etat.progressionVersSuivant.coerceAtLeast(0.06f))
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(couleurEspece)
                    )
                }
            }

            // Affinité 30 jours & message
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(pHolo.surface2)
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "Spécialisation 30 j : ${etat.affinite.label}",
                        color = pHolo.vertEnergie,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${etat.stade.description} ${Compagnons.messageEncouragement(etat, profil)}",
                        color = pHolo.texteDoux,
                        fontSize = 12.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun SelecteurEspeceCompagnon(
    selection: EspeceCompagnon,
    onChoisir: (EspeceCompagnon) -> Unit,
    modeSobre: Boolean,
    onModeSobreChange: ((Boolean) -> Unit)? = null
) {
    val palette = MonCoachPalette
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Choisis ton Gardien Évolutif", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = palette.textePrincipal)
        Text(
            "Ton compagnon évolue à chaque palier de semaines d'entraînement, sans jamais reculer.",
            color = palette.texteDoux,
            fontSize = 12.5.sp
        )
        EspeceCompagnon.values().toList().chunked(2).forEach { paire ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                paire.forEach { espece ->
                    val sel = espece == selection
                    val col = couleurEspeceLisible(espece, palette.sombre)
                    val img = rememberCompagnonImage(espece.assetApercu, 68.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) col.copy(alpha = 0.14f) else Surface2)
                            .border(
                                width = if (sel) 1.5.dp else 1.dp,
                                color = if (sel) col else BordureFine,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onChoisir(espece) }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0A0E12)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (img != null) {
                                Image(
                                    bitmap = img,
                                    contentDescription = espece.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Text(
                            espece.label,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = if (sel) col else TextePrincipal
                        )
                        Text(
                            espece.element,
                            fontSize = 11.5.sp,
                            color = TexteDoux,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (onModeSobreChange != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Surface2)
                    .clickable { onModeSobreChange(!modeSobre) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = modeSobre, onCheckedChange = onModeSobreChange)
                Text(
                    "Affichage sobre adulte (médaillon athlétique)",
                    fontSize = 12.5.sp,
                    color = TexteDoux
                )
            }
        }
    }
}

@Composable
fun CarteCelebrationEvolution(
    espece: EspeceCompagnon,
    ancien: StadeInfo,
    nouveau: StadeInfo,
    prenom: String,
    animer: Boolean = true,
    modifier: Modifier = Modifier,
    onContinuer: () -> Unit
) {
    val etatApercu = remember(espece, nouveau) {
        EtatCompagnon(
            espece = espece,
            stade = nouveau,
            prochainStade = Compagnons.tousLesStades(espece).getOrNull(nouveau.niveau + 1),
            semainesXp = nouveau.palierSemaines,
            progressionVersSuivant = 1f,
            affinite = com.leoy.moncoach.data.AffiniteCompagnon.HARMONIE,
            humeur = HumeurCompagnon.RAYONNANT,
            chromatique = false,
            semainesConsecutives = 1,
            couronneTribu = false,
            modeSobre = false,
            xpPoints = (nouveau.palierSemaines * 500).toInt()
        )
    }

    CarteMonCoach(modifier = modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(20.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Pastille("ÉVOLUTION DÉBLOQUÉE !", couleur = VertEnergie)
            Text(
                "Bravo $prenom !",
                style = MaterialTheme.typography.headlineMedium,
                color = TextePrincipal,
                textAlign = TextAlign.Center
            )
            PortraitCompagnon(
                etat = etatApercu,
                taille = 180.dp,
                animer = animer
            )
            Text(
                "${ancien.nom} → ${nouveau.nom}",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                color = couleurEspeceLisible(espece, MonCoachPalette.sombre),
                textAlign = TextAlign.Center
            )
            Text(
                "Stade ${nouveau.niveau} / 5 · ${nouveau.description}",
                color = TexteDoux,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center
            )
            BoutonPrincipal(
                texte = "Super ! Continuer",
                onClick = onContinuer,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun DialogueCelebrationEvolution(
    espece: EspeceCompagnon,
    ancien: StadeInfo,
    nouveau: StadeInfo,
    prenom: String,
    animer: Boolean = true,
    onContinuer: () -> Unit
) {
    Dialog(
        onDismissRequest = onContinuer,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
    ) {
        CarteCelebrationEvolution(
            espece = espece,
            ancien = ancien,
            nouveau = nouveau,
            prenom = prenom,
            animer = animer,
            onContinuer = onContinuer
        )
    }
}

private fun fmtSemainesXp(sem: Double): String =
    if (sem % 1.0 == 0.0) sem.toInt().toString()
    else "%.1f".format(sem).replace('.', ',')
