package com.softwarica.splitstay.repository

/**
 * Sealed class representing possible errors from expense operations.
 * The ViewModel maps these to user-friendly messages.
 */
sealed class ExpenseError : Exception() {

    /** The current user is not a member of the household. */
    data object NotMember : ExpenseError()

    /** The expense amount is invalid (must be > 0 with max 2 decimals). */
    data object InvalidAmount : ExpenseError()

    /** The expense title is empty or exceeds the allowed character limit. */
    data object InvalidTitle : ExpenseError()

    /** The selected participants are empty, duplicated, or not members of the household. */
    data object InvalidParticipants : ExpenseError()

    /** Another update landed on the server after this expense was loaded. */
    data object StaleEdit : ExpenseError()

    /** The requested expense does not exist in this household. */
    data object NotFound : ExpenseError()

    /** Only the payer who created the expense may edit it. */
    data object NotPayer : ExpenseError()

    /** The expense has repayments awaiting approval or already paid and cannot be edited. */
    data object RepaymentLocked : ExpenseError()

    /** Device is offline or the request timed out. */
    data object Network : ExpenseError()

    /** Any other unexpected error. */
    data object Unknown : ExpenseError()
}
