package com.example.valheim_tutorial.data.repository

import com.example.valheim_tutorial.data.local.NoteDao
import com.example.valheim_tutorial.data.local.UserDao
import com.example.valheim_tutorial.data.local.WikiCacheDao
import com.example.valheim_tutorial.data.model.Note
import com.example.valheim_tutorial.data.model.User
import com.example.valheim_tutorial.data.model.WikiChange
import com.example.valheim_tutorial.data.remote.WikiApi
import com.example.valheim_tutorial.domain.PasswordHasher
import com.example.valheim_tutorial.domain.Validators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Outcome of an auth action: the signed-in user or a message for the form. */
sealed class AuthResult {
    data class Success(val user: User) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

/** Registration, login and password recovery on top of the local users table. */
class AuthRepository(private val users: UserDao) {

    suspend fun register(login: String, password: String, repeat: String, recoveryWord: String): AuthResult =
        withContext(Dispatchers.IO) {
            listOf(
                Validators.login(login), Validators.password(password),
                Validators.passwordsMatch(password, repeat), Validators.recoveryWord(recoveryWord)
            ).firstOrNull { !it.isValid }?.let { return@withContext AuthResult.Error(it.error!!) }

            if (users.findByLogin(login) != null) return@withContext AuthResult.Error("Такой логин уже занят")
            val pSalt = PasswordHasher.newSalt()
            val rSalt = PasswordHasher.newSalt()
            val user = User(
                login = login,
                passwordHash = PasswordHasher.hash(password, pSalt), passwordSalt = pSalt,
                recoveryHash = PasswordHasher.hash(normalizeWord(recoveryWord), rSalt), recoverySalt = rSalt
            )
            val id = users.insert(user)
            if (id <= 0) AuthResult.Error("Не удалось создать аккаунт") else AuthResult.Success(user.copy(id = id))
        }

    suspend fun login(login: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        if (login.isBlank() || password.isBlank()) return@withContext AuthResult.Error("Введите логин и пароль")
        val user = users.findByLogin(login.trim())
        if (user == null || !PasswordHasher.verify(password, user.passwordSalt, user.passwordHash)) {
            AuthResult.Error("Неверный логин или пароль")
        } else AuthResult.Success(user)
    }

    /** "Forgot password": the recovery word chosen at sign-up allows setting a new password. */
    suspend fun resetPassword(login: String, recoveryWord: String, newPassword: String, repeat: String): AuthResult =
        withContext(Dispatchers.IO) {
            listOf(Validators.password(newPassword), Validators.passwordsMatch(newPassword, repeat))
                .firstOrNull { !it.isValid }?.let { return@withContext AuthResult.Error(it.error!!) }
            val user = users.findByLogin(login.trim())
            if (user == null || !PasswordHasher.verify(normalizeWord(recoveryWord), user.recoverySalt, user.recoveryHash)) {
                return@withContext AuthResult.Error("Логин или кодовое слово не подходят")
            }
            val salt = PasswordHasher.newSalt()
            users.updatePassword(user.id, PasswordHasher.hash(newPassword, salt), salt)
            AuthResult.Success(user)
        }

    private fun normalizeWord(word: String) = word.trim().lowercase()
}

/** CRUD for notes of the signed-in user. */
class NotesRepository(private val notes: NoteDao) {
    suspend fun list(userId: Long): List<Note> = withContext(Dispatchers.IO) { notes.getForUser(userId) }
    suspend fun get(id: Long): Note? = withContext(Dispatchers.IO) { notes.getById(id) }

    /** Inserts a new note or updates an existing one; returns the note id. */
    suspend fun save(note: Note): Long = withContext(Dispatchers.IO) {
        val stamped = note.copy(updatedAt = System.currentTimeMillis())
        if (note.id == 0L) notes.insert(stamped) else { notes.update(stamped); note.id }
    }

    suspend fun delete(id: Long): Boolean = withContext(Dispatchers.IO) { notes.delete(id) }
    suspend fun futureReminders(now: Long): List<Note> = withContext(Dispatchers.IO) { notes.getWithFutureReminders(now) }
}

/** Wiki feed: network first, falls back to the SQLite cache when offline. */
class WikiRepository(private val api: WikiApi, private val cache: WikiCacheDao) {

    data class Result(val changes: List<WikiChange>, val fromCache: Boolean, val fetchedAt: Long?)

    suspend fun load(forceRefresh: Boolean): Result = withContext(Dispatchers.IO) {
        val cached = cache.getAll()
        if (!forceRefresh && cached.isNotEmpty()) {
            return@withContext Result(cached, fromCache = true, fetchedAt = cache.lastFetchedAt())
        }
        try {
            val fresh = api.recentChanges()
            val now = System.currentTimeMillis()
            cache.replaceAll(fresh, now)
            Result(fresh, fromCache = false, fetchedAt = now)
        } catch (e: Exception) {
            if (cached.isEmpty()) throw e
            Result(cached, fromCache = true, fetchedAt = cache.lastFetchedAt())
        }
    }
}
