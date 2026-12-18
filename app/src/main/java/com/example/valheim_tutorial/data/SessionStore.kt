package com.example.valheim_tutorial.data

import android.content.Context

/** Who is using the app right now: a signed-in user, a guest, or nobody (show the login screen). */
sealed class Session {
    object None : Session()
    object Guest : Session()
    data class User(val userId: Long, val login: String) : Session()
}

/** Persists the current session between launches. */
object SessionStore {
    private const val PREFS = "session"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_LOGIN = "login"
    private const val KEY_GUEST = "guest"

    fun current(context: Context): Session {
        val p = prefs(context)
        val id = p.getLong(KEY_USER_ID, -1)
        return when {
            id > 0 -> Session.User(id, p.getString(KEY_LOGIN, "").orEmpty())
            p.getBoolean(KEY_GUEST, false) -> Session.Guest
            else -> Session.None
        }
    }

    fun signIn(context: Context, userId: Long, login: String) {
        prefs(context).edit().putLong(KEY_USER_ID, userId).putString(KEY_LOGIN, login).putBoolean(KEY_GUEST, false).apply()
    }

    fun enterAsGuest(context: Context) {
        prefs(context).edit().remove(KEY_USER_ID).remove(KEY_LOGIN).putBoolean(KEY_GUEST, true).apply()
    }

    fun signOut(context: Context) {
        prefs(context).edit().clear().apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
