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

    /** The selected participants are empty, duplicated, or not members of the household. */
    data object InvalidParticipants : ExpenseError()

    /** Device is offline or the request timed out. */
    data object Network : ExpenseError()

    /** Any other unexpected error. */
    data object Unknown : ExpenseError()
}
