package com.leoy.moncoach.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.os.SystemClock
import android.util.LruCache
import android.view.View
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.leoy.moncoach.data.Bibliotheque
import com.leoy.moncoach.data.Exercice
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lecteur GIF 100 % natif, sans librairie externe :
 * - API 28+ : ImageDecoder + AnimatedImageDrawable (boucle infinie, décodage matériel/logiciel)
 * - API 26-27 : android.graphics.Movie dessiné dans une vue dédiée
 * Retourne null si l'asset est absent ou illisible (l'appelant affiche alors le repli bâton).
 *
 * CORRECTIF v2.0.1 — bug « vignettes figées / mauvais exercice dans la grille » :
 * en v2.0.0, l'AndroidView n'avait AUCUN bloc `update`. Quand une liste paresseuse
 * (LazyVerticalGrid / LazyColumn) réutilisait la position d'un item pour un autre
 * exercice (changement de filtre, défilement), la vue native gardait le drawable
 * du PREMIER exercice composé à cette position : les noms changeaient, pas l'image,
 * et le drawable arrêté lors du détachement ne redémarrait jamais (vignette figée).
 * La fiche détail, composée fraîche, affichait elle le bon GIF — d'où l'écart constaté.
 *
 * Correctifs appliqués ici :
 * 1. Tout le contenu est enveloppé dans `key(exercice.id)` : un changement
 *    d'exercice force la création d'une nouvelle vue native.
 * 2. Le bloc `update` de chaque AndroidView compare l'asset demandé à celui
 *    stocké dans le `tag` de la vue : s'il a changé, il arrête et libère l'ancien
 *    drawable, installe le nouveau et le démarre ; sinon il s'assure simplement
 *    que l'animation est en cours (redémarrage après recyclage).
 * 3. Un OnAttachStateChangeListener démarre l'animation à chaque (ré)attache
 *    de la vue et l'arrête au détachement : une vignette qui revient à l'écran
 *    après défilement rejoue au lieu de rester figée.
 */
private sealed interface GifCharge {
    data class Anime(val drawable: AnimatedImageDrawable) : GifCharge
    data class Film(val movie: Movie) : GifCharge
    data object Absent : GifCharge
}

private object CacheGifBytes {
    private val memoire = object : LruCache<String, ByteArray>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size.coerceAtLeast(1)
    }

    fun obtenirOuLire(context: Context, asset: String): ByteArray? {
        memoire.get(asset)?.let { return it }
        return try {
            context.assets.open(asset).use { it.readBytes() }.also { bytes ->
                if (bytes.size <= 4 * 1024 * 1024) memoire.put(asset, bytes)
            }
        } catch (_: Exception) {
            null
        }
    }
}

private fun chargerGif(context: Context, asset: String): GifCharge {
    val bytes = CacheGifBytes.obtenirOuLire(context, asset) ?: return GifCharge.Absent
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val d = ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes)))
            if (d is AnimatedImageDrawable) {
                d.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                GifCharge.Anime(d)
            } else GifCharge.Absent
        } else {
            val m = Movie.decodeStream(ByteArrayInputStream(bytes))
            if (m != null) GifCharge.Film(m) else GifCharge.Absent
        }
    } catch (_: Exception) {
        GifCharge.Absent
    }
}

