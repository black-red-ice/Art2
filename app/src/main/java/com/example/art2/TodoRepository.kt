package com.example.art2

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TodoRepository(private val dataStore: DataStore<Preferences>) {

    companion object {
        private val TODO_LIST_KEY = stringPreferencesKey("todo_list")
        private val TIMER_MILLIS_KEY = longPreferencesKey("timer_millis")
        private val IS_RUNNING_KEY = booleanPreferencesKey("is_timer_running")
        private val TIMER_MODE_KEY = stringPreferencesKey("timer_mode")

        private const val TASK_SEPARATOR = "|||"
        private const val DONE_PREFIX = "DONE:"
    }

    suspend fun saveTodos(todos: List<TodoItem>) {
        val serialized = todos.joinToString(TASK_SEPARATOR) { task ->
            if (task.isDone) "$DONE_PREFIX${task.text}" else task.text
        }
        dataStore.edit { preferences ->
            preferences[TODO_LIST_KEY] = serialized
        }
    }

    fun getTodos(): Flow<List<TodoItem>> = dataStore.data.map { preferences ->
        val serialized = preferences[TODO_LIST_KEY] ?: ""
        if (serialized.isEmpty()) return@map emptyList()

        serialized.split(TASK_SEPARATOR).map { part ->
            if (part.startsWith(DONE_PREFIX)) {
                TodoItem(
                    text = part.substring(DONE_PREFIX.length),
                    isDone = true
                )
            } else {
                TodoItem(text = part, isDone = false)
            }
        }
    }

    suspend fun saveTimerState(timeLeft: Long, isRunning: Boolean, mode: String) {
        dataStore.edit { prefs ->
            prefs[TIMER_MILLIS_KEY] = timeLeft
            prefs[IS_RUNNING_KEY] = isRunning
            prefs[TIMER_MODE_KEY] = mode
        }
    }

    fun getTimerState(): Flow<TimerState> = dataStore.data.map { prefs ->
        val timeLeft = prefs[TIMER_MILLIS_KEY] ?: 25 * 60 * 1000L
        val isRunning = prefs[IS_RUNNING_KEY] ?: false
        val mode = prefs[TIMER_MODE_KEY] ?: "pomodoro"
        TimerState(timeLeft, isRunning, mode)
    }

    data class TimerState(
        val timeLeftInMillis: Long,
        val isTimerRunning: Boolean,
        val mode: String
    )
}