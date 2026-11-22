package com.example.taskflow

import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.taskflow.databinding.DialogNewTaskBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.time.LocalDate

/** Formulaire de création (task = null) et de modification d'une tâche. */
object TaskForm {
    fun show(a: BaseActivity, task: Task?, onSaved: () -> Unit) {
        val d = DialogNewTaskBinding.inflate(a.layoutInflater)
        val users = a.db.users()
        val cats = a.db.categories()
        val priorities = PRIORITY.keys.toList()
        val chooseMember = task == null && a.isAdmin   // l'admin choisit le membre à la création

        fun adapter(items: List<String>) = ArrayAdapter(a, android.R.layout.simple_spinner_dropdown_item, items)
        d.spUser.adapter = adapter(users.map { it.name })
        d.spPriority.adapter = adapter(PRIORITY.values.toList())
        d.spCategory.adapter = adapter(cats.map { it.name })
        val memberVisibility = if (chooseMember) View.VISIBLE else View.GONE
        d.tvUserLabel.visibility = memberVisibility
        d.spUser.visibility = memberVisibility

        if (task != null) {   // pré-remplissage en modification
            d.etTitle.setText(task.title)
            d.etDesc.setText(task.description)
            d.etDue.setText(task.dueDate)
            d.spPriority.setSelection(priorities.indexOf(task.priority))
            d.spCategory.setSelection(cats.indexOfFirst { it.id == task.categoryId }.coerceAtLeast(0))
        } else {
            d.etDue.setText(LocalDate.now().plusDays(7).toString())
        }

        val dialog = MaterialAlertDialogBuilder(a)
            .setTitle(if (task == null) "Nouvelle tâche" else "Modifier la tâche")
            .setView(d.root)
            .setPositiveButton(if (task == null) "Créer" else "Enregistrer", null)
            .setNegativeButton("Annuler", null)
            .create()

        dialog.setOnShowListener {
            // Le bouton est branché ici pour garder le formulaire ouvert quand une saisie est invalide
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val title = d.etTitle.text.toString().trim()
                val due = runCatching { LocalDate.parse(d.etDue.text.toString().trim()) }.getOrNull()
                val pastDate = due != null && due.isBefore(LocalDate.now()) && due.toString() != task?.dueDate

                d.etTitle.error = if (title.isEmpty()) "Le titre est obligatoire" else null
                d.etDue.error = when {
                    due == null -> "Date invalide (format AAAA-MM-JJ)"
                    pastDate -> "La date ne peut pas être passée"
                    else -> null
                }
                if (title.isEmpty() || due == null || pastDate) return@setOnClickListener

                val desc = d.etDesc.text.toString().trim()
                val priority = priorities[d.spPriority.selectedItemPosition]
                val categoryId = cats[d.spCategory.selectedItemPosition].id

                if (task == null) {
                    val assignedTo = if (chooseMember) users.getOrNull(d.spUser.selectedItemPosition)?.id else a.uid
                    if (assignedTo == null) {
                        Toast.makeText(a, "Créez d’abord un membre", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    a.db.addTask(title, desc, priority, due.toString(), assignedTo, categoryId)
                    if (assignedTo != a.uid) {   // pas de notification pour ses propres tâches
                        a.db.addNotif(assignedTo, "Nouvelle tâche assignée : $title")
                        // Démo locale : une vraie app enverrait la notification à l'appareil du membre (serveur / FCM)
                        Notifier.show(a, "Nouvelle tâche assignée", title)
                    }
                } else {
                    a.db.updateTaskInfo(task.id, title, desc, priority, due.toString(), categoryId)
                }
                dialog.dismiss()
                onSaved()
            }
        }
        dialog.show()
    }
}