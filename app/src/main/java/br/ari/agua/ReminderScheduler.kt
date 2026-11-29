package br.ari.agua

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

/**
 * Agenda um único alarme por vez; quando ele dispara, o receiver mostra a
 * notificação e agenda o próximo. Fora da janela de horário, pula para o
 * início da próxima janela.
 */
object ReminderScheduler {
    private const val REQUEST_CODE = 1001

    /**
     * Cancela o alarme se os lembretes estiverem desligados; caso contrário,
     * substitui o alarme pendente pelo próximo horário calculado. Com a meta do
     * dia atingida e "parar ao atingir a meta" ligado, o próximo horário é o
     * primeiro do dia seguinte. Com uma pausa ativa, nenhum lembrete é agendado
     * antes do fim dela.
     *
     * Sem permissão de alarme exato, usa um alarme inexato, que o Android pode
     * atrasar alguns minutos.
     */
    fun schedule(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = pendingIntent(context)

        if (!Prefs.isEnabled(context)) {
            am.cancel(pi)
            Prefs.setNextAt(context, 0L)
            return
        }

        val now = System.currentTimeMillis()
        val start = Prefs.startHour(context)
        val end = Prefs.endHour(context)
        var at = if (isGoalPaused(context)) {
            firstOfNextDay(now, start, end)
        } else {
            nextTrigger(now, Prefs.intervalMin(context), start, end)
        }
        val pausedUntil = Prefs.pausedUntil(context)
        if (pausedUntil > now && at < pausedUntil) at = firstInWindowFrom(pausedUntil, start, end)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
        Prefs.setNextAt(context, at)
    }

    /**
     * Indica se [hour] está na janela [start, end), com [end] exclusivo.
     *
     * - `start == end`: janela de 24 h.
     * - `start < end`: janela no mesmo dia, ex.: 8 até 22.
     * - `start > end`: janela que atravessa a meia-noite, ex.: 20 até 4.
     */
    fun isInWindow(hour: Int, start: Int, end: Int): Boolean = when {
        start == end -> true
        start < end -> hour in start until end
        else -> hour >= start || hour < end
    }

    /**
     * Calcula o próximo disparo: `now + intervalMin`, com segundos zerados.
     *
     * Se esse horário cair fora da janela, usa o início da próxima janela. Se
     * `now` já estiver fora da janela e ela abrir antes do horário calculado,
     * o primeiro aviso sai na abertura da janela.
     */
    fun nextTrigger(now: Long, intervalMin: Int, start: Int, end: Int): Long {
        val candidate = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.MINUTE, intervalMin)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nextStart = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, start)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
        }

        val nowHour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
        if (!isInWindow(nowHour, start, end) && nextStart.timeInMillis < candidate.timeInMillis) {
            return nextStart.timeInMillis
        }
        if (isInWindow(candidate.get(Calendar.HOUR_OF_DAY), start, end)) {
            return candidate.timeInMillis
        }
        return nextStart.timeInMillis
    }

    /** Verdadeiro quando a meta de hoje foi atingida e os lembretes devem parar até amanhã. */
    fun isGoalPaused(context: Context): Boolean =
        Prefs.stopAtGoal(context) && WaterDb.get(context).totalToday() >= Prefs.goalMl(context)

    /** Verdadeiro durante uma pausa iniciada por "Pausar 1 h". */
    fun isPaused(context: Context, now: Long = System.currentTimeMillis()): Boolean =
        Prefs.pausedUntil(context) > now

    /**
     * Primeiro instante a partir de [t] dentro da janela: o próprio [t], se a
     * hora dele estiver na janela, ou o próximo início de janela.
     */
    fun firstInWindowFrom(t: Long, start: Int, end: Int): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = t }
        if (isInWindow(cal.get(Calendar.HOUR_OF_DAY), start, end)) return t
        cal.set(Calendar.HOUR_OF_DAY, start)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (cal.timeInMillis <= t) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    /**
     * Se o lembrete agendado já passou há mais de [toleranceMs] sem ter
     * disparado (o sistema cancelou o alarme, como o HyperOS faz com apps
     * encerrados à força), agenda de novo. Devolve verdadeiro se reagendou.
     */
    fun rescheduleIfLost(context: Context, toleranceMs: Long = 2 * 60_000L): Boolean {
        if (!Prefs.isEnabled(context)) return false
        val at = Prefs.nextAt(context)
        if (at > 0 && at + toleranceMs > System.currentTimeMillis()) return false
        schedule(context)
        return true
    }

    /**
     * Primeiro instante dentro da janela a partir da meia-noite seguinte a
     * [now]: a própria meia-noite, se ela estiver na janela, ou o início da
     * janela nesse dia.
     */
    fun firstOfNextDay(now: Long, start: Int, end: Int): Long {
        val midnight = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (isInWindow(0, start, end)) return midnight.timeInMillis
        midnight.set(Calendar.HOUR_OF_DAY, start)
        return midnight.timeInMillis
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
