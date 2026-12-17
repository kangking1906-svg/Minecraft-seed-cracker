package io.seedprobe

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Scan history persisted as one JSON array in app-private storage. */
class Store(ctx: Context) {
    private val file = File(ctx.filesDir, "history.json")
    val tokenPath: String = File(ctx.filesDir, "xbox_token.json").absolutePath

    fun load(): List<JSONObject> = try {
        val a = JSONArray(file.readText()); (0 until a.length()).map { a.getJSONObject(it) }
    } catch (_: Exception) { emptyList() }

    fun add(o: JSONObject): List<JSONObject> {
        val all = load() + o
        file.writeText(JSONArray(all).toString(2)); return all
    }

    fun clear() { file.delete() }
    fun exportText(): String = if (file.exists()) file.readText() else "[]"
}
