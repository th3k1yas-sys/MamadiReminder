package com.mamadi.reminder

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class Kind { NOTIFICATION, ALARM }
enum class Repeat { NONE, DAILY, WEEKLY }

data class Reminder(
    val id: Long,
    val title: String,
    val note: String,
    val time: Long,
    val kind: Kind,
    val repeat: Repeat,
    val enabled: Boolean = true
)

object Store {
    private const val PREFS = "reminders"
    private const val KEY = "items"

    @Synchronized
    fun all(ctx: Context): List<Reminder> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (e: Exception) { JSONArray() }
        val out = ArrayList<Reminder>()
        for (i in 0 until arr.length()) {
            try {
                val o = arr.getJSONObject(i)
                out.add(
                    Reminder(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        note = o.optString("note", ""),
                        time = o.getLong("time"),
                        kind = runCatching { Kind.valueOf(o.getString("kind")) }.getOrDefault(Kind.NOTIFICATION),
                        repeat = runCatching { Repeat.valueOf(o.getString("repeat")) }.getOrDefault(Repeat.NONE),
                        enabled = o.optBoolean("enabled", true)
                    )
                )
            } catch (e: Exception) { /* skip broken item */ }
        }
        return out.sortedBy { it.time }
    }

    @Synchronized
    private fun write(ctx: Context, list: List<Reminder>) {
        val arr = JSONArray()
        for (r in list) {
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("note", r.note)
                put("time", r.time)
                put("kind", r.kind.name)
                put("repeat", r.repeat.name)
                put("enabled", r.enabled)
            })
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).commit()
    }

    @Synchronized
    fun get(ctx: Context, id: Long): Reminder? = all(ctx).firstOrNull { it.id == id }

    @Synchronized
    fun upsert(ctx: Context, r: Reminder) {
        write(ctx, all(ctx).filter { it.id != r.id } + r)
    }

    @Synchronized
    fun delete(ctx: Context, id: Long) {
        write(ctx, all(ctx).filter { it.id != id })
    }
}
