package br.ari.agua

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class CsvExportTest {

    private val zone = ZoneId.of("America/Sao_Paulo")

    private fun millis(day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(2026, 11, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun semRegistrosGeraSoOCabecalho() {
        assertEquals("id,dia,hora,ml,criado_em\r\n", CsvExport.toCsv(emptyList(), zone))
    }

    @Test
    fun umaLinhaPorRegistro() {
        val a = millis(27, 9, 5)
        val b = millis(28, 14, 30)
        val csv = CsvExport.toCsv(
            listOf(
                WaterDb.Entry(1, "2026-11-27", 500, a),
                WaterDb.Entry(2, "2026-11-28", 250, b)
            ),
            zone
        )
        assertEquals(
            "id,dia,hora,ml,criado_em\r\n" +
                "1,2026-11-27,09:05,500,$a\r\n" +
                "2,2026-11-28,14:30,250,$b\r\n",
            csv
        )
    }

    @Test
    fun nomeDoArquivo() {
        assertEquals("sip-reminder-2026-11-28.csv", CsvExport.fileName("2026-11-28"))
    }
}
