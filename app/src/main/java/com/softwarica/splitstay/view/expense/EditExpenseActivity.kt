package com.softwarica.splitstay.view.expense

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.softwarica.splitstay.ui.theme.SplitStayTheme

/**
 * Activity that hosts the Edit Expense screen.
 * Receives household and expense IDs via Intent extras "HOUSEHOLD_ID" and "EXPENSE_ID".
 */
class EditExpenseActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val householdId = intent.getStringExtra("HOUSEHOLD_ID") ?: ""
        val expenseId = intent.getStringExtra("EXPENSE_ID") ?: ""

        setContent {
            SplitStayTheme {
                EditExpenseRoute(
                    householdId = householdId,
                    expenseId = expenseId,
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
