package com.example.valheim_tutorial.ui.categories

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.EntryType
import com.example.valheim_tutorial.databinding.FragmentCategoriesBinding

class CategoriesFragment : Fragment() {
    private var _binding: FragmentCategoriesBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCategoriesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupCategory(binding.catBiomes.categoryTitle, binding.catBiomes.categoryDescription, binding.catBiomes.root,
            "Биомы", "Все биомы мира Valheim и их особенности.", EntryType.BIOME)
        setupCategory(binding.catItems.categoryTitle, binding.catItems.categoryDescription, binding.catItems.root,
            "Предметы", "Оружие, инструменты, материалы, еда и другие предметы.", EntryType.ITEM)
        setupCategory(binding.catCreatures.categoryTitle, binding.catCreatures.categoryDescription, binding.catCreatures.root,
            "Существа", "Мирные и враждебные существа, места обитания и добыча.", EntryType.CREATURE)
        setupCategory(binding.catBosses.categoryTitle, binding.catBosses.categoryDescription, binding.catBosses.root,
            "Боссы", "Форсакены, условия призыва и награды за победу.", EntryType.BOSS)
        setupCategory(binding.catPoi.categoryTitle, binding.catPoi.categoryDescription, binding.catPoi.root,
            "Точки интереса", "Данжи, руины, лагеря и другие важные места.", EntryType.POI)
    }

    private fun setupCategory(
        titleView: android.widget.TextView,
        descView: android.widget.TextView,
        root: View,
        title: String,
        description: String,
        category: String
    ) {
        titleView.text = title
        descView.text = description
        root.setOnClickListener {
            findNavController().navigate(
                R.id.action_categories_to_entryList,
                bundleOf("category" to category, "title" to title)
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
