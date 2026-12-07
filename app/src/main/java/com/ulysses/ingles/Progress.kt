package com.ulysses.ingles

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Guarda o desempenho em cada frase e os dias de estudo. */
class Progress(context: Context) {
    class Stat(var best: Int = 0, var wins: Int = 0, var tries: Int = 0)

    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)
    private val stats = HashMap<String, Stat>()
    private val days = HashSet<String>()

    init {
        try {
            val o = JSONObject(prefs.getString("stats", "{}") ?: "{}")
            for (k in o.keys()) {
                val a = o.getJSONArray(k)
                stats[k] = Stat(a.getInt(0), a.getInt(1), a.getInt(2))
            }
            val d = JSONArray(prefs.getString("days", "[]") ?: "[]")
            for (i in 0 until d.length()) days.add(d.getString(i))
        } catch (_: Exception) {}
    }

    fun stat(id: String): Stat? = stats[id]
    fun mastered(id: String): Boolean = (stats[id]?.wins ?: 0) >= 2
    fun masteredCount(list: List<Phrase>): Int = list.count { mastered(it.id) }

    /** Frases já treinadas que ainda não estão boas, das piores para as melhores. */
    fun weak(): List<Phrase> = Content.all
        .filter { val s = stats[it.id]; s != null && !mastered(it.id) }
        .sortedBy { stats[it.id]?.best ?: 0 }

    fun practiced(): List<Phrase> = Content.all.filter { stats.containsKey(it.id) }

    fun record(id: String, score: Int) {
        val s = stats.getOrPut(id) { Stat() }
        s.tries++
        if (score > s.best) s.best = score
        if (score >= PASS) s.wins++
        days.add(LocalDate.now().toString())
        save()
    }

    fun streak(): Int {
        var day = LocalDate.now()
        if (!days.contains(day.toString())) day = day.minusDays(1)
        var n = 0
        while (days.contains(day.toString())) {
            n++
            day = day.minusDays(1)
        }
        return n
    }

    fun studiedToday(): Boolean = days.contains(LocalDate.now().toString())

    fun markToday() {
        if (days.add(LocalDate.now().toString())) save()
    }

    private fun save() {
        val o = JSONObject()
        for ((k, s) in stats) o.put(k, JSONArray().put(s.best).put(s.wins).put(s.tries))
        prefs.edit()
            .putString("stats", o.toString())
            .putString("days", JSONArray(days.toList()).toString())
            .apply()
    }

    companion object {
        const val PASS = 80
    }
}
