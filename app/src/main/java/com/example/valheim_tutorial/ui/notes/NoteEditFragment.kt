package com.example.valheim_tutorial.ui.notes

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.GuideRepository
import com.example.valheim_tutorial.databinding.FragmentNoteEditBinding
import com.example.valheim_tutorial.ui.UiUtils
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.util.UUID

/** Create / view / edit / delete one note. Photo from gallery or camera, optional reminder. */
class NoteEditFragment : Fragment() {
    private var _binding: FragmentNoteEditBinding? = null
    private val binding get() = _binding!!
    private val vm: NoteEditViewModel by viewModels()

    /** File the camera writes into; kept across process recreation. */
    private var pendingCameraFile: String? = null

    private val pickPhoto = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { copyToPhotos(it)?.let(vm::setPhoto) }
    }

    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val path = pendingCameraFile ?: return@registerForActivityResult
        if (ok && File(path).length() > 0) vm.setPhoto(path) else File(path).delete()
        pendingCameraFile = null
    }

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(requireContext(), R.string.notifications_denied, Toast.LENGTH_LONG).show()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentNoteEditBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        pendingCameraFile = savedInstanceState?.getString("cameraFile")
        val noteId = arguments?.getLong("noteId") ?: 0L
        val presetEntry = arguments?.getString("entryId")
        vm.load(noteId)

        // Article picker: type a name, pick from suggestions.
        val entries = GuideRepository.getAll(requireContext()).sortedBy { it.name }
        binding.inputEntry.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, entries.map { it.name }))
        binding.inputEntry.doAfterTextChanged { updateEntryLink() }
        if (savedInstanceState == null && noteId == 0L && presetEntry != null) {
            binding.inputEntry.setText(GuideRepository.getById(requireContext(), presetEntry)?.name.orEmpty())
        }

        binding.btnGallery.setOnClickListener {
            pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.btnCamera.setOnClickListener { launchCamera() }
        binding.btnRemovePhoto.setOnClickListener { vm.setPhoto(null) }
        binding.btnReminder.setOnClickListener { pickReminder() }
        binding.btnClearReminder.setOnClickListener { vm.setReminder(null) }
        binding.btnSave.setOnClickListener {
            vm.save(binding.inputTitle.text.toString(), binding.inputBody.text.toString(), selectedEntryId())
        }
        binding.btnDelete.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.note_delete_confirm)
                .setPositiveButton(R.string.note_delete) { _, _ -> vm.delete() }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }

        var filledFromNote = savedInstanceState != null
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { s ->
                    if (s.finished) {
                        findNavController().popBackStack()
                        return@collect
                    }
                    val note = s.note
                    if (note != null && !filledFromNote) {
                        filledFromNote = true
                        binding.inputTitle.setText(note.title)
                        binding.inputBody.setText(note.body)
                        binding.inputEntry.setText(note.entryId?.let { GuideRepository.getById(requireContext(), it)?.name }.orEmpty())
                        binding.inputEntry.dismissDropDown()
                    }
                    binding.screenTitle.setText(if (note == null) R.string.note_new else R.string.note_edit)
                    binding.btnDelete.visibility = if (note == null) View.GONE else View.VISIBLE

                    val bmp = s.photoPath?.let { UiUtils.decodeSampled(it, 800) }
                    binding.photoPreview.setImageBitmap(bmp)
                    binding.photoPreview.visibility = if (bmp != null) View.VISIBLE else View.GONE
                    binding.btnRemovePhoto.visibility = if (bmp != null) View.VISIBLE else View.GONE

                    binding.reminderText.text = s.remindAt?.let {
                        DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT).format(Date(it))
                    } ?: getString(R.string.note_reminder_none)
                    binding.btnClearReminder.isEnabled = s.remindAt != null

                    binding.errorText.text = s.error
                    binding.errorText.visibility = if (s.error != null) View.VISIBLE else View.GONE
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("cameraFile", pendingCameraFile)
    }

    private fun selectedEntryId(): String? {
        val name = binding.inputEntry.text.toString().trim()
        if (name.isEmpty()) return null
        return GuideRepository.getAll(requireContext()).firstOrNull { it.name.equals(name, ignoreCase = true) }?.id
    }

    /** Shows "open article" under the field when the typed name matches an article. */
    private fun updateEntryLink() {
        val id = selectedEntryId()
        val entry = id?.let { GuideRepository.getById(requireContext(), it) }
        binding.openEntry.visibility = if (entry != null) View.VISIBLE else View.GONE
        if (entry != null) {
            binding.openEntry.text = getString(R.string.note_open_entry, entry.name)
            binding.openEntry.setOnClickListener {
                val dest = if (entry.type == "BIOME") R.id.biomeDetailFragment else R.id.detailFragment
                findNavController().navigate(dest, bundleOf("entryId" to entry.id))
            }
        }
    }

    private fun photosDir() = File(requireContext().filesDir, "photos").apply { mkdirs() }

    private fun launchCamera() {
        val file = File(photosDir(), "camera_${UUID.randomUUID()}.jpg")
        pendingCameraFile = file.absolutePath
        val uri = FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.fileprovider", file)
        try {
            takePhoto.launch(uri)
        } catch (_: ActivityNotFoundException) {
            pendingCameraFile = null
            Toast.makeText(requireContext(), R.string.note_no_camera, Toast.LENGTH_SHORT).show()
        }
    }

    /** Gallery images are copied into app storage so the note keeps them even if the original is deleted. */
    private fun copyToPhotos(uri: Uri): String? = try {
        val file = File(photosDir(), "gallery_${UUID.randomUUID()}.jpg")
        requireContext().contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { input.copyTo(it) }
        }
        file.absolutePath
    } catch (e: Exception) {
        Toast.makeText(requireContext(), getString(R.string.error_generic, e.message), Toast.LENGTH_LONG).show()
        null
    }

    private fun pickReminder() {
        if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        val cal = Calendar.getInstance().apply {
            timeInMillis = vm.state.value.remindAt ?: (System.currentTimeMillis() + 60 * 60 * 1000)
        }
        DatePickerDialog(requireContext(), { _, y, m, d ->
            TimePickerDialog(requireContext(), { _, h, min ->
                cal.set(y, m, d, h, min, 0)
                vm.setReminder(cal.timeInMillis)
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply {
            datePicker.minDate = System.currentTimeMillis() - 1000
        }.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
