package com.ingetin.app.data

import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.min

object Schedule {

    /** The reminder after it has been paid: next period for repeating bills, done for one-off ones. */
    fun advance(r: Reminder): Reminder = when (r.repeat) {
        Repeat.NONE -> r.copy(done = true, snoozeUntil = 0)
        Repeat.DAILY -> r.copy(dueDate = r.dueDate.plusDays(1), snoozeUntil = 0)
        Repeat.WEEKLY -> r.copy(dueDate = r.dueDate.plusWeeks(1), snoozeUntil = 0)
        Repeat.MONTHLY -> r.copy(dueDate = clamp(r.dueDate.plusMonths(1), r.anchorDay), snoozeUntil = 0)
        Repeat.YEARLY -> r.copy(dueDate = clamp(r.dueDate.plusYears(1), r.anchorDay), snoozeUntil = 0)
    }

    /** Keeps the anchor day, falling back to the last day of a shorter month. */
    fun clamp(d: LocalDate, anchorDay: Int): LocalDate = d.withDayOfMonth(min(anchorDay, d.lengthOfMonth()))

    /** Epoch millis of the reminder's notify time on [day] (default: its due date). */
    fun dueAt(r: Reminder, zone: ZoneId = ZoneId.systemDefault(), day: LocalDate = r.dueDate): Long =
        day.atStartOfDay(zone).plusMinutes(r.notifyMinute.toLong()).toInstant().toEpochMilli()

    fun daysUntil(r: Reminder, today: LocalDate = LocalDate.now()): Long = ChronoUnit.DAYS.between(today, r.dueDate)

    /**
     * Next notification time in epoch millis, strictly after [now], or null when nothing is left.
     * Order: pending snooze, then the configured "days before" times, then a daily nudge from the
     * due date onwards until the bill is marked paid.
     * Auto-pay bills also fire on the due date itself (to settle them) and are never nagged.
     */
    fun nextFire(r: Reminder, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): Long? {
        if (r.done) return null
        if (r.snoozeUntil > now) return r.snoozeUntil

        val times = r.offsets.map { dueAt(r, zone, r.dueDate.minusDays(it.toLong())) } +
            if (r.autoPay) listOf(dueAt(r, zone)) else emptyList()
        times.filter { it > now }.minOrNull()?.let { return it }
        if (r.autoPay) return now + 1_000 // past due and not settled yet: settle right away

        fun at(day: LocalDate) = dueAt(r, zone, day)

        val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        var day = maxOf(today, r.dueDate)
        if (at(day) <= now) day = day.plusDays(1)
        return at(day)
    }
}
