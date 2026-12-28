package com.softwarica.splitstay.viewmodel.repayment

import com.softwarica.splitstay.repository.RepaymentError
import com.softwarica.splitstay.repository.RepaymentRepository

sealed interface ConfirmOutcome {
    data object Success : ConfirmOutcome

    /** Not confirmed, or the reply was lost: show the message and reload. */
    data class Failure(val message: String) : ConfirmOutcome
}

class ConfirmRepaymentCoordinator(private val repository: RepaymentRepository) {

    /** Only an incoming request that is waiting for a decision, with nothing else in progress. */
    fun canConfirm(item: RepaymentItem, state: RepaymentUiState): Boolean =
        state.busyItemId == null &&
            !state.isSubmitting &&
            state.youAreOwed.any { it.id == item.id && it.awaitingApproval }

    suspend fun submit(item: RepaymentItem): ConfirmOutcome =
        repository.approvePayment(item.id).fold(
            onSuccess = { ConfirmOutcome.Success },
            onFailure = { error ->
                ConfirmOutcome.Failure(
                    when (error) {
                        is RepaymentError.Network ->
                            "Connection interrupted. Check the list before trying again."
                        is RepaymentError.AlreadyProcessed ->
                            "This repayment has already been processed."
                        is RepaymentError.NotRecipient ->
                            "Only the member receiving this repayment can confirm it."
                        else -> friendlyRepaymentError(error)
                    }
                )
            }
        )
}
