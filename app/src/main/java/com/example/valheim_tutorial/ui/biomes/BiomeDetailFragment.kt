package com.example.valheim_tutorial.ui.biomes

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.EntryType
import com.example.valheim_tutorial.data.GuideRepository
import com.example.valheim_tutorial.databinding.FragmentBiomeDetailBinding
import com.example.valheim_tutorial.ui.UiUtils
import com.example.valheim_tutorial.ui.detail.SectionCards

class BiomeDetailFragment : Fragment() {
    private var _binding: FragmentBiomeDetailBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBiomeDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val entryId = arguments?.getString("entryId").orEmpty()
        val biome = GuideRepository.getById(requireContext(), entryId) ?: return

        binding.biomeName.text = biome.name
        binding.biomeSummary.text = biome.summary
        val showImages = com.example.valheim_tutorial.data.SettingsStore.showImages(requireContext())
        binding.biomeImage.visibility = if (showImages) View.VISIBLE else View.GONE
        if (showImages) UiUtils.loadImage(binding.biomeImage, biome.imageKey)

        val bodySize = com.example.valheim_tutorial.data.SettingsStore.textSize(requireContext())
        binding.biomeSummary.textSize = bodySize

        // Biomes show only a short description and key facts; what lives here is behind the buttons below.
        val cards = binding.cardsContainer
        cards.removeAllViews()
        SectionCards.add(cards, getString(R.string.section_description), biome.description, bodySize) { openEntry(it) }
        SectionCards.add(cards, getString(R.string.section_stats), SectionCards.formatStats(biome.stats), bodySize, linkable = false)

        binding.btnBiomeCreatures.setOnClickListener { openBiomeCategory(biome.id, EntryType.CREATURE) }
        binding.btnBiomeItems.setOnClickListener { openBiomeCategory(biome.id, EntryType.ITEM) }
        binding.btnBiomePoi.setOnClickListener { openBiomeCategory(biome.id, EntryType.POI) }
        binding.btnBiomeBoss.setOnClickListener { openBiomeCategory(biome.id, EntryType.BOSS) }
    }

    private fun openBiomeCategory(biomeId: String, category: String) {
        findNavController().navigate(
            R.id.action_biomeDetail_to_entryList,
            bundleOf("category" to category, "biomeId" to biomeId)
        )
    }

    private fun openEntry(id: String) {
        findNavController().navigate(
            R.id.action_biomeDetail_to_detail,
            bundleOf("entryId" to id)
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
