package com.softwarica.splitstay.view.repayment

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.viewmodel.repayment.EditRepaymentViewModel

class EditRepaymentActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val householdId = intent.getStringExtra(EXTRA_HOUSEHOLD_ID).orEmpty()
        val repaymentId = intent.getStringExtra(EXTRA_REPAYMENT_ID).orEmpty()

        setContent {
            SplitStayTheme {
                val viewModel: EditRepaymentViewModel = viewModel(
                    factory = EditRepaymentViewModel.Factory(householdId, repaymentId)
                )
                val state by viewModel.uiState.collectAsState()

                LaunchedEffect(state.isSaved) {
                    if (state.isSaved) {
                        setResult(Activity.RESULT_OK)
                        finish()
                    }
                }

                // The list is out of date after a conflict or lock, so refresh it on exit too.
                LaunchedEffect(state.isStaleConflict, state.isPermanentError) {
                    if (state.isStaleConflict || state.isPermanentError) {
                        setResult(Activity.RESULT_OK)
                    }
                }

                EditRepaymentScreen(
                    state = state,
                    onBackClick = { finish() },
                    onTitleChange = viewModel::onTitleChange,
                    onAmountChange = viewModel::onAmountChange,
                    onSaveClick = viewModel::onSaveClick,
                    onReloadClick = viewModel::reload
                )
            }
        }
    }

    companion object {
        const val EXTRA_HOUSEHOLD_ID = "HOUSEHOLD_ID"
        const val EXTRA_REPAYMENT_ID = "REPAYMENT_ID"
    }
}
