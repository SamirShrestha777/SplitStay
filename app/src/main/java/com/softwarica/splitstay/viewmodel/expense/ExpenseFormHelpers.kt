package com.softwarica.splitstay.viewmodel.expense

import com.softwarica.splitstay.model.HouseholdMember
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

enum class ExpenseFormField {
    Title,
    Amount,
    Participants
}

internal data class ExpenseAmountValidation(
    val value: BigDecimal?,
    val error: String?
)

internal data class ExpenseSplitPreview(
    val sharesByUserId: Map<String, String>,
    val totalSummary: String?
)

internal data class ExpenseSplitTotalCheck(
    val totalPaisa: Long,
    val sharesSumPaisa: Long,
    val hasSplits: Boolean,
    val isValid: Boolean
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
    if (!PLAIN_DECIMAL_AMOUNT_REGEX.matches(trimmed)) {
        return ExpenseAmountValidation(null, "Enter a valid amount")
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
    val negative = paisa < 0L
    val absPaisa = kotlin.math.abs(paisa)
    val rupees = absPaisa / 100
    val cents = absPaisa % 100
    val prefix = if (negative) "-NPR " else "NPR "
    return String.format(Locale.US, "%s%d.%02d", prefix, rupees, cents)
}

/**
 * Converts a monetary Double to exact integer paisa (1/100 NPR) using HALF_UP scaling at 2 decimals.
 */
internal fun toExpensePaisa(amount: Double): Long {
    if (amount.isNaN() || amount.isInfinite()) return 0L
    return BigDecimal.valueOf(amount)
        .setScale(2, RoundingMode.HALF_UP)
        .movePointRight(2)
        .longValueExact()
}

/**
 * Compares saved expense_split shares against expense.amount strictly in integer paisa so
 * IEEE-754 Double arithmetic never hides mismatches or causes false mismatch warnings.
 */
internal fun checkExpenseSplitTotal(
    expenseAmount: Double,
    splitShares: List<Double>
): ExpenseSplitTotalCheck {
    val totalFinite = !expenseAmount.isNaN() && !expenseAmount.isInfinite()
    val totalPaisa = if (totalFinite) toExpensePaisa(expenseAmount) else 0L

    var sharesSumPaisa = 0L
    var allSharesValid = true
    for (share in splitShares) {
        if (share.isNaN() || share.isInfinite() || share < 0.0) {
            allSharesValid = false
        } else {
            sharesSumPaisa += toExpensePaisa(share)
        }
    }

    val hasSplits = splitShares.isNotEmpty()
    val isValid = totalFinite &&
        totalPaisa > 0L &&
        hasSplits &&
        allSharesValid &&
        sharesSumPaisa == totalPaisa

    return ExpenseSplitTotalCheck(
        totalPaisa = totalPaisa,
        sharesSumPaisa = sharesSumPaisa,
        hasSplits = hasSplits,
        isValid = isValid
    )
}

/**
 * Formats an expense creation timestamp into relative/short date + local time in [zoneId].
 */
internal fun formatExpenseDateTime(
    raw: String,
    zoneId: ZoneId = ZoneId.systemDefault(),
    todayProvider: () -> LocalDate = { LocalDate.now(zoneId) }
): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return "Unknown time"

    val instant = parseExpenseInstant(trimmed) ?: return trimmed
    val zoned = instant.atZone(zoneId)
    val date = zoned.toLocalDate()
    val today = todayProvider()
    val dateLabel = when {
        date == today -> "Today"
        date == today.minusDays(1) -> "Yesterday"
        date.year == today.year -> DETAIL_SHORT_DATE_FORMATTER.format(zoned)
        else -> DETAIL_LONG_DATE_FORMATTER.format(zoned)
    }
    val timeLabel = DETAIL_TIME_FORMATTER.format(zoned)
    return "$dateLabel · $timeLabel"
}

private fun parseExpenseInstant(raw: String): Instant? {
    val spaceNormalized = raw.replace(' ', 'T')
    val offsetNormalized = SHORT_TZ_OFFSET_REGEX.replace(spaceNormalized) { match ->
        "${match.value}:00"
    }
    for (candidate in listOf(raw, spaceNormalized, offsetNormalized).distinct()) {
        try {
            return OffsetDateTime.parse(candidate).toInstant()
        } catch (_: DateTimeParseException) {
        }
        try {
            return Instant.parse(candidate)
        } catch (_: DateTimeParseException) {
        }
        try {
            return LocalDateTime.parse(candidate).toInstant(ZoneOffset.UTC)
        } catch (_: DateTimeParseException) {
        }
    }
    return null
}

private val DETAIL_SHORT_DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.US)
private val DETAIL_LONG_DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
private val DETAIL_TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("h:mm a", Locale.US)
private val SHORT_TZ_OFFSET_REGEX = Regex("[+-]\\d{2}$")
private val PLAIN_DECIMAL_AMOUNT_REGEX = Regex("^-?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)$")
private val MAX_EXPENSE_AMOUNT = BigDecimal("9999999999.99")
