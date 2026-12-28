package com.softwarica.splitstay.viewmodel.repayment

data class EditRepaymentUiState(
    val isLoading: Boolean = true,
    val isReloading: Boolean = false,
    val loadError: String? = null,
    val recipientName: String = "",
    val expectedVersion: Int = 1,
    val title: String = "",
    val amountText: String = "",
    val titleError: String? = null,
    val amountError: String? = null,
    val submitError: String? = null,
    val isStaleConflict: Boolean = false,
    val isPermanentError: Boolean = false,
    val reloadedMessage: String? = null,
    val pendingRequestId: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
)
