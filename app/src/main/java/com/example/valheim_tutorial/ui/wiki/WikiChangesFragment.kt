package com.example.valheim_tutorial.ui.wiki

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.GuideRepository
import com.example.valheim_tutorial.data.ServiceLocator
import com.example.valheim_tutorial.data.model.WikiChange
import com.example.valheim_tutorial.data.remote.WikiApi
import com.example.valheim_tutorial.databinding.FragmentWikiChangesBinding
import com.example.valheim_tutorial.databinding.ItemNoteBinding
import com.example.valheim_tutorial.domain.EntryFilter
import com.example.valheim_tutorial.ui.UiUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class WikiUiState(
    val loading: Boolean = false,
    val changes: List<WikiChange> = emptyList(),
    val fromCache: Boolean = false,
    val fetchedAt: Long? = null,
    val error: String? = null
)

/** Loads recent wiki edits from the API, falling back to the offline cache. */
class WikiChangesViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ServiceLocator.wikiRepository(app)
    private val _state = MutableStateFlow(WikiUiState())
    val state: StateFlow<WikiUiState> = _state.asStateFlow()

    init {
        load(forceRefresh = false)
    }

    fun load(forceRefresh: Boolean) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            _state.value = try {
                val r = repo.load(forceRefresh)
                WikiUiState(changes = r.changes, fromCache = r.fromCache, fetchedAt = r.fetchedAt)
            } catch (e: Exception) {
                _state.value.copy(loading = false, error = "Нет соединения с вики и нет сохранённых данных")
            }
        }
    }
}

/** "Новое на вики": recent article edits from ru.valheim.weirdgloop.org. */
class WikiChangesFragment : Fragment() {
    private var _binding: FragmentWikiChangesBinding? = null
    private val binding get() = _binding!!
    private val vm: WikiChangesViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentWikiChangesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val adapter = ChangesAdapter(::openChange)
        binding.changesRecycler.layoutManager = UiUtils.listLayoutManager(requireContext())
        binding.changesRecycler.adapter = adapter
        binding.btnRefresh.setOnClickListener { vm.load(forceRefresh = true) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { s ->
                    binding.progress.visibility = if (s.loading) View.VISIBLE else View.GONE
                    binding.btnRefresh.isEnabled = !s.loading
                    binding.errorText.text = s.error
                    binding.errorText.visibility = if (s.error != null) View.VISIBLE else View.GONE
                    adapter.submit(s.changes)
                    binding.statusText.text = s.fetchedAt?.let {
                        val time = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
                        getString(if (s.fromCache) R.string.wiki_cached else R.string.wiki_fresh, time)
                    }.orEmpty()
                }
            }
        }
    }

    /** Opens the matching guide article, or the wiki page in the browser. */
    private fun openChange(change: WikiChange) {
        val entry = GuideRepository.getAll(requireContext())
            .firstOrNull { EntryFilter.normalize(it.name) == EntryFilter.normalize(change.title) }
        if (entry != null) {
            val dest = if (entry.type == "BIOME") R.id.biomeDetailFragment else R.id.detailFragment
            findNavController().navigate(dest, bundleOf("entryId" to entry.id))
        } else {
            val url = WikiApi.PAGE_URL + URLEncoder.encode(change.title.replace(' ', '_'), "UTF-8")
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

/** Reuses the note card layout: title, meta line, comment. */
class ChangesAdapter(private val onClick: (WikiChange) -> Unit) : RecyclerView.Adapter<ChangesAdapter.Holder>() {
    private var items: List<WikiChange> = emptyList()
    private val apiFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

    fun submit(list: List<WikiChange>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemNoteBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])
    override fun getItemCount() = items.size

    inner class Holder(private val b: ItemNoteBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(c: WikiChange) {
            val ctx = b.root.context
            val inGuide = GuideRepository.getAll(ctx).any { EntryFilter.normalize(it.name) == EntryFilter.normalize(c.title) }
            b.noteTitle.text = c.title
            val time = runCatching { apiFormat.parse(c.timestamp) }.getOrNull()
                ?.let { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(it) } ?: c.timestamp
            b.noteMeta.text = listOfNotNull(time, c.author.takeIf { it.isNotBlank() && !it.startsWith("~") },
                if (inGuide) ctx.getString(R.string.wiki_in_guide) else null).joinToString(" · ")
            val comment = c.comment.replace(Regex("""/\*\s*(.*?)\s*\*/"""), "раздел «$1»").trim()
            b.noteBody.text = comment.ifBlank { ctx.getString(R.string.wiki_no_comment) }
            b.notePhoto.visibility = View.GONE
            b.root.setOnClickListener { onClick(c) }
        }
    }
}
