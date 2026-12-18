package com.example.valheim_tutorial.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.GuideRepository
import com.example.valheim_tutorial.data.SettingsStore
import com.example.valheim_tutorial.databinding.FragmentMainBinding

class MainFragment : Fragment() {
    private var _binding: FragmentMainBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMainBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (requireActivity() as? androidx.appcompat.app.AppCompatActivity)?.supportActionBar?.title = ""
        binding.btnSearch.setOnClickListener {
            findNavController().navigate(R.id.action_main_to_search)
        }
        binding.btnBiomes.setOnClickListener {
            findNavController().navigate(R.id.action_main_to_biomes)
        }
        binding.btnCategories.setOnClickListener {
            findNavController().navigate(R.id.action_main_to_categories)
        }
        binding.btnFavorites.setOnClickListener {
            findNavController().navigate(R.id.action_main_to_favorites)
        }
        binding.btnRandom.setOnClickListener {
            val entry = GuideRepository.getRandom(requireContext()) ?: return@setOnClickListener
            findNavController().navigate(
                R.id.action_main_to_detail,
                bundleOf("entryId" to entry.id)
            )
        }
        binding.btnSettings.setOnClickListener {
            findNavController().navigate(R.id.action_main_to_settings)
        }
        binding.btnNotes.setOnClickListener { findNavController().navigate(R.id.action_main_to_notes) }
        binding.btnWiki.setOnClickListener { findNavController().navigate(R.id.action_main_to_wiki) }
        binding.userText.text = when (val s = com.example.valheim_tutorial.data.SessionStore.current(requireContext())) {
            is com.example.valheim_tutorial.data.Session.User -> getString(R.string.main_signed_in, s.login)
            else -> getString(R.string.main_guest)
        }

        if (savedInstanceState == null && SettingsStore.randomOnStart(requireContext())) {
            val alreadyOpened = arguments?.getBoolean("randomOpened") == true
            if (!alreadyOpened) {
                arguments = (arguments ?: Bundle()).apply { putBoolean("randomOpened", true) }
                val entry = GuideRepository.getRandom(requireContext())
                if (entry != null) {
                    findNavController().navigate(
                        R.id.action_main_to_detail,
                        bundleOf("entryId" to entry.id)
                    )
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
