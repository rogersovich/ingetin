package com.ingetin.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.ingetin.app.R
import com.ingetin.app.alarm.ReminderReceiver
import com.ingetin.app.data.Reminder
import com.ingetin.app.data.Repo
import com.ingetin.app.data.Schedule
import com.ingetin.app.ui.Fmt
import com.ingetin.app.ui.MainActivity

/**
 * One-row carousel. Widgets cannot scroll sideways, so the bills sit in a ViewFlipper and the
 * arrow steps to the next one with a slide. Classic RemoteViews: no Glance, no Compose runtime.
 */
class IngetinWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        Repo.init(context)
        Repo.refresh()
        ids.forEach { manager.updateAppWidget(it, build(context, it)) }
    }

    /** Resized by the user: switch between the compact and the large layout. */
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        Repo.init(context)
        manager.updateAppWidget(id, build(context, id))
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_NEXT) {
            Repo.init(context)
            next(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        private const val ACTION_NEXT = "com.ingetin.app.WIDGET_NEXT"
        private const val MAX_CARDS = 10

        private fun ids(context: Context) =
            AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, IngetinWidget::class.java))

        private fun bills() = Repo.reminders.value.take(MAX_CARDS)

        private fun prefs(context: Context) = context.getSharedPreferences("widget", Context.MODE_PRIVATE)

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            ids(context).forEach { manager.updateAppWidget(it, build(context, it)) }
        }

        private enum class Mode(val shell: Int, val card: Int) {
            /** 2-3 cells wide and 2+ cells tall: fills the square, big amount. */
            SQUARE(R.layout.widget_ingetin_square, R.layout.widget_card_square),
            /** 2-3 cells wide: stacked text, small glyph. */
            NARROW(R.layout.widget_ingetin_narrow, R.layout.widget_card_narrow),
            /** Wide but short: two lines. */
            COMPACT(R.layout.widget_ingetin, R.layout.widget_card),
            /** Wide with a full cell of height: bigger glyph and a date line. */
            LARGE(R.layout.widget_ingetin_large, R.layout.widget_card_large),
        }

        /** Portrait size in dp: launchers report min width and max height for portrait. */
        private fun mode(context: Context, id: Int): Mode {
            val o = AppWidgetManager.getInstance(context).getAppWidgetOptions(id)
            val width = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            val height = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
            return when {
                width in 1 until 240 && height >= 150 -> Mode.SQUARE
                width in 1 until 240 -> Mode.NARROW
                height >= 96 -> Mode.LARGE
                else -> Mode.COMPACT
            }
        }

        /** Steps the flipper only (partial update), so the slide animation plays. */
        private fun next(context: Context) {
            val list = bills()
            if (list.size < 2) return
            val index = (prefs(context).getInt("index", 0) + 1) % list.size
            prefs(context).edit().putInt("index", index).apply()
            val manager = AppWidgetManager.getInstance(context)
            ids(context).forEach { id ->
                val v = RemoteViews(context.packageName, mode(context, id).shell)
                v.setDisplayedChild(R.id.flipper, index)
                v.setTextViewText(R.id.counter, "${index + 1}/${list.size}")
                manager.partiallyUpdateAppWidget(id, v)
            }
        }

        private fun build(context: Context, id: Int): RemoteViews {
            val mode = mode(context, id)
            val v = RemoteViews(context.packageName, mode.shell)
            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            v.setOnClickPendingIntent(R.id.widget_root, open)

            val list = bills()
            v.removeAllViews(R.id.flipper)

            if (list.isEmpty()) {
                v.setViewVisibility(R.id.flipper, View.GONE)
                v.setViewVisibility(R.id.next, View.GONE)
                v.setViewVisibility(R.id.empty, View.VISIBLE)
                v.setTextViewText(R.id.empty, "Semua tagihan beres. Ketuk untuk menambah.")
                return v
            }

            v.setViewVisibility(R.id.flipper, View.VISIBLE)
            v.setViewVisibility(R.id.empty, View.GONE)
            list.forEach { r ->
                // The two nearest other bills (list is already sorted by due date), for the 2x2 layout.
                val after = list.filter { it.id != r.id }.take(2)
                v.addView(R.id.flipper, card(context, r, open, mode, after))
            }

            val index = prefs(context).getInt("index", 0).let { if (it >= list.size) 0 else it }
            prefs(context).edit().putInt("index", index).apply()
            v.setDisplayedChild(R.id.flipper, index)

            if (list.size > 1) {
                v.setViewVisibility(R.id.next, View.VISIBLE)
                v.setTextViewText(R.id.counter, "${index + 1}/${list.size}")
                v.setOnClickPendingIntent(
                    R.id.next,
                    PendingIntent.getBroadcast(
                        context, 1,
                        Intent(context, IngetinWidget::class.java).setAction(ACTION_NEXT),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
                v.setContentDescription(R.id.next, "Tagihan berikutnya")
            } else {
                v.setViewVisibility(R.id.next, View.GONE)
            }
            return v
        }

        private fun shortDays(days: Long) = when {
            days < 0 -> "telat"
            days == 0L -> "hari ini"
            days == 1L -> "besok"
            else -> "$days hari"
        }

        private fun card(context: Context, r: Reminder, open: PendingIntent, mode: Mode, after: List<Reminder> = emptyList()): RemoteViews {
            val c = RemoteViews(context.packageName, mode.card)
            c.setImageViewResource(R.id.icon, r.category.icon)
            c.setTextViewText(R.id.title, r.title)
            val days = Schedule.daysUntil(r)
            // Short line so the amount fits; auto-pay is shown by the "Otomatis" label instead.
            val whenText = Fmt.relative(days)
            c.setTextViewText(R.id.due, if (r.amount > 0) "$whenText · ${Fmt.rupiah(r.amount)}" else whenText)
            c.setTextColor(
                R.id.due,
                context.getColor(
                    when {
                        days < 0 -> R.color.glass_rose
                        days == 0L -> R.color.glass_mint
                        else -> R.color.glass_sub
                    }
                ),
            )
            c.setOnClickPendingIntent(R.id.card, open)
            if (mode == Mode.SQUARE) {
                c.setTextViewText(R.id.due, whenText)
                // One line per upcoming bill, short day count so the name keeps the room.
                listOf(
                    Triple(R.id.up1, R.id.up1_name, R.id.up1_days),
                    Triple(R.id.up2, R.id.up2_name, R.id.up2_days),
                ).forEachIndexed { n, (rowId, nameId, daysId) ->
                    val next = after.getOrNull(n)
                    c.setViewVisibility(rowId, if (next == null) View.GONE else View.VISIBLE)
                    if (next != null) {
                        c.setTextViewText(nameId, next.title)
                        c.setTextViewText(daysId, shortDays(Schedule.daysUntil(next)))
                    }
                }
                c.setViewVisibility(R.id.divider, if (after.isEmpty()) View.GONE else View.VISIBLE)
                c.setTextViewText(R.id.meta, if (r.amount > 0) Fmt.rupiah(r.amount) else Fmt.date(r.dueDate))
                c.setTextViewText(
                    R.id.date,
                    when {
                        r.autoPay -> "Bayar otomatis"
                        r.amount > 0 -> Fmt.date(r.dueDate)
                        else -> ""
                    },
                )
            } else if (mode == Mode.NARROW) {
                // Narrow: status on its own line, amount (and auto-pay) below it.
                c.setTextViewText(R.id.due, whenText)
                val amount = if (r.amount > 0) Fmt.rupiah(r.amount) else Fmt.date(r.dueDate)
                c.setTextViewText(R.id.meta, if (r.autoPay) "$amount · Auto" else amount)
            } else {
                c.setTextViewText(R.id.meta, if (r.autoPay) "Bayar otomatis · ${Fmt.date(r.dueDate)}" else Fmt.date(r.dueDate))
            }
            if (r.autoPay) {
                c.setViewVisibility(R.id.check, View.GONE)
            } else {
                c.setViewVisibility(R.id.check, View.VISIBLE)
                c.setOnClickPendingIntent(R.id.check, ReminderReceiver.broadcast(context, r.id, ReminderReceiver.ACTION_PAY, 3))
                c.setContentDescription(R.id.check, "Tandai ${r.title} lunas")
            }
            return c
        }
    }
}
