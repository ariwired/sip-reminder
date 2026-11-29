package br.ari.agua

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSchedulerTest {

    private fun at(day: Int, hour: Int, minute: Int, second: Int = 0): Long =
        Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.JUNE, day, hour, minute, second)
        }.timeInMillis

    @Test
    fun janelaNoMesmoDia() {
        assertTrue(ReminderScheduler.isInWindow(8, 8, 22))
        assertTrue(ReminderScheduler.isInWindow(21, 8, 22))
        assertFalse(ReminderScheduler.isInWindow(22, 8, 22))
        assertFalse(ReminderScheduler.isInWindow(7, 8, 22))
    }

    @Test
    fun janelaQueAtravessaMeiaNoite() {
        assertTrue(ReminderScheduler.isInWindow(20, 20, 4))
        assertTrue(ReminderScheduler.isInWindow(0, 20, 4))
        assertTrue(ReminderScheduler.isInWindow(3, 20, 4))
        assertFalse(ReminderScheduler.isInWindow(4, 20, 4))
        assertFalse(ReminderScheduler.isInWindow(12, 20, 4))
    }

    @Test
    fun janelaDe24Horas() {
        for (h in 0..23) assertTrue(ReminderScheduler.isInWindow(h, 0, 0))
    }

    @Test
    fun dentroDaJanelaSomaOIntervalo() {
        assertEquals(at(10, 11, 0), ReminderScheduler.nextTrigger(at(10, 10, 0), 60, 8, 22))
    }

    @Test
    fun zeraOsSegundos() {
        assertEquals(at(10, 11, 0), ReminderScheduler.nextTrigger(at(10, 10, 0, 45), 60, 8, 22))
    }

    @Test
    fun depoisDoFimVaiParaOInicioDoDiaSeguinte() {
        assertEquals(at(11, 8, 0), ReminderScheduler.nextTrigger(at(10, 21, 30), 60, 8, 22))
    }

    @Test
    fun antesDoInicioComCandidatoForaDaJanela() {
        assertEquals(at(10, 8, 0), ReminderScheduler.nextTrigger(at(10, 5, 0), 60, 8, 22))
    }

    @Test
    fun antesDoInicioComCandidatoDentroDaJanelaUsaOInicio() {
        assertEquals(at(10, 8, 0), ReminderScheduler.nextTrigger(at(10, 7, 30), 120, 8, 22))
    }

    @Test
    fun janelaNoturnaForaDoHorarioVaiParaAsVinte() {
        assertEquals(at(10, 20, 0), ReminderScheduler.nextTrigger(at(10, 3, 30), 60, 20, 4))
    }

    @Test
    fun janelaNoturnaAtravessaMeiaNoite() {
        assertEquals(at(11, 0, 30), ReminderScheduler.nextTrigger(at(10, 23, 30), 60, 20, 4))
    }

    @Test
    fun metaAtingidaVaiParaOInicioDaJanelaDeAmanha() {
        assertEquals(at(11, 8, 0), ReminderScheduler.firstOfNextDay(at(10, 15, 0), 8, 22))
    }

    @Test
    fun metaAtingidaComJanelaNoturnaVaiParaAMeiaNoite() {
        assertEquals(at(11, 0, 0), ReminderScheduler.firstOfNextDay(at(10, 21, 0), 20, 4))
    }

    @Test
    fun fimDaPausaDentroDaJanelaMantemOHorario() {
        assertEquals(at(10, 15, 30), ReminderScheduler.firstInWindowFrom(at(10, 15, 30), 8, 22))
    }

    @Test
    fun fimDaPausaDepoisDaJanelaVaiParaAmanha() {
        assertEquals(at(11, 8, 0), ReminderScheduler.firstInWindowFrom(at(10, 22, 15), 8, 22))
    }

    @Test
    fun fimDaPausaAntesDaJanelaVaiParaOInicioDoMesmoDia() {
        assertEquals(at(10, 8, 0), ReminderScheduler.firstInWindowFrom(at(10, 7, 10), 8, 22))
    }

    @Test
    fun percentual() {
        assertEquals(0, Intake.percent(0, 2000))
        assertEquals(75, Intake.percent(1500, 2000))
        assertEquals(150, Intake.percent(3000, 2000))
        assertEquals(0, Intake.percent(500, 0))
    }

    @Test
    fun janelaDe24HorasNuncaAdiantaOAviso() {
        assertEquals(at(11, 0, 30), ReminderScheduler.nextTrigger(at(10, 23, 30), 60, 0, 0))
    }
}
