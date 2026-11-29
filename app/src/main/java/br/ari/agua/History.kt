package br.ari.agua

import java.time.LocalDate
import java.time.YearMonth

/** Filtros e resumo da tela de histórico, sem dependência do Android. */
object History {

    /** Período escolhido no filtro. */
    sealed class Period {
        object Last7 : Period()
        object Last30 : Period()
        data class Month(val month: YearMonth) : Period()
        data class Range(val from: LocalDate, val to: LocalDate) : Period()
        object All : Period()
    }

    /**
     * Datas inicial e final (inclusivas) do período, ou nulo para "tudo". Um
     * intervalo com as datas invertidas é corrigido.
     */
    fun bounds(period: Period, today: LocalDate): Pair<LocalDate, LocalDate>? = when (period) {
        Period.Last7 -> today.minusDays(6) to today
        Period.Last30 -> today.minusDays(29) to today
        is Period.Month -> period.month.atDay(1) to period.month.atEndOfMonth()
        is Period.Range ->
            if (period.from <= period.to) period.from to period.to else period.to to period.from
        Period.All -> null
    }

    /**
     * Células do calendário de [month], semana começando no domingo (padrão
     * brasileiro). As posições antes do dia 1 são nulas; o tamanho é sempre
     * múltiplo de 7.
     */
    fun monthCells(month: YearMonth): List<LocalDate?> {
        val first = month.atDay(1)
        val leading = first.dayOfWeek.value % 7
        val cells = ArrayList<LocalDate?>()
        repeat(leading) { cells.add(null) }
        for (d in 1..month.lengthOfMonth()) cells.add(month.atDay(d))
        while (cells.size % 7 != 0) cells.add(null)
        return cells
    }

    /**
     * Intensidade da cor de um dia no calendário: 0 sem registro, 1 abaixo de
     * 50% da meta, 2 de 50% a 99%, 3 meta atingida.
     */
    fun level(ml: Int, goal: Int): Int = when {
        ml <= 0 -> 0
        goal <= 0 || ml >= goal -> 3
        ml * 2 >= goal -> 2
        else -> 1
    }

    /**
     * Resumo do período. A média considera só os dias com registro. "Dias na
     * meta" compara cada dia com a meta atual, porque o app não guarda metas
     * antigas.
     */
    data class Stats(val total: Int, val days: Int, val average: Int, val daysAtGoal: Int)

    fun summarize(rows: List<Pair<String, Int>>, goal: Int): Stats {
        val total = rows.sumOf { it.second }
        val days = rows.size
        return Stats(
            total = total,
            days = days,
            average = if (days == 0) 0 else total / days,
            daysAtGoal = rows.count { goal > 0 && it.second >= goal }
        )
    }
}
