package com.softwarica.splitstay.repository

/**
 * Typed errors for repayment operations.
 * ViewModels map these to user-friendly messages without exposing raw exceptions.
 */
sealed class RepaymentError : Exception() {

    /** Device is offline or the request timed out. Safe to retry with the same request ID. */
    data object Network : RepaymentError()

    /** The current user is not signed in or not a member of the household. */
    data object NotMember : RepaymentError()

    /** The target repayment record does not exist. */
    data object NotFound : RepaymentError()

    /** The repayment amount is invalid (must be > 0). */
    data object InvalidAmount : RepaymentError()

    /** The recipient is invalid or matches the sender (self-payment). */
    data object InvalidRecipient : RepaymentError()

    /** The repayment has already been processed or is in an incompatible status. */
    data object AlreadyProcessed : RepaymentError()

    /** A submission with this request ID was already processed or conflicted. */
    data object DuplicateRequest : RepaymentError()

    /** Another update landed on the server after this repayment was loaded. */
    data object StaleEdit : RepaymentError()

    /** Only the sender of the repayment may edit it. */
    data object NotSender : RepaymentError()

    /** The repayment title is empty or exceeds the allowed character limit. */
    data object InvalidTitle : RepaymentError()

    /** Only the recipient of the repayment may reject it. */
    data object NotRecipient : RepaymentError()

    /** The rejection reason is empty or too long. */
    data object InvalidReason : RepaymentError()

    /** Any other unexpected error. */
    data object Unknown : RepaymentError()
}
