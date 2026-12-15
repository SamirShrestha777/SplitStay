package com.softwarica.splitstay.view.expense

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.view.household.CardBackground
import com.softwarica.splitstay.view.household.ErrorRed
import com.softwarica.splitstay.view.household.InputBorder
import com.softwarica.splitstay.view.household.PrimaryGreen
import com.softwarica.splitstay.view.household.ScreenBackground
import com.softwarica.splitstay.view.household.SubtitleGray
import com.softwarica.splitstay.view.household.TitleColor
import com.softwarica.splitstay.viewmodel.expense.EditExpenseUiState
import com.softwarica.splitstay.viewmodel.expense.EditExpenseViewModel
import com.softwarica.splitstay.viewmodel.expense.ExpenseFormField
import kotlinx.coroutines.launch

class EditExpenseActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val householdId = intent.getStringExtra("HOUSEHOLD_ID") ?: ""
        val expenseId = intent.getStringExtra("EXPENSE_ID") ?: ""

        setContent {
            SplitStayTheme {
                val finishCanceled = {
                    setResult(RESULT_CANCELED)
                    finish()
                }
                EditExpenseRoute(
                    householdId = householdId,
                    expenseId = expenseId,
                    onBackClick = finishCanceled,
                    onSaved = {
                        setResult(RESULT_OK)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
fun EditExpenseRoute(
    householdId: String,
    expenseId: String,
    onBackClick: () -> Unit = {},
    onSaved: () -> Unit = {}
) {
    val viewModel: EditExpenseViewModel = viewModel(
        factory = EditExpenseViewModel.Factory(
            householdId = householdId,
            expenseId = expenseId
        )
    )
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onSaved()
        }
    }

    EditExpenseScreen(
        uiState = uiState,
        onTitleChange = viewModel::onTitleChange,
        onAmountChange = viewModel::onAmountChange,
        onToggleParticipant = viewModel::onToggleParticipant,
        onSelectAllParticipants = viewModel::onSelectAllParticipants,
        onClearParticipants = viewModel::onClearParticipants,
        onInvalidFieldFocused = viewModel::onInvalidFieldFocused,
        onSaveClick = viewModel::onSaveClick,
        onReloadClick = viewModel::reload,
        onRetryClick = viewModel::retryLoad,
        onReloadedMessageShown = viewModel::onReloadedMessageShown,
        onBackClick = onBackClick
    )
}

@Composable
fun EditExpenseScreen(
    uiState: EditExpenseUiState,
    onTitleChange: (String) -> Unit = {},
    onAmountChange: (String) -> Unit = {},
    onToggleParticipant: (String) -> Unit = {},
    onSelectAllParticipants: () -> Unit = {},
    onClearParticipants: () -> Unit = {},
    onInvalidFieldFocused: () -> Unit = {},
    onSaveClick: () -> Unit = {},
    onReloadClick: () -> Unit = {},
    onRetryClick: () -> Unit = {},
    onReloadedMessageShown: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val inputsEnabled = !uiState.isSaving && !uiState.isReloading

    LaunchedEffect(uiState.reloadedMessage) {
        val message = uiState.reloadedMessage ?: return@LaunchedEffect
        onReloadedMessageShown()
        coroutineScope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = CardBackground,
        unfocusedContainerColor = CardBackground,
        errorContainerColor = CardBackground,
        focusedBorderColor = PrimaryGreen,
        unfocusedBorderColor = InputBorder,
        errorBorderColor = ErrorRed,
        focusedTextColor = TitleColor,
        unfocusedTextColor = TitleColor
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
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
                enabled = inputsEnabled,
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
                text = "Edit expense",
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
                            onClick = if (uiState.isPermanentError) onBackClick else onRetryClick,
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

                Column(modifier = Modifier.fillMaxSize()) {
                    if (uiState.isStaleConflict) {
                        val reloadError = uiState.submitError
                            ?.takeIf { it != STALE_BANNER_PRIMARY_MESSAGE }
                        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                            Spacer(modifier = Modifier.height(8.dp))
                            StaleConflictBanner(
                                reloadError = reloadError,
                                isReloading = uiState.isReloading,
                                onReloadClick = onReloadClick
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Title",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TitleColor
                    )
                    OutlinedTextField(
                        value = uiState.title,
                        onValueChange = onTitleChange,
                        enabled = inputsEnabled,
                        placeholder = {
                            Text(
                                "e.g. Internet bill, Groceries",
                                fontSize = 14.sp,
                                color = SubtitleGray.copy(alpha = 0.6f)
                            )
                        },
                        textStyle = TextStyle(fontSize = 15.sp, color = TitleColor),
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
                            color = ErrorRed,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Amount (NPR)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TitleColor
                    )
                    OutlinedTextField(
                        value = uiState.amountText,
                        onValueChange = onAmountChange,
                        enabled = inputsEnabled,
                        prefix = {
                            Text(
                                text = "NPR ",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SubtitleGray
                            )
                        },
                        placeholder = {
                            Text(
                                "0.00",
                                fontSize = 14.sp,
                                color = SubtitleGray.copy(alpha = 0.6f)
                            )
                        },
                        textStyle = TextStyle(fontSize = 15.sp, color = TitleColor),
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
                            color = ErrorRed,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Paid by",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TitleColor
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(CardBackground)
                            .border(
                                width = 1.dp,
                                color = InputBorder,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(PrimaryGreen, CircleShape),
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
                            color = TitleColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(PrimaryGreen.copy(alpha = 0.1f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Payer",
                                color = PrimaryGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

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
                                color = PrimaryGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${uiState.selectedParticipantIds.size} selected · Equal split",
                                color = SubtitleGray,
                                fontSize = 12.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TextButton(
                                onClick = onSelectAllParticipants,
                                enabled = inputsEnabled && !allSelected,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Select all",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (inputsEnabled && !allSelected) {
                                        PrimaryGreen
                                    } else {
                                        SubtitleGray.copy(alpha = 0.5f)
                                    }
                                )
                            }

                            TextButton(
                                onClick = onClearParticipants,
                                enabled = inputsEnabled && !noneSelected,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Clear",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (inputsEnabled && !noneSelected) {
                                        PrimaryGreen
                                    } else {
                                        SubtitleGray.copy(alpha = 0.5f)
                                    }
                                )
                            }
                        }
                    }

                    if (uiState.participantsError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = uiState.participantsError,
                            color = ErrorRed,
                            fontSize = 12.sp,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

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
                            enabled = inputsEnabled,
                            onToggle = { onToggleParticipant(member.userId) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    val sharesTotalSummary = uiState.sharesTotalSummary
                    if (sharesTotalSummary != null) {
                        ExpenseSharesTotalNote(summary = sharesTotalSummary)
                    }

                    if (!uiState.isStaleConflict && uiState.submitError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = uiState.submitError,
                            color = ErrorRed,
                            fontSize = 13.sp,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        if (uiState.isPermanentError) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onBackClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryGreen,
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    text = "Back to history",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = onSaveClick,
                        enabled = !uiState.isSaving &&
                            !uiState.isReloading &&
                            !uiState.isStaleConflict &&
                            !uiState.isPermanentError,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryGreen,
                            contentColor = Color.White,
                            disabledContainerColor = PrimaryGreen.copy(alpha = 0.5f),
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
                                text = "Save changes",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onBackClick,
                        enabled = inputsEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (inputsEnabled) PrimaryGreen else PrimaryGreen.copy(alpha = 0.4f)
                        )
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (inputsEnabled) PrimaryGreen else PrimaryGreen.copy(alpha = 0.4f)
                        )
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                    }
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

private const val STALE_BANNER_PRIMARY_MESSAGE =
    "Someone else updated this expense. Reload to see the latest."
private const val STALE_BANNER_SECONDARY_MESSAGE =
    "Reloading replaces what you typed."

@Composable
private fun StaleConflictBanner(
    reloadError: String?,
    isReloading: Boolean,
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = STALE_BANNER_PRIMARY_MESSAGE,
                color = ErrorRed,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = STALE_BANNER_SECONDARY_MESSAGE,
                color = SubtitleGray,
                fontSize = 12.sp
            )
            if (reloadError != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = reloadError,
                    color = ErrorRed,
                    fontSize = 12.sp,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        OutlinedButton(
            onClick = onReloadClick,
            enabled = !isReloading,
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