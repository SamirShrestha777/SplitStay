package com.softwarica.splitstay.view.budget

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import java.time.YearMonth

class BudgetFormActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val householdId = intent.getStringExtra(EXTRA_HOUSEHOLD_ID)
        val month = intent.getStringExtra(EXTRA_MONTH)
            ?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
        if (householdId.isNullOrBlank() || month == null) {
            finish()
            return
        }
        val initialAmount: Double? =
            if (intent.hasExtra(EXTRA_AMOUNT)) intent.getDoubleExtra(EXTRA_AMOUNT, 0.0) else null

        setContent {
            SplitStayTheme {
                BudgetFormRoute(
                    householdId = householdId,
                    month = month,
                    //initialAmount = initialAmount,
                    onDone = { finish() },
                    onBack = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_HOUSEHOLD_ID = "HOUSEHOLD_ID"
        const val EXTRA_MONTH = "MONTH"
        const val EXTRA_AMOUNT = "AMOUNT"

        fun intent(
            context: Context,
            householdId: String,
            month: YearMonth,
            amount: Double? = null
        ): Intent = Intent(context, BudgetFormActivity::class.java).apply {
            putExtra(EXTRA_HOUSEHOLD_ID, householdId)
            putExtra(EXTRA_MONTH, month.toString())
            if (amount != null) putExtra(EXTRA_AMOUNT, amount)
        }
    }
}