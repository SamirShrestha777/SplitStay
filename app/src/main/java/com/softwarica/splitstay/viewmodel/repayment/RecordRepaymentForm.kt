package com.softwarica.splitstay.viewmodel.repayment

import com.softwarica.splitstay.model.HouseholdMember

data class RecordRepaymentState(
    val recipients: List<HouseholdMember> = emptyList(),
    val isLoadingMembers: Boolean = true,
    val loadError: String? = null,
    val toUserId: String? = null,
    val amountText: String = "",
    val title: String = "",
    val recipientError: String? = null,
    val amountError: String? = null,
    val titleError: String? = null,
    val submitError: String? = null
)

/** Returns the state with field errors, and the amount only when the whole form is valid. */
internal fun validateRecordRepayment(form: RecordRepaymentState): Pair<RecordRepaymentState, Double?> {
    val parsed = EditRepaymentCoordinator.validateAndParseRepaymentAmount(form.amountText)
    val checked = form.copy(
        recipientError = if (form.recipients.none { it.userId == form.toUserId }) {
            "Choose who you are paying."
        } else {
            null
        },
        amountError = parsed.error,
        // The title is optional here; a blank one is saved as "Repayment".
        titleError = if (form.title.isBlank()) null else EditRepaymentCoordinator.validateRepaymentTitle(form.title),
        submitError = null
    )
    val valid = checked.recipientError == null &&
        checked.amountError == null &&
        checked.titleError == null
    return checked to if (valid) parsed.value?.toDouble() else null
}
