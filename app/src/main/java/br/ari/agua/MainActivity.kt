package br.ari.agua

import android.Manifest
import android.animation.ValueAnimator
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.EditorInfo
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.DateFormat
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var db: WaterDb

    private lateinit var tvToday: TextView
    private lateinit var tvGoal: TextView
    private lateinit var pbGoal: ProgressBar
    private lateinit var quickButtons: List<Button>
    private lateinit var etMl: EditText
    private lateinit var swEnabled: Switch
    private lateinit var swStopAtGoal: Switch
    private lateinit var spInterval: Spinner
    private lateinit var spStart: Spinner
    private lateinit var spEnd: Spinner
    private lateinit var tvNext: TextView
    private lateinit var tvBatteryWarn: TextView
    private lateinit var tvCalcResult: TextView
    private lateinit var tvCalcDetail: TextView
    private lateinit var chart: WeekChartView
    private lateinit var tvGoalSetting: TextView

    private lateinit var btnPause: Button

    private val intervals = intArrayOf(30, 45, 60, 90, 120)
    private val ptBr = Ui.PT_BR

    /** Total exibido no momento, para animar a partir dele; -1 antes da primeira exibição. */
    private var shownTotal = -1
    private var totalAnimator: ValueAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        db = WaterDb.get(this)
        Ui.applyInsets(findViewById(R.id.root))
        bindViews()
        btnPause = findViewById(R.id.btnPause)
        btnPause.setOnClickListener { togglePause() }
        setupIntake()
        setupReminders()
        val openSettings = { startActivity(Intent(this, SettingsActivity::class.java)) }
        findViewById<View>(R.id.btnSettings).setOnClickListener { openSettings() }
        tvBatteryWarn.setOnClickListener { openSettings() }
        findViewById<Button>(R.id.btnCalc).setOnClickListener {
            startActivity(Intent(this, GoalActivity::class.java))
        }
        findViewById<Button>(R.id.btnGoal).setOnClickListener {
            startActivity(Intent(this, GoalActivity::class.java))
        }
        findViewById<Button>(R.id.btnHistory).setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        ReminderScheduler.rescheduleIfLost(this)
        refresh()
    }

    private fun bindViews() {
        tvToday = findViewById(R.id.tvToday)
        tvGoal = findViewById(R.id.tvGoal)
        pbGoal = findViewById(R.id.pbGoal)
        quickButtons = listOf(
            findViewById(R.id.btnQuick0),
            findViewById(R.id.btnQuick1),
            findViewById(R.id.btnQuick2)
        )
        etMl = findViewById(R.id.etMl)
        swEnabled = findViewById(R.id.swEnabled)
        swStopAtGoal = findViewById(R.id.swStopAtGoal)
        spInterval = findViewById(R.id.spInterval)
        spStart = findViewById(R.id.spStart)
        spEnd = findViewById(R.id.spEnd)
        tvNext = findViewById(R.id.tvNext)
        tvBatteryWarn = findViewById(R.id.tvBatteryWarn)
        tvCalcResult = findViewById(R.id.tvCalcResult)
        tvCalcDetail = findViewById(R.id.tvCalcDetail)
        chart = findViewById(R.id.chart)
        tvGoalSetting = findViewById(R.id.tvGoalSetting)
    }

    private fun setupIntake() {
        quickButtons.forEachIndexed { slot, button ->
            button.setOnClickListener { addIntake(Prefs.quickMl(this, slot)) }
            button.setOnLongClickListener {
                editQuickAmount(slot)
                true
            }
        }
        findViewById<Button>(R.id.btnAddCustom).setOnClickListener { addCustom() }
        etMl.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                addCustom()
                true
            } else {
                false
            }
        }
        findViewById<Button>(R.id.btnUndo).setOnClickListener { confirmUndo() }
    }

    private fun addCustom() {
        val ml = parseMl(etMl) ?: return
        etMl.text.clear()
        addIntake(ml)
    }

    /** Lê uma quantidade válida do campo ou mostra o erro nele e devolve nulo. */
    private fun parseMl(field: EditText): Int? {
        val ml = field.text.toString().trim().toIntOrNull()
        if (ml == null || ml !in 1..WaterDb.MAX_ML) {
            field.error = "Informe entre 1 e ${WaterDb.MAX_ML} ml"
            return null
        }
        return ml
    }

    private fun addIntake(ml: Int) {
        val goal = Prefs.goalMl(this)
        val before = db.totalToday()
        Intake.record(this, ml)
        confirmHaptic()
        toast(if (before < goal && before + ml >= goal) "Meta do dia atingida!" else "+$ml ml")
        refresh()
    }

    /** Vibração curta de confirmação; respeita a configuração de vibração ao toque do sistema. */
    private fun confirmHaptic() {
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.KEYBOARD_TAP
        }
        tvToday.performHapticFeedback(effect)
    }

    private fun togglePause() {
        if (ReminderScheduler.isPaused(this)) {
            Intake.resume(this)
            toast("Lembretes retomados")
        } else {
            Intake.pause(this)
            toast("Lembretes pausados por 1 hora")
        }
        refreshNext()
    }

    /**
     * Mostra o total e a barra. Na primeira exibição, direto; depois, anima do
     * valor anterior até o novo, para o registro "entrar" visualmente.
     */
    private fun showTotal(total: Int, goal: Int) {
        pbGoal.max = goal
        val progress = total.coerceAtMost(goal)
        totalAnimator?.cancel()
        if (shownTotal < 0 || shownTotal == total) {
            pbGoal.progress = progress
            tvToday.text = "${Ui.ml(total)} ml"
        } else {
            pbGoal.setProgress(progress, true)
            totalAnimator = ValueAnimator.ofInt(shownTotal, total).apply {
                duration = 450
                interpolator = DecelerateInterpolator()
                addUpdateListener { tvToday.text = "${Ui.ml(it.animatedValue as Int)} ml" }
                start()
            }
        }
        shownTotal = total
    }

    private fun editQuickAmount(slot: Int) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(Prefs.quickMl(this@MainActivity, slot).toString())
            setSelection(text.length)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Quantidade do botão ${slot + 1} (ml)")
            .setView(input)
            .setPositiveButton("Salvar", null)
            .setNegativeButton("Cancelar", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val ml = parseMl(input) ?: return@setOnClickListener
                Prefs.setQuickMl(this, slot, ml)
                WaterWidget.updateAll(this)
                refreshQuickButtons()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun confirmUndo() {
        val last = db.lastEntry()
        if (last == null) {
            toast("Nada para desfazer")
            return
        }
        val hora = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(last.criadoEm))
        AlertDialog.Builder(this)
            .setTitle("Desfazer último registro?")
            .setMessage("${last.ml} ml em ${Ui.formatDay(last.dia)} às $hora")
            .setPositiveButton("Desfazer") { _, _ ->
                Intake.delete(this, last.id)
                refresh()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun setupReminders() {
        spInterval.adapter = spinnerAdapter(intervals.map { labelInterval(it) })
        val hours = (0..23).map { String.format(Locale.ROOT, "%02d:00", it) }
        spStart.adapter = spinnerAdapter(hours)
        spEnd.adapter = spinnerAdapter(hours)

        spInterval.setSelection(intervals.indexOf(Prefs.intervalMin(this)).coerceAtLeast(0))
        spStart.setSelection(Prefs.startHour(this))
        spEnd.setSelection(Prefs.endHour(this))

        spInterval.onItemSelectedListener = onSettingChanged(
            current = { Prefs.intervalMin(this) },
            valueAt = { intervals[it] },
            save = { Prefs.setIntervalMin(this, it) }
        )
        spStart.onItemSelectedListener = onSettingChanged(
            current = { Prefs.startHour(this) },
            valueAt = { it },
            save = { Prefs.setStartHour(this, it) }
        )
        spEnd.onItemSelectedListener = onSettingChanged(
            current = { Prefs.endHour(this) },
            valueAt = { it },
            save = { Prefs.setEndHour(this, it) }
        )
        swEnabled.isChecked = Prefs.isEnabled(this)
        swEnabled.setOnCheckedChangeListener { _, checked -> onToggle(checked) }

        swStopAtGoal.isChecked = Prefs.stopAtGoal(this)
        swStopAtGoal.setOnCheckedChangeListener { _, checked ->
            Prefs.setStopAtGoal(this, checked)
            Intake.afterChange(this)
            refresh()
        }

    }

    private fun spinnerAdapter(items: List<String>): ArrayAdapter<String> =
        ArrayAdapter(this, android.R.layout.simple_spinner_item, items).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

    private fun labelInterval(min: Int): String = when {
        min < 60 -> "$min min"
        min % 60 == 0 -> "${min / 60} h"
        else -> "${min / 60} h ${min % 60} min"
    }

    /**
     * Salva a configuração e reagenda só quando o valor muda de fato.
     *
     * O Spinner chama onItemSelected sozinho no primeiro layout da tela. Sem a
     * comparação, abrir o app reagendaria o lembrete a partir de agora e adiaria
     * o aviso pendente.
     */
    private fun onSettingChanged(
        current: () -> Int,
        valueAt: (Int) -> Int,
        save: (Int) -> Unit
    ) = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
            val value = valueAt(position)
            if (value == current()) return
            save(value)
            Intake.afterChange(this@MainActivity)
            refresh()
        }

        override fun onNothingSelected(parent: AdapterView<*>?) = Unit
    }

    private fun onToggle(checked: Boolean) {
        if (checked && !Notifications.canPost(this)) {
            requestNotificationPermission()
            return
        }
        setRemindersEnabled(checked)
    }

    private fun setRemindersEnabled(on: Boolean) {
        Prefs.setEnabled(this, on)
        if (on) Notifications.ensureChannel(this)
        ReminderScheduler.schedule(this)
        refreshNext()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_NOTIF) return
        val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (swEnabled.isChecked) setRemindersEnabled(true)
        } else {
            swEnabled.isChecked = false
            toast("Sem permissão de notificação o lembrete não funciona. Ative em Configurações > Apps.")
        }
    }

    private fun refresh() {
        val total = db.totalToday()
        val goal = Prefs.goalMl(this)
        showTotal(total, goal)
        tvGoal.text = "${Intake.percent(total, goal)}% de ${Ui.ml(goal)} ml"
        tvGoalSetting.text = "${Ui.ml(goal)} ml"
        refreshQuickButtons()
        renderChart(goal)
        refreshNext()
        refreshBattery()
        refreshCalc()
    }

    private fun refreshQuickButtons() {
        quickButtons.forEachIndexed { slot, button -> button.text = "+${Prefs.quickMl(this, slot)} ml" }
    }

    private fun renderChart(goal: Int) {
        val today = LocalDate.now()
        val from = today.minusDays(6)
        val totals = db.totalsBetween(from.toString(), today.toString())
        val bars = (0L..6L).map { offset ->
            val day = from.plusDays(offset)
            WeekChartView.Bar(weekdayLabel(day, today), totals[day.toString()] ?: 0)
        }
        chart.setData(bars, goal)
    }

    private fun weekdayLabel(day: LocalDate, today: LocalDate): String =
        if (day == today) {
            "Hoje"
        } else {
            day.dayOfWeek.getDisplayName(TextStyle.SHORT, ptBr)
                .removeSuffix(".")
                .replaceFirstChar { it.titlecase(ptBr) }
        }

    private fun refreshNext() {
        val enabled = Prefs.isEnabled(this)
        val paused = ReminderScheduler.isPaused(this)
        btnPause.visibility = if (enabled) View.VISIBLE else View.GONE
        btnPause.text = getString(if (paused) R.string.resume else R.string.pause_1h)
        tvNext.text = if (!enabled) {
            "Desligado"
        } else {
            val at = Prefs.nextAt(this)
            val whenText = Ui.formatWhen(at)
            when {
                at <= 0 -> ""
                paused -> "Pausado até ${Ui.formatWhen(Prefs.pausedUntil(this)).substringAfter("às ")}" +
                    " · próximo $whenText"
                ReminderScheduler.isGoalPaused(this) -> "Meta atingida · volta em $whenText"
                else -> "Próximo: $whenText"
            }
        }
    }

    /** Mostra o aviso de bateria só enquanto o app não estiver liberado da otimização. */
    private fun refreshBattery() {
        tvBatteryWarn.visibility = if (SettingsActivity.isIgnoringBattery(this)) View.GONE else View.VISIBLE
    }

    /**
     * Seção "Quanto devo beber?": com peso e altura já informados, mostra a
     * recomendação e o IMC; senão, convida a calcular.
     */
    private fun refreshCalc() {
        val weight = Prefs.weightKg(this).toDouble()
        val height = Prefs.heightCm(this).toDouble()
        val age = Prefs.age(this).takeIf { it > 0 }
        val valid = weight in Hydration.WEIGHT_RANGE && height in Hydration.HEIGHT_RANGE &&
            (age == null || age in Hydration.AGE_RANGE)
        val btn = findViewById<Button>(R.id.btnCalc)
        if (!valid) {
            tvCalcResult.visibility = View.GONE
            tvCalcDetail.text = "Descubra pelo seu peso e altura."
            btn.text = getString(R.string.calculate)
            return
        }
        val r = Hydration.calculate(weight, height, age)
        val goal = Prefs.goalMl(this)
        tvCalcResult.visibility = View.VISIBLE
        tvCalcResult.text = "${Ui.ml(r.ml)} ml por dia"
        val peso = if (weight % 1.0 == 0.0) weight.toInt().toString() else weight.toString().replace('.', ',')
        tvCalcDetail.text = buildString {
            append("$peso kg · IMC ${r.bmi.toString().replace('.', ',')} · ${r.bmiClass.label}")
            if (goal != r.ml) append("\nSua meta atual: ${Ui.ml(goal)} ml")
        }
        btn.text = "Refazer"
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    companion object {
        private const val REQ_NOTIF = 10
    }
}
