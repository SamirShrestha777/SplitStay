package com.softwarica.splitstay.viewmodel.repayment

import com.softwarica.splitstay.model.Repayment
import com.softwarica.splitstay.model.RepaymentStatus
import com.softwarica.splitstay.repository.RepaymentError
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val historyZone: ZoneId = ZoneId.of("Asia/Kathmandu")
private val historyDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)

/** US-042: only a pending row (not awaiting approval, not rejected) offers Edit. */
internal fun canEditRepayment(item: RepaymentItem): Boolean =
    !item.awaitingApproval && !item.isRejected

/** Keeps only records of this household that [userId] sent or received. */
internal fun toHistoryItems(
    repayments: List<Repayment>,
    householdId: String,
    userId: String?
): List<RepaymentHistoryItem> {
    if (userId == null) return emptyList()

    return repayments
        .filter {
            it.householdId == householdId &&
                (it.fromUserId == userId || it.toUserId == userId)
        }
        .map {
            RepaymentHistoryItem(
                id = it.id,
                title = it.title,
                senderName = displayName(it.fromName, it.fromUserId == userId),
                recipientName = displayName(it.toName, it.toUserId == userId),
                amount = it.amount,
                dateLabel = historyDateLabel(it),
                status = it.status,
                sentByMe = it.fromUserId == userId,
                rejectionReason = it.rejectionReason
            )
        }
}

private fun displayName(name: String, isMe: Boolean): String {
    val base = name.ifBlank { "Unknown member" }
    return if (isMe) "$base (You)" else base
}

/** Paid date when the record is PAID and has one, otherwise the date it was recorded. */
internal fun historyDateLabel(repayment: Repayment): String {
    val paidAt = repayment.paidAt
    if (repayment.status == RepaymentStatus.PAID && paidAt != null && paidAt > 0) {
        // paid_at is a bigint; accept epoch seconds or milliseconds.
        val millis = if (paidAt < 100_000_000_000L) paidAt * 1000 else paidAt
        return "Paid " + format(Instant.ofEpochMilli(millis))
    }

    val created = repayment.createdAt
        ?.let { runCatching { OffsetDateTime.parse(it).toInstant() }.getOrNull() }
        ?: return "Date unavailable"
    return "Recorded " + format(created)
}

private fun format(instant: Instant): String =
    historyDateFormat.format(instant.atZone(historyZone))

internal fun historyErrorMessage(error: Throwable): String = when (error) {
    is RepaymentError.Network ->
        "Couldn't load payment history. Check your connection and try again."
    is RepaymentError.NotMember ->
        "You don't have permission to view repayments in this household."
    else ->
        "Couldn't load payment history. Please try again."
}
