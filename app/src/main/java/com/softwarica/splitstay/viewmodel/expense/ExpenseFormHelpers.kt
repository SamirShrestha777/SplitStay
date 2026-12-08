package com.softwarica.splitstay.viewmodel.expense

import com.softwarica.splitstay.model.HouseholdMember
import java.math.BigDecimal
import java.util.Locale

internal data class ExpenseAmountValidation(
    val value: BigDecimal?,
    val error: String?
)

internal fun validateExpenseTitle(title: String): String? {
    val trimmed = title.trim()
    return when {
        trimmed.isEmpty() -> "Title is required"
        trimmed.length > 100 -> "Title must be 100 characters or fewer"
        else -> null
    }
}

internal fun validateAndParseExpenseAmount(amountText: String): ExpenseAmountValidation {
    val trimmed = amountText.trim()
    if (trimmed.isEmpty()) {
        return ExpenseAmountValidation(null, "Amount is required")
    }
    val parsed = try {
        BigDecimal(trimmed)
    } catch (_: NumberFormatException) {
        return ExpenseAmountValidation(null, "Enter a valid amount")
    }
    if (parsed <= BigDecimal.ZERO) {
        return ExpenseAmountValidation(null, "Amount must be greater than 0")
    }
    if (parsed.scale() > 2) {
        return ExpenseAmountValidation(null, "Amount can have at most 2 decimal places")
    }
    if (parsed > MAX_EXPENSE_AMOUNT) {
        return ExpenseAmountValidation(null, "Amount exceeds the maximum allowed")
    }
    return ExpenseAmountValidation(parsed, null)
}

/**
 * Computes exact equal shares in paisa (1/100 NPR).
 * Note: This share rule must stay aligned with the server `add_expense` and `edit_expense`
 * SQL functions: participants follow household member list order and any rounding remainder
 * is assigned to the first selected participant.
 */
internal fun computeExpenseSharePreview(
    amountText: String,
    members: List<HouseholdMember>,
    selectedIds: Set<String>
): Map<String, String> {
    val parsed = validateAndParseExpenseAmount(amountText).value
    val orderedSelected = members
        .filter { it.userId in selectedIds }
        .distinctBy { it.userId }

    if (parsed == null || orderedSelected.isEmpty()) {
        return members.associate { member ->
            member.userId to if (member.userId in selectedIds) "NPR 0.00" else "Not included"
        }
    }

    val totalPaisa = parsed.movePointRight(2).longValueExact()
    val count = orderedSelected.size.toLong()
    val basePaisa = totalPaisa / count
    val remainder = totalPaisa % count

    val selectedShares = orderedSelected.mapIndexed { index, member ->
        val sharePaisa = if (index == 0) basePaisa + remainder else basePaisa
        member.userId to formatExpenseNpr(sharePaisa)
    }.toMap()

    return members.associate { member ->
        member.userId to (selectedShares[member.userId] ?: "Not included")
    }
}

internal fun formatExpenseNpr(paisa: Long): String {
    val rupees = paisa / 100
    val cents = paisa % 100
    return String.format(Locale.US, "NPR %d.%02d", rupees, cents)
}

private val MAX_EXPENSE_AMOUNT = BigDecimal("9999999999.99")
