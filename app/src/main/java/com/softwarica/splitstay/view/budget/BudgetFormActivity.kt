package com.softwarica.splitstay.view.budget

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import java.time.YearMonth

class BudgetFormActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val householdId = intent.getStringExtra(EXTRA_HOUSEHOLD_ID).orEmpty()
        val month = intent.getStringExtra(EXTRA_MONTH)
            ?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
            ?: YearMonth.now()
        val initialAmount: Double? =
            if (intent.hasExtra(EXTRA_INITIAL_AMOUNT)) {
                intent.getDoubleExtra(EXTRA_INITIAL_AMOUNT, 0.0)
            } else {
                null
            }

        setContent {
            SplitStayTheme {
                BudgetFormRoute(
                    householdId = householdId,
                    month = month,
                    initialAmount = initialAmount,
                    onDone = {
                        setResult(RESULT_OK)
                        finish()
                    },
                    onBack = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_HOUSEHOLD_ID = "HOUSEHOLD_ID"
        const val EXTRA_MONTH = "BUDGET_MONTH"
        const val EXTRA_INITIAL_AMOUNT = "BUDGET_INITIAL_AMOUNT"

        fun intent(
            context: Context,
            householdId: String,
            month: YearMonth,
            initialAmount: Double? = null
        ): Intent = Intent(context, BudgetFormActivity::class.java).apply {
            putExtra(EXTRA_HOUSEHOLD_ID, householdId)
            putExtra(EXTRA_MONTH, month.toString())
            initialAmount?.let { putExtra(EXTRA_INITIAL_AMOUNT, it) }
        }
    }
}