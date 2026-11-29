package br.ari.agua

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Gera o CSV de backup: um registro por linha, separado por vírgula, em UTF-8,
 * com quebra de linha CRLF (RFC 4180).
 *
 * Colunas: `id`, `dia` (data local ISO), `hora` (HH:mm local), `ml` e
 * `criado_em` (instante em milissegundos desde 1970, UTC). Todos os campos são
 * números ou datas, então nenhum precisa de aspas.
 */
object CsvExport {
    const val HEADER = "id,dia,hora,ml,criado_em"
    const val MIME = "text/csv"

    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    fun toCsv(entries: List<WaterDb.Entry>, zone: ZoneId = ZoneId.systemDefault()): String =
        buildString {
            append(HEADER).append("\r\n")
            for (e in entries) {
                val hora = Instant.ofEpochMilli(e.criadoEm).atZone(zone).format(timeFormat)
                append(e.id).append(',')
                    .append(e.dia).append(',')
                    .append(hora).append(',')
                    .append(e.ml).append(',')
                    .append(e.criadoEm).append("\r\n")
            }
        }

    /** Nome sugerido para o arquivo, ex.: `sip-reminder-2026-11-28.csv`. */
    fun fileName(today: String): String = "sip-reminder-$today.csv"
}
