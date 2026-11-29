package br.ari.agua

import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Lê o CSV gerado por [CsvExport]. A primeira linha precisa ser exatamente o
 * cabeçalho [CsvExport.HEADER]; as colunas `id` e `hora` são ignoradas, porque o
 * banco gera um `id` novo e a hora é derivada de `criado_em`.
 *
 * Cada linha é validada isoladamente: linhas com quantidade fora de
 * 1–[WaterDb.MAX_ML], data inválida ou instante inválido são descartadas e
 * contadas em [Result.invalid], sem interromper as demais.
 */
object CsvImport {
    /** Tamanho máximo aceito do arquivo, para não esgotar a memória com um arquivo errado. */
    const val MAX_BYTES = 5 * 1024 * 1024

    /** Marca de ordem de bytes que alguns editores (como o Excel) gravam no início de arquivos UTF-8. */
    val BOM: String = Char(0xFEFF).toString()

    data class Row(val dia: String, val ml: Int, val criadoEm: Long)

    data class Result(val rows: List<Row>, val invalid: Int)

    class FormatException(message: String) : Exception(message)

    fun parse(text: String): Result {
        val lines = text.removePrefix(BOM).lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.isEmpty() || lines.first() != CsvExport.HEADER) {
            throw FormatException("o arquivo não é um backup do Sip Reminder")
        }
        val rows = ArrayList<Row>()
        var invalid = 0
        for (line in lines.drop(1)) {
            val row = parseLine(line)
            if (row == null) invalid++ else rows.add(row)
        }
        return Result(rows, invalid)
    }

    private fun parseLine(line: String): Row? {
        val f = line.split(',')
        if (f.size != 5) return null
        val dia = f[1].trim()
        val ml = f[3].trim().toIntOrNull() ?: return null
        val criadoEm = f[4].trim().toLongOrNull() ?: return null
        if (ml !in 1..WaterDb.MAX_ML || criadoEm <= 0) return null
        try {
            LocalDate.parse(dia)
        } catch (e: DateTimeParseException) {
            return null
        }
        return Row(dia, ml, criadoEm)
    }
}