/** Matrice Dark Gym Cinema : transforme le fond blanc #FFFFFF des GIFs en #161E27 tout en préservant les teintes chaudes musculaires. */
private fun creerFiltreDarkGym(): ColorMatrixColorFilter = ColorMatrixColorFilter(
    ColorMatrix(
        floatArrayOf(
            0.283f, -0.567f, -0.567f, 0f, 238.75f,
            -0.567f, 0.283f, -0.567f, 0f, 246.75f,
            -0.567f, -0.567f, 0.283f, 0f, 255.75f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

/** Vue de repli API 26-27 : dessine un Movie en boucle. Le film est remplaçable à chaud. */
@Suppress("DEPRECATION")
private class VueGifMovie(context: Context, movie: Movie) : View(context) {
    var film: Movie = movie
        private set
    private var debut: Long = 0L
    private val paintSombre = Paint().apply { colorFilter = creerFiltreDarkGym() }
    var appliquerSombre: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    /** Remplace le film affiché (changement d'exercice sur une vue réutilisée) et relance la boucle. */
    fun changerFilm(nouveau: Movie) {
        if (nouveau !== film) {
            film = nouveau
            debut = 0L
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val duree = if (film.duration() > 0) film.duration() else 1000
        if (debut == 0L) debut = SystemClock.uptimeMillis()
        val t = ((SystemClock.uptimeMillis() - debut) % duree).toInt()
        film.setTime(t)
        val echelleX = if (film.width() > 0) width.toFloat() / film.width() else 1f
        val echelleY = if (film.height() > 0) height.toFloat() / film.height() else 1f
        val echelle = minOf(echelleX, echelleY)
        canvas.save()
        canvas.translate((width - film.width() * echelle) / 2f, (height - film.height() * echelle) / 2f)
        canvas.scale(echelle, echelle)
        film.draw(canvas, 0f, 0f, if (appliquerSombre) paintSombre else null)
        canvas.restore()
        // Boucle d'invalidation : tant que la vue est affichée, on redessine à chaque frame.
        if (isAttachedToWindow) invalidate()
    }
}

/**
 * Affiche le VRAI GIF animé d'un exercice (asset « exercices/<id>.gif »).
 * Si le GIF est introuvable, affiche le personnage bâton historique en repli.
 * v6.0 : cadrage intégral FIT_CENTER + mode Dark Gym Cinema sur thème sombre.
 */
@Composable
fun GifExercice(
    exercice: Exercice,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    // v3.1.1 : hauteur fixe (Coach) — remplace le ratio, pour garantir que le
    // GIF + le timer tiennent dans la première hauteur d'écran du Coach.
    hauteurFixe: Dp? = null
) {
    val context = LocalContext.current
    val palette = MonCoachPalette
    val gif by produceState<GifCharge?>(initialValue = if (exercice.gifReel) null else GifCharge.Absent, exercice.id, exercice.gifReel) {
        value = if (!exercice.gifReel) {
            GifCharge.Absent
        } else {
            withContext(Dispatchers.IO) { chargerGif(context, exercice.gifAsset) }
        }
    }
    val filtreSombre = remember { creerFiltreDarkGym() }
    val utiliserDarkGym = palette.sombre && exercice.id !in Bibliotheque.animationsPhotoFreedb
    val fondBoite = when {
        !exercice.gifReel || gif == null || gif is GifCharge.Absent -> palette.surface2
        utiliserDarkGym -> Color(0xFF161E27)
        exercice.id in Bibliotheque.animationsPhotoFreedb -> palette.surface2
        else -> Color.White
    }

    // key(id) : changer d'exercice jette l'ancienne vue native et en crée une neuve,
    // donc aucune vignette ne peut conserver l'image de l'exercice (ou du filtre) précédent.
    key(exercice.id) {
        Box(
            modifier
                .fillMaxWidth()
                .then(if (hauteurFixe != null) Modifier.height(hauteurFixe) else Modifier.aspectRatio(if (compact) 1f else 1.35f))
                .clip(RoundedCornerShape(if (compact) 14.dp else 20.dp))
                .background(fondBoite)
        ) {
            when (gif) {
                is GifCharge.Anime -> AndroidView(
                    factory = { ctx ->
                        ImageView(ctx).apply {
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            tag = exercice.gifAsset
                            colorFilter = if (utiliserDarkGym) filtreSombre else null
                            setImageDrawable((gif as GifCharge.Anime).drawable)
                            // Redémarre l'animation à chaque (ré)attache de la vue,
                            // l'arrête proprement quand elle sort de l'écran.
                            addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                                override fun onViewAttachedToWindow(v: View) {
                                    ((v as ImageView).drawable as? AnimatedImageDrawable)
                                        ?.let { if (!it.isRunning) it.start() }
                                }

                                override fun onViewDetachedFromWindow(v: View) {
                                    ((v as ImageView).drawable as? AnimatedImageDrawable)?.stop()
                                }
                            })
                            (gif as GifCharge.Anime).drawable.start()
                        }
                    },
                    update = { vue ->
                        val anime = (gif as GifCharge.Anime).drawable
                        // Vue réutilisée pour un autre exercice : on recharge et on redémarre.
                        if (vue.tag != exercice.gifAsset) {
                            (vue.drawable as? AnimatedImageDrawable)?.stop()
                            vue.setImageDrawable(anime)
                            vue.tag = exercice.gifAsset
                        }
                        vue.colorFilter = if (utiliserDarkGym) filtreSombre else null
                        if (!anime.isRunning) anime.start()
                    },
                    onRelease = { vue ->
                        (vue.drawable as? AnimatedImageDrawable)?.stop()
                        vue.colorFilter = null
                        vue.setImageDrawable(null)
                        vue.tag = null
                    },
                    modifier = Modifier.fillMaxSize()
                )

                is GifCharge.Film -> AndroidView(
                    factory = {
                        VueGifMovie(it, (gif as GifCharge.Film).movie).apply {
                            tag = exercice.gifAsset
                            appliquerSombre = utiliserDarkGym
                        }
                    },
                    update = { vue ->
                        val film = (gif as GifCharge.Film).movie
                        if (vue.tag != exercice.gifAsset) {
                            vue.changerFilm(film)
                            vue.tag = exercice.gifAsset
                        }
                        vue.appliquerSombre = utiliserDarkGym
                        vue.invalidate()
                    },
                    modifier = Modifier.fillMaxSize()
                )

                GifCharge.Absent -> AnimationExercice(
                    pattern = exercice.animationPattern,
                    modifier = Modifier.fillMaxSize(),
                    compact = true
                )

                null -> Unit
            }
        }
    }
}
