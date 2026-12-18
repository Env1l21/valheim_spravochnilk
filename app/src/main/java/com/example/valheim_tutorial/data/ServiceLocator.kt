package com.example.valheim_tutorial.data

import android.content.Context
import com.example.valheim_tutorial.data.local.AppDatabase
import com.example.valheim_tutorial.data.local.NoteDao
import com.example.valheim_tutorial.data.local.UserDao
import com.example.valheim_tutorial.data.local.WikiCacheDao
import com.example.valheim_tutorial.data.remote.WikiApi
import com.example.valheim_tutorial.data.repository.AuthRepository
import com.example.valheim_tutorial.data.repository.NotesRepository
import com.example.valheim_tutorial.data.repository.WikiRepository

/** Simple manual dependency injection: one place that builds the repositories. */
object ServiceLocator {
    fun authRepository(context: Context) = AuthRepository(UserDao(AppDatabase.get(context)))
    fun notesRepository(context: Context) = NotesRepository(NoteDao(AppDatabase.get(context)))
    fun wikiRepository(context: Context) = WikiRepository(WikiApi(), WikiCacheDao(AppDatabase.get(context)))
}
