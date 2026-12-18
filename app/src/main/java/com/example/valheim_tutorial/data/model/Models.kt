package com.example.valheim_tutorial.data.model

/** Registered account. Only hashes are stored, never the password itself. */
data class User(
    val id: Long = 0,
    val login: String,
    val passwordHash: String,
    val passwordSalt: String,
    val recoveryHash: String,
    val recoverySalt: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** A user's note. [entryId] links it to a guide article, [remindAt] is epoch millis. */
data class Note(
    val id: Long = 0,
    val userId: Long,
    val title: String,
    val body: String = "",
    val entryId: String? = null,
    val photoPath: String? = null,
    val remindAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/** One edit from the wiki "recent changes" feed. */
data class WikiChange(
    val revId: Long,
    val title: String,
    val timestamp: String,
    val author: String,
    val comment: String
)
