package com.example.valheim_tutorial.data.local

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.example.valheim_tutorial.data.model.Note
import com.example.valheim_tutorial.data.model.User
import com.example.valheim_tutorial.data.model.WikiChange

/** Data access for the users table. All methods block: call them off the main thread. */
class UserDao(private val db: AppDatabase) {

    /** Returns the new id, or -1 if the login is already taken. */
    fun insert(user: User): Long = db.writableDatabase.insert("users", null, ContentValues().apply {
        put("login", user.login)
        put("password_hash", user.passwordHash)
        put("password_salt", user.passwordSalt)
        put("recovery_hash", user.recoveryHash)
        put("recovery_salt", user.recoverySalt)
        put("created_at", user.createdAt)
    })

    fun findByLogin(login: String): User? =
        db.readableDatabase.query("users", null, "login = ?", arrayOf(login), null, null, null).use {
            if (it.moveToFirst()) it.toUser() else null
        }

    fun findById(id: Long): User? =
        db.readableDatabase.query("users", null, "id = ?", arrayOf(id.toString()), null, null, null).use {
            if (it.moveToFirst()) it.toUser() else null
        }

    fun updatePassword(id: Long, hash: String, salt: String): Boolean =
        db.writableDatabase.update("users", ContentValues().apply {
            put("password_hash", hash)
            put("password_salt", salt)
        }, "id = ?", arrayOf(id.toString())) == 1

    private fun Cursor.toUser() = User(
        id = getLong(getColumnIndexOrThrow("id")),
        login = getString(getColumnIndexOrThrow("login")),
        passwordHash = getString(getColumnIndexOrThrow("password_hash")),
        passwordSalt = getString(getColumnIndexOrThrow("password_salt")),
        recoveryHash = getString(getColumnIndexOrThrow("recovery_hash")),
        recoverySalt = getString(getColumnIndexOrThrow("recovery_salt")),
        createdAt = getLong(getColumnIndexOrThrow("created_at"))
    )
}

/** Data access for the notes table (create / read / update / delete). */
class NoteDao(private val db: AppDatabase) {

    fun insert(note: Note): Long = db.writableDatabase.insert("notes", null, note.toValues())

    fun update(note: Note): Boolean =
        db.writableDatabase.update("notes", note.toValues(), "id = ?", arrayOf(note.id.toString())) == 1

    fun delete(id: Long): Boolean =
        db.writableDatabase.delete("notes", "id = ?", arrayOf(id.toString())) == 1

    fun getById(id: Long): Note? =
        db.readableDatabase.query("notes", null, "id = ?", arrayOf(id.toString()), null, null, null).use {
            if (it.moveToFirst()) it.toNote() else null
        }

    /** Notes of one user, newest first. */
    fun getForUser(userId: Long): List<Note> =
        db.readableDatabase.query(
            "notes", null, "user_id = ?", arrayOf(userId.toString()), null, null, "updated_at DESC"
        ).use { c -> generateSequence { if (c.moveToNext()) c.toNote() else null }.toList() }

    /** Notes whose reminder is still ahead (used to restore alarms). */
    fun getWithFutureReminders(now: Long): List<Note> =
        db.readableDatabase.query(
            "notes", null, "remind_at > ?", arrayOf(now.toString()), null, null, null
        ).use { c -> generateSequence { if (c.moveToNext()) c.toNote() else null }.toList() }

    private fun Note.toValues() = ContentValues().apply {
        put("user_id", userId)
        put("title", title)
        put("body", body)
        put("entry_id", entryId)
        put("photo_path", photoPath)
        put("remind_at", remindAt)
        put("created_at", createdAt)
        put("updated_at", updatedAt)
    }

    private fun Cursor.toNote() = Note(
        id = getLong(getColumnIndexOrThrow("id")),
        userId = getLong(getColumnIndexOrThrow("user_id")),
        title = getString(getColumnIndexOrThrow("title")),
        body = getString(getColumnIndexOrThrow("body")),
        entryId = getStringOrNull("entry_id"),
        photoPath = getStringOrNull("photo_path"),
        remindAt = getColumnIndexOrThrow("remind_at").let { if (isNull(it)) null else getLong(it) },
        createdAt = getLong(getColumnIndexOrThrow("created_at")),
        updatedAt = getLong(getColumnIndexOrThrow("updated_at"))
    )
}

/** Cache of the wiki "recent changes" feed. */
class WikiCacheDao(private val db: AppDatabase) {

    /** Replaces the cache with a fresh list in one transaction. */
    fun replaceAll(changes: List<WikiChange>, fetchedAt: Long) {
        val w = db.writableDatabase
        w.beginTransaction()
        try {
            w.delete("wiki_changes", null, null)
            for (c in changes) {
                w.insertWithOnConflict("wiki_changes", null, ContentValues().apply {
                    put("rev_id", c.revId)
                    put("title", c.title)
                    put("timestamp", c.timestamp)
                    put("author", c.author)
                    put("comment", c.comment)
                    put("fetched_at", fetchedAt)
                }, SQLiteDatabase.CONFLICT_REPLACE)
            }
            w.setTransactionSuccessful()
        } finally {
            w.endTransaction()
        }
    }

    fun getAll(): List<WikiChange> =
        db.readableDatabase.query("wiki_changes", null, null, null, null, null, "timestamp DESC").use { c ->
            generateSequence {
                if (c.moveToNext()) WikiChange(
                    revId = c.getLong(c.getColumnIndexOrThrow("rev_id")),
                    title = c.getString(c.getColumnIndexOrThrow("title")),
                    timestamp = c.getString(c.getColumnIndexOrThrow("timestamp")),
                    author = c.getString(c.getColumnIndexOrThrow("author")),
                    comment = c.getString(c.getColumnIndexOrThrow("comment"))
                ) else null
            }.toList()
        }

    /** When the cache was last refreshed, or null if it is empty. */
    fun lastFetchedAt(): Long? =
        db.readableDatabase.rawQuery("SELECT MAX(fetched_at) FROM wiki_changes", null).use {
            if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
        }
}

private fun Cursor.getStringOrNull(column: String): String? =
    getColumnIndexOrThrow(column).let { if (isNull(it)) null else getString(it) }
