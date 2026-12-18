package com.example.valheim_tutorial.ui.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.GuideRepository
import com.example.valheim_tutorial.databinding.FragmentSearchBinding
import com.example.valheim_tutorial.ui.list.EntryAdapter

class SearchFragment : Fragment() {
    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val adapter = EntryAdapter(emptyList()) { entry ->
            findNavController().navigate(
                R.id.action_search_to_detail,
                bundleOf("entryId" to entry.id)
            )
        }
        binding.searchResults.layoutManager = com.example.valheim_tutorial.ui.UiUtils.listLayoutManager(requireContext())
        binding.searchResults.adapter = adapter

        fun runSearch(query: String) {
            val results = if (query.isBlank()) emptyList() else GuideRepository.search(requireContext(), query)
            adapter.submitList(results)
            binding.searchEmpty.visibility = if (query.isNotBlank() && results.isEmpty()) View.VISIBLE else View.GONE
        }

        binding.searchInput.doAfterTextChanged { text ->
            runSearch(text?.toString().orEmpty())
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
