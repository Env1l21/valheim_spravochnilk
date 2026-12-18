package com.example.valheim_tutorial.ui.biomes

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.GuideRepository
import com.example.valheim_tutorial.databinding.FragmentEntryListBinding
import com.example.valheim_tutorial.ui.list.EntryAdapter

class BiomesFragment : Fragment() {
    private var _binding: FragmentEntryListBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentEntryListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.listTitle.text = getString(R.string.menu_biomes)
        // only 9 biomes, always in game order: no filter or sort needed
        binding.controls.visibility = View.GONE
        val biomes = GuideRepository.getBiomes(requireContext())
        val adapter = EntryAdapter(biomes) { biome ->
            findNavController().navigate(
                R.id.action_biomes_to_biomeDetail,
                bundleOf("entryId" to biome.id)
            )
        }
        binding.entriesRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.entriesRecycler.adapter = adapter
        binding.emptyText.visibility = if (biomes.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
