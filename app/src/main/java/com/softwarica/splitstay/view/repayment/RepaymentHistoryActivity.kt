package com.softwarica.splitstay.view.repayment

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.model.AppNotification
import com.softwarica.splitstay.navigation.AppNavigator
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.view.expense.ExpenseBottomTab
import com.softwarica.splitstay.view.notification.NotificationPopupHost
import com.softwarica.splitstay.viewmodel.repayment.RepaymentHistoryViewModel
import java.util.Locale

private val ScreenBackground = Color(0xFFFFFCF2)
private val TitleColor = Color(0xFF183D32)
private val PrimaryGreen = Color(0xFF315F50)
private val SubtitleGray = Color(0xFF85877D)
private val InputBorder = Color(0xFFE8E4D8)

data class RepaymentItem(
    val id: String,
    val name: String,
    val initials: String,
    val description: String,
    val amount: Double,
    val awaitingApproval: Boolean = false
)

data class RepaymentUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val busyItemId: String? = null,
    val householdName: String = "",
    val userInitials: String = "",
    val hasUnreadNotifications: Boolean = false,
    val youOwe: List<RepaymentItem> = emptyList(),
    val youAreOwed: List<RepaymentItem> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val showNotifications: Boolean = false
)

class RepaymentHistoryActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val householdId = intent.getStringExtra("HOUSEHOLD_ID") ?: ""

        setContent {
            SplitStayTheme {

                val repaymentViewModel: RepaymentHistoryViewModel = viewModel(
                    factory = RepaymentHistoryViewModel.Factory(householdId)
                )

                val state by repaymentViewModel.uiState.collectAsState()

                var showNotifications by remember { mutableStateOf(false) }

                BackHandler(enabled = showNotifications) {
                    showNotifications = false
                }

                LaunchedEffect(state.snackbarMessage) {
                    state.snackbarMessage?.let { message ->
                        Toast.makeText(
                            this@RepaymentHistoryActivity,
                            message,
                            Toast.LENGTH_SHORT
                        ).show()

                        repaymentViewModel.onSnackbarShown()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    RepaymentHistoryScreen(
                        state = state,
                        onRetryClick = repaymentViewModel::load,
                        onMarkPaidClick = repaymentViewModel::onMarkPaid,
                        onRemindClick = repaymentViewModel::onRemind,
                        onApproveClick = repaymentViewModel::onApprove,
                        onDeclineClick = repaymentViewModel::onDecline,

                        onNotificationsClick = { showNotifications = !showNotifications },

                        onHouseholdSettingsClick = {
                            AppNavigator.toHouseholdDetails(
                                this@RepaymentHistoryActivity,
                                householdId
                            )
                        },

                        onProfileClick = {},

                        onBottomNavClick = { tab ->
                            when (tab) {
                                ExpenseBottomTab.OVERVIEW -> {
                                    AppNavigator.toHouseholdOverview(
                                        this@RepaymentHistoryActivity,
                                        householdId
                                    )
                                }

                                ExpenseBottomTab.EXPENSES -> {
                                    AppNavigator.toExpenseHistory(
                                        this@RepaymentHistoryActivity,
                                        householdId
                                    )
                                }

                                else -> Unit
                            }
                        }
                    )

                    if (showNotifications) {
                        NotificationPopupHost(
                            householdId = householdId,
                            onDismiss = { showNotifications = false }
                        )
                    }
                }
            }
        }
    }
}

private fun formatNpr(amount: Double): String {
    val pattern = if (amount % 1.0 == 0.0) "%,.0f" else "%,.2f"
    return "NPR " + String.format(Locale.US, pattern, amount)
}

