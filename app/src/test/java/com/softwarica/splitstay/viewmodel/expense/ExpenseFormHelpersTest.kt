package com.softwarica.splitstay.viewmodel.expense

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class ExpenseFormHelpersTest {

    // ── validateExpenseTitle ──────────────────────────────────────────────────

    @Test
    fun title_emptyAndWhitespace_areRejected() {
        assertEquals("Title is required", validateExpenseTitle(""))
        assertEquals("Title is required", validateExpenseTitle("   "))
    }

    @Test
    fun title_leadingTrailingSpaces_passesValidation() {
        assertNull(validateExpenseTitle("  Rent  "))
    }

    @Test
    fun title_hundredCharsAndPaddedHundredChars_passValidation() {
        val exact100 = "a".repeat(100)
        assertNull(validateExpenseTitle(exact100))
        assertNull(validateExpenseTitle("  $exact100  "))
    }

    @Test
    fun title_oneHundredOneChars_isRejected() {
        assertEquals(
            "Title must be 100 characters or fewer",
            validateExpenseTitle("a".repeat(101))
        )
    }

    // ── validateAndParseExpenseAmount ─────────────────────────────────────────

    @Test
    fun amount_emptyAndWhitespace_returnRequired() {
        listOf("", "   ").forEach { input ->
            val result = validateAndParseExpenseAmount(input)
            assertNull("Expected null value for '$input'", result.value)
            assertEquals("Amount is required", result.error)
        }
    }

    @Test
    fun amount_zeroAndNegativeValues_returnMustBeGreaterThanZero() {
        listOf("0", "0.00", "-5", "-0.01").forEach { input ->
            val result = validateAndParseExpenseAmount(input)
            assertNull("Expected null value for '$input'", result.value)
            assertEquals("Amount must be greater than 0", result.error)
        }
    }

    @Test
    fun amount_moreThanTwoDecimalPlaces_returnMaxTwoDecimals() {
        listOf("1.234", "1.200", "0.001").forEach { input ->
            val result = validateAndParseExpenseAmount(input)
            assertNull("Expected null value for '$input'", result.value)
            assertEquals("Amount can have at most 2 decimal places", result.error)
        }
    }

    @Test
    fun amount_exceedingMaxAllowed_returnExceedsMax() {
        listOf("10000000000", "10000000000.00").forEach { input ->
            val result = validateAndParseExpenseAmount(input)
            assertNull("Expected null value for '$input'", result.value)
            assertEquals("Amount exceeds the maximum allowed", result.error)
        }
    }

    @Test
    fun amount_nonPlainDecimalFormats_returnEnterValidAmount() {
        listOf(
            "1e5",
            "1E5",
            "+50",
            "1,000",
            "abc",
            "0x10",
            "10 00",
            "1.2.3",
            "٣"
        ).forEach { input ->
            val result = validateAndParseExpenseAmount(input)
            assertNull("Expected null value for '$input'", result.value)
            assertEquals("Enter a valid amount", result.error)
        }
    }

    @Test
    fun amount_validPlainDecimals_passAndParseExactBigDecimal() {
        assertEquals(
            ExpenseAmountValidation(BigDecimal("9999999999.99"), null),
            validateAndParseExpenseAmount("9999999999.99")
        )
        assertEquals(
            ExpenseAmountValidation(BigDecimal("50.25"), null),
            validateAndParseExpenseAmount(" 50.25 ")
        )
        assertEquals(
            ExpenseAmountValidation(BigDecimal(".5"), null),
            validateAndParseExpenseAmount(".5")
        )
        assertEquals(
            ExpenseAmountValidation(BigDecimal("5."), null),
            validateAndParseExpenseAmount("5.")
        )
    }
}
