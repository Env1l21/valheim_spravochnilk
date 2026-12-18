package com.example.valheim_tutorial.ui.notes

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.valheim_tutorial.data.ServiceLocator
import com.example.valheim_tutorial.data.Session
import com.example.valheim_tutorial.data.SessionStore
import com.example.valheim_tutorial.data.model.Note
import com.example.valheim_tutorial.domain.NoteFilter
import com.example.valheim_tutorial.domain.NoteSort
import com.example.valheim_tutorial.domain.Validators
import com.example.valheim_tutorial.notifications.Notifications
import com.google.gson.GsonBuilder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class NotesUiState(
    val isGuest: Boolean = false,
    val notes: List<Note> = emptyList(),
    val query: String = "",
    val sort: NoteSort = NoteSort.UPDATED
)

/** Notes list: loading, search, sort and JSON export. */
class NotesViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ServiceLocator.notesRepository(app)
    private var all: List<Note> = emptyList()
    private val _state = MutableStateFlow(NotesUiState())
    val state: StateFlow<NotesUiState> = _state.asStateFlow()

    fun refresh() {
        val session = SessionStore.current(getApplication())
        if (session !is Session.User) {
            _state.value = NotesUiState(isGuest = true)
            return
        }
        viewModelScope.launch {
            all = repo.list(session.userId)
            publish()
        }
    }

    fun setQuery(q: String) {
        _state.value = _state.value.copy(query = q); publish()
    }

    fun setSort(sort: NoteSort) {
        _state.value = _state.value.copy(sort = sort); publish()
    }

    private fun publish() {
        val s = _state.value
        _state.value = s.copy(isGuest = false, notes = NoteFilter.apply(all, s.query, s.sort))
    }

    /** All notes of the user as pretty JSON (photos are referenced by file name). */
    fun exportJson(): String {
        data class Exported(
            val title: String, val body: String, val entryId: String?, val photo: String?,
            val remindAt: Long?, val createdAt: Long, val updatedAt: Long
        )
        val list = all.map {
            Exported(it.title, it.body, it.entryId, it.photoPath?.let { p -> File(p).name }, it.remindAt, it.createdAt, it.updatedAt)
        }
        return GsonBuilder().setPrettyPrinting().create().toJson(mapOf("app" to "Valheim Справочник", "notes" to list))
    }
}

data class NoteEditUiState(
    val note: Note? = null,
    val photoPath: String? = null,
    val remindAt: Long? = null,
    val error: String? = null,
    val finished: Boolean = false
)

/** One note: create, read, update, delete, plus its photo and reminder. */
class NoteEditViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ServiceLocator.notesRepository(app)
    private val _state = MutableStateFlow(NoteEditUiState())
    val state: StateFlow<NoteEditUiState> = _state.asStateFlow()
    private var loaded = false

    fun load(noteId: Long) {
        if (loaded) return
        loaded = true
        if (noteId <= 0) return
        viewModelScope.launch {
            val note = repo.get(noteId) ?: return@launch
            _state.value = NoteEditUiState(note = note, photoPath = note.photoPath, remindAt = note.remindAt)
        }
    }

    fun setPhoto(path: String?) {
        val old = _state.value.photoPath
        // a photo taken/picked in this session but replaced before saving is not needed any more
        if (old != null && old != _state.value.note?.photoPath && old != path) File(old).delete()
        _state.value = _state.value.copy(photoPath = path)
    }

    fun setReminder(at: Long?) {
        _state.value = _state.value.copy(remindAt = at, error = null)
    }

    fun save(title: String, body: String, entryId: String?) {
        val session = SessionStore.current(getApplication()) as? Session.User ?: return
        val s = _state.value
        val check = listOf(
            Validators.noteTitle(title.trim()),
            // an unchanged past reminder of an existing note is fine; a newly set one must be ahead
            if (s.remindAt != s.note?.remindAt) Validators.reminder(s.remindAt, System.currentTimeMillis())
            else com.example.valheim_tutorial.domain.ValidationResult()
        ).firstOrNull { !it.isValid }
        if (check != null) {
            _state.value = s.copy(error = check.error)
            return
        }
        viewModelScope.launch {
            val base = s.note ?: com.example.valheim_tutorial.data.model.Note(userId = session.userId, title = "")
            val oldPhoto = s.note?.photoPath
            val id = repo.save(
                base.copy(title = title.trim(), body = body.trim(), entryId = entryId, photoPath = s.photoPath, remindAt = s.remindAt)
            )
            if (oldPhoto != null && oldPhoto != s.photoPath) File(oldPhoto).delete()
            val ctx = getApplication<Application>()
            Notifications.cancelNoteReminder(ctx, id)
            if (s.remindAt != null && s.remindAt > System.currentTimeMillis()) {
                Notifications.scheduleNoteReminder(ctx, id, title.trim(), s.remindAt)
            }
            _state.value = _state.value.copy(finished = true, error = null)
        }
    }

    fun delete() {
        val note = _state.value.note ?: return
        viewModelScope.launch {
            repo.delete(note.id)
            Notifications.cancelNoteReminder(getApplication(), note.id)
            note.photoPath?.let { File(it).delete() }
            _state.value = _state.value.copy(finished = true)
        }
    }
}
