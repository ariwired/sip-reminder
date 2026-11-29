package br.ari.agua

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * Disparado pelo alarme: mostra a notificação, exceto durante uma pausa ou
 * quando a meta do dia já foi atingida com "parar ao atingir a meta" ligado, e
 * agenda o próximo lembrete.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Prefs.isEnabled(context) &&
            !ReminderScheduler.isGoalPaused(context) &&
            !ReminderScheduler.isPaused(context)
        ) {
            Notifications.showReminder(context)
        }
        ReminderScheduler.schedule(context)
        WaterWidget.updateAll(context)
        WaterTileService.requestUpdate(context)
    }
}

/**
 * Botões rápidos da notificação e do widget. O intent traz só o número do
 * botão (0 a [Prefs.QUICK_COUNT] - 1); qualquer outro valor é ignorado.
 */
class DrinkActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_DRINK) return
        val slot = intent.getIntExtra(EXTRA_SLOT, -1)
        if (slot !in 0 until Prefs.QUICK_COUNT) return
        val ml = Prefs.quickMl(context, slot)
        Intake.record(context, ml)
        Toast.makeText(context, "+$ml ml registrados", Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val ACTION_DRINK = "br.ari.agua.action.DRINK"
        const val EXTRA_SLOT = "slot"
    }
}

/** Alarmes são apagados ao reiniciar o celular ou atualizar o app; reagenda. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                ReminderScheduler.schedule(context)
                WaterWidget.updateAll(context)
            }
        }
    }
}
