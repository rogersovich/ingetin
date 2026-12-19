package com.ingetin.app.data

import androidx.annotation.DrawableRes
import com.ingetin.app.R
import java.time.LocalDate

enum class Repeat(val label: String) {
    NONE("Sekali"),
    DAILY("Harian"),
    WEEKLY("Mingguan"),
    MONTHLY("Bulanan"),
    YEARLY("Tahunan"),
}

/** [tint] is the glyph's main color; it is only used behind the glyph, never on text or buttons. */
enum class Category(val label: String, val template: String, @DrawableRes val icon: Int, val tint: Long) {
    LISTRIK("Listrik", "Listrik PLN", R.drawable.ic_cat_listrik, 0xFFF5A70B),
    WIFI("Wifi", "Wifi", R.drawable.ic_cat_wifi, 0xFF2F7BF6),
    AIR("Air", "Air PDAM", R.drawable.ic_cat_air, 0xFF1C9BD8),
    BPJS("BPJS", "BPJS Kesehatan", R.drawable.ic_cat_bpjs, 0xFF1FAF6E),
    PULSA("Pulsa", "Pulsa & paket data", R.drawable.ic_cat_pulsa, 0xFF7C5CE0),
    KOS("Kos", "Bayar kos", R.drawable.ic_cat_kos, 0xFFFF8A4C),
    CICILAN("Cicilan", "Cicilan", R.drawable.ic_cat_cicilan, 0xFFE8577A),
    LANGGANAN("Langganan", "Langganan", R.drawable.ic_cat_langganan, 0xFF12A3A3),
    LAINNYA("Lainnya", "", R.drawable.ic_cat_lainnya, 0xFF4B5368);

    companion object {
        fun of(name: String) = entries.firstOrNull { it.name == name } ?: LAINNYA
    }
}

data class Reminder(
    val id: Long = 0,
    val title: String,
    val category: Category,
    /** Rupiah, 0 when not set. */
    val amount: Long,
    val dueDate: LocalDate,
    /** Day of month the bill was first set to, so a 31st bill returns to the 31st after a short month. */
    val anchorDay: Int,
    val repeat: Repeat,
    /** Days before due date to notify, e.g. [3, 1, 0]. */
    val offsets: List<Int>,
    /** Minutes after midnight. */
    val notifyMinute: Int,
    val note: String = "",
    val done: Boolean = false,
    /** Epoch millis of a pending snooze, 0 when none. */
    val snoozeUntil: Long = 0,
    /** Paid by auto-debit: notify before the date, then mark paid automatically on the date. */
    val autoPay: Boolean = false,
)

data class Payment(
    val id: Long,
    val reminderId: Long,
    val title: String,
    val category: Category,
    val amount: Long,
    val dueDate: LocalDate,
    val paidAt: Long,
)
