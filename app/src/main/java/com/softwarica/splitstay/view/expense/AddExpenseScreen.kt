package com.softwarica.splitstay.view.expense

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.model.HouseholdMember
import com.softwarica.splitstay.viewmodel.expense.AddExpenseUiState
import com.softwarica.splitstay.viewmodel.expense.AddExpenseViewModel
import com.softwarica.splitstay.viewmodel.expense.ExpenseFormField

private val ExpenseScreenBackground = Color(0xFFFBF6EA)
private val ExpenseTitleColor = Color(0xFF17372F)
private val ExpensePrimaryGreen = Color(0xFF0F5F57)
private val ExpenseSubtitleGray = Color(0xFF6B7A74)
private val ExpenseCardBackground = Color(0xFFFFFFFF)
private val ExpenseInputBorder = Color(0xFFEADFC8)
private val ExpenseErrorRed = Color(0xFFC0392B)

// ── Route (stateful wrapper) ───────────────────────────────────────────────────

@Composable
fun AddExpenseRoute(
    householdId: String,
    onBackClick: () -> Unit = {},
    onSaved: () -> Unit = {}
) {
    val viewModel: AddExpenseViewModel = viewModel(
        factory = AddExpenseViewModel.Factory(householdId)
    )
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onSaved()
        }
    }

    AddExpenseScreen(
        uiState = uiState,
        onTitleChange = viewModel::onTitleChange,
        onAmountChange = viewModel::onAmountChange,
        onToggleParticipant = viewModel::onToggleParticipant,
        onSelectAllParticipants = viewModel::onSelectAllParticipants,
        onClearParticipants = viewModel::onClearParticipants,
        onInvalidFieldFocused = viewModel::onInvalidFieldFocused,
        onSaveClick = viewModel::onSaveClick,
        onRetryClick = viewModel::retryLoad,
        onBackClick = onBackClick
    )
}

// ── Screen (stateless) ─────────────────────────────────────────────────────────

