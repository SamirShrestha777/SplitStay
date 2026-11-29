package com.softwarica.splitstay

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.softwarica.splitstay.navigation.AppNavigator
import com.softwarica.splitstay.repository.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleAuthCallback(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthCallback(intent)
    }

    private fun handleAuthCallback(intent: Intent?) {
        lifecycleScope.launch {
            val client = SupabaseClientProvider.client

            try {

                if (intent?.data != null) {
                    client.handleDeeplinks(intent)
                }


                client.auth.sessionStatus.first { it !is SessionStatus.Initializing }

                val user = client.auth.currentUserOrNull()

                if (user != null) {

                    AppNavigator.toCreateHousehold(this@MainActivity)
                } else {

                    AppNavigator.toWelcome(this@MainActivity, finishCurrent = true)
                    return@launch
                }

                finish()
            } catch (e: Exception) {
                e.printStackTrace()
                AppNavigator.toWelcome(this@MainActivity, finishCurrent = true)
            }
        }
    }
}