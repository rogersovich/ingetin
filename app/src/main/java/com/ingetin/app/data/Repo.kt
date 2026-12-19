package com.ingetin.app.data

import android.app.NotificationManager
import android.content.Context
import com.ingetin.app.alarm.AlarmScheduler
import com.ingetin.app.alarm.Notifier
import com.ingetin.app.widget.IngetinWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

data class MonthStats(val dueCount: Int, val paidCount: Int, val unpaidAmount: Long, val paidAmount: Long)

/**
 * Single source of truth. Every write goes through here so alarms and the widget never drift
 * from the database. The data set is tiny, so reads and writes run synchronously.
 */
object Repo {
    private lateinit var app: Context
    private lateinit var db: Db

    private val _reminders = MutableStateFlow<List<Reminder>>(emptyList())
    val reminders: StateFlow<List<Reminder>> = _reminders

    private val _history = MutableStateFlow<List<Payment>>(emptyList())
    /** Every payment, newest first. */
    val history: StateFlow<List<Payment>> = _history

    private val _stats = MutableStateFlow(MonthStats(0, 0, 0, 0))
    val stats: StateFlow<MonthStats> = _stats

    fun init(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        db = Db(app)
        refresh()
    }

    fun refresh() {
        settleAutoPay()
        val all = db.reminders()
        _reminders.value = all.filterNot { it.done }
        _history.value = db.allPayments()

        val today = LocalDate.now()
        val first = today.withDayOfMonth(1)
        val last = today.withDayOfMonth(today.lengthOfMonth())
        val paid = db.payments(first, last)
        val open = _reminders.value.filter { it.dueDate <= last }
        _stats.value = MonthStats(
            dueCount = open.count { it.dueDate >= first } + paid.size,
            paidCount = paid.size,
            unpaidAmount = open.sumOf { it.amount },
            paidAmount = paid.sumOf { it.amount },
        )
    }

    fun get(id: Long): Reminder? = db.reminder(id)

    fun save(r: Reminder): Long {
        val id = db.upsert(r)
        changed(id)
        return id
    }

    fun delete(id: Long) {
        AlarmScheduler.cancel(app, id)
        cancelNotification(id)
        db.delete(id)
        changed(null)
    }

    fun markPaid(id: Long) {
        val r = db.reminder(id) ?: return
        if (r.done) return
        db.addPayment(r, System.currentTimeMillis())
        db.upsert(Schedule.advance(r))
        cancelNotification(id)
        changed(id)
    }

    /**
     * Undo a "paid" tapped by mistake: removes the payment and puts the bill back on the date it
     * was paid for. Only offered for the latest payment of a bill that is not auto-pay
     * (an auto-pay bill past its date would settle again right away).
     */
    fun canUndo(p: Payment): Boolean {
        val r = db.reminder(p.reminderId) ?: return false
        if (r.autoPay) return false
        return _history.value.firstOrNull { it.reminderId == p.reminderId }?.id == p.id
    }

    fun undoPayment(p: Payment) {
        if (!canUndo(p)) return
        val r = db.reminder(p.reminderId) ?: return
        db.deletePayment(p.id)
        db.upsert(r.copy(dueDate = p.dueDate, done = false, snoozeUntil = 0))
        changed(r.id)
    }

    fun snooze(id: Long, minutes: Int) {
        val r = db.reminder(id) ?: return
        db.upsert(r.copy(snoozeUntil = System.currentTimeMillis() + minutes * 60_000L))
        cancelNotification(id)
        changed(id)
    }

    fun clearSnooze(id: Long) {
        val r = db.reminder(id) ?: return
        if (r.snoozeUntil != 0L) db.upsert(r.copy(snoozeUntil = 0))
    }

    /**
     * Marks auto-pay bills paid once their due time has passed, catching up on periods missed
     * while the phone was off. Each settled period gets a payment record and one notice.
     */
    private fun settleAutoPay() {
        val now = System.currentTimeMillis()
        db.reminders().filter { it.autoPay && !it.done && now >= Schedule.dueAt(it) }.forEach { start ->
            var r = start
            var guard = 0
            while (!r.done && now >= Schedule.dueAt(r) && guard++ < 400) {
                db.addPayment(r, now)
                Notifier.autoPaid(app, r)
                r = Schedule.advance(r)
                db.upsert(r)
            }
            AlarmScheduler.schedule(app, r)
        }
    }

    fun rescheduleAll() {
        db.reminders().forEach { AlarmScheduler.schedule(app, it) }
        refresh()
        IngetinWidget.updateAll(app)
    }

    private fun changed(id: Long?) {
        id?.let { db.reminder(it) }?.let { AlarmScheduler.schedule(app, it) }
        refresh()
        IngetinWidget.updateAll(app)
    }

    private fun cancelNotification(id: Long) {
        app.getSystemService(NotificationManager::class.java).cancel(id.toInt())
    }
}
