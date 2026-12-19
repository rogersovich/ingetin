package com.ingetin.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.YearMonth

/** One line of a monthly expense sheet. */
data class Spend(
    val name: String,
    val qty: Double,
    val price: Long,
    val discount: Long,
    val amount: Long,
    val type: String,
    val date: LocalDate?,
)

data class FinanceMonth(
    val month: YearMonth,
    val sheet: String,
    val rows: List<Spend>,
    /** Monthly cap per type, as set in the sheet's "Max" block. */
    val limits: Map<String, Long>,
) {
    /** Same definition as the sheet's "Total Spends": everything except "Top up" (moving money, not spending it). */
    val total: Long = rows.filterNot { it.type.equals(TOP_UP, ignoreCase = true) }.sumOf { it.amount }

    companion object { const val TOP_UP = "Top up" }
}

data class FinanceState(
    val connected: Boolean = false,
    val months: List<FinanceMonth> = emptyList(),
    val syncedAt: Long = 0,
    val loading: Boolean = false,
    val error: String? = null,
)

/**
 * Read-only mirror of the user's Google Sheet, fetched from their own Apps Script web app
 * (sheets/Ingetin.gs) with a secret key. The last good response is cached so the screen
 * works offline.
 */
object FinanceRepo {
    private lateinit var app: Context
    private val prefs by lazy { app.getSharedPreferences("finance", Context.MODE_PRIVATE) }
    private val cache by lazy { File(app.filesDir, "finance.json") }

    private val _state = MutableStateFlow(FinanceState())
    val state: StateFlow<FinanceState> = _state

    fun init(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        val months = runCatching { if (cache.exists()) parse(cache.readText()) else emptyList() }.getOrDefault(emptyList())
        _state.value = FinanceState(
            connected = prefs.getString("url", null) != null,
            months = months,
            syncedAt = prefs.getLong("synced_at", 0),
        )
    }

    /** Validates by fetching once; only a working URL and key are saved. Returns an error message or null. */
    suspend fun connect(url: String, key: String): String? {
        val u = url.trim()
        val k = key.trim()
        if (!u.startsWith("https://script.google.com/") || !u.contains("/exec")) {
            return "URL harus berupa link Web App Apps Script yang berakhiran /exec"
        }
        if (k.isEmpty()) return "Kunci belum diisi"
        _state.value = _state.value.copy(loading = true, error = null)
        val result = fetch(u, k)
        return result.fold(
            onSuccess = { body ->
                prefs.edit().putString("url", u).putString("key", k).apply()
                store(body)
                null
            },
            onFailure = {
                _state.value = _state.value.copy(loading = false)
                message(it)
            },
        )
    }

    suspend fun refresh() {
        val url = prefs.getString("url", null) ?: return
        val key = prefs.getString("key", null) ?: return
        _state.value = _state.value.copy(loading = true, error = null)
        fetch(url, key).fold(
            onSuccess = { store(it) },
            onFailure = { _state.value = _state.value.copy(loading = false, error = message(it)) },
        )
    }

    fun disconnect() {
        prefs.edit().clear().apply()
        cache.delete()
        _state.value = FinanceState()
    }

    private fun store(body: String) {
        val months = parse(body)
        cache.writeText(body)
        val now = System.currentTimeMillis()
        prefs.edit().putLong("synced_at", now).apply()
        _state.value = FinanceState(connected = true, months = months, syncedAt = now)
    }

    private suspend fun fetch(url: String, key: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val full = url + (if ('?' in url) "&" else "?") + "key=" + URLEncoder.encode(key, "UTF-8")
            // Apps Script answers with a 302 to script.googleusercontent.com; same-protocol redirects are followed.
            val conn = URL(full).openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 30_000
            try {
                val code = conn.responseCode
                if (code != 200) throw FinanceError("Server menjawab $code")
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                if (!body.trimStart().startsWith("{")) {
                    throw FinanceError("Jawaban bukan data. Pastikan akses Web App diatur ke \"Anyone\"")
                }
                val obj = JSONObject(body)
                if (obj.has("error")) {
                    throw FinanceError(if (obj.getString("error") == "unauthorized") "Kunci salah" else obj.getString("error"))
                }
                parse(body) // fail here, not later, if the shape is wrong
                body
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun message(t: Throwable) = when (t) {
        is FinanceError -> t.message ?: "Gagal sinkron"
        is java.net.UnknownHostException -> "Tidak ada koneksi internet"
        is java.net.SocketTimeoutException -> "Koneksi terlalu lama, coba lagi"
        else -> "Gagal sinkron: ${t.javaClass.simpleName}"
    }

    private fun parse(body: String): List<FinanceMonth> {
        val arr = JSONObject(body).getJSONArray("months")
        val out = ArrayList<FinanceMonth>(arr.length())
        for (i in 0 until arr.length()) {
            val m = arr.getJSONObject(i)
            val ym = runCatching { YearMonth.parse(m.getString("ym")) }.getOrNull() ?: continue
            val rowsJson = m.getJSONArray("rows")
            val rows = (0 until rowsJson.length()).map { j ->
                val r = rowsJson.getJSONArray(j)
                Spend(
                    name = r.optString(0),
                    qty = r.optDouble(1, 1.0),
                    price = Math.round(r.optDouble(2, 0.0)),
                    discount = Math.round(r.optDouble(3, 0.0)),
                    amount = Math.round(r.optDouble(4, 0.0)),
                    type = r.optString(5).ifBlank { "Tanpa tipe" },
                    date = r.optString(6).takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                )
            }
            val limJson = m.optJSONArray("limits")
            val limits = buildMap {
                if (limJson != null) for (j in 0 until limJson.length()) {
                    val l = limJson.getJSONArray(j)
                    put(l.getString(0), l.getLong(1))
                }
            }
            out += FinanceMonth(ym, m.optString("sheet"), rows, limits)
        }
        // Two sheets for the same month (a copy, a typo) would double the bars: keep the larger one.
        return out.groupBy { it.month }.map { (_, list) -> list.maxBy { it.rows.size } }.sortedBy { it.month }
    }

    private class FinanceError(message: String) : Exception(message)
}
