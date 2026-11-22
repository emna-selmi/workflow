package com.example.taskflow

import android.os.Bundle
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.taskflow.databinding.ActivityTaskListBinding

class TaskListActivity : BaseActivity() {
    private lateinit var b: ActivityTaskListBinding
    private val adapter = SimpleAdapter(emptyList<Task>(), R.layout.item_task) { v, t -> bindTask(v, t, ::openTask) }
    private var status: String? = null
    private var priority: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTaskListBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.list.layoutManager = LinearLayoutManager(this)
        b.list.adapter = adapter
        b.tvTitle.text = if (isAdmin) "Tâches" else "Mes tâches"

        // Tout le monde peut créer une tâche (l'admin choisit le membre, l'utilisateur la garde pour lui)
        b.btnNew.setOnClickListener { TaskForm.show(this, null) { load() } }

        // Filtre par statut
        b.chips.setOnCheckedStateChangeListener { _, ids ->
            status = when (ids.firstOrNull()) {
                R.id.chipTodo -> "todo"; R.id.chipDoing -> "doing"; R.id.chipDone -> "done"; else -> null
            }
            load()
        }
        // Filtre par priorité
        b.chipsPriority.setOnCheckedStateChangeListener { _, ids ->
            priority = when (ids.firstOrNull()) {
                R.id.chipPUrgent -> "urgent"; R.id.chipPHigh -> "high"
                R.id.chipPMedium -> "medium"; R.id.chipPLow -> "low"; else -> null
            }
            load()
        }
        nav(b.nav, R.id.nav_tasks)
    }

    override fun onResume() { super.onResume(); load() }

    private fun load() {
        val list = db.tasks(if (isAdmin) null else uid, status, priority = priority)
        adapter.submit(list)
        b.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }
}