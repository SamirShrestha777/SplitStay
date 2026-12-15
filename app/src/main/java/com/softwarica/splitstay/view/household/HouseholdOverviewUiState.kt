package com.softwarica.splitstay.view.household

data class RecentExpenseItem(
    val id: String,
    val title: String,
    val payerName: String,
    val paidByMe: Boolean,
    val createdAt: String,
    val amount: Double,
    val youOwe: Double,
    val owedToYou: Double
)

data class HouseholdOverviewUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val householdId: String? = null,
    val householdName: String = "",
    val userName: String = "",
    val totalYouOwe: Double = 0.0,
    val totalOwedToYou: Double = 0.0,
    val spentThisMonth: Double = 0.0,
    val budgetLimit: Double? = null,
    val recentExpenses: List<RecentExpenseItem> = emptyList(),
    val hasUnreadNotifications: Boolean = false
)
