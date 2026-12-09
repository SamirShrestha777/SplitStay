package com.softwarica.splitstay.viewmodel.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.model.ExpenseHistoryItem
import com.softwarica.splitstay.repository.ExpenseError
import com.softwarica.splitstay.repository.ExpenseRepository
import com.softwarica.splitstay.repository.ExpenseRepositoryImpl
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale


class ExpenseHistoryViewModel(
    private val householdId: String,
    private val repository: ExpenseRepository = ExpenseRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExpenseHistoryUiState())
    val uiState: StateFlow<ExpenseHistoryUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null
    private var nextOffset: Int = 0
    private var generation: Long = 0L
    private var lastReloadNanos: Long = 0L

    init {
        reload(showFullScreenLoadingIfEmpty = true)
    }

    /**
     * Explicitly reloads page 0 from Supabase, clearing pagination offset.
     */
    fun reload(showFullScreenLoadingIfEmpty: Boolean = true) {
        loadMoreJob?.cancel()
        loadMoreJob = null
        loadJob?.cancel()

        val requestGen = ++generation
        lastReloadNanos = System.nanoTime()

        loadJob = viewModelScope.launch {
            val hasExisting = _uiState.value.expenses.isNotEmpty()
            _uiState.update { current ->
                current.copy(
                    isLoading = !hasExisting && showFullScreenLoadingIfEmpty,
                    isRefreshing = hasExisting,
                    isLoadingMore = false,
                    errorMessage = if (hasExisting) current.errorMessage else null,
                    loadMoreError = null
                )
            }

            repository.getExpenseHistoryPage(
                householdId = householdId,
                offset = 0,
                pageSize = ExpenseRepository.DEFAULT_PAGE_SIZE
            ).fold(
                onSuccess = { page ->
                    if (requestGen != generation) return@fold
                    nextOffset = page.nextOffset
                    val currentUserId = repository.currentUserId()
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            hasMore = page.hasMore,
                            expenses = page.items.map { toRowUi(it, currentUserId) },
                            errorMessage = null,
                            loadMoreError = null
                        )
                    }
                },
                onFailure = { error ->
                    if (requestGen != generation) return@fold
                    val message = friendlyErrorMessage(error)
                    _uiState.update { current ->
                        if (current.expenses.isEmpty()) {
                            current.copy(
                                isLoading = false,
                                isRefreshing = false,
                                errorMessage = message
                            )
                        } else {
                            current.copy(
                                isLoading = false,
                                isRefreshing = false,
                                errorMessage = null,
                                snackbarMessage = message
                            )
                        }
                    }
                }
            )
        }
    }

    /**
     * Refreshes the list when returning to the screen, skipping a duplicate fetch if a reload
     * already started within the immediate transition window.
     */
    fun onResumeRefresh() {
        val elapsedNanos = System.nanoTime() - lastReloadNanos
        if (elapsedNanos in 0L until RESUME_DEBOUNCE_NANOS) return
        reload(showFullScreenLoadingIfEmpty = _uiState.value.expenses.isEmpty())
    }

    /**
     * Called when AddExpenseActivity returns with RESULT_OK.
     */
    fun onExpenseAdded() {
        _uiState.update { it.copy(snackbarMessage = "Expense added") }
        reload(showFullScreenLoadingIfEmpty = true)
    }

    /**
     * Called when EditExpenseActivity returns with RESULT_OK.
     */
    fun onExpenseUpdated() {
        _uiState.update { it.copy(snackbarMessage = "Expense updated") }
        reload(showFullScreenLoadingIfEmpty = true)
    }

    /**
     * Called when DeleteExpenseActivity returns with RESULT_OK.
     */
    fun onExpenseDeleted() {
        _uiState.update { it.copy(snackbarMessage = "Expense deleted") }
        reload(showFullScreenLoadingIfEmpty = true)
    }

    /**
     * Loads the next page when the user scrolls near the bottom of the list.
     */
    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isRefreshing || state.isLoadingMore || !state.hasMore) return
        if (state.loadMoreError != null) return
        fetchNextPage()
    }

    /**
     * Retries loading the next page after an inline pagination error.
     */
    fun retryLoadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isRefreshing || state.isLoadingMore || !state.hasMore) return
        fetchNextPage()
    }

    fun onSnackbarMessageShown() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun fetchNextPage() {
        val requestGen = generation
        val offsetToLoad = nextOffset

        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, loadMoreError = null) }

            repository.getExpenseHistoryPage(
                householdId = householdId,
                offset = offsetToLoad,
                pageSize = ExpenseRepository.DEFAULT_PAGE_SIZE
            ).fold(
                onSuccess = { page ->
                    if (requestGen != generation) return@fold
                    nextOffset = page.nextOffset
                    val currentUserId = repository.currentUserId()
                    val newRows = page.items.map { toRowUi(it, currentUserId) }
                    _uiState.update { current ->
                        current.copy(
                            isLoadingMore = false,
                            hasMore = page.hasMore,
                            expenses = (current.expenses + newRows).distinctBy { it.id },
                            loadMoreError = null
                        )
                    }
                },
                onFailure = { error ->
                    if (requestGen != generation) return@fold
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            loadMoreError = friendlyErrorMessage(error)
                        )
                    }
                }
            )
        }
    }

    private fun toRowUi(
        item: ExpenseHistoryItem,
        currentUserId: String?
    ): ExpenseHistoryRowUi {
        val paidByMe = !currentUserId.isNullOrBlank() && item.paidBy == currentUserId
        return ExpenseHistoryRowUi(
            id = item.id,
            title = item.title,
            formattedAmount = formatAmountNpr(item.amount),
            payerName = if (paidByMe) "You" else item.payerName.ifBlank { "Unknown" },
            formattedDateTime = formatTimestamp(item.createdAt),
            canEdit = paidByMe
        )
    }

    private fun formatAmountNpr(amount: Double): String {
        if (amount.isNaN() || amount.isInfinite()) return "NPR 0.00"
        val decimal = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP)
        // Whole amounts read "NPR 18,000"; fractional ones keep two decimals ("NPR 840.50").
        val pattern = if (decimal.stripTrailingZeros().scale() <= 0) "#,##0" else "#,##0.00"
        val formatter = DecimalFormat(pattern, DecimalFormatSymbols(Locale.US))
        return "NPR ${formatter.format(decimal)}"
    }

    private fun formatTimestamp(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "Unknown time"

        val instant = parseInstant(trimmed) ?: return trimmed
        val zoned = instant.atZone(ZoneId.systemDefault())
        val date = zoned.toLocalDate()
        val today = LocalDate.now(zoned.zone)
        return when {
            date == today -> "Today"
            date == today.minusDays(1) -> "Yesterday"
            date.year == today.year -> SHORT_DATE_FORMATTER.format(zoned)
            else -> LONG_DATE_FORMATTER.format(zoned)
        }
    }

    private fun parseInstant(raw: String): Instant? {
        val isoSpaceNormalized = raw.replace(' ', 'T')
        val offsetNormalized = SHORT_TZ_OFFSET_REGEX.replace(isoSpaceNormalized) { match ->
            "${match.value}:00"
        }

        val candidates = listOf(raw, isoSpaceNormalized, offsetNormalized).distinct()
        for (candidate in candidates) {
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

    private fun friendlyErrorMessage(error: Throwable): String {
        return when (error) {
            is ExpenseError.NotMember ->
                "You don't have access to this household's expenses."
            is ExpenseError.Network ->
                "Couldn't load expenses. Check your connection and try again."
            else ->
                "Something went wrong while loading expenses. Try again."
        }
    }

    class Factory(private val householdId: String) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExpenseHistoryViewModel(householdId = householdId) as T
        }
    }

    private companion object {
        const val RESUME_DEBOUNCE_NANOS = 500_000_000L
        val SHORT_TZ_OFFSET_REGEX = Regex("[+-]\\d{2}$")
        val SHORT_DATE_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("d MMM", Locale.US)
        val LONG_DATE_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
    }
}