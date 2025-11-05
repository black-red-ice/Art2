package com.example.art2

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "todo_prefs")

object DataStoreModule {
    fun provideTodoRepository(context: Context): TodoRepository {
        return TodoRepository(context.dataStore)
    }
}