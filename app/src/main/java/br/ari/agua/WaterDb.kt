package br.ari.agua

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.Instant
import java.time.ZoneId

/**
 * Banco SQLite local, no armazenamento privado do app.
 * Cada registro é um copo; o histórico soma os copos por dia.
 */
class WaterDb private constructor(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    data class Entry(val id: Long, val dia: String, val ml: Int, val criadoEm: Long)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "dia TEXT NOT NULL, " +
                "ml INTEGER NOT NULL CHECK (ml > 0), " +
                "criado_em INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX idx_${TABLE}_dia ON $TABLE(dia)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun add(ml: Int, now: Long = System.currentTimeMillis()) {
        require(ml in 1..MAX_ML) { "Quantidade inválida: $ml" }
        val values = ContentValues().apply {
            put("dia", dayOf(now))
            put("ml", ml)
            put("criado_em", now)
        }
        writableDatabase.insertOrThrow(TABLE, null, values)
    }

    fun totalForDay(dia: String): Int =
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(ml), 0) FROM $TABLE WHERE dia = ?",
            arrayOf(dia)
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    fun totalToday(): Int = totalForDay(dayOf(System.currentTimeMillis()))

    /**
     * Lista (dia ISO, total em ml) do mais recente para o mais antigo, só dos
     * dias com registro. Sem [from] e [to], devolve todos os dias.
     */
    fun dailyTotals(from: String? = null, to: String? = null): List<Pair<String, Int>> {
        val (where, args) = if (from != null && to != null) {
            "WHERE dia BETWEEN ? AND ?" to arrayOf(from, to)
        } else {
            "" to null
        }
        return readableDatabase.rawQuery(
            "SELECT dia, SUM(ml) FROM $TABLE $where GROUP BY dia ORDER BY dia DESC",
            args
        ).use { c ->
            val out = ArrayList<Pair<String, Int>>()
            while (c.moveToNext()) out.add(c.getString(0) to c.getInt(1))
            out
        }
    }

    /** Meses com registro, no formato `AAAA-MM`, do mais recente para o mais antigo. */
    fun monthsWithData(): List<String> =
        readableDatabase.rawQuery(
            "SELECT DISTINCT substr(dia, 1, 7) FROM $TABLE ORDER BY 1 DESC",
            null
        ).use { c ->
            val out = ArrayList<String>()
            while (c.moveToNext()) out.add(c.getString(0))
            out
        }

    /** Registros de um dia, em ordem de horário. */
    fun entriesForDay(dia: String): List<Entry> =
        readableDatabase.rawQuery(
            "SELECT id, dia, ml, criado_em FROM $TABLE WHERE dia = ? ORDER BY criado_em, id",
            arrayOf(dia)
        ).use { c ->
            val out = ArrayList<Entry>()
            while (c.moveToNext()) out.add(Entry(c.getLong(0), c.getString(1), c.getInt(2), c.getLong(3)))
            out
        }

    fun lastEntry(): Entry? =
        readableDatabase.rawQuery(
            "SELECT id, dia, ml, criado_em FROM $TABLE ORDER BY id DESC LIMIT 1",
            null
        ).use { c ->
            if (c.moveToFirst()) Entry(c.getLong(0), c.getString(1), c.getInt(2), c.getLong(3)) else null
        }

    /** Todos os registros, do mais antigo para o mais novo. */
    fun allEntries(): List<Entry> =
        readableDatabase.rawQuery(
            "SELECT id, dia, ml, criado_em FROM $TABLE ORDER BY criado_em, id",
            null
        ).use { c ->
            val out = ArrayList<Entry>(c.count)
            while (c.moveToNext()) {
                out.add(Entry(c.getLong(0), c.getString(1), c.getInt(2), c.getLong(3)))
            }
            out
        }

    /** Totais por dia no intervalo [from, to] (datas ISO, inclusivas). Dias sem registro ficam de fora. */
    fun totalsBetween(from: String, to: String): Map<String, Int> =
        readableDatabase.rawQuery(
            "SELECT dia, SUM(ml) FROM $TABLE WHERE dia BETWEEN ? AND ? GROUP BY dia",
            arrayOf(from, to)
        ).use { c ->
            val out = HashMap<String, Int>()
            while (c.moveToNext()) out[c.getString(0)] = c.getInt(1)
            out
        }

    /**
     * Insere os registros importados em uma única transação e devolve quantos
     * entraram. Um registro com o mesmo `criado_em` e `ml` de um já existente é
     * considerado duplicado e ignorado, então importar o mesmo arquivo duas vezes
     * não duplica nada.
     */
    fun importEntries(rows: List<CsvImport.Row>): Int {
        val db = writableDatabase
        var inserted = 0
        db.beginTransaction()
        try {
            for (r in rows) {
                val exists = db.rawQuery(
                    "SELECT 1 FROM $TABLE WHERE criado_em = ? AND ml = ? LIMIT 1",
                    arrayOf(r.criadoEm.toString(), r.ml.toString())
                ).use { it.moveToFirst() }
                if (exists) continue
                val values = ContentValues().apply {
                    put("dia", r.dia)
                    put("ml", r.ml)
                    put("criado_em", r.criadoEm)
                }
                db.insertOrThrow(TABLE, null, values)
                inserted++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return inserted
    }

    fun delete(id: Long) {
        writableDatabase.delete(TABLE, "id = ?", arrayOf(id.toString()))
    }

    companion object {
        const val MAX_ML = 5000
        private const val DB_NAME = "agua.db"
        private const val DB_VERSION = 1
        private const val TABLE = "ingestao"

        fun dayOf(millis: Long): String =
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toString()

        @Volatile
        private var instance: WaterDb? = null

        fun get(context: Context): WaterDb =
            instance ?: synchronized(this) {
                instance ?: WaterDb(context.applicationContext).also { instance = it }
            }
    }
}
