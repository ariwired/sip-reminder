package br.ari.agua

import android.app.Activity
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import java.util.Locale

/**
 * Define a meta diária: calculada por peso, altura e idade ([Hydration]) ou
 * digitada. Os dados da pessoa ficam salvos só no aparelho para preencher a
 * tela na próxima vez.
 */
class GoalActivity : Activity() {

    private lateinit var etWeight: EditText
    private lateinit var etHeight: EditText
    private lateinit var etAge: EditText
    private lateinit var etManual: EditText
    private lateinit var tvCurrentGoal: TextView
    private lateinit var tvBmi: TextView
    private lateinit var tvRecommended: TextView
    private lateinit var tvDetail: TextView
    private lateinit var btnUse: Button

    private var result: Hydration.Result? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_goal)
        Ui.applyInsets(findViewById(R.id.root))
        Ui.setupHeader(this, getString(R.string.goal_title))

        etWeight = findViewById(R.id.etWeight)
        etHeight = findViewById(R.id.etHeight)
        etAge = findViewById(R.id.etAge)
        etManual = findViewById(R.id.etManual)
        tvCurrentGoal = findViewById(R.id.tvCurrentGoal)
        tvBmi = findViewById(R.id.tvBmi)
        tvRecommended = findViewById(R.id.tvRecommended)
        tvDetail = findViewById(R.id.tvDetail)
        btnUse = findViewById(R.id.btnUseCalculated)

        prefill()
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = recalculate()
        }
        etWeight.addTextChangedListener(watcher)
        etHeight.addTextChangedListener(watcher)
        etAge.addTextChangedListener(watcher)

        btnUse.setOnClickListener { useCalculated() }
        findViewById<Button>(R.id.btnSaveManual).setOnClickListener { saveManual() }

        showCurrentGoal()
        recalculate()
    }

    private fun prefill() {
        val w = Prefs.weightKg(this)
        val h = Prefs.heightCm(this)
        val a = Prefs.age(this)
        if (w > 0) etWeight.setText(formatNumber(w.toDouble()))
        if (h > 0) etHeight.setText(h.toInt().toString())
        if (a > 0) etAge.setText(a.toString())
    }

    private fun showCurrentGoal() {
        tvCurrentGoal.text = "Meta atual: ${Ui.ml(Prefs.goalMl(this))} ml"
    }

    /** Recalcula a cada tecla; com algum campo inválido, mostra o que falta e desativa o botão. */
    private fun recalculate() {
        result = null
        btnUse.isEnabled = false
        tvRecommended.text = ""
        tvDetail.text = ""

        val weight = parseDecimal(etWeight.text.toString())
        val height = parseDecimal(etHeight.text.toString())
        val ageText = etAge.text.toString().trim()
        val age = ageText.toIntOrNull()

        val problem = when {
            weight == null || height == null -> "Informe peso e altura."
            weight !in Hydration.WEIGHT_RANGE -> "Peso deve estar entre 20 e 300 kg."
            height !in Hydration.HEIGHT_RANGE -> "Altura deve estar entre 100 e 250 cm."
            ageText.isNotEmpty() && (age == null || age !in Hydration.AGE_RANGE) ->
                "O cálculo é para adultos: idade de 18 a 120 anos."
            else -> null
        }
        if (problem != null) {
            tvBmi.text = problem
            return
        }

        val r = Hydration.calculate(weight!!, height!!, age)
        result = r
        val faixa = if (Hydration.isElderly(age)) " (faixas para 60 anos ou mais)" else ""
        tvBmi.text = "IMC: ${formatNumber(r.bmi)} kg/m² — ${r.bmiClass.label}$faixa"
        tvRecommended.text = "${Ui.ml(r.ml)} ml por dia"
        tvDetail.text = buildString {
            append("${formatNumber(weight)} kg × ${Hydration.ML_PER_KG} ml = ${Ui.ml(r.rawMl.toInt())} ml")
            if (r.limited) {
                append(
                    if (Hydration.isElderly(age) && r.ml == Hydration.ELDERLY_MIN_ML) {
                        "\nAjustado para o mínimo de 2 litros recomendado a partir de 60 anos."
                    } else {
                        "\nLimitado à faixa do app (1.000 a 5.000 ml)."
                    }
                )
            }
        }
        btnUse.text = "Usar ${Ui.ml(r.ml)} ml como meta"
        btnUse.isEnabled = true
    }

    private fun useCalculated() {
        val r = result ?: return
        val weight = parseDecimal(etWeight.text.toString()) ?: return
        val height = parseDecimal(etHeight.text.toString()) ?: return
        val age = etAge.text.toString().trim().toIntOrNull() ?: 0
        Prefs.setProfile(this, weight.toFloat(), height.toFloat(), age)
        saveGoal(r.ml)
    }

    private fun saveManual() {
        val ml = etManual.text.toString().trim().toIntOrNull()
        if (ml == null || ml !in Hydration.MIN_GOAL..Hydration.MAX_GOAL) {
            etManual.error = "Informe entre ${Hydration.MIN_GOAL} e ${Hydration.MAX_GOAL} ml"
            return
        }
        saveGoal(ml)
    }

    private fun saveGoal(ml: Int) {
        Prefs.setGoalMl(this, ml)
        Intake.afterChange(this)
        Ui.toast(this, "Meta definida: ${Ui.ml(ml)} ml")
        finish()
    }

    /** Aceita vírgula ou ponto como separador decimal. */
    private fun parseDecimal(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()

    private fun formatNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(Locale.ROOT, "%.1f", value).replace('.', ',')
}
