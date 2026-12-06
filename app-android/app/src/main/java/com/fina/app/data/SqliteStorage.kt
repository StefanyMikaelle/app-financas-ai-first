package com.fina.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.fina.app.domain.Category
import com.fina.app.domain.Goal
import com.fina.app.domain.Installment
import com.fina.app.domain.Money
import com.fina.app.domain.Transaction
import com.fina.app.domain.TransactionType
import java.time.LocalDate
import java.util.UUID

/** Banco SQLite no próprio celular (arquivo fina.db), com as mesmas tabelas da API v1. Valores em centavos. */
class SqliteStorage(context: Context) : SQLiteOpenHelper(context, "fina.db", null, 1), FinaStorage {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE transactions (
                id TEXT PRIMARY KEY, type TEXT NOT NULL, amount_cents INTEGER NOT NULL, date TEXT NOT NULL,
                description TEXT NOT NULL, category TEXT NOT NULL,
                installment_number INTEGER, installment_total INTEGER, installment_group TEXT)""",
        )
        db.execSQL("CREATE INDEX idx_transactions_date ON transactions(date)")
        db.execSQL(
            """CREATE TABLE goals (
                id TEXT PRIMARY KEY, name TEXT NOT NULL, target_cents INTEGER NOT NULL,
                saved_cents INTEGER NOT NULL, deadline TEXT NOT NULL)""",
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    // Datas em ISO (AAAA-MM-DD) comparam certo como texto.
    override fun findBetween(start: LocalDate, end: LocalDate): List<Transaction> =
        readableDatabase.query("transactions", null, "date BETWEEN ? AND ?", arrayOf(start.toString(), end.toString()), null, null, null)
            .use { c -> c.map(::toTransaction) }

    override fun findTransaction(id: UUID): Transaction? =
        readableDatabase.query("transactions", null, "id = ?", arrayOf(id.toString()), null, null, null)
            .use { c -> c.map(::toTransaction).firstOrNull() }

    override fun saveAll(transactions: List<Transaction>): List<Transaction> {
        val db = writableDatabase
        db.beginTransaction()
        try {
            transactions.forEach { t ->
                db.insertOrThrow("transactions", null, values(t))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return transactions
    }

    override fun updateTransaction(transaction: Transaction): Transaction {
        writableDatabase.update("transactions", values(transaction), "id = ?", arrayOf(transaction.id.toString()))
        return transaction
    }

    override fun deleteTransaction(id: UUID) {
        writableDatabase.delete("transactions", "id = ?", arrayOf(id.toString()))
    }

    override fun deleteInstallmentGroup(groupId: UUID) {
        writableDatabase.delete("transactions", "installment_group = ?", arrayOf(groupId.toString()))
    }

    override fun findGoals(): List<Goal> =
        readableDatabase.query("goals", null, null, null, null, null, null).use { c -> c.map(::toGoal) }

    override fun findGoal(id: UUID): Goal? =
        readableDatabase.query("goals", null, "id = ?", arrayOf(id.toString()), null, null, null).use { c -> c.map(::toGoal).firstOrNull() }

    override fun saveGoal(goal: Goal): Goal {
        writableDatabase.insertWithOnConflict("goals", null, ContentValues().apply {
            put("id", goal.id.toString()); put("name", goal.name); put("target_cents", goal.target.cents)
            put("saved_cents", goal.saved.cents); put("deadline", goal.deadline.toString())
        }, SQLiteDatabase.CONFLICT_REPLACE)
        return goal
    }

    override fun deleteGoal(id: UUID) {
        writableDatabase.delete("goals", "id = ?", arrayOf(id.toString()))
    }

    private fun values(t: Transaction) = ContentValues().apply {
        put("id", t.id.toString()); put("type", t.type.name); put("amount_cents", t.amount.cents)
        put("date", t.date.toString()); put("description", t.description); put("category", t.category.name)
        put("installment_number", t.installment?.number); put("installment_total", t.installment?.total)
        put("installment_group", t.installment?.groupId?.toString())
    }

    private fun <T> Cursor.map(block: (Cursor) -> T): List<T> = buildList { while (moveToNext()) add(block(this@map)) }
    private fun Cursor.str(col: String) = getString(getColumnIndexOrThrow(col))
    private fun Cursor.long(col: String) = getLong(getColumnIndexOrThrow(col))

    private fun toTransaction(c: Cursor) = Transaction(
        id = UUID.fromString(c.str("id")),
        type = TransactionType.valueOf(c.str("type")),
        amount = Money(c.long("amount_cents")),
        date = LocalDate.parse(c.str("date")),
        description = c.str("description"),
        category = Category.valueOf(c.str("category")),
        installment = c.str("installment_group")?.let {
            Installment(c.long("installment_number").toInt(), c.long("installment_total").toInt(), UUID.fromString(it))
        },
    )

    private fun toGoal(c: Cursor) = Goal(
        id = UUID.fromString(c.str("id")),
        name = c.str("name"),
        target = Money(c.long("target_cents")),
        saved = Money(c.long("saved_cents")),
        deadline = LocalDate.parse(c.str("deadline")),
    )
}
