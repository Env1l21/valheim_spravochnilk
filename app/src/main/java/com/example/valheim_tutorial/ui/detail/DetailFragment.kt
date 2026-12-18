package com.example.valheim_tutorial.ui.detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.EntryType
import com.example.valheim_tutorial.data.FavoritesStore
import com.example.valheim_tutorial.data.GuideRepository
import com.example.valheim_tutorial.databinding.FragmentDetailBinding
import com.example.valheim_tutorial.ui.UiUtils
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DetailFragment : Fragment() {
    private var _binding: FragmentDetailBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val entryId = arguments?.getString("entryId").orEmpty()
        val entry = GuideRepository.getById(requireContext(), entryId)
        if (entry == null) {
            binding.detailName.text = "Страница не найдена"
            return
        }

        binding.detailName.text = entry.name
        binding.detailType.text = UiUtils.typeLabel(entry.type)
        binding.detailSummary.text = entry.summary
        val showImages = com.example.valheim_tutorial.data.SettingsStore.showImages(requireContext())
        binding.detailImage.visibility = if (showImages) View.VISIBLE else View.GONE
        if (showImages) UiUtils.loadImage(binding.detailImage, entry.imageKey)

        val bodySize = com.example.valheim_tutorial.data.SettingsStore.textSize(requireContext())
        binding.detailSummary.textSize = bodySize

        val isBiome = entry.type == EntryType.BIOME
        val cards = binding.cardsContainer
        cards.removeAllViews()
        val open: (String) -> Unit = { openEntry(it) }
        SectionCards.add(cards, getString(R.string.section_description), entry.description, bodySize, onLink = open)
        if (!isBiome) {
            entry.sections.forEach { SectionCards.add(cards, it.title, it.text, bodySize, onLink = open) }
        }
        SectionCards.add(cards, getString(R.string.section_stats), SectionCards.formatStats(entry.stats), bodySize, linkable = false)
        SectionCards.add(cards, getString(R.string.section_craft), SectionCards.formatItems(entry.craft), bodySize, onLink = open)
        SectionCards.add(cards, getString(R.string.section_drops), SectionCards.formatItems(entry.drops), bodySize, onLink = open)
        if (!isBiome) {
            SectionCards.add(cards, getString(R.string.section_links), formatLinks(entry.links), bodySize, onLink = open)
        }

        binding.biomeActionsBlock.visibility = if (isBiome) View.VISIBLE else View.GONE
        if (isBiome) {
            binding.btnBiomeCreatures.setOnClickListener { openBiomeCategory(entry.id, EntryType.CREATURE) }
            binding.btnBiomeItems.setOnClickListener { openBiomeCategory(entry.id, EntryType.ITEM) }
            binding.btnBiomePoi.setOnClickListener { openBiomeCategory(entry.id, EntryType.POI) }
            binding.btnBiomeBoss.setOnClickListener { openBiomeCategory(entry.id, EntryType.BOSS) }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            FavoritesStore.favoritesFlow(requireContext()).collectLatest { favorites ->
                val isFav = entry.id in favorites
                binding.btnFavorite.text = if (isFav) getString(R.string.remove_from_favorites) else getString(R.string.add_to_favorites)
            }
        }

        binding.btnAddNote.setOnClickListener {
            if (com.example.valheim_tutorial.data.SessionStore.current(requireContext()) is com.example.valheim_tutorial.data.Session.User) {
                findNavController().navigate(R.id.noteEditFragment, bundleOf("noteId" to 0L, "entryId" to entry.id))
            } else {
                android.widget.Toast.makeText(requireContext(), R.string.notes_guest, android.widget.Toast.LENGTH_LONG).show()
            }
        }

        binding.btnFavorite.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                FavoritesStore.toggle(requireContext(), entry.id)
            }
        }
    }

    private fun openBiomeCategory(biomeId: String, category: String) {
        findNavController().navigate(
            R.id.entryListFragment,
            bundleOf("category" to category, "biomeId" to biomeId)
        )
    }

    private fun formatLinks(ids: List<String>): String {
        if (ids.isEmpty()) return ""
        return ids.mapNotNull { id ->
            val entry = GuideRepository.getById(requireContext(), id) ?: return@mapNotNull null
            "• [[${entry.id}|${entry.name}]] (${UiUtils.typeLabel(entry.type)})"
        }.joinToString("\n")
    }

    private fun openEntry(id: String) {
        val target = GuideRepository.getById(requireContext(), id) ?: return
        val destination = if (target.type == EntryType.BIOME) R.id.biomeDetailFragment else R.id.detailFragment
        // Avoid navigating to same destination with same arg if already there
        val currentId = arguments?.getString("entryId")
        if (currentId == id) return
        findNavController().navigate(destination, bundleOf("entryId" to id))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}



