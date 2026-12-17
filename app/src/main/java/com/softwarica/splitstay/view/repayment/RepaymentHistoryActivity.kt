package com.softwarica.splitstay.view.repayment

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.softwarica.splitstay.navigation.AppNavigator
import com.softwarica.splitstay.view.household.HouseholdHostActivity

/**
 * Legacy Activity retained during migration. Forwards directly to HouseholdHostActivity
 * on the Repayments tab so no duplicate navbar or multi-Activity tab stack is created.
 */
class RepaymentHistoryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val householdId = intent.getStringExtra(HouseholdHostActivity.EXTRA_HOUSEHOLD_ID).orEmpty()
        AppNavigator.toRepaymentHistory(this, householdId, finishCurrent = true)
    }
}
