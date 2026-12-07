package com.leoy.moncoach

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * v4.4 — Notification « Repos terminé » quand l'app n'est plus à l'écran.
 *
 * L'alarme n'est programmée QUE lorsque l'écran du Coach quitte le premier plan
 * pendant un repos (écran éteint, autre app) et annulée dès le retour : au premier
 * plan, le compte à rebours habituel (son + vibration) fait le travail, sans
 * doublon de notification.
 *
 * On utilise AlarmManager.setAlarmClock : exact, y compris en mode Doze, et sans
 * permission spéciale (SCHEDULE_EXACT_ALARM est refusée par défaut sous Android 13+).
 * Contrepartie : Android peut afficher brièvement l'icône d'alarme dans la barre
 * d'état pendant la durée du repos.
 */
object NotificationsRepos {
    const val CANAL = "fin_repos"
    const val EXTRA_MESSAGE = "message"
    private const val CODE_ALARME = 4101
    private const val CODE_OUVRIR = 4102
    private const val ID_NOTIFICATION = 4101

    private fun pendingOuvrir(context: Context): PendingIntent = PendingIntent.getActivity(
        context, CODE_OUVRIR,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun pendingAlarme(context: Context, message: String): PendingIntent = PendingIntent.getBroadcast(
        context, CODE_ALARME,
        Intent(context, RepoTermineReceiver::class.java).putExtra(EXTRA_MESSAGE, message),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** Programme la notification à [finMillis] (heure murale). Remplace toute alarme précédente. */
    fun programmer(context: Context, finMillis: Long, message: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        am.setAlarmClock(
            AlarmManager.AlarmClockInfo(finMillis, pendingOuvrir(context)),
            pendingAlarme(context, message)
        )
    }

    /** Annule l'alarme en attente et retire la notification déjà affichée. */
    fun annuler(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        am?.cancel(pendingAlarme(context, ""))
        NotificationManagerCompat.from(context).cancel(ID_NOTIFICATION)
    }

    internal fun afficher(context: Context, message: String) {
        val gestionnaire = NotificationManagerCompat.from(context)
        if (!gestionnaire.areNotificationsEnabled()) return // permission refusée : rien à faire
        val canal = NotificationChannel(CANAL, "Fin de repos", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Te prévient quand le repos entre deux séries est terminé."
            enableVibration(true)
        }
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(canal)
        val notification = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("Repos terminé")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingOuvrir(context))
            .build()
        try {
            gestionnaire.notify(ID_NOTIFICATION, notification)
        } catch (e: SecurityException) { /* permission retirée entre-temps : on ignore */ }
    }
}

/** Reçoit l'alarme de fin de repos et affiche la notification. */
class RepoTermineReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationsRepos.afficher(context, intent.getStringExtra(NotificationsRepos.EXTRA_MESSAGE) ?: "Repos terminé")
    }
}
