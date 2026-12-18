package com.example.valheim_tutorial.ui.favorites

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.FavoritesStore
import com.example.valheim_tutorial.data.GuideRepository
import com.example.valheim_tutorial.databinding.FragmentEntryListBinding
import com.example.valheim_tutorial.ui.list.EntryAdapter
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FavoritesFragment : Fragment() {
    private var _binding: FragmentEntryListBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentEntryListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.listTitle.text = getString(R.string.menu_favorites)
        binding.controls.visibility = View.GONE
        val adapter = EntryAdapter(emptyList()) { entry ->
            findNavController().navigate(
                R.id.action_favorites_to_detail,
                bundleOf("entryId" to entry.id)
            )
        }
        binding.entriesRecycler.layoutManager = com.example.valheim_tutorial.ui.UiUtils.listLayoutManager(requireContext())
        binding.entriesRecycler.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            FavoritesStore.favoritesFlow(requireContext()).collectLatest { ids ->
                val entries = GuideRepository.getFavorites(requireContext(), ids)
                adapter.submitList(entries)
                binding.emptyText.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
                binding.emptyText.text = getString(R.string.favorites_empty)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
