package com.softwarica.splitstay.viewmodel.repayment

import com.softwarica.splitstay.repository.RepaymentError
import com.softwarica.splitstay.repository.RepaymentRepository

const val MAX_REJECTION_REASON_LENGTH = 200

data class RejectDialogState(
    val item: RepaymentItem,
    val reason: String = "",
    val reasonError: String? = null,
    val submitError: String? = null,
    val isSubmitting: Boolean = false
)

sealed interface RejectOutcome {
    data object Success : RejectOutcome

    /** Keep the dialog and typed reason so the user can try again. */
    data class Retry(val message: String) : RejectOutcome

    /** Retrying cannot help: close the dialog and reload. */
    data class Close(val message: String) : RejectOutcome
}

class RejectRepaymentCoordinator(private val repository: RepaymentRepository) {

    /** Returns null for a duplicate tap, otherwise the next dialog state. */
    fun prepare(dialog: RejectDialogState): RejectDialogState? {
        if (dialog.isSubmitting) return null

        val reason = dialog.reason.trim()
        val error = when {
            reason.isEmpty() -> "Enter a reason for rejecting."
            reason.length > MAX_REJECTION_REASON_LENGTH ->
                "Keep the reason within $MAX_REJECTION_REASON_LENGTH characters."
            else -> null
        }

        return dialog.copy(
            reasonError = error,
            submitError = null,
            isSubmitting = error == null
        )
    }

    suspend fun submit(dialog: RejectDialogState): RejectOutcome =
        repository.rejectRepayment(dialog.item.id, dialog.reason.trim()).fold(
            onSuccess = { RejectOutcome.Success },
            onFailure = { error ->
                when (error) {
                    is RepaymentError.Network -> RejectOutcome.Retry(
                        "Connection interrupted. Tap Retry to try again safely."
                    )

                    is RepaymentError.AlreadyProcessed -> RejectOutcome.Close(
                        "This repayment has already been processed."
                    )

                    is RepaymentError.NotRecipient,
                    is RepaymentError.NotMember,
                    is RepaymentError.NotFound ->
                        RejectOutcome.Close(friendlyRepaymentError(error))

                    else -> RejectOutcome.Retry(friendlyRepaymentError(error))
                }
            }
        )
}
