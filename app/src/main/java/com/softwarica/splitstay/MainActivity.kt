package com.softwarica.splitstay

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.softwarica.splitstay.navigation.AppNavigator
import com.softwarica.splitstay.repository.SupabaseClientProvider
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.view.login.SessionErrorRetryScreen
import com.softwarica.splitstay.view.login.SessionLoadingScreen
import com.softwarica.splitstay.viewmodel.login.SessionRestoreDestination
import com.softwarica.splitstay.viewmodel.login.SessionRestoreViewModel
import io.github.jan.supabase.auth.handleDeeplinks

/**
 * App launcher and session router. Waits for Supabase session restoration and routes a signed-in,
 * verified user straight to their household (or Create Household if they have none), or Welcome
 * when there is no valid / verified session.
 */
class MainActivity : ComponentActivity() {

    private lateinit var restoreViewModel: SessionRestoreViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleIncomingDeeplink(intent)
        restoreViewModel = ViewModelProvider(this)[SessionRestoreViewModel::class.java]

        setContent {
            SplitStayTheme {
                val restoreState by restoreViewModel.uiState.collectAsState()

                LaunchedEffect(restoreState.destination) {
                    when (val dest = restoreState.destination) {
                        is SessionRestoreDestination.HouseholdDetails -> {
                            AppNavigator.toHouseholdOverviewClearingStack(
                                context = this@MainActivity,
                                householdId = dest.householdId
                            )
                            finish()
                        }

                        SessionRestoreDestination.CreateHousehold -> {
                            AppNavigator.toCreateHousehold(this@MainActivity)
                            finish()
                        }

                        SessionRestoreDestination.Welcome -> {
                            // Clears the task so no stale screen survives behind Welcome.
                            AppNavigator.toWelcomeClearingStack(this@MainActivity)
                            finish()
                        }

                        null -> Unit
                    }
                }

                val networkError = restoreState.networkError
                if (networkError != null) {
                    SessionErrorRetryScreen(
                        message = networkError,
                        onRetryClick = restoreViewModel::retry
                    )
                } else {
                    SessionLoadingScreen()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingDeeplink(intent)
        if (::restoreViewModel.isInitialized) {
            restoreViewModel.restoreSession()
        }
    }

    private fun handleIncomingDeeplink(intent: Intent?) {
        if (intent?.data != null) {
            runCatching { SupabaseClientProvider.client.handleDeeplinks(intent) }
        }
    }
}