package com.taskbloom.app

import android.content.Context
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import org.json.JSONArray

class MainActivity : AppCompatActivity() {
    private lateinit var adapter: TaskAdapter
    private val tasks = mutableListOf<Task>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val recyclerView: RecyclerView = findViewById(R.id.tasksRecyclerView)
        val addButton: FloatingActionButton = findViewById(R.id.addTaskButton)

        adapter = TaskAdapter(
            onToggleDone = { task -> toggleTask(task.id) },
            onDelete = { task -> deleteTask(task.id) }
        )

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        tasks.addAll(loadTasks())
        refreshList()

        addButton.setOnClickListener { showAddTaskDialog() }
    }

    private fun showAddTaskDialog() {
        val input = EditText(this).apply {
            hint = getString(R.string.new_task_hint)
            inputType = InputType.TYPE_CLASS_TEXT
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.new_task_title)
            .setView(input)
            .setPositiveButton(R.string.save) { _, _ ->
                val title = input.text.toString().trim()
                if (title.isNotEmpty()) {
                    addTask(title)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun addTask(title: String) {
        tasks.add(Task(id = System.currentTimeMillis(), title = title))
        persistAndRefresh()
    }

    private fun toggleTask(id: Long) {
        val index = tasks.indexOfFirst { it.id == id }
        if (index != -1) {
            val current = tasks[index]
            tasks[index] = current.copy(isDone = !current.isDone)
            persistAndRefresh()
        }
    }

    private fun deleteTask(id: Long) {
        tasks.removeAll { it.id == id }
        persistAndRefresh()
    }

    private fun persistAndRefresh() {
        saveTasks(tasks)
        refreshList()
    }

    private fun refreshList() {
        adapter.submitList(tasks.sortedWith(compareBy<Task> { it.isDone }.thenBy { it.title.lowercase() }))
    }

    private fun saveTasks(updatedTasks: List<Task>) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val jsonArray = JSONArray()
        updatedTasks.forEach { task ->
            val obj = org.json.JSONObject().apply {
                put("id", task.id)
                put("title", task.title)
                put("isDone", task.isDone)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(TASKS_KEY, jsonArray.toString()).apply()
    }

    private fun loadTasks(): List<Task> {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(TASKS_KEY, null) ?: return emptyList()
        val jsonArray = JSONArray(raw)

        return buildList {
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                add(
                    Task(
                        id = obj.getLong("id"),
                        title = obj.getString("title"),
                        isDone = obj.optBoolean("isDone", false)
                    )
                )
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "taskbloom_prefs"
        private const val TASKS_KEY = "tasks"
    }
}
