package br.ari.agua

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build

object Notifications {
    const val CHANNEL_ID = "lembrete_agua"
    const val NOTIF_ID = 1

    private const val REQ_OPEN_APP = 0
    private const val REQ_DRINK_BASE = 100

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Lembrete de água",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Lembretes periódicos para beber água"
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** Abre a tela principal. */
    fun openAppIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            REQ_OPEN_APP,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /**
     * Registra o botão rápido [slot]. O intent leva só o número do botão; a
     * quantidade é lida das preferências no momento do toque, então mudar a
     * quantidade de um botão vale também para notificações e widgets já exibidos.
     */
    fun drinkIntent(context: Context, slot: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQ_DRINK_BASE + slot,
            Intent(context, DrinkActionReceiver::class.java)
                .setAction(DrinkActionReceiver.ACTION_DRINK)
                .putExtra(DrinkActionReceiver.EXTRA_SLOT, slot),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** Texto de progresso, ex.: "1500 de 2000 ml (75%)". */
    fun progressText(total: Int, goal: Int): String =
        "$total de $goal ml (${Intake.percent(total, goal)}%)"

    fun showReminder(context: Context) {
        if (!canPost(context)) return
        ensureChannel(context)

        val total = WaterDb.get(context).totalToday()
        val goal = Prefs.goalMl(context)

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_water)
            .setContentTitle("Beber água")
            .setContentText(progressText(total, goal))
            .setProgress(goal, total.coerceAtMost(goal), false)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))

        for (slot in 0 until Prefs.QUICK_COUNT) {
            builder.addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_water),
                    "+${Prefs.quickMl(context, slot)} ml",
                    drinkIntent(context, slot)
                ).build()
            )
        }

        context.getSystemService(NotificationManager::class.java).notify(NOTIF_ID, builder.build())
    }

    fun cancelReminder(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIF_ID)
    }
}
