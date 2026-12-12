package com.softwarica.splitstay.view.expense

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.softwarica.splitstay.view.household.CardBackground
import com.softwarica.splitstay.view.household.ErrorRed
import com.softwarica.splitstay.view.household.InputBorder
import com.softwarica.splitstay.view.household.MemberBadgeBackground
import com.softwarica.splitstay.view.household.MemberBadgeText
import com.softwarica.splitstay.view.household.PrimaryGreen
import com.softwarica.splitstay.view.household.ScreenBackground
import com.softwarica.splitstay.view.household.SubtitleGray
import com.softwarica.splitstay.view.household.TitleColor
import com.softwarica.splitstay.viewmodel.expense.ExpenseDetailExcludedMemberUi
import com.softwarica.splitstay.viewmodel.expense.ExpenseDetailParticipantUi
import com.softwarica.splitstay.viewmodel.expense.ExpenseDetailUiState
import kotlinx.coroutines.launch

@Composable
fun ExpenseDetailScreen(
    uiState: ExpenseDetailUiState,
    isActionInFlight: Boolean = false,
    onRetryClick: () -> Unit = {},
    onReloadClick: () -> Unit = {},
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onBackToHistoryClick: () -> Unit = {},
    onSnackbarShown: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val actionsEnabled = !uiState.isLoading && !uiState.isReloading && !isActionInFlight

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        onSnackbarShown()
        coroutineScope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    enabled = !uiState.isReloading && !isActionInFlight,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TitleColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "Expense detail",
                    color = TitleColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                )
            }

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = PrimaryGreen,
                            modifier = Modifier.size(40.dp),
                            strokeWidth = 3.dp
                        )
                    }
                }

                uiState.loadError != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = uiState.loadError,
                                color = SubtitleGray,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 32.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = if (uiState.isPermanentError) {
                                    onBackToHistoryClick
                                } else {
                                    onRetryClick
                                },
                                enabled = !isActionInFlight,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryGreen,
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    text = if (uiState.isPermanentError) "Back to history" else "Retry",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))

                        // ── Expense summary card ─────────────────────────────────
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(CardBackground)
                                .border(1.dp, InputBorder, RoundedCornerShape(16.dp))
                                .padding(18.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(PrimaryGreen.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                                        contentDescription = null,
                                        tint = PrimaryGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                if (uiState.householdName.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = uiState.householdName,
                                        color = SubtitleGray,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = uiState.title,
                                color = TitleColor,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = uiState.formattedAmount,
                                color = PrimaryGreen,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = uiState.formattedDateTime,
                                color = SubtitleGray,
                                fontSize = 13.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        // ── Paid by card ─────────────────────────────────────────
                        Text(
                            text = "PAID BY",
                            color = PrimaryGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        PaidByCard(
                            payerName = uiState.payerName,
                            isCurrentUser = uiState.isPayerCurrentUser,
                            isPayerInSplit = uiState.isPayerInSplit
                        )

                        if (uiState.shareMismatchError != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            SplitMismatchBanner(
                                message = uiState.shareMismatchError,
                                isReloading = uiState.isReloading,
                                enabled = !uiState.isReloading && !isActionInFlight,
                                onReloadClick = onReloadClick
                            )
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        // ── Split between section ────────────────────────────────
                        Text(
                            text = "SPLIT BETWEEN",
                            color = PrimaryGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val participantCount = uiState.includedParticipants.size
                        Text(
                            text = "$participantCount " +
                                if (participantCount == 1) "participant" else "participants",
                            color = SubtitleGray,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (uiState.includedParticipants.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(CardBackground)
                                    .border(1.dp, InputBorder, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = "No participants recorded in this split.",
                                    color = SubtitleGray,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            uiState.includedParticipants.forEach { participant ->
                                key(participant.userId) {
                                    IncludedParticipantRow(participant = participant)
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }

                        val totalSummary = uiState.sharesTotalSummary
                        if (uiState.shareMismatchError == null && totalSummary != null) {
                            ExpenseSharesTotalNote(summary = totalSummary)
                        }

                        // ── Not in this split group ──────────────────────────────
                        if (uiState.notInSplitMembers.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = "Not in this split",
                                color = SubtitleGray,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            uiState.notInSplitMembers.forEach { member ->
                                key(member.userId) {
                                    ExcludedMemberRow(member = member)
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }

                        // ── Payer-only Edit & Delete actions ─────────────────────
                        if (uiState.canModify) {
                            Spacer(modifier = Modifier.height(22.dp))

                            Button(
                                onClick = onEditClick,
                                enabled = actionsEnabled,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryGreen,
                                    contentColor = Color.White,
                                    disabledContainerColor = PrimaryGreen.copy(alpha = 0.5f),
                                    disabledContentColor = Color.White.copy(alpha = 0.7f)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Edit expense",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedButton(
                                onClick = onDeleteClick,
                                enabled = actionsEnabled,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (actionsEnabled) ErrorRed else ErrorRed.copy(alpha = 0.4f)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = if (actionsEnabled) ErrorRed else ErrorRed.copy(alpha = 0.4f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Delete expense",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (actionsEnabled) ErrorRed else ErrorRed.copy(alpha = 0.4f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = TitleColor,
                contentColor = Color.White,
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

@Composable
private fun PaidByCard(
    payerName: String,
    isCurrentUser: Boolean,
    isPayerInSplit: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBackground)
            .border(1.dp, InputBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(PrimaryGreen, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = payerName.firstOrNull()?.uppercase() ?: "?",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            MemberNameText(
                displayName = payerName,
                isCurrentUser = isCurrentUser,
                color = TitleColor,
                fontWeight = FontWeight.SemiBold
            )
            if (!isPayerInSplit) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Paid the full amount - not included in split",
                    color = SubtitleGray,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        RolePill(
            label = "Payer",
            backgroundColor = PrimaryGreen.copy(alpha = 0.1f),
            textColor = PrimaryGreen
        )
    }
}

@Composable
private fun SplitMismatchBanner(
    message: String,
    isReloading: Boolean,
    enabled: Boolean,
    onReloadClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardBackground)
            .border(
                width = 1.dp,
                color = ErrorRed.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = message,
            color = ErrorRed,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        OutlinedButton(
            onClick = onReloadClick,
            enabled = enabled,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, PrimaryGreen),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            if (isReloading) {
                CircularProgressIndicator(
                    color = PrimaryGreen,
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = "Reload",
                    color = PrimaryGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun IncludedParticipantRow(participant: ExpenseDetailParticipantUi) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBackground)
            .border(1.dp, PrimaryGreen.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(PrimaryGreen.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = participant.displayName.firstOrNull()?.uppercase() ?: "?",
                color = PrimaryGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MemberNameText(
                displayName = participant.displayName,
                isCurrentUser = participant.isCurrentUser,
                color = TitleColor,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (participant.isPayer) {
                RolePill(
                    label = "Payer",
                    backgroundColor = PrimaryGreen.copy(alpha = 0.1f),
                    textColor = PrimaryGreen
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = participant.formattedShare,
            color = PrimaryGreen,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ExcludedMemberRow(member: ExpenseDetailExcludedMemberUi) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBackground.copy(alpha = 0.7f))
            .border(1.dp, InputBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(MemberBadgeBackground, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = member.displayName.firstOrNull()?.uppercase() ?: "?",
                color = MemberBadgeText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MemberNameText(
                displayName = member.displayName,
                isCurrentUser = member.isCurrentUser,
                color = SubtitleGray,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (member.isPayer) {
                RolePill(
                    label = "Payer",
                    backgroundColor = MemberBadgeBackground,
                    textColor = MemberBadgeText
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = "Not included",
            color = SubtitleGray,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun MemberNameText(
    displayName: String,
    isCurrentUser: Boolean,
    color: Color,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = color, fontWeight = fontWeight)) {
                append(displayName)
            }
            if (isCurrentUser) {
                withStyle(SpanStyle(color = SubtitleGray, fontWeight = FontWeight.Normal)) {
                    append(" (You)")
                }
            }
        },
        fontSize = 15.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun RolePill(
    label: String,
    backgroundColor: Color,
    textColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
