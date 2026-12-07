package com.ulysses.ingles

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Palavras para aprender, palavras já conhecidas e histórias lidas. */
class Vocab(context: Context) {
    private val prefs = context.getSharedPreferences("vocab", Context.MODE_PRIVATE)
    val words = LinkedHashMap<String, String>()
    private val known = HashSet<String>()
    private val finished = HashSet<String>()

    init {
        try {
            val o = JSONObject(prefs.getString("words", "{}") ?: "{}")
            for (k in o.keys()) words[k] = o.getString(k)
            val k = JSONArray(prefs.getString("known", "[]") ?: "[]")
            for (i in 0 until k.length()) known.add(k.getString(i))
            val f = JSONArray(prefs.getString("finished", "[]") ?: "[]")
            for (i in 0 until f.length()) finished.add(f.getString(i))
        } catch (_: Exception) {}
    }

    fun isLearning(word: String) = words.containsKey(word)
    fun isFinished(storyId: String) = finished.contains(storyId)

    fun add(word: String, translation: String) {
        words[word] = translation
        known.remove(word)
        save()
    }

    fun remove(word: String) {
        words.remove(word)
        save()
    }

    fun markKnown(word: String) {
        words.remove(word)
        known.add(word)
        save()
    }

    fun finish(storyId: String) {
        finished.add(storyId)
        save()
    }

    fun knownCount() = known.size

    private fun save() {
        val o = JSONObject()
        for ((k, v) in words) o.put(k, v)
        prefs.edit()
            .putString("words", o.toString())
            .putString("known", JSONArray(known.toList()).toString())
            .putString("finished", JSONArray(finished.toList()).toString())
            .apply()
    }
}
