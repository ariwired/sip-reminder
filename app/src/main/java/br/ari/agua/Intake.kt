package br.ari.agua

import android.content.Context

/**
 * Ponto único para mudar o consumo registrado. Tela, notificação, widget e
 * importação passam por aqui, para que banco, notificação, próximo lembrete e
 * widget fiquem sempre coerentes.
 */
object Intake {

    /**
     * Registra [ml] agora. Remove a notificação pendente e reinicia a contagem
     * do próximo lembrete: quem acabou de beber só é lembrado de novo depois de
     * um intervalo inteiro.
     */
    fun record(context: Context, ml: Int) {
        WaterDb.get(context).add(ml)
        Notifications.cancelReminder(context)
        afterChange(context)
    }

    /** Apaga o registro [id] e atualiza o restante do app. */
    fun delete(context: Context, id: Long) {
        WaterDb.get(context).delete(id)
        afterChange(context)
    }

    /** Importa os registros e devolve quantos entraram (duplicados são ignorados). */
    fun import(context: Context, rows: List<CsvImport.Row>): Int {
        val inserted = WaterDb.get(context).importEntries(rows)
        if (inserted > 0) afterChange(context)
        return inserted
    }

    /** Pausa os lembretes por [minutes] minutos e remove a notificação pendente. */
    fun pause(context: Context, minutes: Int = PAUSE_MINUTES) {
        Prefs.setPausedUntil(context, System.currentTimeMillis() + minutes * 60_000L)
        Notifications.cancelReminder(context)
        afterChange(context)
    }

    /** Encerra a pausa antes da hora e volta ao ritmo normal a partir de agora. */
    fun resume(context: Context) {
        Prefs.setPausedUntil(context, 0L)
        afterChange(context)
    }

    /** Reagenda o lembrete e atualiza widget e bloco das configurações rápidas. */
    fun afterChange(context: Context) {
        ReminderScheduler.schedule(context)
        WaterWidget.updateAll(context)
        WaterTileService.requestUpdate(context)
    }

    const val PAUSE_MINUTES = 60

    /** Percentual de [total] em relação a [goal], limitado a 0–999. */
    fun percent(total: Int, goal: Int): Int =
        if (goal <= 0) 0 else (total.toLong() * 100 / goal).toInt().coerceIn(0, 999)
}
