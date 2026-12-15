package com.softwarica.splitstay.view.expense

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.softwarica.splitstay.ui.theme.SplitStayTheme

/**
 * Activity that hosts the Add Expense screen.
 * Receives the household ID via Intent extra "HOUSEHOLD_ID".
 */
class AddExpenseActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val householdId = intent.getStringExtra("HOUSEHOLD_ID") ?: ""

        setContent {
            SplitStayTheme {
                AddExpenseRoute(
                    householdId = householdId,
                    onBackClick = { finish() },
                    onSaved = {
                        setResult(Activity.RESULT_OK)
                        finish()
                    }
                )
            }
        }
    }
}
