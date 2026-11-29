package br.ari.agua

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CsvImportTest {

    @Test
    fun leOQueAExportacaoGera() {
        val entries = listOf(
            WaterDb.Entry(1, "2026-11-27", 500, 1795781100000),
            WaterDb.Entry(2, "2026-11-28", 250, 1795887000000)
        )
        val result = CsvImport.parse(CsvExport.toCsv(entries))
        assertEquals(0, result.invalid)
        assertEquals(
            listOf(
                CsvImport.Row("2026-11-27", 500, 1795781100000),
                CsvImport.Row("2026-11-28", 250, 1795887000000)
            ),
            result.rows
        )
    }

    @Test
    fun aceitaBomEQuebraDeLinhaLf() {
        val text = "${CsvImport.BOM}${CsvExport.HEADER}\n1,2026-11-27,09:05,500,1795781100000\n"
        assertEquals(1, CsvImport.parse(text).rows.size)
    }

    @Test
    fun descartaLinhasInvalidasSemPararAsOutras() {
        val text = listOf(
            CsvExport.HEADER,
            "1,2026-11-27,09:05,500,1795781100000",
            "2,2026-11-27,09:05,0,1795781100001",
            "3,2026-11-27,09:05,9999,1795781100002",
            "4,2026-13-40,09:05,300,1795781100003",
            "5,2026-11-27,09:05,abc,1795781100004",
            "6,2026-11-27,09:05,300,-1",
            "7,2026-11-27,300",
            "8,2026-11-28,10:00,300,1795867200000"
        ).joinToString("\r\n")
        val result = CsvImport.parse(text)
        assertEquals(2, result.rows.size)
        assertEquals(6, result.invalid)
    }

    @Test
    fun recusaArquivoSemCabecalho() {
        assertThrows(CsvImport.FormatException::class.java) {
            CsvImport.parse("1,2026-11-27,09:05,500,1795781100000")
        }
        assertThrows(CsvImport.FormatException::class.java) { CsvImport.parse("") }
    }
}
