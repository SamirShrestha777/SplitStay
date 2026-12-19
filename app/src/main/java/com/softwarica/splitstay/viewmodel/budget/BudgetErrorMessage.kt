
package com.softwarica.splitstay.viewmodel.budget

import com.softwarica.splitstay.repository.BudgetError

fun BudgetError.toMessage(): String = when (this) {
    BudgetError.Network ->
        "No connection. Check your internet and try again."

    BudgetError.NotMember ->
        "You are not a member of this household."

    BudgetError.NotOwner ->
        "Only the household admin can change budgets."

    BudgetError.PermissionDenied ->
        "You don't have permission to do that."

    BudgetError.AlreadyExists ->
        "A budget already exists for this month."

    BudgetError.InvalidAmount ->
        "Please enter a valid budget amount."

    BudgetError.NotFound ->
        "No budget was found for this month."

    BudgetError.Unknown ->
        "Something went wrong. Please try again."
}
