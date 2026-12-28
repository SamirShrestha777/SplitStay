package com.softwarica.splitstay.viewmodel.repayment

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditRepaymentEligibilityTest {

    private val pending = RepaymentItem(
        id = "rep-1",
        name = "Nosin",
        initials = "N",
        description = "Your share of Water Bill",
        amount = 250.0
    )

    @Test
    fun pendingRepaymentCanBeEdited() {
        assertTrue(canEditRepayment(pending))
    }

    @Test
    fun awaitingApprovalRepaymentCannotBeEdited() {
        assertFalse(canEditRepayment(pending.copy(awaitingApproval = true)))
    }

    @Test
    fun rejectedRepaymentCannotBeEdited() {
        assertFalse(canEditRepayment(pending.copy(isRejected = true)))
    }
}
