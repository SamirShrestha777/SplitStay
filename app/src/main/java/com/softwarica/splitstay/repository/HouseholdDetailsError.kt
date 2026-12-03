package com.softwarica.splitstay.repository

/**
 * Sealed class representing possible errors from household detail operations.
 * The ViewModel maps these to user-friendly messages.
 */
sealed class HouseholdDetailsError : Exception() {

    /** The household was not found. */
    data object NotFound : HouseholdDetailsError()

    /** The current user is not allowed to perform this action. */
    data object NotAllowed : HouseholdDetailsError()

    /** The member still has unsettled dues and cannot be removed. */
    data object NotSettled : HouseholdDetailsError()

    /** The target user is the same as the current admin. */
    data object SameUser : HouseholdDetailsError()

    /** The household owner must transfer admin before leaving. */
    data object OwnerCannotLeave : HouseholdDetailsError()

    /** The current user is not a member of this household. */
    data object NotMember : HouseholdDetailsError()

    /** The current auth session is expired or invalid. */
    data object SessionInvalid : HouseholdDetailsError()

    /** Device is offline or the request timed out. */
    data object Network : HouseholdDetailsError()

    /** Any other unexpected error. */
    data object Unknown : HouseholdDetailsError()
}
