package com.softwarica.splitstay.view.household

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.softwarica.splitstay.navigation.AppNavigator

/**
 * Legacy Activity retained during migration. Forwards directly to HouseholdHostActivity
 * on the Overview tab so no duplicate navbar or multi-Activity tab stack is created.
 */
class HouseholdOverviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val householdId = intent.getStringExtra(HouseholdHostActivity.EXTRA_HOUSEHOLD_ID).orEmpty()
        AppNavigator.toHouseholdOverview(this, householdId, finishCurrent = true)
    }
}
