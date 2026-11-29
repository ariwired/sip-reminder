package br.ari.agua

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val NAME = "agua_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_INTERVAL = "interval_min"
    private const val KEY_START = "start_hour"
    private const val KEY_END = "end_hour"
    private const val KEY_NEXT_AT = "next_at"
    private const val KEY_GOAL = "goal_ml"
    private const val KEY_STOP_AT_GOAL = "stop_at_goal"
    private const val KEY_QUICK = "quick_ml_"

    /** Quantidades padrão dos três botões rápidos, em ml. */
    val DEFAULT_QUICK = intArrayOf(200, 300, 500)
    const val QUICK_COUNT = 3
    const val DEFAULT_GOAL = 2000

    private fun sp(c: Context): SharedPreferences =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun isEnabled(c: Context): Boolean = sp(c).getBoolean(KEY_ENABLED, false)
    fun setEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean(KEY_ENABLED, v).apply()

    fun intervalMin(c: Context): Int = sp(c).getInt(KEY_INTERVAL, 60)
    fun setIntervalMin(c: Context, v: Int) = sp(c).edit().putInt(KEY_INTERVAL, v).apply()

    /** Hora de início da janela de lembretes (0–23). */
    fun startHour(c: Context): Int = sp(c).getInt(KEY_START, 8)
    fun setStartHour(c: Context, v: Int) = sp(c).edit().putInt(KEY_START, v).apply()

    /** Hora de fim da janela (exclusiva): 22 = último lembrete antes das 22:00. */
    fun endHour(c: Context): Int = sp(c).getInt(KEY_END, 22)
    fun setEndHour(c: Context, v: Int) = sp(c).edit().putInt(KEY_END, v).apply()

    fun nextAt(c: Context): Long = sp(c).getLong(KEY_NEXT_AT, 0L)
    fun setNextAt(c: Context, v: Long) = sp(c).edit().putLong(KEY_NEXT_AT, v).apply()

    /** Meta diária em ml. */
    fun goalMl(c: Context): Int = sp(c).getInt(KEY_GOAL, DEFAULT_GOAL)
    fun setGoalMl(c: Context, v: Int) = sp(c).edit().putInt(KEY_GOAL, v).apply()

    /** Se verdadeiro, os lembretes param no dia em que a meta é atingida. */
    fun stopAtGoal(c: Context): Boolean = sp(c).getBoolean(KEY_STOP_AT_GOAL, true)
    fun setStopAtGoal(c: Context, v: Boolean) = sp(c).edit().putBoolean(KEY_STOP_AT_GOAL, v).apply()

    private const val KEY_PAUSED_UNTIL = "paused_until"

    /** Instante (ms) até quando os lembretes estão pausados; 0 = sem pausa. */
    fun pausedUntil(c: Context): Long = sp(c).getLong(KEY_PAUSED_UNTIL, 0L)
    fun setPausedUntil(c: Context, v: Long) = sp(c).edit().putLong(KEY_PAUSED_UNTIL, v).apply()

    private const val KEY_WEIGHT = "profile_weight_kg"
    private const val KEY_HEIGHT = "profile_height_cm"
    private const val KEY_AGE = "profile_age"

    /**
     * Peso (kg), altura (cm) e idade usados no último cálculo da meta, para
     * preencher a tela de novo. Zero significa "não informado". Ficam só no
     * aparelho, excluídos do backup e da exportação.
     */
    fun weightKg(c: Context): Float = sp(c).getFloat(KEY_WEIGHT, 0f)
    fun heightCm(c: Context): Float = sp(c).getFloat(KEY_HEIGHT, 0f)
    fun age(c: Context): Int = sp(c).getInt(KEY_AGE, 0)

    fun setProfile(c: Context, weightKg: Float, heightCm: Float, age: Int) =
        sp(c).edit()
            .putFloat(KEY_WEIGHT, weightKg)
            .putFloat(KEY_HEIGHT, heightCm)
            .putInt(KEY_AGE, age)
            .apply()

    /** Quantidade do botão rápido [slot] (0 a [QUICK_COUNT] - 1). */
    fun quickMl(c: Context, slot: Int): Int {
        require(slot in 0 until QUICK_COUNT) { "slot inválido: $slot" }
        return sp(c).getInt(KEY_QUICK + slot, DEFAULT_QUICK[slot])
    }

    fun setQuickMl(c: Context, slot: Int, ml: Int) {
        require(slot in 0 until QUICK_COUNT) { "slot inválido: $slot" }
        require(ml in 1..WaterDb.MAX_ML) { "quantidade inválida: $ml" }
        sp(c).edit().putInt(KEY_QUICK + slot, ml).apply()
    }
}
