package com.example.valheim_tutorial.domain

import com.example.valheim_tutorial.data.model.Note

enum class NoteSort(val label: String) {
    UPDATED("Сначала новые"),
    TITLE("По заголовку"),
    REMINDER("По напоминанию");
}

/** Search and sort for the notes list. */
object NoteFilter {

    fun apply(notes: List<Note>, query: String, sort: NoteSort): List<Note> {
        val q = EntryFilter.normalize(query)
        val found = if (q.isEmpty()) notes else notes.filter {
            EntryFilter.normalize(it.title).contains(q) || EntryFilter.normalize(it.body).contains(q)
        }
        return when (sort) {
            NoteSort.UPDATED -> found.sortedByDescending { it.updatedAt }
            NoteSort.TITLE -> found.sortedBy { EntryFilter.normalize(it.title) }
            // notes with a reminder first, soonest first; the rest keep "newest first"
            NoteSort.REMINDER -> found.sortedWith(
                compareBy<Note> { it.remindAt == null }.thenBy { it.remindAt ?: 0 }.thenByDescending { it.updatedAt }
            )
        }
    }
}
