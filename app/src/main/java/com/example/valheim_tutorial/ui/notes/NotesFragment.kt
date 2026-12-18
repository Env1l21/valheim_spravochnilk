package com.example.valheim_tutorial.ui.notes

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.GuideRepository
import com.example.valheim_tutorial.data.model.Note
import com.example.valheim_tutorial.databinding.FragmentNotesBinding
import com.example.valheim_tutorial.databinding.ItemNoteBinding
import com.example.valheim_tutorial.domain.NoteSort
import com.example.valheim_tutorial.ui.UiUtils
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** "Мои заметки": the list of the user's notes with search, sort, add and export. */
class NotesFragment : Fragment() {
    private var _binding: FragmentNotesBinding? = null
    private val binding get() = _binding!!
    private val vm: NotesViewModel by viewModels()

    /** System "save as" dialog for the JSON export. */
    private val exportLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            requireContext().contentResolver.openOutputStream(uri)?.use { it.write(vm.exportJson().toByteArray()) }
            Toast.makeText(requireContext(), R.string.notes_exported, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(requireContext(), getString(R.string.error_generic, e.message), Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentNotesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val adapter = NotesAdapter { openNote(it.id) }
        binding.notesRecycler.layoutManager = UiUtils.listLayoutManager(requireContext())
        binding.notesRecycler.adapter = adapter

        binding.sortSpinner.adapter = UiUtils.spinnerAdapter(requireContext(), NoteSort.entries.map { it.label })
        binding.sortSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) = vm.setSort(NoteSort.entries[pos])
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        binding.searchInput.doAfterTextChanged { vm.setQuery(it?.toString().orEmpty()) }
        binding.btnAdd.setOnClickListener { openNote(0) }
        binding.btnExport.setOnClickListener {
            if (vm.state.value.notes.isEmpty()) {
                Toast.makeText(requireContext(), R.string.notes_export_empty, Toast.LENGTH_SHORT).show()
            } else exportLauncher.launch("valheim_notes.json")
        }
        binding.btnSignIn.setOnClickListener { findNavController().navigate(R.id.action_global_login) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { s ->
                    binding.guestBlock.visibility = if (s.isGuest) View.VISIBLE else View.GONE
                    binding.notesBlock.visibility = if (s.isGuest) View.GONE else View.VISIBLE
                    adapter.submit(s.notes)
                    binding.emptyText.visibility = if (!s.isGuest && s.notes.isEmpty()) View.VISIBLE else View.GONE
                    binding.emptyText.setText(if (s.query.isBlank()) R.string.notes_empty else R.string.search_empty)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh() // picks up notes saved on the edit screen
    }

    private fun openNote(id: Long) =
        findNavController().navigate(R.id.action_notes_to_edit, bundleOf("noteId" to id))

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class NotesAdapter(private val onClick: (Note) -> Unit) : RecyclerView.Adapter<NotesAdapter.Holder>() {
    private var items: List<Note> = emptyList()

    fun submit(list: List<Note>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemNoteBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])
    override fun getItemCount() = items.size

    inner class Holder(private val b: ItemNoteBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(note: Note) {
            val ctx = b.root.context
            b.noteTitle.text = note.title
            b.noteBody.text = note.body
            b.noteBody.visibility = if (note.body.isBlank()) View.GONE else View.VISIBLE
            val parts = mutableListOf(DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(note.updatedAt)))
            note.entryId?.let { GuideRepository.getById(ctx, it) }?.let { parts += it.name }
            note.remindAt?.let { parts += "⏰ " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it)) }
            b.noteMeta.text = parts.joinToString(" · ")
            val bmp = note.photoPath?.let { UiUtils.decodeSampled(it, 128) }
            b.notePhoto.visibility = if (bmp != null) View.VISIBLE else View.GONE
            b.notePhoto.setImageBitmap(bmp)
            b.root.setOnClickListener { onClick(note) }
        }
    }
}
