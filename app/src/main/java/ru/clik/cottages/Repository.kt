package ru.clik.cottages

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Хранит каталог на телефоне (файл catalog.json) и обновляет его с сервера.
 * Все методы блокирующие: вызывать только из фонового потока (Dispatchers.IO).
 */
class Repository(context: Context) {

    class Snapshot(val houses: List<House>, val settings: AppSettings)

    private val appContext = context.applicationContext
    private val file = File(appContext.filesDir, "catalog.json")
    private val prefs = appContext.getSharedPreferences("cottages", Context.MODE_PRIVATE)

    private val store = LinkedHashMap<Int, JSONObject>()
    private var settingsJson: JSONObject? = null
    private var serverTime: Long = 0L

    /** Читает сохранённый каталог (если он есть) */
    @Synchronized
    fun loadCache(): Snapshot? {
        if (!file.exists()) return null
        return try {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val arr = root.optJSONArray("cards") ?: JSONArray()
            val loaded = LinkedHashMap<Int, JSONObject>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                loaded[o.getInt("id")] = o
            }
            store.clear()
            store.putAll(loaded)
            settingsJson = root.optJSONObject("settings")
            serverTime = root.optLong("server_time", 0L)
            snapshot()
        } catch (e: Exception) {
            file.delete()
            store.clear()
            settingsJson = null
            serverTime = 0L
            null
        }
    }

    /** Скачивает изменения (или весь каталог, если телефон ещё пуст), объединяет и сохраняет */
    @Synchronized
    fun fetch(): Snapshot {
        val since = if (store.isEmpty()) 0L else serverTime
        val address = BuildConfig.API_URL + (if (since > 0L) "?since=$since" else "")
        val conn = URL(address).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.setRequestProperty("Accept", "application/json")
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw IOException("HTTP $code")
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(body)
            val cards = root.getJSONArray("cards")
            val full = root.optBoolean("full", true)

            // сначала собираем результат во временную копию, чтобы при ошибке не испортить данные
            val next = if (full) LinkedHashMap<Int, JSONObject>() else LinkedHashMap(store)
            for (i in 0 until cards.length()) {
                val o = cards.getJSONObject(i)
                val id = o.getInt("id")
                if (o.optBoolean("active", true)) next[id] = o else next.remove(id)
            }
            val newSettings = root.optJSONObject("settings") ?: settingsJson
            val newTime = root.optLong("server_time", serverTime)

            store.clear()
            store.putAll(next)
            settingsJson = newSettings
            serverTime = newTime
            save()
            return snapshot()
        } finally {
            conn.disconnect()
        }
    }

    private fun snapshot(): Snapshot =
        Snapshot(store.values.map { parseHouse(it) }, parseSettings(settingsJson))

    private fun save() {
        val root = JSONObject()
        root.put("server_time", serverTime)
        root.put("settings", settingsJson ?: JSONObject())
        val arr = JSONArray()
        for (o in store.values) arr.put(o)
        root.put("cards", arr)
        val tmp = File(appContext.filesDir, "catalog.json.tmp")
        tmp.writeText(root.toString(), Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }

    /* ---- избранное ---- */

    fun loadFavorites(): Set<Int> =
        (prefs.getStringSet("favorites", emptySet()) ?: emptySet()).mapNotNull { it.toIntOrNull() }.toSet()

    fun saveFavorites(ids: Set<Int>) {
        prefs.edit().putStringSet("favorites", ids.map { it.toString() }.toSet()).apply()
    }
}
