package com.example.art2

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.art2.databinding.ActivityMainBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity(), TodoAdapter.OnTodoChangeListener {
    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: TodoAdapter
    private lateinit var todoRepository: TodoRepository

    private var isTimerRunning = false
    private var timeLeftInMillis: Long = 25 * 60 * 1000L
    private var totalTimeInMillis: Long = timeLeftInMillis
    private var timer: CountDownTimer? = null
    private var currentMode = "pomodoro"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        todoRepository = DataStoreModule.provideTodoRepository(this)
        setupRecyclerView()
        setupSwipeToDelete()
        setupFab()
        setupTimer()
        setupTimerModes()
        loadTodos()
        loadTimerState()
    }

    private fun setupRecyclerView() {
        adapter = TodoAdapter(this, this)
        binding.rvTodo.layoutManager = LinearLayoutManager(this)
        binding.rvTodo.adapter = adapter
        // Убедимся, что анимация включена
        binding.rvTodo.itemAnimator = DefaultItemAnimator()
    }

    private fun setupSwipeToDelete() {
        val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            override fun onMove(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                if (position == RecyclerView.NO_POSITION) return

                val deletedItem = adapter.currentList[position]
                adapter.removeTask(position)

                Snackbar.make(binding.rvTodo, R.string.task_deleted, Snackbar.LENGTH_LONG)
                    .setAction(R.string.undo) {
                        adapter.restoreTask(position, deletedItem)
                    }
                    .show()
            }
        })
        itemTouchHelper.attachToRecyclerView(binding.rvTodo)
    }

    private fun loadTodos() {
        lifecycleScope.launch {
            todoRepository.getTodos().collect { todos ->
                adapter.updateList(todos.toMutableList())
                updateTaskProgress()
            }
        }
    }

    private fun saveTodos() {
        lifecycleScope.launch {
            todoRepository.saveTodos(adapter.currentList)
        }
    }

    private fun addSampleTaskIfEmpty() {
        if (adapter.itemCount == 0) {
            adapter.addTask("Изучить Pomodoro")
            adapter.addTask("Написать план на день")
            saveTodos()
        }
    }

    private fun setupTimer() {
        updateTimerDisplay()

        binding.btnStartPause.setOnClickListener {
            if (isTimerRunning) {
                pauseTimer()
            } else {
                startTimer()
            }
        }
    }

    private fun startTimer() {
        timer?.cancel()

        timer = object : CountDownTimer(timeLeftInMillis, 100) { // ← интервал 100 мс для плавности
            override fun onTick(millisUntilFinished: Long) {
                timeLeftInMillis = millisUntilFinished
                updateTimerDisplay()
            }

            override fun onFinish() {
                isTimerRunning = false
                timeLeftInMillis = 0
                updateTimerDisplay()
                binding.btnStartPause.setText(R.string.start)
                stopService(Intent(this@MainActivity, TimerService::class.java))
                Toast.makeText(this@MainActivity, getString(R.string.timer_finished), Toast.LENGTH_LONG).show()
            }
        }.start()

        isTimerRunning = true
        binding.btnStartPause.setText(R.string.pause)

        // Запуск уведомления
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(this, TimerService::class.java).apply {
                putExtra(TimerService.EXTRA_TIME_LEFT, timeLeftInMillis)
            }
            startForegroundService(intent)
        }

        saveTimerState()
    }

    private fun pauseTimer() {
        timer?.cancel()
        timer = null
        isTimerRunning = false
        binding.btnStartPause.setText(R.string.start)
        stopService(Intent(this, TimerService::class.java))
        saveTimerState()
    }

    private fun resetTimer() {
        pauseTimer()
        timeLeftInMillis = totalTimeInMillis
        updateTimerDisplay()
        saveTimerState()
    }

    private fun updateTimerDisplay() {
        val minutes = (timeLeftInMillis / 1000) / 60
        val seconds = (timeLeftInMillis / 1000) % 60
        binding.tvTimer.text = String.format("%02d:%02d", minutes, seconds)
    }

    private fun loadTimerState() {
        lifecycleScope.launch {
            todoRepository.getTimerState().collect { state ->
                timeLeftInMillis = state.timeLeftInMillis
                isTimerRunning = state.isTimerRunning
                currentMode = state.mode
                updateTimerDisplay()
                updateModeButtons()

                if (isTimerRunning) {
                    startTimer()
                }
            }
        }
    }

    private fun saveTimerState() {
        lifecycleScope.launch {
            todoRepository.saveTimerState(timeLeftInMillis, isTimerRunning, currentMode)
        }
    }

    override fun onTodoListChanged() {
        saveTodos()
        updateTaskProgress()
    }

    private fun updateTaskProgress() {
        val total = adapter.itemCount
        val completed = adapter.currentList.count { it.isDone }
        val text = if (total == 0) {
            getString(R.string.tasks)
        } else {
            getString(R.string.completed_tasks, completed, total)
        }
        binding.tvTasksHeader.text = text

        binding.tvEmpty.visibility = if (total == 0) android.view.View.VISIBLE else android.view.View.GONE
        binding.rvTodo.visibility = if (total == 0) android.view.View.GONE else android.view.View.VISIBLE
    }

    override fun onDestroy() {
        super.onDestroy()
        timer?.cancel()
        if (isTimerRunning) {
            stopService(Intent(this, TimerService::class.java))
        }
    }

    private fun setupFab() {
        binding.fabAdd.setOnClickListener {
            showAddTaskDialog()
        }
    }

    private fun showAddTaskDialog() {
        val editText = android.widget.EditText(this).apply {
            setHint(R.string.hint_task)
            setPadding(40, 40, 40, 40)
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.add_task)
            .setView(editText)
            .setPositiveButton(R.string.add) { _, _ ->
                val text = editText.text.toString().trim()
                if (text.isNotEmpty()) {
                    adapter.addTask(text)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun setupTimerModes() {
        binding.btnPomodoro.setOnClickListener { setTimerMode("pomodoro", 25 * 60 * 1000L) }
        binding.btnShortBreak.setOnClickListener { setTimerMode("short", 5 * 60 * 1000L) }
        binding.btnLongBreak.setOnClickListener { setTimerMode("long", 15 * 60 * 1000L) }
    }

    private fun setTimerMode(mode: String, duration: Long) {
        if (isTimerRunning) pauseTimer()
        currentMode = mode
        timeLeftInMillis = duration
        updateTimerDisplay()
        updateModeButtons()
        saveTimerState()
    }
    private fun updateModeButtons() {
        val selectedColor = ContextCompat.getColor(this, R.color.md_theme_primary)
        val unselectedColor = ContextCompat.getColor(this, R.color.md_theme_onSurfaceVariant)

        fun setButtonColor(button: com.google.android.material.button.MaterialButton, isActive: Boolean) {
            if (isActive) {
                button.strokeColor = android.content.res.ColorStateList.valueOf(selectedColor)
                button.setTextColor(selectedColor)
            } else {
                button.strokeColor = android.content.res.ColorStateList.valueOf(unselectedColor)
                button.setTextColor(unselectedColor)
            }
        }

        setButtonColor(binding.btnPomodoro, currentMode == "pomodoro")
        setButtonColor(binding.btnShortBreak, currentMode == "short")
        setButtonColor(binding.btnLongBreak, currentMode == "long")
    }
}