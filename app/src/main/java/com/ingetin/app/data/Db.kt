package com.ingetin.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

/** Plain SQLite instead of Room: two small tables do not justify the extra code and APK size. */
class Db(context: Context) : SQLiteOpenHelper(context, "ingetin.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE reminder(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                amount INTEGER NOT NULL DEFAULT 0,
                due_day INTEGER NOT NULL,
                anchor_day INTEGER NOT NULL,
                repeat TEXT NOT NULL,
                offsets TEXT NOT NULL,
                notify_minute INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                done INTEGER NOT NULL DEFAULT 0,
                snooze_until INTEGER NOT NULL DEFAULT 0,
                auto_pay INTEGER NOT NULL DEFAULT 0)"""
        )
        db.execSQL(
            """CREATE TABLE payment(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                reminder_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                amount INTEGER NOT NULL,
                due_day INTEGER NOT NULL,
                paid_at INTEGER NOT NULL)"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("ALTER TABLE reminder ADD COLUMN auto_pay INTEGER NOT NULL DEFAULT 0")
    }

    fun reminders(): List<Reminder> =
        readableDatabase.rawQuery("SELECT * FROM reminder ORDER BY due_day, notify_minute, id", null)
            .use { c -> buildList { while (c.moveToNext()) add(c.toReminder()) } }

    fun reminder(id: Long): Reminder? =
        readableDatabase.rawQuery("SELECT * FROM reminder WHERE id = ?", arrayOf(id.toString()))
            .use { c -> if (c.moveToFirst()) c.toReminder() else null }

    fun upsert(r: Reminder): Long {
        val v = ContentValues().apply {
            put("title", r.title)
            put("category", r.category.name)
            put("amount", r.amount)
            put("due_day", r.dueDate.toEpochDay())
            put("anchor_day", r.anchorDay)
            put("repeat", r.repeat.name)
            put("offsets", r.offsets.joinToString(","))
            put("notify_minute", r.notifyMinute)
            put("note", r.note)
            put("done", if (r.done) 1 else 0)
            put("snooze_until", r.snoozeUntil)
            put("auto_pay", if (r.autoPay) 1 else 0)
        }
        return if (r.id == 0L) {
            writableDatabase.insert("reminder", null, v)
        } else {
            writableDatabase.update("reminder", v, "id = ?", arrayOf(r.id.toString()))
            r.id
        }
    }

    fun delete(id: Long) {
        writableDatabase.delete("reminder", "id = ?", arrayOf(id.toString()))
    }

    fun addPayment(r: Reminder, paidAt: Long) {
        writableDatabase.insert("payment", null, ContentValues().apply {
            put("reminder_id", r.id)
            put("title", r.title)
            put("category", r.category.name)
            put("amount", r.amount)
            put("due_day", r.dueDate.toEpochDay())
            put("paid_at", paidAt)
        })
    }

    fun allPayments(): List<Payment> =
        readableDatabase.rawQuery("SELECT * FROM payment ORDER BY paid_at DESC, id DESC", null)
            .use { c -> buildList { while (c.moveToNext()) add(c.toPayment()) } }

    fun deletePayment(id: Long) {
        writableDatabase.delete("payment", "id = ?", arrayOf(id.toString()))
    }

    fun payments(fromDay: LocalDate, toDay: LocalDate): List<Payment> =
        readableDatabase.rawQuery(
            "SELECT * FROM payment WHERE due_day BETWEEN ? AND ? ORDER BY paid_at DESC",
            arrayOf(fromDay.toEpochDay().toString(), toDay.toEpochDay().toString()),
        ).use { c ->
            buildList {
                while (c.moveToNext()) add(
                    Payment(
                        id = c.long("id"),
                        reminderId = c.long("reminder_id"),
                        title = c.str("title"),
                        category = Category.of(c.str("category")),
                        amount = c.long("amount"),
                        dueDate = LocalDate.ofEpochDay(c.long("due_day")),
                        paidAt = c.long("paid_at"),
                    )
                )
            }
        }

    private fun Cursor.toPayment() = Payment(
        id = long("id"),
        reminderId = long("reminder_id"),
        title = str("title"),
        category = Category.of(str("category")),
        amount = long("amount"),
        dueDate = LocalDate.ofEpochDay(long("due_day")),
        paidAt = long("paid_at"),
    )

    private fun Cursor.toReminder() = Reminder(
        id = long("id"),
        title = str("title"),
        category = Category.of(str("category")),
        amount = long("amount"),
        dueDate = LocalDate.ofEpochDay(long("due_day")),
        anchorDay = long("anchor_day").toInt(),
        repeat = Repeat.entries.firstOrNull { it.name == str("repeat") } ?: Repeat.NONE,
        offsets = str("offsets").split(',').mapNotNull { it.trim().toIntOrNull() },
        notifyMinute = long("notify_minute").toInt(),
        note = str("note"),
        done = long("done") == 1L,
        snoozeUntil = long("snooze_until"),
        autoPay = long("auto_pay") == 1L,
    )

    private fun Cursor.long(col: String) = getLong(getColumnIndexOrThrow(col))
    private fun Cursor.str(col: String) = getString(getColumnIndexOrThrow(col)) ?: ""
}
