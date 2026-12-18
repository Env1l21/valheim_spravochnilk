package com.example.valheim_tutorial

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.bundleOf
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import com.example.valheim_tutorial.data.Session
import com.example.valheim_tutorial.data.SessionStore
import com.example.valheim_tutorial.data.SettingsStore
import com.example.valheim_tutorial.databinding.ActivityMainBinding
import com.example.valheim_tutorial.notifications.Notifications

/** Single activity: hosts the navigation graph and opens screens from notifications. */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var navController: NavController

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(
            if (SettingsStore.isDark(this)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        Notifications.createChannels(this)

        val navHost = supportFragmentManager.findFragmentById(R.id.navHostFragment) as NavHostFragment
        navController = navHost.navController
        // No "back" arrow on the two root screens.
        appBarConfiguration = AppBarConfiguration(setOf(R.id.mainFragment, R.id.loginFragment))
        setupActionBarWithNavController(navController, appBarConfiguration)
        navController.addOnDestinationChangedListener { _, _, _ ->
            binding.toolbar.title = ""
        }
        if (savedInstanceState == null) handleNotificationIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    /** A tapped notification carries either a note id (reminder) or an article id (page of the day). */
    private fun handleNotificationIntent(intent: Intent?) {
        intent ?: return
        val session = SessionStore.current(this)
        if (session == Session.None) return // the login screen comes first
        val noteId = intent.getLongExtra(Notifications.EXTRA_NOTE_ID, -1)
        val entryId = intent.getStringExtra(Notifications.EXTRA_ENTRY_ID)
        binding.root.post {
            if (navController.currentDestination?.id == R.id.loginFragment) {
                navController.navigate(
                    R.id.mainFragment, null,
                    androidx.navigation.NavOptions.Builder().setPopUpTo(R.id.loginFragment, true).build()
                )
            }
            when {
                noteId > 0 && session is Session.User ->
                    navController.navigate(R.id.noteEditFragment, bundleOf("noteId" to noteId))
                entryId != null ->
                    navController.navigate(R.id.detailFragment, bundleOf("entryId" to entryId))
            }
        }
        intent.removeExtra(Notifications.EXTRA_NOTE_ID)
        intent.removeExtra(Notifications.EXTRA_ENTRY_ID)
    }

    override fun onSupportNavigateUp(): Boolean =
        androidx.navigation.ui.NavigationUI.navigateUp(navController, appBarConfiguration) || super.onSupportNavigateUp()
}
