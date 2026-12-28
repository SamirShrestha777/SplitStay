package com.softwarica.splitstay.viewmodel.repayment

import com.softwarica.splitstay.repository.RepaymentError
import com.softwarica.splitstay.repository.RepaymentRepository
import java.math.BigDecimal
import java.util.Locale
import java.util.UUID

/**
 * Pure Kotlin state & validation coordinator for editing a pending repayment.
 * Handles field validation, optimistic concurrency (expectedVersion), reload on conflict,
 * and US-048 requestId reuse across network retries.
 */
class EditRepaymentCoordinator(
    private val householdId: String,
    private val repaymentId: String,
    private val repository: RepaymentRepository,
    private val requestIdGenerator: () -> String = { UUID.randomUUID().toString() }
) {
    suspend fun load(
        current: EditRepaymentUiState,
        isConflictReload: Boolean = false
    ): EditRepaymentUiState {
        val result = repository.getRepaymentForEdit(householdId, repaymentId)
        return result.fold(
            onSuccess = { repayment ->
                current.copy(
                    isLoading = false,
                    isReloading = false,
                    loadError = null,
                    recipientName = repayment.toName,
                    expectedVersion = repayment.version,
                    title = repayment.title,
                    amountText = formatAmountForInput(repayment.amount),
                    titleError = null,
                    amountError = null,
                    submitError = null,
                    isStaleConflict = false,
                    isPermanentError = false,
                    reloadedMessage = if (isConflictReload) {
                        "Loaded the latest repayment details."
                    } else {
                        null
                    },
                    pendingRequestId = null
                )
            },
            onFailure = { error ->
                val permanent = isPermanentEditError(error)
                val message = friendlyRepaymentError(error)
                if (!isConflictReload) {
                    current.copy(
                        isLoading = false,
                        isReloading = false,
                        isPermanentError = permanent,
                        loadError = if (error is RepaymentError.Network) {
                            LOAD_NETWORK_ERROR
                        } else {
                            message
                        }
                    )
                } else if (permanent) {
                    current.copy(
                        isLoading = false,
                        isReloading = false,
                        isStaleConflict = false,
                        isPermanentError = true,
                        submitError = null,
                        loadError = message
                    )
                } else {
                    current.copy(
                        isReloading = false,
                        isPermanentError = false,
                        submitError = message
                    )
                }
            }
        )
    }

    suspend fun save(
        current: EditRepaymentUiState,
        onStateChange: (EditRepaymentUiState) -> Unit
    ): EditRepaymentUiState {
        if (
            current.isSaving ||
            current.isLoading ||
            current.isReloading ||
            current.isStaleConflict ||
            current.isPermanentError
        ) {
            return current
        }

        val titleError = validateRepaymentTitle(current.title)
        val parsedAmount = validateAndParseRepaymentAmount(current.amountText)
        if (titleError != null || parsedAmount.error != null || parsedAmount.value == null) {
            val invalid = current.copy(
                titleError = titleError,
                amountError = parsedAmount.error
            )
            onStateChange(invalid)
            return invalid
        }

        val requestId = current.pendingRequestId ?: requestIdGenerator()
        val saving = current.copy(
            isSaving = true,
            submitError = null,
            isStaleConflict = false,
            reloadedMessage = null,
            pendingRequestId = requestId
        )
        onStateChange(saving)

        val result = repository.editPendingRepayment(
            householdId = householdId,
            repaymentId = repaymentId,
            title = current.title.trim(),
            amount = parsedAmount.value.toDouble(),
            expectedVersion = current.expectedVersion,
            requestId = requestId
        )

        val finalState = result.fold(
            onSuccess = { updated ->
                saving.copy(
                    expectedVersion = updated.version,
                    title = updated.title,
                    amountText = formatAmountForInput(updated.amount),
                    isSaving = false,
                    isStaleConflict = false,
                    submitError = null,
                    pendingRequestId = null,
                    isSaved = true
                )
            },
            onFailure = { error ->
                when (error) {
                    is RepaymentError.StaleEdit -> saving.copy(
                        isSaving = false,
                        isStaleConflict = true,
                        isPermanentError = false,
                        pendingRequestId = null,
                        submitError = friendlyRepaymentError(error)
                    )

                    is RepaymentError.Network -> saving.copy(
                        isSaving = false,
                        isStaleConflict = false,
                        isPermanentError = false,
                        pendingRequestId = requestId,
                        submitError = friendlyRepaymentError(error)
                    )

                    else -> saving.copy(
                        isSaving = false,
                        isStaleConflict = false,
                        isPermanentError = isPermanentEditError(error),
                        pendingRequestId = null,
                        submitError = friendlyRepaymentError(error)
                    )
                }
            }
        )
        onStateChange(finalState)
        return finalState
    }

    companion object {
        const val LOAD_NETWORK_ERROR =
            "Couldn't load this repayment. Check your connection and try again."

        private val MAX_AMOUNT = BigDecimal("1000000.00")

        fun isPermanentEditError(error: Throwable): Boolean = when (error) {
            is RepaymentError.NotSender,
            is RepaymentError.AlreadyProcessed,
            is RepaymentError.NotFound,
            is RepaymentError.NotMember -> true
            else -> false
        }

        fun validateRepaymentTitle(title: String): String? {
            val trimmed = title.trim()
            return when {
                trimmed.isEmpty() -> "Title is required"
                trimmed.length > 100 -> "Title must be 100 characters or fewer"
                else -> null
            }
        }

        data class ParsedAmount(val value: BigDecimal?, val error: String?)

        fun validateAndParseRepaymentAmount(raw: String): ParsedAmount {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ParsedAmount(null, "Amount is required")
            val parsed = trimmed.toBigDecimalOrNull()
                ?: return ParsedAmount(null, "Enter a valid amount")
            if (parsed <= BigDecimal.ZERO) {
                return ParsedAmount(null, "Amount must be greater than 0")
            }
            if (parsed.scale() > 2) {
                return ParsedAmount(null, "Amount can have at most 2 decimal places")
            }
            if (parsed > MAX_AMOUNT) {
                return ParsedAmount(null, "Amount is too large")
            }
            return ParsedAmount(parsed, null)
        }

        fun formatAmountForInput(amount: Double): String {
            return if (amount % 1.0 == 0.0) {
                String.format(Locale.US, "%.0f", amount)
            } else {
                String.format(Locale.US, "%.2f", amount)
            }
        }
    }
}
