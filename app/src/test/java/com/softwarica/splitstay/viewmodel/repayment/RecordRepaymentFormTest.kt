package com.softwarica.splitstay.viewmodel.repayment

import com.softwarica.splitstay.model.HouseholdMember
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RecordRepaymentFormTest {

    private val form = RecordRepaymentState(
        recipients = listOf(HouseholdMember(userId = "u2", name = "Ram")),
        isLoadingMembers = false,
        toUserId = "u2",
        amountText = "250.50"
    )

    @Test
    fun validFormWithoutTitle_returnsAmount() {
        assertEquals(250.50, validateRecordRepayment(form).second!!, 0.001)
    }

    @Test
    fun recipientOutsideList_isRejected() {
        val (checked, amount) = validateRecordRepayment(form.copy(toUserId = "me"))

        assertNull(amount)
        assertNotNull(checked.recipientError)
    }

    @Test
    fun zeroOrBlankAmount_isRejected() {
        listOf("", "0").forEach {
            val (checked, amount) = validateRecordRepayment(form.copy(amountText = it))

            assertNull(amount)
            assertNotNull(checked.amountError)
        }
    }
}