@Composable
fun AddExpenseScreen(
    uiState: AddExpenseUiState,
    onTitleChange: (String) -> Unit = {},
    onAmountChange: (String) -> Unit = {},
    onToggleParticipant: (String) -> Unit = {},
    onSelectAllParticipants: () -> Unit = {},
    onClearParticipants: () -> Unit = {},
    onInvalidFieldFocused: () -> Unit = {},
    onSaveClick: () -> Unit = {},
    onRetryClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ExpenseCardBackground,
        unfocusedContainerColor = ExpenseCardBackground,
        errorContainerColor = ExpenseCardBackground,
        focusedBorderColor = ExpensePrimaryGreen,
        unfocusedBorderColor = ExpenseInputBorder,
        errorBorderColor = ExpenseErrorRed,
        focusedTextColor = ExpenseTitleColor,
        unfocusedTextColor = ExpenseTitleColor
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExpenseScreenBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // ── Top bar ─────────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                enabled = !uiState.isSaving,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = ExpenseTitleColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = "Add expense",
                color = ExpenseTitleColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
            )
        }

        when {
            uiState.isLoadingMembers -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = ExpensePrimaryGreen,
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
                            color = ExpenseSubtitleGray,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onRetryClick,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExpensePrimaryGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "Try again",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }

            else -> {
                val titleFocusRequester = remember { FocusRequester() }
                val amountFocusRequester = remember { FocusRequester() }
                val titleBringIntoView = remember { BringIntoViewRequester() }
                val amountBringIntoView = remember { BringIntoViewRequester() }
                val participantsBringIntoView = remember { BringIntoViewRequester() }

                LaunchedEffect(uiState.firstInvalidField) {
                    val field = uiState.firstInvalidField ?: return@LaunchedEffect
                    when (field) {
                        ExpenseFormField.Title -> {
                            titleBringIntoView.bringIntoView()
                            titleFocusRequester.requestFocus()
                        }
                        ExpenseFormField.Amount -> {
                            amountBringIntoView.bringIntoView()
                            amountFocusRequester.requestFocus()
                        }
                        ExpenseFormField.Participants -> {
                            participantsBringIntoView.bringIntoView()
                        }
                    }
                    onInvalidFieldFocused()
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    // ── Title field ─────────────────────────────────────────────
                    Text(
                        text = "Title",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ExpenseTitleColor
                    )
                    OutlinedTextField(
                        value = uiState.title,
                        onValueChange = onTitleChange,
                        enabled = !uiState.isSaving,
                        placeholder = {
                            Text(
                                "e.g. Internet bill, Groceries",
                                fontSize = 14.sp,
                                color = ExpenseSubtitleGray.copy(alpha = 0.6f)
                            )
                        },
                        textStyle = TextStyle(fontSize = 15.sp, color = ExpenseTitleColor),
                        isError = uiState.titleError != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .bringIntoViewRequester(titleBringIntoView)
                            .focusRequester(titleFocusRequester)
                            .semantics {
                                val titleErr = uiState.titleError
                                if (titleErr != null) error(titleErr)
                            },
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        colors = fieldColors
                    )
                    if (uiState.titleError != null) {
                        Text(
                            text = uiState.titleError,
                            color = ExpenseErrorRed,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // ── Amount field (NPR) ──────────────────────────────────────
                    Text(
                        text = "Amount (NPR)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ExpenseTitleColor
                    )
                    OutlinedTextField(
                        value = uiState.amountText,
                        onValueChange = onAmountChange,
                        enabled = !uiState.isSaving,
                        prefix = {
                            Text(
                                text = "NPR ",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ExpenseSubtitleGray
                            )
                        },
                        placeholder = {
                            Text(
                                "0.00",
                                fontSize = 14.sp,
                                color = ExpenseSubtitleGray.copy(alpha = 0.6f)
                            )
                        },
                        textStyle = TextStyle(fontSize = 15.sp, color = ExpenseTitleColor),
                        isError = uiState.amountError != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .bringIntoViewRequester(amountBringIntoView)
                            .focusRequester(amountFocusRequester)
                            .semantics {
                                val amountErr = uiState.amountError
                                if (amountErr != null) error(amountErr)
                            },
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        ),
                        colors = fieldColors
                    )
                    if (uiState.amountError != null) {
                        Text(
                            text = uiState.amountError,
                            color = ExpenseErrorRed,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // ── Paid by (read-only current user) ────────────────────────
                    Text(
                        text = "Paid by",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ExpenseTitleColor
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ExpenseCardBackground)
                            .border(
                                width = 1.dp,
                                color = ExpenseInputBorder,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(ExpensePrimaryGreen, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = uiState.payerName.firstOrNull()?.uppercase() ?: "Y",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = uiState.payerName,
                            color = ExpenseTitleColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(ExpensePrimaryGreen.copy(alpha = 0.1f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Payer",
                                color = ExpensePrimaryGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // ── Split between header ────────────────────────────────────
                    val allSelected = uiState.members.isNotEmpty() &&
                        uiState.selectedParticipantIds.size == uiState.members.size
                    val noneSelected = uiState.selectedParticipantIds.isEmpty()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(participantsBringIntoView),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SPLIT BETWEEN",
                                color = ExpensePrimaryGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${uiState.selectedParticipantIds.size} selected · Equal split",
                                color = ExpenseSubtitleGray,
                                fontSize = 12.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TextButton(
                                onClick = onSelectAllParticipants,
                                enabled = !uiState.isSaving && !allSelected,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Select all",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (!uiState.isSaving && !allSelected) {
                                        ExpensePrimaryGreen
                                    } else {
                                        ExpenseSubtitleGray.copy(alpha = 0.5f)
                                    }
                                )
                            }

                            TextButton(
                                onClick = onClearParticipants,
                                enabled = !uiState.isSaving && !noneSelected,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Clear",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (!uiState.isSaving && !noneSelected) {
                                        ExpensePrimaryGreen
                                    } else {
                                        ExpenseSubtitleGray.copy(alpha = 0.5f)
                                    }
                                )
                            }
                        }
                    }

                    if (uiState.participantsError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = uiState.participantsError,
                            color = ExpenseErrorRed,
                            fontSize = 12.sp,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // ── Participant checklist + live share preview ──────────────
                    uiState.members.forEach { member ->
                        val isSelected = member.userId in uiState.selectedParticipantIds
                        val isCurrentUser =
                            uiState.currentUserId != null && member.userId == uiState.currentUserId
                        val shareLabel = uiState.participantShares[member.userId] ?: "NPR 0.00"
                        ParticipantShareRow(
                            member = member,
                            isCurrentUser = isCurrentUser,
                            isSelected = isSelected,
                            shareLabel = shareLabel,
                            enabled = !uiState.isSaving,
                            onToggle = { onToggleParticipant(member.userId) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    val sharesTotalSummary = uiState.sharesTotalSummary
                    if (sharesTotalSummary != null) {
                        ExpenseSharesTotalNote(summary = sharesTotalSummary)
                    }

                    if (uiState.submitError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = uiState.submitError,
                            color = ExpenseErrorRed,
                            fontSize = 13.sp,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // ── Save expense button ─────────────────────────────────────
                    Button(
                        onClick = onSaveClick,
                        enabled = !uiState.isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpensePrimaryGreen,
                            contentColor = Color.White,
                            disabledContainerColor = ExpensePrimaryGreen.copy(alpha = 0.5f),
                            disabledContentColor = Color.White.copy(alpha = 0.7f)
                        )
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Save expense",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // ── Cancel button ───────────────────────────────────────────
                    OutlinedButton(
                        onClick = onBackClick,
                        enabled = !uiState.isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (uiState.isSaving) {
                                ExpensePrimaryGreen.copy(alpha = 0.4f)
                            } else {
                                ExpensePrimaryGreen
                            }
                        )
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.isSaving) {
                                ExpensePrimaryGreen.copy(alpha = 0.4f)
                            } else {
                                ExpensePrimaryGreen
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
internal fun ParticipantShareRow(
    member: HouseholdMember,
    isCurrentUser: Boolean,
    isSelected: Boolean,
    shareLabel: String,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ExpenseCardBackground)
            .border(
                width = 1.dp,
                color = if (isSelected) ExpensePrimaryGreen.copy(alpha = 0.35f) else ExpenseInputBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isSelected,
            onCheckedChange = { onToggle() },
            enabled = enabled,
            colors = CheckboxDefaults.colors(
                checkedColor = ExpensePrimaryGreen,
                uncheckedColor = ExpenseSubtitleGray,
                checkmarkColor = Color.White
            )
        )

        val baseName = member.name.ifBlank { "Unknown" }
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = ExpenseTitleColor,
                        fontWeight = FontWeight.Medium
                    )
                ) {
                    append(baseName)
                }
                if (isCurrentUser) {
                    withStyle(
                        SpanStyle(
                            color = ExpenseSubtitleGray,
                            fontWeight = FontWeight.Normal
                        )
                    ) {
                        append(" (You)")
                    }
                }
            },
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = shareLabel,
            color = if (isSelected) ExpensePrimaryGreen else ExpenseSubtitleGray,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
internal fun ExpenseSharesTotalNote(
    summary: String,
    modifier: Modifier = Modifier
) {
    val splitPrefix = "Shares add up to "
    Text(
        text = buildAnnotatedString {
            if (summary.startsWith(splitPrefix)) {
                withStyle(
                    SpanStyle(
                        color = ExpenseTitleColor,
                        fontWeight = FontWeight.Medium
                    )
                ) {
                    append(splitPrefix)
                }
                withStyle(
                    SpanStyle(
                        color = ExpensePrimaryGreen,
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append(summary.removePrefix(splitPrefix))
                }
            } else {
                withStyle(
                    SpanStyle(
                        color = ExpenseTitleColor,
                        fontWeight = FontWeight.Medium
                    )
                ) {
                    append(summary)
                }
            }
        },
        fontSize = 13.sp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
    )
}
