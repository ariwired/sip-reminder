package br.ari.agua

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistoryTest {

    private val today = LocalDate.of(2026, 11, 28)

    @Test
    fun ultimos7E30DiasIncluemHoje() {
        assertEquals(LocalDate.of(2026, 11, 22) to today, History.bounds(History.Period.Last7, today))
        assertEquals(LocalDate.of(2026, 10, 30) to today, History.bounds(History.Period.Last30, today))
    }

    @Test
    fun mesVaiDoPrimeiroAoUltimoDia() {
        assertEquals(
            LocalDate.of(2028, 2, 1) to LocalDate.of(2028, 2, 29),
            History.bounds(History.Period.Month(YearMonth.of(2028, 2)), today)
        )
    }

    @Test
    fun intervaloInvertidoECorrigido() {
        val a = LocalDate.of(2026, 11, 1)
        val b = LocalDate.of(2026, 11, 15)
        assertEquals(a to b, History.bounds(History.Period.Range(b, a), today))
        assertEquals(a to b, History.bounds(History.Period.Range(a, b), today))
    }

    @Test
    fun tudoNaoTemLimite() {
        assertNull(History.bounds(History.Period.All, today))
    }

    @Test
    fun resumoDoPeriodo() {
        val rows = listOf("2026-11-28" to 2500, "2026-11-27" to 1500, "2026-11-25" to 2000)
        assertEquals(History.Stats(total = 6000, days = 3, average = 2000, daysAtGoal = 2), History.summarize(rows, 2000))
    }

    @Test
    fun calendarioComecaNoDomingo() {
        val cells = History.monthCells(YearMonth.of(2026, 11))
        assertEquals(LocalDate.of(2026, 11, 1), cells[0])
        assertEquals(35, cells.size)
        assertEquals(LocalDate.of(2026, 11, 30), cells[29])
        assertNull(cells[30])
    }

    @Test
    fun calendarioComDiasAntesDoPrimeiro() {
        val cells = History.monthCells(YearMonth.of(2026, 12))
        assertNull(cells[0])
        assertNull(cells[1])
        assertEquals(LocalDate.of(2026, 12, 1), cells[2])
        assertEquals(0, cells.size % 7)
    }

    @Test
    fun calendarioDeSeisSemanas() {
        val cells = History.monthCells(YearMonth.of(2026, 8))
        assertEquals(LocalDate.of(2026, 8, 1), cells[6])
        assertEquals(42, cells.size)
    }

    @Test
    fun nivelDeCorDoDia() {
        assertEquals(0, History.level(0, 2000))
        assertEquals(1, History.level(999, 2000))
        assertEquals(2, History.level(1000, 2000))
        assertEquals(2, History.level(1999, 2000))
        assertEquals(3, History.level(2000, 2000))
    }

    @Test
    fun resumoVazio() {
        assertEquals(History.Stats(0, 0, 0, 0), History.summarize(emptyList(), 2000))
    }
}
