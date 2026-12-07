package com.example.timeismoney

import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

// shortcut: tout dans des chaînes JSON, passer à Room si des milliers de lignes.
class Store(private val prefs: SharedPreferences) {
    val entries = mutableListOf<Entry>()
    val plans = mutableListOf<Plan>()
    val categories = mutableListOf<Category>()

    init {
        entries.addAll(read("entries") {
            Entry(
                it.getLong("cents"), it.getString("category"), it.getBoolean("income"), it.getLong("time"),
                it.optString("note"),
            )
        })
        plans.addAll(read("plans") {
            Plan(
                it.getLong("cents"), it.getString("category"), it.getBoolean("income"),
                LocalDate.parse(it.getString("start")), Repeat.valueOf(it.getString("repeat")), it.getInt("done"), it.optString("note"),
            )
        })
        val category = { o: JSONObject ->
            Category(
                o.getString("name"), o.getString("emoji"), o.getInt("color"), o.getBoolean("income"),
                o.optBoolean("deleted"),
            )
        }
        if (prefs.contains("allCategories")) {
            categories.addAll(read("allCategories", category))
        } else {
            // "categories" : ancien format, qui ne contenait que les catégories personnelles.
            categories.addAll(defaultCategories + read("categories", category))
        }
    }

    private fun <T> read(key: String, parse: (JSONObject) -> T): List<T> {
        val array = JSONArray(prefs.getString(key, "[]"))
        return List(array.length()) { parse(array.getJSONObject(it)) }
    }

    private fun <T> json(list: List<T>, write: (T) -> JSONObject) = JSONArray(list.map(write)).toString()

    /** Une seule écriture : une échéance ne peut pas être ajoutée sans que sa prévision avance. */
    fun save() = prefs.edit {
        putString("entries", json(entries) {
            JSONObject().put("cents", it.cents).put("category", it.category).put("income", it.income).put("time", it.time)
                .put("note", it.note)
        })
        putString("plans", json(plans) {
            JSONObject().put("cents", it.cents).put("category", it.category).put("income", it.income)
                .put("start", it.start.toString()).put("repeat", it.repeat.name).put("done", it.done).put("note", it.note)
        })
        putString("allCategories", json(categories) {
            JSONObject().put("name", it.name).put("emoji", it.emoji).put("color", it.color).put("income", it.income)
                .put("deleted", it.deleted)
        })
    }
}
