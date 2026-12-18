package com.example.valheim_tutorial.ui.settings

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.navigation.fragment.findNavController
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.Session
import com.example.valheim_tutorial.data.SessionStore
import com.example.valheim_tutorial.notifications.DailyPageReceiver
import com.example.valheim_tutorial.notifications.Notifications
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.example.valheim_tutorial.data.SettingsStore
import com.example.valheim_tutorial.databinding.FragmentSettingsBinding

class SettingsFragment : Fragment() {
    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Toast.makeText(requireContext(), R.string.notifications_denied, Toast.LENGTH_LONG).show()
            } else {
                requireContext().sendBroadcast(android.content.Intent(requireContext(), DailyPageReceiver::class.java))
            }
        }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val ctx = requireContext()

        binding.switchTheme.isChecked = SettingsStore.isDark(ctx)
        binding.switchImages.isChecked = SettingsStore.showImages(ctx)
        binding.switchRandomStart.isChecked = SettingsStore.randomOnStart(ctx)

        when (SettingsStore.textSize(ctx).toInt()) {
            14 -> binding.sizeMedium.isChecked = true
            16 -> binding.sizeLarge.isChecked = true
            else -> binding.sizeSmall.isChecked = true
        }

        binding.switchTheme.setOnCheckedChangeListener { _, isChecked ->
            SettingsStore.setDark(ctx, isChecked)
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
        binding.switchImages.setOnCheckedChangeListener { _, isChecked ->
            SettingsStore.setShowImages(ctx, isChecked)
        }
        binding.switchRandomStart.setOnCheckedChangeListener { _, isChecked ->
            SettingsStore.setRandomOnStart(ctx, isChecked)
        }
        // Profile: who is signed in, and sign out / sign in.
        val session = SessionStore.current(ctx)
        binding.profileText.text = when (session) {
            is Session.User -> getString(R.string.settings_profile_user, session.login)
            else -> getString(R.string.settings_profile_guest)
        }
        binding.btnLogout.setText(if (session is Session.User) R.string.settings_logout else R.string.auth_sign_in_or_register)
        binding.btnLogout.setOnClickListener {
            SessionStore.signOut(ctx)
            findNavController().navigate(R.id.action_global_login)
        }

        // Daily "page of the day" notification.
        binding.switchDaily.isChecked = SettingsStore.dailyPage(ctx)
        binding.switchDaily.setOnCheckedChangeListener { _, isChecked ->
            SettingsStore.setDailyPage(ctx, isChecked)
            if (isChecked) {
                if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                Notifications.scheduleDaily(ctx)
                // show one right away so the user sees what it looks like
                ctx.sendBroadcast(android.content.Intent(ctx, DailyPageReceiver::class.java))
            } else {
                Notifications.cancelDaily(ctx)
            }
        }

        binding.textSizeGroup.setOnCheckedChangeListener { _, checkedId ->
            val size = when (checkedId) {
                binding.sizeMedium.id -> 14
                binding.sizeLarge.id -> 16
                else -> 12
            }
            SettingsStore.setTextSize(ctx, size)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
