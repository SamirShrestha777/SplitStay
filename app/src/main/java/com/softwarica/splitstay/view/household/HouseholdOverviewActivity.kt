package com.softwarica.splitstay.view.household

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.softwarica.splitstay.navigation.AppNavigator
import com.softwarica.splitstay.view.household.ui.theme.SplitStayTheme
import com.softwarica.splitstay.viewmodel.household.HouseholdOverviewViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class HouseholdOverviewActivity : ComponentActivity() {

    private val viewModel: HouseholdOverviewViewModel by viewModels {
        HouseholdOverviewViewModel.Factory(intent.getStringExtra("HOUSEHOLD_ID"))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val barStyle = SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        setContent {
            SplitStayTheme {
                val state by viewModel.uiState.collectAsState()
                val activity = this@HouseholdOverviewActivity

                val openRepayments: () -> Unit = {
                    state.householdId?.let { AppNavigator.toRepaymentHistory(activity, it) }
                }

                HouseholdOverviewScreen(
                    state = state,
                    onRetry = viewModel::load,
                    onAddExpense = {
                        state.householdId?.let { AppNavigator.toAddExpense(activity, it) }
                    },
                    onSeeAll = {
                        state.householdId?.let { AppNavigator.toExpenseHistory(activity, it) }
                    },
                    onSettleUp = openRepayments,
                    onReviewRepayments = openRepayments
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.load()
    }
}

private val Cream = Color(0xFFFAF8F2)
private val Teal = Color(0xFF325C59)
private val Mint = Color(0xFFDBE8DF)
private val Ink = Color(0xFF263839)
private val Muted = Color(0xFF6C7C7C)
private val Line = Color(0xFFE0E6E3)
private val Amber = Color(0xFFD29D3C)
private val SandBg = Color(0xFFF6EDD2)
private val SandFg = Color(0xFF7D611F)
private val ClayBg = Color(0xFFECD8CA)
private val ClayFg = Color(0xFF8B4C38)

private fun lineIcon(name: String, path: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(path),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ).build()

private object AppIcons {
    val Bell = lineIcon("bell", "M6 17V10C6 6.5 8.5 4 12 4S18 6.5 18 10V17M4 17H20M10 20.5H14M12 2.5V4")
    val Plus = lineIcon("plus", "M12 5V19M5 12H19")
    val Swap = lineIcon("swap", "M7 8H17C19 8 20 9.5 20 11M7 8L10 5M17 16H7C5 16 4 14.5 4 13M17 16L14 19")
    val Wallet = lineIcon("wallet", "M4 7V18C4 19 5 20 6 20H20V8H6C5 8 4 7.5 4 6.5S5 5 6 5H18M20 12H16C14 12 14 16 16 16H20")
    val Home = lineIcon("home", "M3 11L12 3.5L21 11M5.5 9.5V20H18.5V9.5M9.5 20V14H14.5V20")
    val Receipt = lineIcon("receipt", "M6 3H18V21L16 19.5L14 21L12 19.5L10 21L8 19.5L6 21ZM9 8H15M9 12H15M9 16H13")
    val Chevron = lineIcon("chevron", "M9 6L15 12L9 18")
}

private fun money(value: Double): String =
    if (value % 1.0 == 0.0) "NPR %,.0f".format(Locale.US, value)
    else "NPR %,.2f".format(Locale.US, value)

private fun initialsOf(name: String): String =
    name.trim().split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }

private fun dayLabel(createdAt: String): String {
    val date = runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .parse(createdAt.take(19))
    }.getOrNull() ?: return ""

    val dayKey = SimpleDateFormat("yyyyMMdd", Locale.US)
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time

    return when (dayKey.format(date)) {
        dayKey.format(Date()) -> "Today"
        dayKey.format(yesterday) -> "Yesterday"
        else -> SimpleDateFormat("d MMM", Locale.US).format(date)
    }
}

@Composable
fun HouseholdOverviewScreen(
    state: HouseholdOverviewUiState,
    onRetry: () -> Unit = {},
    onNotifications: () -> Unit = {},
    onAddExpense: () -> Unit = {},
    onSettleUp: () -> Unit = {},
    onBudgets: () -> Unit = {},
    onReviewRepayments: () -> Unit = {},
    onSeeAll: () -> Unit = {}
) {
    CompositionLocalProvider(LocalTextStyle provides TextStyle(color = Ink)) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Cream,
            topBar = { Header(state, onNotifications) },
            bottomBar = {
                BottomBar(0) { tab ->
                    when (tab) {
                        1 -> onSeeAll()
                        2 -> onBudgets()
                        3 -> onReviewRepayments()
                        else -> Unit
                    }
                }
            },
            floatingActionButton = {
                if (state.householdId != null) ExtendedFloatingActionButton(
                    onClick = onAddExpense,
                    containerColor = Teal,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    icon = { Icon(AppIcons.Plus, contentDescription = null) },
                    text = { Text("Add expense", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding(),
                    bottom = innerPadding.calculateBottomPadding() + 88.dp
                )
            ) {
                if (state.isLoading) {
                    item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = Teal, trackColor = Mint) }
                }
                state.errorMessage?.let { message ->
                    item {
                        Text(
                            "$message Tap to retry.",
                            color = ClayFg,
                            modifier = Modifier.fillMaxWidth().clickable(onClick = onRetry).padding(vertical = 16.dp)
                        )
                    }
                }
                if (state.householdId == null) {
                    if (!state.isLoading && state.errorMessage == null) {
                        item { Text("You haven't joined a household yet.", Modifier.padding(vertical = 16.dp)) }
                    }
                } else {
                    item { BalanceCard(state.totalYouOwe, state.totalOwedToYou, onReviewRepayments) }
                    item { QuickActions(onAddExpense, onSettleUp, onBudgets) }
                    item { BudgetSection(spent = state.spentThisMonth, limit = state.budgetLimit, onManage = onBudgets) }
                    item {
                        SectionTitle("Recent expenses", "See all", onSeeAll)
                        HorizontalDivider(color = Line)
                    }
                    if (state.recentExpenses.isEmpty() && !state.isLoading) {
                        item { Text("No expenses yet.", color = Muted, modifier = Modifier.padding(vertical = 16.dp)) }
                    }
                    itemsIndexed(state.recentExpenses) { index, expense -> ExpenseRow(expense, index) }
                }
            }
        }
    }
}

