package com.example.valheim_tutorial

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.valheim_tutorial.data.local.AppDatabase
import com.example.valheim_tutorial.data.local.NoteDao
import com.example.valheim_tutorial.data.local.UserDao
import com.example.valheim_tutorial.data.local.WikiCacheDao
import com.example.valheim_tutorial.data.model.Note
import com.example.valheim_tutorial.data.model.WikiChange
import com.example.valheim_tutorial.data.remote.WikiApi
import com.example.valheim_tutorial.data.repository.AuthRepository
import com.example.valheim_tutorial.data.repository.AuthResult
import com.example.valheim_tutorial.data.repository.NotesRepository
import com.example.valheim_tutorial.data.repository.WikiRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Integration tests: repositories + DAOs + a real SQLite database (in memory) on the device.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private lateinit var db: AppDatabase
    private lateinit var auth: AuthRepository
    private lateinit var notes: NotesRepository

    @Before
    fun setUp() {
        db = AppDatabase(InstrumentationRegistry.getInstrumentation().targetContext, name = null)
        auth = AuthRepository(UserDao(db))
        notes = NotesRepository(NoteDao(db))
    }

    @After
    fun tearDown() = db.close()

    private fun registerUser(login: String = "ragnar"): Long = runBlocking {
        (auth.register(login, "odin123", "odin123", "Мьёльнир") as AuthResult.Success).user.id
    }

    @Test
    fun register_thenLogin() = runBlocking {
        registerUser()
        assertTrue(auth.login("ragnar", "odin123") is AuthResult.Success)
        assertTrue(auth.login("RAGNAR", "odin123") is AuthResult.Success) // login is case-insensitive
        assertTrue(auth.login("ragnar", "wrong1") is AuthResult.Error)
    }

    @Test
    fun register_duplicateLoginRejected() = runBlocking {
        registerUser()
        val r = auth.register("ragnar", "thor777", "thor777", "word")
        assertTrue(r is AuthResult.Error)
    }

    @Test
    fun register_validationErrorsReachTheForm() = runBlocking {
        val r = auth.register("ragnar", "odin123", "odin124", "word")
        assertEquals("Пароли не совпадают", (r as AuthResult.Error).message)
    }

    @Test
    fun forgotPassword_needsRightRecoveryWord() = runBlocking {
        registerUser()
        assertTrue(auth.resetPassword("ragnar", "неверно", "newpass1", "newpass1") is AuthResult.Error)
        // recovery word is checked ignoring case and spaces
        assertTrue(auth.resetPassword("ragnar", "  мьёльнир ", "newpass1", "newpass1") is AuthResult.Success)
        assertTrue(auth.login("ragnar", "newpass1") is AuthResult.Success)
        assertTrue(auth.login("ragnar", "odin123") is AuthResult.Error)
    }

    @Test
    fun notes_crud() = runBlocking {
        val userId = registerUser()
        // create
        val id = notes.save(Note(userId = userId, title = "Медь", body = "Чёрный лес", entryId = "item_copper_ore"))
        assertTrue(id > 0)
        // read
        val saved = notes.get(id)!!
        assertEquals("Медь", saved.title)
        assertEquals("item_copper_ore", saved.entryId)
        // update
        notes.save(saved.copy(title = "Медь и олово", remindAt = 9_999_999_999_999))
        assertEquals("Медь и олово", notes.get(id)!!.title)
        assertEquals(1, notes.futureReminders(System.currentTimeMillis()).size)
        // delete
        assertTrue(notes.delete(id))
        assertNull(notes.get(id))
    }

    @Test
    fun notes_areSeparatedByUser() = runBlocking {
        val a = registerUser("ragnar")
        val b = registerUser("lagertha")
        notes.save(Note(userId = a, title = "A1"))
        notes.save(Note(userId = a, title = "A2"))
        notes.save(Note(userId = b, title = "B1"))
        assertEquals(2, notes.list(a).size)
        assertEquals(listOf("B1"), notes.list(b).map { it.title })
    }

    @Test
    fun wikiRepository_fallsBackToCacheWhenOffline() = runBlocking {
        val cache = WikiCacheDao(db)
        cache.replaceAll(listOf(WikiChange(1, "Кабан", "2026-12-13T08:26:02Z", "Bear", "")), 123L)
        // an address that cannot be reached simulates "no network"
        val offline = WikiRepository(WikiApi("http://127.0.0.1:9/api.php"), cache)
        val r = offline.load(forceRefresh = true)
        assertTrue(r.fromCache)
        assertEquals(listOf("Кабан"), r.changes.map { it.title })
        assertEquals(123L, r.fetchedAt)
    }

    @Test
    fun wikiCache_replaceAllOverwrites() {
        val cache = WikiCacheDao(db)
        cache.replaceAll(listOf(WikiChange(1, "A", "t1", "", ""), WikiChange(2, "B", "t2", "", "")), 1L)
        cache.replaceAll(listOf(WikiChange(3, "C", "t3", "", "")), 2L)
        assertEquals(listOf("C"), cache.getAll().map { it.title })
        assertFalse(cache.getAll().any { it.title == "A" })
    }
}
