package com.example.valheim_tutorial.ui.list

import android.app.Application
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.Entry
import com.example.valheim_tutorial.data.EntryType
import com.example.valheim_tutorial.data.GuideRepository
import com.example.valheim_tutorial.data.SettingsStore
import com.example.valheim_tutorial.databinding.FragmentEntryListBinding
import com.example.valheim_tutorial.domain.EntryFilter
import com.example.valheim_tutorial.domain.SortMode
import com.example.valheim_tutorial.ui.UiUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EntryListState(val items: List<Entry> = emptyList(), val total: Int = 0, val sort: SortMode = SortMode.NAME_ASC)

/** Entries of one category (optionally one biome), filtered by text and sorted. */
class EntryListViewModel(app: Application) : AndroidViewModel(app) {
    private var base: List<Entry> = emptyList()
    private var query = ""
    private val _state = MutableStateFlow(EntryListState(sort = savedSort()))
    val state: StateFlow<EntryListState> = _state.asStateFlow()

    fun init(category: String, biomeId: String?) {
        if (base.isNotEmpty()) return
        val all = GuideRepository.getAll(getApplication())
        base = EntryFilter.filter(all, type = category, biomeId = biomeId)
        // biomes are naturally shown in game order
        if (category == EntryType.BIOME && _state.value.sort == SortMode.NAME_ASC) {
            _state.value = _state.value.copy(sort = SortMode.BY_BIOME)
        }
        publish()
    }

    fun setQuery(q: String) {
        query = q; publish()
    }

    fun setSort(mode: SortMode) {
        SettingsStore.setSortMode(getApplication(), mode.name)
        _state.value = _state.value.copy(sort = mode); publish()
    }

    private fun publish() {
        val filtered = if (query.isBlank()) base else EntryFilter.search(base, query)
        _state.value = _state.value.copy(items = EntryFilter.sort(filtered, _state.value.sort), total = base.size)
    }

    private fun savedSort() =
        SortMode.entries.firstOrNull { it.name == SettingsStore.sortMode(getApplication()) } ?: SortMode.NAME_ASC
}

class EntryListFragment : Fragment() {
    private var _binding: FragmentEntryListBinding? = null
    private val binding get() = _binding!!
    private val vm: EntryListViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentEntryListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val category = arguments?.getString("category").orEmpty()
        val biomeId = arguments?.getString("biomeId")
        val titleArg = arguments?.getString("title").orEmpty()

        binding.listTitle.text = when {
            titleArg.isNotBlank() -> titleArg
            biomeId != null -> {
                val biomeName = GuideRepository.getById(requireContext(), biomeId)?.name ?: "Биом"
                "${UiUtils.categoryTitle(category)} — $biomeName"
            }
            else -> UiUtils.categoryTitle(category)
        }
        vm.init(category, biomeId)

        val adapter = EntryAdapter(emptyList()) { entry ->
            val dest = if (entry.type == EntryType.BIOME) R.id.biomeDetailFragment else R.id.detailFragment
            findNavController().navigate(dest, bundleOf("entryId" to entry.id))
        }
        binding.entriesRecycler.layoutManager = UiUtils.listLayoutManager(requireContext())
        binding.entriesRecycler.adapter = adapter

        binding.sortSpinner.adapter = UiUtils.spinnerAdapter(requireContext(), SortMode.entries.map { it.label })
        binding.sortSpinner.setSelection(vm.state.value.sort.ordinal, false)
        binding.sortSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (SortMode.entries[pos] != vm.state.value.sort) vm.setSort(SortMode.entries[pos])
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        binding.filterInput.doAfterTextChanged { vm.setQuery(it?.toString().orEmpty()) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { s ->
                    adapter.submitList(s.items)
                    binding.countText.text = getString(R.string.list_count, s.items.size, s.total)
                    binding.emptyText.visibility = if (s.items.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
