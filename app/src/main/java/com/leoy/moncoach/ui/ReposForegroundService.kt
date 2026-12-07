package com.leoy.moncoach.ui

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.leoy.moncoach.MainActivity

/**
 * Pont entre les boutons d'action de la notification de repos (+15 s / Passer)
 * et l'instance active de `EtatSeance`.
 */
object ReposServiceBridge {
    @Volatile
    var onAjouter15s: (() -> Unit)? = null
    @Volatile
    var onPasser: (() -> Unit)? = null
}

/**
 * Service de premier plan autonome pour le minuteur de repos :
 * - Maintient un compte à rebours monotone même écran verrouillé (`Handler` + `elapsedRealtime`).
 * - Met à jour la notification sur `+15 s` directement via `nm.notify(...)` sans
 *   rappeler `startForegroundService` depuis l'arrière-plan (compatible Android 12–15).
 */
class ReposForegroundService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var finWallMillis: Long = 0L
    private var finElapsedMs: Long = 0L
    private var titreCourant: String = "Repos en cours"
    private val alerteRunnable = Runnable {
        notifierFinRepos(this, titreCourant)
        ReposServiceBridge.onPasser?.invoke()
        arreterForegroundEtService()
    }

    companion object {
        private const val CANAL_ID = "moncoach_repos_live"
        private const val CANAL_ALERTE_ID = "moncoach_repos_fin"
        private const val NOTIF_ID = 601
        private const val NOTIF_FIN_ID = 602
        const val ACTION_DEMARRER = "com.leoy.moncoach.REPOS_DEMARRER"
        const val ACTION_PLUS_15 = "com.leoy.moncoach.REPOS_PLUS_15"
        const val ACTION_PASSER = "com.leoy.moncoach.REPOS_PASSER"
        const val ACTION_ARRETER = "com.leoy.moncoach.REPOS_ARRETER"
        const val EXTRA_FIN_MILLIS = "fin_millis"
        const val EXTRA_TITRE = "titre"

        fun demarrer(context: Context, finMillis: Long, titre: String) {
            try {
                val i = Intent(context, ReposForegroundService::class.java).apply {
                    action = ACTION_DEMARRER
                    putExtra(EXTRA_FIN_MILLIS, finMillis)
                    putExtra(EXTRA_TITRE, titre)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(i)
                } else {
                    context.startService(i)
                }
            } catch (_: Exception) { }
        }

        fun arreter(context: Context) {
            try {
                context.stopService(Intent(context, ReposForegroundService::class.java))
            } catch (_: Exception) { }
        }

        fun notifierFinRepos(context: Context, exerciceNom: String) {
            try {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                assurerCanaux(nm)
                val openIntent = PendingIntent.getActivity(
                    context, 0,
                    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                val n = NotificationCompat.Builder(context, CANAL_ALERTE_ID)
                    .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle("Repos terminé !")
                    .setContentText("C'est reparti : $exerciceNom")
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(openIntent)
                    .build()
                nm.notify(NOTIF_FIN_ID, n)
            } catch (_: Exception) { }
        }

        private fun assurerCanaux(nm: NotificationManager) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (nm.getNotificationChannel(CANAL_ID) == null) {
                    nm.createNotificationChannel(
                        NotificationChannel(CANAL_ID, "Minuteur de repos", NotificationManager.IMPORTANCE_LOW)
                            .apply { setShowBadge(false) }
                    )
                }
                if (nm.getNotificationChannel(CANAL_ALERTE_ID) == null) {
                    nm.createNotificationChannel(
                        NotificationChannel(CANAL_ALERTE_ID, "Fin de repos", NotificationManager.IMPORTANCE_HIGH)
                    )
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLUS_15 -> {
                if (finWallMillis > 0L) {
                    finWallMillis += 15_000L
                    finElapsedMs = maxOf(finElapsedMs, SystemClock.elapsedRealtime()) + 15_000L
                    planifierFinRepos()
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    if (nm != null) {
                        assurerCanaux(nm)
                        nm.notify(NOTIF_ID, construireNotificationLive(finWallMillis, titreCourant))
                    }
                }
                ReposServiceBridge.onAjouter15s?.invoke()
                return START_NOT_STICKY
            }
            ACTION_PASSER -> {
                handler.removeCallbacks(alerteRunnable)
                ReposServiceBridge.onPasser?.invoke()
                arreterForegroundEtService()
                return START_NOT_STICKY
            }
            ACTION_ARRETER -> {
                handler.removeCallbacks(alerteRunnable)
                arreterForegroundEtService()
                return START_NOT_STICKY
            }
            ACTION_DEMARRER -> {
                finWallMillis = intent.getLongExtra(EXTRA_FIN_MILLIS, System.currentTimeMillis() + 60_000L)
                val restantMs = (finWallMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
                finElapsedMs = SystemClock.elapsedRealtime() + restantMs
                titreCourant = intent.getStringExtra(EXTRA_TITRE) ?: "Repos en cours"
                demarrerEnPremierPlan(finWallMillis, titreCourant)
                planifierFinRepos()
            }
            else -> {
                // Protège contre ForegroundServiceDidNotStartInTimeException si relancé avec intent null
                demarrerEnPremierPlan(System.currentTimeMillis() + 1_000L, titreCourant)
                arreterForegroundEtService()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(alerteRunnable)
        super.onDestroy()
    }

    private fun planifierFinRepos() {
        handler.removeCallbacks(alerteRunnable)
        val delaiMs = (finElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(500L)
        handler.postDelayed(alerteRunnable, delaiMs)
    }

    private fun arreterForegroundEtService() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Exception) { }
        stopSelf()
    }

    private fun construireNotificationLive(finMillis: Long, titre: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val plusIntent = PendingIntent.getService(
            this, 1,
            Intent(this, ReposForegroundService::class.java).apply { action = ACTION_PLUS_15 },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val passerIntent = PendingIntent.getService(
            this, 2,
            Intent(this, ReposForegroundService::class.java).apply { action = ACTION_PASSER },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = NotificationCompat.Builder(this, CANAL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("MonCoach · Repos")
            .setContentText(titre)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setWhen(finMillis)
            .setUsesChronometer(true)
            .setContentIntent(openIntent)
            .addAction(0, "+15 s", plusIntent)
            .addAction(0, "Passer", passerIntent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            builder.setChronometerCountDown(true)
        }
        return builder.build()
    }

    private fun demarrerEnPremierPlan(finMillis: Long, titre: String) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (nm != null) assurerCanaux(nm)
            val notif = construireNotificationLive(finMillis, titre)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, notif)
            }
        } catch (_: Exception) {
            stopSelf()
        }
    }
}
