package com.example.valheim_tutorial.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "favorites")

object FavoritesStore {
    private val FAVORITES_KEY = stringSetPreferencesKey("favorite_ids")

    fun favoritesFlow(context: Context): Flow<Set<String>> =
        context.dataStore.data.map { prefs -> prefs[FAVORITES_KEY] ?: emptySet() }

    suspend fun toggle(context: Context, id: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[FAVORITES_KEY]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(id)) current.remove(id)
            prefs[FAVORITES_KEY] = current
        }
    }
}