@Composable
private fun Header(state: HouseholdOverviewUiState, onNotifications: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Cream.copy(alpha = 0.96f))
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(state.householdName, color = Muted, fontSize = 13.sp)
            Text("Namaste, ${state.userName.trim().substringBefore(' ')}", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onNotifications),
            contentAlignment = Alignment.Center
        ) {
            Icon(AppIcons.Bell, contentDescription = "Notifications", tint = Ink, modifier = Modifier.size(26.dp))
            if (state.hasUnreadNotifications) Box(
                Modifier
                    .offset(x = 10.dp, y = (-11).dp)
                    .size(6.dp)
                    .background(Amber, CircleShape)
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier.size(48.dp).background(Mint, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(initialsOf(state.userName), color = Teal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BalanceCard(youOwe: Double, owedToYou: Double, onReviewRepayments: () -> Unit) {
    val balance = owedToYou - youOwe
    val headline = when {
        balance < -0.005 -> "You owe ${money(-balance)}"
        balance > 0.005 -> "You are owed ${money(balance)}"
        else -> "You're all settled"
    }
    val faded = Color.White.copy(alpha = 0.75f)
    val rule = Color.White.copy(alpha = 0.15f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Teal,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 3.dp
    ) {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 4.dp)) {
            Text("Your balance", color = faded, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Text(headline, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            HorizontalDivider(Modifier.padding(vertical = 18.dp), color = rule)
            Row {
                BalanceColumn("Total you owe", money(youOwe), faded, Modifier.weight(1f))
                BalanceColumn("Total owed to you", money(owedToYou), faded, Modifier.weight(1f))
            }
            HorizontalDivider(Modifier.padding(top = 18.dp), color = rule)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onReviewRepayments)
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Review repayments", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Icon(AppIcons.Chevron, contentDescription = null, tint = Color.White)
            }
        }
    }
}

@Composable
private fun BalanceColumn(label: String, amount: String, labelColor: Color, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = labelColor, fontSize = 13.sp)
        Text(amount, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun QuickActions(onAddExpense: () -> Unit, onSettleUp: () -> Unit, onBudgets: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 18.dp)) {
        QuickAction("Add expense", AppIcons.Plus, onAddExpense, Modifier.weight(1f))
        QuickAction("Settle up", AppIcons.Swap, onSettleUp, Modifier.weight(1f))
        QuickAction("Budgets", AppIcons.Wallet, onBudgets, Modifier.weight(1f))
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconTile(icon, Mint, Teal, 48)
        Spacer(Modifier.height(10.dp))
        Text(label, fontSize = 12.sp)
    }
}

@Composable
private fun IconTile(icon: ImageVector, tileColor: Color, iconColor: Color, size: Int) {
    Box(
        modifier = Modifier.size(size.dp).background(tileColor, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun SectionTitle(title: String, action: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 18.sp, modifier = Modifier.weight(1f))
        Text(
            action,
            color = Teal,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable(onClick = onAction).padding(vertical = 8.dp)
        )
    }
}

@Composable
private fun BudgetSection(spent: Double, limit: Double?, onManage: () -> Unit) {
    val progress = if (limit != null && limit > 0) (spent / limit).toFloat() else null
    val month = SimpleDateFormat("MMMM", Locale.US).format(Date())

    Column {
        SectionTitle("$month budget", "Manage", onManage)
        HorizontalDivider(color = Line)
        Spacer(Modifier.height(14.dp))
        Text("Household spending", color = Muted, fontSize = 11.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row {
                    Text(
                        money(spent),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.alignByBaseline()
                    )
                    if (limit != null) Text(
                        " of ${money(limit)}",
                        color = Muted,
                        fontSize = 12.sp,
                        modifier = Modifier.alignByBaseline()
                    )
                }
                if (progress != null) {
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(6.dp).background(Mint, CircleShape)) {
                        Box(
                            Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(Teal, CircleShape)
                        )
                    }
                }
            }
            if (progress != null) {
                Spacer(Modifier.width(16.dp))
                Text("${(progress * 100).toInt()}%", color = Teal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (limit != null) {
            val left = limit - spent
            Text(
                if (left >= 0) "${money(left)} remains" else "${money(-left)} over budget",
                color = Muted,
                fontSize = 11.sp
            )
        }
        HorizontalDivider(Modifier.padding(top = 12.dp, bottom = 14.dp), color = Line)
    }
}

@Composable
private fun ExpenseRow(expense: RecentExpenseItem, index: Int) {
    val (icon, tileColor, iconColor) = when (index % 3) {
        0 -> Triple(AppIcons.Home, Mint, Teal)
        1 -> Triple(AppIcons.Receipt, SandBg, SandFg)
        else -> Triple(AppIcons.Wallet, ClayBg, ClayFg)
    }
    val payer = if (expense.paidByMe) "You" else expense.payerName
    val share = when {
        expense.youOwe > 0 -> "You owe ${money(expense.youOwe)}"
        expense.owedToYou > 0 -> "You are owed ${money(expense.owedToYou)}"
        else -> "Nothing due"
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(icon, tileColor, iconColor, 44)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(expense.title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("$payer paid · ${dayLabel(expense.createdAt)}", color = Muted, fontSize = 11.sp)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(money(expense.amount), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(share, color = if (expense.owedToYou > 0) Teal else Muted, fontSize = 11.sp)
            }
        }
        HorizontalDivider(color = Line)
    }
}

@Composable
private fun BottomBar(selected: Int, onSelect: (Int) -> Unit) {
    val tabs = listOf(
        "Overview" to AppIcons.Home,
        "Expenses" to AppIcons.Receipt,
        "Budgets" to AppIcons.Wallet,
        "Repayments" to AppIcons.Swap
    )

    Surface(color = Color.White, shadowElevation = 8.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            tabs.forEachIndexed { index, (label, icon) ->
                val active = index == selected
                Column(
                    modifier = Modifier.weight(1f).clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 56.dp, height = 32.dp)
                            .background(if (active) Mint else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = if (active) Teal else Muted)
                    }
                    Text(
                        label,
                        color = if (active) Ink else Muted,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HouseholdOverviewPreview() {
    SplitStayTheme {
        HouseholdOverviewScreen(
            HouseholdOverviewUiState(
                householdId = "preview",
                householdName = "Kupondole Flat",
                userName = "Aarav Sharma",
                totalYouOwe = 4875.0,
                totalOwedToYou = 2430.0,
                spentThisMonth = 24920.0,
                budgetLimit = 40000.0,
                hasUnreadNotifications = true,
                recentExpenses = listOf(
                    RecentExpenseItem("1", "March rent", "Priya", false, "2026-03-04T06:00:00", 18000.0, 4500.0, 0.0),
                    RecentExpenseItem("2", "WorldLink internet", "Suman", false, "2026-03-03T06:00:00", 1500.0, 375.0, 0.0),
                    RecentExpenseItem("3", "Bhat-Bhateni groceries", "Aarav", true, "2026-03-02T06:00:00", 3240.0, 0.0, 2430.0)
                )
            )
        )
    }
}