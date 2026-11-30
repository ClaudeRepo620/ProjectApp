package com.projectapp

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Attribute(val id: Long, val key: String, val value: String)
data class TaskItem(val id: Long, val text: String, val done: Boolean)
data class Note(val id: Long, val text: String, val time: Long)

data class Project(
    val id: Long,
    val name: String = "",
    val description: String = "",
    val done: Boolean = false,
    val created: Long = System.currentTimeMillis(),
    val attributes: List<Attribute> = emptyList(),
    val tasks: List<TaskItem> = emptyList(),
    val notes: List<Note> = emptyList(),
) {
    val doneTasks: Int get() = tasks.count { it.done }
    val progress: Float get() = if (tasks.isEmpty()) 0f else doneTasks.toFloat() / tasks.size
}

/** Unique, increasing ids. */
object Ids {
    private var last = 0L

    @Synchronized
    fun next(): Long {
        val now = System.currentTimeMillis()
        last = if (now > last) now else last + 1
        return last
    }

    @Synchronized
    fun seen(id: Long) {
        if (id > last) last = id
    }
}

/** All projects, observable by Compose, saved to a private JSON file on every change. */
class Store private constructor(private val file: File) {

    val projects = mutableStateListOf<Project>()

    init {
        load()
    }

    fun find(id: Long): Project? = projects.firstOrNull { it.id == id }

    fun create(name: String): Project {
        val p = Project(id = Ids.next(), name = name)
        projects.add(0, p)
        save()
        return p
    }

    fun update(id: Long, change: (Project) -> Project) {
        val i = projects.indexOfFirst { it.id == id }
        if (i >= 0) {
            projects[i] = change(projects[i])
            save()
        }
    }

    fun delete(id: Long) {
        projects.removeAll { it.id == id }
        save()
    }

    // ---------- persistence ----------

    private fun load() {
        if (!file.exists()) return
        try {
            val arr = JSONArray(file.readText())
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { projects.add(fromJson(it)) }
            }
        } catch (_: Exception) {
            // Unreadable file: keep whatever loaded.
        }
    }

    private fun save() {
        try {
            val arr = JSONArray()
            projects.forEach { arr.put(toJson(it)) }
            val tmp = File(file.path + ".tmp")
            tmp.writeText(arr.toString())
            if (!tmp.renameTo(file)) {
                file.writeText(arr.toString())
                tmp.delete()
            }
        } catch (_: Exception) {
        }
    }

    private fun idOf(o: JSONObject): Long {
        val id = o.optLong("id", 0L)
        return if (id != 0L) id.also { Ids.seen(it) } else Ids.next()
    }

    private fun fromJson(o: JSONObject): Project {
        fun list(name: String): List<JSONObject> {
            val a = o.optJSONArray(name) ?: return emptyList()
            return (0 until a.length()).mapNotNull { a.optJSONObject(it) }
        }
        return Project(
            id = idOf(o),
            name = o.optString("name", ""),
            description = o.optString("description", ""),
            done = o.optBoolean("done", false),
            created = o.optLong("created", System.currentTimeMillis()),
            attributes = list("attributes").map { Attribute(idOf(it), it.optString("key"), it.optString("value")) },
            tasks = list("tasks").map { TaskItem(idOf(it), it.optString("text"), it.optBoolean("done")) },
            notes = list("notes").map { Note(idOf(it), it.optString("text"), it.optLong("time")) },
        )
    }

    private fun toJson(p: Project): JSONObject = JSONObject()
        .put("id", p.id)
        .put("name", p.name)
        .put("description", p.description)
        .put("done", p.done)
        .put("created", p.created)
        .put("attributes", JSONArray().apply {
            p.attributes.forEach { put(JSONObject().put("id", it.id).put("key", it.key).put("value", it.value)) }
        })
        .put("tasks", JSONArray().apply {
            p.tasks.forEach { put(JSONObject().put("id", it.id).put("text", it.text).put("done", it.done)) }
        })
        .put("notes", JSONArray().apply {
            p.notes.forEach { put(JSONObject().put("id", it.id).put("text", it.text).put("time", it.time)) }
        })

    companion object {
        @Volatile
        private var instance: Store? = null

        fun get(context: Context): Store = instance ?: synchronized(this) {
            instance ?: Store(File(context.applicationContext.filesDir, "projects.json")).also { instance = it }
        }
    }
}
