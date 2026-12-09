package com.softwarica.splitstay.viewmodel.expense

import com.softwarica.splitstay.model.HouseholdMember
import java.math.BigDecimal
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import java.util.Locale

internal data class ExpenseAmountValidation(
    val value: BigDecimal?,
    val error: String?
)

internal data class ExpenseSplitPreview(
    val sharesByUserId: Map<String, String>,
    val totalSummary: String?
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
 * Parses an ISO-8601 `joined_at` timestamp into [Instant], returning `null` if blank or invalid.
 */
internal fun parseJoinedAtInstant(raw: String): Instant? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null

    val spaceNormalized = trimmed.replace(' ', 'T')
    val offsetNormalized = SHORT_TZ_OFFSET_REGEX.replace(spaceNormalized) { match ->
        "${match.value}:00"
    }

    for (candidate in listOf(trimmed, spaceNormalized, offsetNormalized).distinct()) {
        try {
            return OffsetDateTime.parse(candidate).toInstant()
        } catch (_: DateTimeParseException) {
        }
        try {
            return Instant.parse(candidate)
        } catch (_: DateTimeParseException) {
        }
    }
    return null
}

/**
 * Orders selected participants deterministically by `(joinedAt parsed as Instant, userId lowercase)`,
 * placing blank or unparsable `joinedAt` entries last. Matches the server's
 * `ORDER BY household_member.joined_at ASC, user_id ASC`, independent of UI admin-first or tap order.
 */
internal fun sortExpenseParticipants(
    members: List<HouseholdMember>,
    selectedIds: Set<String>
): List<HouseholdMember> {
    return members
        .asSequence()
        .filter { it.userId in selectedIds && it.userId.isNotBlank() }
        .distinctBy { it.userId }
        .map { member -> member to parseJoinedAtInstant(member.joinedAt) }
        .sortedWith(
            compareBy<Pair<HouseholdMember, Instant?>>(
                { it.second == null },
                { it.second },
                { it.first.userId.lowercase(Locale.ROOT) }
            )
        )
        .map { it.first }
        .toList()
}

/**
 * Computes exact equal shares in integer paisa (1/100 NPR) and the sum confirmation text.
 * Note: This share rule must stay aligned with the server `add_expense` and `edit_expense`
 * SQL functions: selected participants are sorted by `(joined_at Instant, user_id lowercase)`
 * and the first `r = totalPaisa % n` participants each receive `base + 1` paisa.
 */
internal fun computeExpenseSplitPreview(
    amountText: String,
    members: List<HouseholdMember>,
    selectedIds: Set<String>
): ExpenseSplitPreview {
    val parsed = validateAndParseExpenseAmount(amountText).value
    val sortedSelected = sortExpenseParticipants(members, selectedIds)

    if (parsed == null || sortedSelected.isEmpty()) {
        val shares = members.associate { member ->
            member.userId to if (member.userId in selectedIds) "NPR 0.00" else "Not included"
        }
        return ExpenseSplitPreview(sharesByUserId = shares, totalSummary = null)
    }

    val totalPaisa = parsed.movePointRight(2).longValueExact()
    val count = sortedSelected.size.toLong()
    val basePaisa = totalPaisa / count
    val remainder = (totalPaisa % count).toInt()

    val selectedShares = sortedSelected.mapIndexed { index, member ->
        val sharePaisa = if (index < remainder) basePaisa + 1L else basePaisa
        member.userId to formatExpenseNpr(sharePaisa)
    }.toMap()

    val sharesByUserId = members.associate { member ->
        member.userId to (selectedShares[member.userId] ?: "Not included")
    }
    return ExpenseSplitPreview(
        sharesByUserId = sharesByUserId,
        totalSummary = "Shares add up to ${formatExpenseNpr(totalPaisa)}"
    )
}

internal fun computeExpenseSharePreview(
    amountText: String,
    members: List<HouseholdMember>,
    selectedIds: Set<String>
): Map<String, String> = computeExpenseSplitPreview(amountText, members, selectedIds).sharesByUserId

internal fun formatExpenseNpr(paisa: Long): String {
    val rupees = paisa / 100
    val cents = paisa % 100
    return String.format(Locale.US, "NPR %d.%02d", rupees, cents)
}

private val SHORT_TZ_OFFSET_REGEX = Regex("[+-]\\d{2}$")
private val MAX_EXPENSE_AMOUNT = BigDecimal("9999999999.99")
