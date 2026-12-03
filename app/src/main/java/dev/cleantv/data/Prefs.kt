package dev.cleantv.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SentFile(val name: String, val remotePath: String, val sentAt: Long)

class Prefs(context: Context) {

    private val store = context.getSharedPreferences("cleantv", Context.MODE_PRIVATE)

    var lastHost: String
        get() = store.getString("last_host", "").orEmpty()
        set(value) = store.edit().putString("last_host", value).apply()

    var lastPort: Int
        get() = store.getInt("last_port", 5555)
        set(value) = store.edit().putInt("last_port", value).apply()

    var lastPairingPort: Int
        get() = store.getInt("last_pair_port", 0)
        set(value) = store.edit().putInt("last_pair_port", value).apply()

    /** Stops the app from reaching for this TV on its own next time it opens. */
    fun forgetLastTv() {
        store.edit().remove("last_host").remove("last_port").remove("last_pair_port").apply()
    }

    /**
     * The launcher this app switched off to make room for TV Cleaner Home. Kept so that putting
     * the TV's own home screen back can turn it on again — a disabled launcher is invisible to
     * every query the TV answers.
     */
    var stockLauncherOff: String
        get() = store.getString("stock_launcher_off", "").orEmpty()
        set(value) = store.edit().putString("stock_launcher_off", value).apply()

    fun rememberSend(file: SentFile) {
        val current = recentSends().toMutableList()
        current.add(0, file)
        val trimmed = current.take(12)
        val array = JSONArray()
        trimmed.forEach { entry ->
            array.put(
                JSONObject()
                    .put("name", entry.name)
                    .put("path", entry.remotePath)
                    .put("at", entry.sentAt),
            )
        }
        store.edit().putString("recent_sends", array.toString()).apply()
    }

    fun recentSends(): List<SentFile> {
        val raw = store.getString("recent_sends", null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(
                        SentFile(
                            name = item.optString("name"),
                            remotePath = item.optString("path"),
                            sentAt = item.optLong("at"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
