package br.ari.agua

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.text.DateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Date

/**
 * Histórico com filtro por período (últimos 7 ou 30 dias, mês, intervalo de
 * datas ou tudo), resumo do período, registros de cada dia e backup em CSV.
 */
class HistoryActivity : Activity() {

    private lateinit var db: WaterDb

    private lateinit var spPeriod: Spinner
    private lateinit var spMonth: Spinner
    private lateinit var rowMonth: View
    private lateinit var rowRange: View
    private lateinit var btnFrom: Button
    private lateinit var btnTo: Button
    private lateinit var tvRange: TextView
    private lateinit var tvTotal: TextView
    private lateinit var tvStats: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var listContainer: LinearLayout
    private lateinit var calendar: MonthCalendarView
    private lateinit var tvCalMonth: TextView
    private lateinit var tvCalSummary: TextView
    private lateinit var btnNextMonth: Button

    private var calMonth: YearMonth = YearMonth.now()

    private val modes = listOf("Últimos 7 dias", "Últimos 30 dias", "Por mês", "Intervalo de datas", "Tudo")
    private var months: List<YearMonth> = emptyList()
    private var rangeFrom: LocalDate = LocalDate.now().minusDays(6)
    private var rangeTo: LocalDate = LocalDate.now()
    private val monthFormat = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Ui.PT_BR)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)
        Ui.applyInsets(findViewById(R.id.root))
        Ui.setupHeader(this, getString(R.string.history))
        db = WaterDb.get(this)

        spPeriod = findViewById(R.id.spPeriod)
        spMonth = findViewById(R.id.spMonth)
        rowMonth = findViewById(R.id.rowMonth)
        rowRange = findViewById(R.id.rowRange)
        btnFrom = findViewById(R.id.btnFrom)
        btnTo = findViewById(R.id.btnTo)
        tvRange = findViewById(R.id.tvRange)
        tvTotal = findViewById(R.id.tvTotal)
        tvStats = findViewById(R.id.tvStats)
        tvEmpty = findViewById(R.id.tvEmpty)
        listContainer = findViewById(R.id.listContainer)
        calendar = findViewById(R.id.calendar)
        tvCalMonth = findViewById(R.id.tvCalMonth)
        tvCalSummary = findViewById(R.id.tvCalSummary)
        btnNextMonth = findViewById(R.id.btnNextMonth)

        calendar.onDayClick = { showDay(it.toString()) }
        findViewById<Button>(R.id.btnPrevMonth).setOnClickListener {
            calMonth = calMonth.minusMonths(1)
            renderCalendar()
        }
        btnNextMonth.setOnClickListener {
            if (calMonth < YearMonth.now()) calMonth = calMonth.plusMonths(1)
            renderCalendar()
        }

        spPeriod.adapter = adapter(modes)
        spPeriod.onItemSelectedListener = onSelect { render() }
        spMonth.onItemSelectedListener = onSelect { render() }
        btnFrom.setOnClickListener { pickDate(rangeFrom) { rangeFrom = it; render() } }
        btnTo.setOnClickListener { pickDate(rangeTo) { rangeTo = it; render() } }
        findViewById<Button>(R.id.btnExport).setOnClickListener { startExport() }
        findViewById<Button>(R.id.btnImport).setOnClickListener { startImport() }
    }

    override fun onResume() {
        super.onResume()
        loadMonths()
        render()
    }

    private fun adapter(items: List<String>): ArrayAdapter<String> =
        ArrayAdapter(this, android.R.layout.simple_spinner_item, items).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

    private fun onSelect(action: () -> Unit) = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = action()
        override fun onNothingSelected(parent: AdapterView<*>?) = Unit
    }

    /** Recarrega a lista de meses com registro, mantendo o mês escolhido quando possível. */
    private fun loadMonths() {
        val selected = months.getOrNull(spMonth.selectedItemPosition)
        val fromDb = db.monthsWithData().map { YearMonth.parse(it) }
        months = fromDb.ifEmpty { listOf(YearMonth.now()) }
        spMonth.adapter = adapter(months.map { monthLabel(it) })
        val index = months.indexOf(selected)
        if (index >= 0) spMonth.setSelection(index)
    }

    private fun monthLabel(m: YearMonth): String =
        m.atDay(1).format(monthFormat).replaceFirstChar { it.titlecase(Ui.PT_BR) }

    private fun currentPeriod(): History.Period = when (spPeriod.selectedItemPosition) {
        0 -> History.Period.Last7
        1 -> History.Period.Last30
        2 -> History.Period.Month(months.getOrElse(spMonth.selectedItemPosition) { YearMonth.now() })
        3 -> History.Period.Range(rangeFrom, rangeTo)
        else -> History.Period.All
    }

    private fun render() {
        val mode = spPeriod.selectedItemPosition
        rowMonth.visibility = if (mode == 2) View.VISIBLE else View.GONE
        rowRange.visibility = if (mode == 3) View.VISIBLE else View.GONE
        btnFrom.text = "De: ${Ui.formatDate(rangeFrom)}"
        btnTo.text = "Até: ${Ui.formatDate(rangeTo)}"

        val period = currentPeriod()
        if (period is History.Period.Month) calMonth = period.month
        renderCalendar()

        val bounds = History.bounds(period, LocalDate.now())
        val rows = if (bounds == null) {
            db.dailyTotals()
        } else {
            db.dailyTotals(bounds.first.toString(), bounds.second.toString())
        }
        val goal = Prefs.goalMl(this)
        val stats = History.summarize(rows, goal)

        tvRange.text = if (bounds == null) {
            "Todo o histórico"
        } else {
            "${Ui.formatDate(bounds.first)} a ${Ui.formatDate(bounds.second)}"
        }
        tvTotal.text = "${Ui.ml(stats.total)} ml"
        tvStats.text = if (stats.days == 0) {
            "Sem registros."
        } else {
            "Média: ${Ui.ml(stats.average)} ml por dia com registro\n" +
                "Dias com registro: ${stats.days}\n" +
                "Meta (${Ui.ml(goal)} ml) atingida em ${stats.daysAtGoal} de ${stats.days} dias"
        }

        listContainer.removeAllViews()
        tvEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        listContainer.visibility = if (rows.isEmpty()) View.GONE else View.VISIBLE
        for ((dia, ml) in rows) {
            val row = layoutInflater.inflate(R.layout.item_day, listContainer, false)
            row.findViewById<TextView>(R.id.tvDay).text = Ui.formatDay(dia)
            row.findViewById<TextView>(R.id.tvMl).text = "${Ui.ml(ml)} ml"
            val pct = Intake.percent(ml, goal)
            row.findViewById<TextView>(R.id.tvPct).text = if (pct >= 100) "$pct% ✓" else "$pct%"
            row.setOnClickListener { showDay(dia) }
            listContainer.addView(row)
        }
    }

    /** Desenha o calendário de [calMonth] com o resumo do mês. */
    private fun renderCalendar() {
        val goal = Prefs.goalMl(this)
        val totals = db.totalsBetween(calMonth.atDay(1).toString(), calMonth.atEndOfMonth().toString())
        calendar.setData(calMonth, totals, goal)
        tvCalMonth.text = monthLabel(calMonth)
        btnNextMonth.isEnabled = calMonth < YearMonth.now()
        btnNextMonth.alpha = if (btnNextMonth.isEnabled) 1f else 0.3f
        val stats = History.summarize(totals.toList(), goal)
        tvCalSummary.text = if (stats.days == 0) {
            "Nenhum registro neste mês."
        } else {
            "${Ui.ml(stats.total)} ml no mês · meta atingida em ${stats.daysAtGoal} de ${stats.days} dias"
        }
    }

    private fun pickDate(initial: LocalDate, onPicked: (LocalDate) -> Unit) {
        DatePickerDialog(
            this,
            { _, y, m, d -> onPicked(LocalDate.of(y, m + 1, d)) },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        ).show()
    }

    /** Lista os registros do dia; tocar em um registro oferece apagá-lo. */
    private fun showDay(dia: String) {
        val entries = db.entriesForDay(dia)
        if (entries.isEmpty()) {
            Ui.toast(this, "Sem registros em ${Ui.formatDay(dia)}")
            return
        }
        val timeFormat = DateFormat.getTimeInstance(DateFormat.SHORT)
        val labels = entries.map { "${timeFormat.format(Date(it.criadoEm))}  —  ${Ui.ml(it.ml)} ml" }
        AlertDialog.Builder(this)
            .setTitle("${Ui.formatDay(dia)}: ${Ui.ml(entries.sumOf { it.ml })} ml")
            .setItems(labels.toTypedArray()) { _, which -> confirmDelete(entries[which], labels[which]) }
            .setNegativeButton("Fechar", null)
            .show()
    }

    private fun confirmDelete(entry: WaterDb.Entry, label: String) {
        AlertDialog.Builder(this)
            .setTitle("Apagar este registro?")
            .setMessage("${Ui.formatDay(entry.dia)}, $label")
            .setPositiveButton("Apagar") { _, _ ->
                Intake.delete(this, entry.id)
                loadMonths()
                render()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    /**
     * Abre o seletor de arquivos do sistema para o usuário escolher onde salvar
     * o CSV. O app só recebe acesso ao arquivo escolhido, sem permissão de
     * armazenamento.
     */
    private fun startExport() {
        if (db.allEntries().isEmpty()) {
            Ui.toast(this, "Nada para exportar")
            return
        }
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(CsvExport.MIME)
            .putExtra(Intent.EXTRA_TITLE, CsvExport.fileName(LocalDate.now().toString()))
        launchPicker(intent, REQ_EXPORT)
    }

    /** Abre o seletor de arquivos para escolher um CSV exportado antes. */
    private fun startImport() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*")
            .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/csv", "text/comma-separated-values", "text/plain"))
        launchPicker(intent, REQ_IMPORT)
    }

    private fun launchPicker(intent: Intent, requestCode: Int) {
        try {
            startActivityForResult(intent, requestCode)
        } catch (e: ActivityNotFoundException) {
            Ui.toast(this, "Nenhum gerenciador de arquivos disponível")
        }
    }

    @Deprecated("Activity sem AndroidX não tem a Activity Result API.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            REQ_EXPORT -> exportTo(uri)
            REQ_IMPORT -> importFrom(uri)
        }
    }

    private fun exportTo(uri: Uri) {
        val entries = db.allEntries()
        try {
            val out = contentResolver.openOutputStream(uri, "wt") ?: throw IOException("sem acesso ao arquivo")
            out.use { it.write(CsvExport.toCsv(entries).toByteArray(Charsets.UTF_8)) }
            Ui.toast(this, "${entries.size} registros exportados")
        } catch (e: Exception) {
            Ui.toast(this, "Falha ao exportar: ${e.message}")
        }
    }

    private fun importFrom(uri: Uri) {
        val result = try {
            CsvImport.parse(readLimited(uri, CsvImport.MAX_BYTES))
        } catch (e: CsvImport.FormatException) {
            Ui.toast(this, "Arquivo inválido: ${e.message}")
            return
        } catch (e: Exception) {
            Ui.toast(this, "Falha ao ler o arquivo: ${e.message}")
            return
        }
        if (result.rows.isEmpty()) {
            Ui.toast(this, "Nenhum registro válido no arquivo")
            return
        }
        val skipped = if (result.invalid > 0) "\n${result.invalid} linhas inválidas serão ignoradas." else ""
        AlertDialog.Builder(this)
            .setTitle("Importar backup?")
            .setMessage(
                "${result.rows.size} registros encontrados. Registros que já existem não são duplicados.$skipped"
            )
            .setPositiveButton("Importar") { _, _ ->
                val inserted = Intake.import(this, result.rows)
                Ui.toast(this, "$inserted novos, ${result.rows.size - inserted} já existiam")
                loadMonths()
                render()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    /** Lê o arquivo como UTF-8, recusando arquivos maiores que [maxBytes]. */
    private fun readLimited(uri: Uri, maxBytes: Int): String {
        val input = contentResolver.openInputStream(uri) ?: throw IOException("sem acesso ao arquivo")
        input.use {
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            while (true) {
                val n = it.read(chunk)
                if (n < 0) break
                buffer.write(chunk, 0, n)
                if (buffer.size() > maxBytes) throw IOException("arquivo maior que ${maxBytes / 1024 / 1024} MB")
            }
            return buffer.toString(Charsets.UTF_8.name())
        }
    }

    companion object {
        private const val REQ_EXPORT = 11
        private const val REQ_IMPORT = 12
    }
}