@Composable
fun RepaymentHistoryScreen(
    state: RepaymentUiState,
    onRetryClick: () -> Unit = {},
    onMarkPaidClick: (RepaymentItem) -> Unit = {},
    onRemindClick: (RepaymentItem) -> Unit = {},
    onApproveClick: (RepaymentItem) -> Unit = {},
    onDeclineClick: (RepaymentItem) -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onHouseholdSettingsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onBottomNavClick: (ExpenseBottomTab) -> Unit = {}
) {
    val hasData = state.youOwe.isNotEmpty() ||
            state.youAreOwed.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .statusBarsPadding()
    ) {

        RepaymentHeader(
            householdName = state.householdName,
            userInitials = state.userInitials,
            hasUnreadNotifications = state.hasUnreadNotifications,
            onNotificationsClick = onNotificationsClick,
            onHouseholdSettingsClick = onHouseholdSettingsClick,
            onProfileClick = onProfileClick
        )

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                state.isLoading && !hasData -> {
                    CircularProgressIndicator(
                        color = PrimaryGreen,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(36.dp)
                    )
                }

                state.errorMessage != null && !hasData -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = state.errorMessage,
                            color = SubtitleGray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 25.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(onClick = onRetryClick) {
                            Text("Retry")
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize()
                    ) {

                        if (state.youOwe.isNotEmpty()) {
                            item {
                                SectionHeader(
                                    title = "You owe",
                                    total = state.youOwe.sumOf { it.amount }
                                )
                            }

                            items(
                                items = state.youOwe,
                                key = { "owe_${it.id}" }
                            ) { item ->

                                RepaymentRow(
                                    item = item,
                                    tintIndex = state.youOwe.indexOf(item),
                                    actionLabel = if (item.awaitingApproval) {
                                        "Awaiting approval"
                                    } else {
                                        "Mark paid"
                                    },
                                    isBusy = state.busyItemId == item.id,
                                    enabled = state.busyItemId == null &&
                                            !item.awaitingApproval,
                                    onActionClick = {
                                        onMarkPaidClick(item)
                                    }
                                )
                            }
                        }

                        if (state.youAreOwed.isNotEmpty()) {
                            item {
                                SectionHeader(
                                    title = "You are owed",
                                    total = state.youAreOwed.sumOf { it.amount }
                                )
                            }

                            items(
                                items = state.youAreOwed,
                                key = { "owed_${it.id}" }
                            ) { item ->

                                RepaymentRow(
                                    item = item,
                                    tintIndex = state.youAreOwed.indexOf(item) +
                                            state.youOwe.size,
                                    actionLabel = if (item.awaitingApproval) {
                                        "Approve"
                                    } else {
                                        "Remind"
                                    },
                                    secondaryLabel = if (item.awaitingApproval) {
                                        "Decline"
                                    } else {
                                        null
                                    },
                                    isBusy = state.busyItemId == item.id,
                                    enabled = state.busyItemId == null,
                                    onActionClick = {
                                        if (item.awaitingApproval) {
                                            onApproveClick(item)
                                        } else {
                                            onRemindClick(item)
                                        }
                                    },
                                    onSecondaryClick = {
                                        onDeclineClick(item)
                                    }
                                )
                            }
                        }

                        if (!hasData) {
                            item {
                                Text(
                                    text = "You're all settled up.",
                                    color = SubtitleGray,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(45.dp)
                                )
                            }
                        }

                        item {
                            Text(
                                text = "Payments happen outside SplitStay. Marking an item paid updates the household record.",
                                color = SubtitleGray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(
                                    horizontal = 30.dp,
                                    vertical = 24.dp
                                )
                            )
                        }
                    }
                }
            }
        }

        RepaymentBottomBar(
            onTabClick = onBottomNavClick
        )
    }
}

@Composable
private fun RepaymentHeader(
    householdName: String,
    userInitials: String,
    hasUnreadNotifications: Boolean,
    onNotificationsClick: () -> Unit,
    onHouseholdSettingsClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = householdName,
                color = SubtitleGray,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "Repayments",
                color = TitleColor,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(Color(0xFFF0EDE3))
                .clickable(onClick = onNotificationsClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = "Open Notifications",
                tint = Color.Black,
                modifier = Modifier.size(24.dp)
            )

            if (hasUnreadNotifications) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 9.dp, end = 10.dp)
                        .size(9.dp)
                        .background(
                            Color(0xFFD9A441),
                            CircleShape
                        )
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(Color(0xFFF0EDE3))
                .clickable(onClick = onHouseholdSettingsClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "Household Settings",
                tint = TitleColor,
                modifier = Modifier.size(25.dp)
            )
        }

        if (userInitials.isNotBlank()) {
            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD9E7E0))
                    .clickable(onClick = onProfileClick),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = userInitials,
                    color = TitleColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    total: Double
) {
    Column {
        DividerLine()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = TitleColor,
                fontSize = 20.sp,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "${formatNpr(total)} total",
                color = PrimaryGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private val avatarStyles = listOf(
    Color(0xFFEFD7C9) to Color(0xFF9A5B45),
    Color(0xFFD9E7E0) to Color(0xFF2F5D56),
    Color(0xFFF5EBCB) to Color(0xFF8A6A1F),
    Color(0xFFDCE8EE) to Color(0xFF4F7088)
)

@Composable
private fun RepaymentRow(
    item: RepaymentItem,
    tintIndex: Int,
    actionLabel: String,
    secondaryLabel: String? = null,
    isBusy: Boolean,
    enabled: Boolean,
    onActionClick: () -> Unit,
    onSecondaryClick: () -> Unit = {}
) {
    val (bg, fg) = avatarStyles[tintIndex % avatarStyles.size]

    Column {
        DividerLine()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.initials,
                    color = fg,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = item.name,
                    color = TitleColor,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = item.description,
                    color = SubtitleGray,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formatNpr(item.amount),
                    color = TitleColor,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (isBusy) {
                    CircularProgressIndicator(
                        color = PrimaryGreen,
                        modifier = Modifier.size(17.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = actionLabel,
                        color = if (enabled) PrimaryGreen else SubtitleGray,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable(
                                enabled = enabled,
                                onClick = onActionClick
                            )
                            .padding(vertical = 3.dp)
                    )

                    if (secondaryLabel != null) {
                        Text(
                            text = secondaryLabel,
                            color = Color(0xFFB65D55),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable(
                                    enabled = enabled,
                                    onClick = onSecondaryClick
                                )
                                .padding(vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DividerLine() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(InputBorder)
    )
}

@Composable
private fun RepaymentBottomBar(
    onTabClick: (ExpenseBottomTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding()
    ) {
        DividerLine()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ExpenseBottomTab.entries.forEach { tab ->

                val isSelected = tab == ExpenseBottomTab.REPAYMENTS

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            onTabClick(tab)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(60.dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) {
                                    Color(0xFFD9E7E0)
                                } else {
                                    Color.Transparent
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (isSelected) TitleColor else SubtitleGray,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = tab.label,
                        color = if (isSelected) TitleColor else SubtitleGray,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        }
                    )
                }
            }
        }
    }
}