package com.example.art2

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class TodoAdapter(
    private val listener: OnTodoChangeListener,
    private val context: Context
) : RecyclerView.Adapter<TodoAdapter.TodoViewHolder>() {

    interface OnTodoChangeListener {
        fun onTodoListChanged()
    }

    private val todos = mutableListOf<TodoItem>()

    val currentList: List<TodoItem> get() = todos

    fun updateList(newList: MutableList<TodoItem>) {
        todos.clear()
        todos.addAll(newList)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TodoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_todo, parent, false)
        return TodoViewHolder(view)
    }

    override fun onBindViewHolder(holder: TodoViewHolder, position: Int) {
        holder.bind(todos[position], position)
    }

    override fun getItemCount() = todos.size

    fun addTask(text: String) {
        todos.add(TodoItem(text))
        notifyItemInserted(todos.size - 1)
        listener.onTodoListChanged()
    }

    fun removeTask(position: Int) {
        if (position in todos.indices) {
            todos.removeAt(position)
            notifyItemRemoved(position)
            listener.onTodoListChanged()
        }
    }

    fun restoreTask(position: Int, item: TodoItem) {
        todos.add(position, item)
        notifyItemInserted(position)
        listener.onTodoListChanged()
    }

    fun updateTask(position: Int, newText: String) {
        if (position in todos.indices && newText.trim().isNotEmpty()) {
            todos[position].text = newText.trim()
            notifyItemChanged(position)
            listener.onTodoListChanged()
        }
    }

    inner class TodoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val checkBox = itemView.findViewById<CheckBox>(R.id.cbDone)
        private val tvTask = itemView.findViewById<TextView>(R.id.tvTask)

        fun bind(item: TodoItem, position: Int) {
            tvTask.text = item.text
            checkBox.isChecked = item.isDone

            itemView.setOnLongClickListener {
                showEditDialog(position, item.text)
                true
            }

            checkBox.setOnCheckedChangeListener { _, isChecked ->
                item.isDone = isChecked
                listener.onTodoListChanged()
            }
        }

        private fun showEditDialog(position: Int, currentText: String) {
            val editText = android.widget.EditText(context).apply {
                setText(currentText)
                setHint(R.string.hint_task)
                setPadding(40, 40, 40, 40)
            }

            AlertDialog.Builder(context)
                .setTitle(R.string.edit_task)
                .setView(editText)
                .setPositiveButton(R.string.save) { _, _ ->
                    val newText = editText.text.toString().trim()
                    if (newText.isNotEmpty()) {
                        updateTask(position, newText)
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }
}