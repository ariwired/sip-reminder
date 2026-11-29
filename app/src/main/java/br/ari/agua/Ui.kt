package br.ari.agua

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.widget.Toast
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Utilidades de tela compartilhadas pelas activities. */
object Ui {
    val PT_BR: Locale = Locale("pt", "BR")
    private val dayFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    /** Android 15+ desenha atrás das barras do sistema; aplica o recuo manualmente em [root]. */
    fun applyInsets(root: View) {
        if (Build.VERSION.SDK_INT >= 35) {
            root.setOnApplyWindowInsetsListener { v, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                insets
            }
        }
    }

    /** Configura o cabeçalho padrão (layout `header_back`): título e botão voltar. */
    fun setupHeader(activity: Activity, title: String) {
        activity.findViewById<android.widget.TextView>(R.id.tvHeaderTitle).text = title
        activity.findViewById<View>(R.id.btnBack).setOnClickListener { activity.finish() }
    }

    fun toast(activity: Activity, msg: String) = Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show()

    /** "Hoje", "Ontem" ou a data em dd/MM/yyyy. */
    fun formatDay(dia: String, today: LocalDate = LocalDate.now()): String {
        val date = LocalDate.parse(dia)
        return when (date) {
            today -> "Hoje"
            today.minusDays(1) -> "Ontem"
            else -> date.format(dayFormat)
        }
    }

    fun formatDate(date: LocalDate): String = date.format(dayFormat)

    /** Horário relativo, ex.: "hoje às 21:05", "amanhã às 08:00" ou "30/11 às 08:00". */
    fun formatWhen(millis: Long, today: LocalDate = LocalDate.now()): String {
        val dt = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault())
        val time = dt.format(DateTimeFormatter.ofPattern("HH:mm"))
        val day = when (dt.toLocalDate()) {
            today -> "hoje"
            today.plusDays(1) -> "amanhã"
            else -> dt.format(DateTimeFormatter.ofPattern("dd/MM"))
        }
        return "$day às $time"
    }

    /** Número com separador de milhar brasileiro, ex.: 12.500. */
    fun ml(value: Int): String = NumberFormat.getIntegerInstance(PT_BR).format(value)
}
