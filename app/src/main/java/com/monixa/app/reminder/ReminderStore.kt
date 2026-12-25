package com.monixa.app.reminder

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Simple local store. v0.4 uses SharedPreferences JSON. Phase 8 moves this to Room. */
class ReminderStore(context: Context) {
    private val prefs = context.getSharedPreferences("monixa_reminders", Context.MODE_PRIVATE)

    fun add(r: Reminder) {
        val list = all().toMutableList()
        list.add(r)
        save(list)
    }

    fun all(): List<Reminder> {
        val raw = prefs.getString("list", "[]") ?: "[]"
        val out = mutableListOf<Reminder>()
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(Reminder(o.getLong("id"), o.getString("text"), o.getLong("time"), o.optBoolean("done", false)))
        }
        return out.sortedBy { it.timeMillis }
    }

    fun markDone(id: Long) {
        save(all().map { if (it.id == id) it.copy(done = true) else it })
    }

    fun delete(id: Long) {
        save(all().filter { it.id != id })
    }

    private fun save(list: List<Reminder>) {
        val arr = JSONArray()
        for (r in list) {
            arr.put(JSONObject().put("id", r.id).put("text", r.text).put("time", r.timeMillis).put("done", r.done))
        }
        prefs.edit().putString("list", arr.toString()).apply()
    }
}
