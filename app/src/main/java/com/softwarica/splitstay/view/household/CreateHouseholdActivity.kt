package com.softwarica.splitstay.view.household

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.navigation.AppNavigator
import com.softwarica.splitstay.repository.JoinedHousehold
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.view.register.AppLogo
import com.softwarica.splitstay.viewmodel.household.CreateHouseholdEvent
import com.softwarica.splitstay.viewmodel.household.CreateHouseholdUiState
import com.softwarica.splitstay.viewmodel.household.CreateHouseholdViewModel
import com.softwarica.splitstay.viewmodel.household.CreateHouseholdViewModelFactory
import com.softwarica.splitstay.viewmodel.household.JoinHouseholdEvent
import com.softwarica.splitstay.viewmodel.household.JoinHouseholdUiState
import com.softwarica.splitstay.viewmodel.household.JoinHouseholdViewModel
import com.softwarica.splitstay.viewmodel.household.JoinHouseholdViewModelFactory

class CreateHouseholdActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SplitStayTheme {
                HouseholdScreen(
                    // This screen is the task root after login, so Back leaves the app
                    // instead of returning a signed-in user to Welcome.
                    onBackClick = { finish() },
                    // Created or joined -> open that household's Expense History.
                    onHouseholdReady = { householdId ->
                        AppNavigator.toExpenseHistoryClearingStack(
                            context = this,
                            householdId = householdId
                        )
                    }
                )
            }
        }
    }
}

private const val STEP_CHOICE = 1
private const val STEP_CREATE = 2
private const val STEP_JOIN = 3

@Composable
fun HouseholdScreen(
    onBackClick: () -> Unit,
    onHouseholdReady: (householdId: String) -> Unit,
    viewModel: CreateHouseholdViewModel = viewModel(factory = CreateHouseholdViewModelFactory()),
    joinViewModel: JoinHouseholdViewModel = viewModel(factory = JoinHouseholdViewModelFactory())
) {
    val context = LocalContext.current
    val createState by viewModel.uiState.collectAsStateWithLifecycle()
    val joinState by joinViewModel.uiState.collectAsStateWithLifecycle()
    var step by remember { mutableIntStateOf(STEP_CHOICE) }

    BackHandler { if (step != STEP_CHOICE) step = STEP_CHOICE else onBackClick() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CreateHouseholdEvent.ShowMessage ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()

                is CreateHouseholdEvent.HouseholdCreated -> {
                    Toast.makeText(context, "Household created", Toast.LENGTH_SHORT).show()
                    onHouseholdReady(event.householdId)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        joinViewModel.events.collect { event ->
            when (event) {
                is JoinHouseholdEvent.ShowMessage ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()

                is JoinHouseholdEvent.HouseholdJoined -> {
                    Toast.makeText(context, "Joined household", Toast.LENGTH_SHORT).show()
                    onHouseholdReady(event.householdId)
                }
            }
        }
    }

    when (step) {
        STEP_CHOICE -> HouseholdChoiceBody(
            onCreateClick = { step = STEP_CREATE },
            onJoinClick = { step = STEP_JOIN }
        )

        STEP_CREATE -> CreateHouseholdBody(
            state = createState,
            onNameChange = viewModel::onNameChange,
            onCopyClick = {
                val clipboard =
                    context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Invite code", createState.inviteCode))
                viewModel.onCopyInviteCode()
            },
            onCreateClick = viewModel::createHousehold,
            onBackClick = { step = STEP_CHOICE }
        )

        else -> JoinHouseholdBody(
            state = joinState,
            onCodeChange = joinViewModel::onCodeChange,
            onJoinClick = joinViewModel::joinHousehold,
            onHouseholdClick = onHouseholdReady,
            onRetryHouseholds = joinViewModel::loadHouseholds,
            onBackClick = { step = STEP_CHOICE }
        )
    }
}

@Composable
fun HouseholdChoiceBody(
    onCreateClick: () -> Unit = {},
    onJoinClick: () -> Unit = {}
) {
    val backgroundColor = Color(0xFFFEF9F0)
    val primaryColor = Color(0xFF0F625C)
    val titleColor = Color(0xFF163B38)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(40.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppLogo(size = 40.dp)
                Text(
                    text = "SplitStay",
                    fontSize = 20.sp,
                    color = titleColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
            StepPill(text = "1 of 2")
        }

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = "SET UP YOUR HOME",
            fontSize = 12.sp,
            color = primaryColor,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )
        Text(
            text = "How are you joining?",
            fontSize = 24.sp,
            color = titleColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = "You can always invite more housemates later.",
            fontSize = 13.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 5.dp)
        )

        Spacer(modifier = Modifier.height(25.dp))

        HouseholdOptionRow(
            icon = Icons.Outlined.Home,
            tileColor = Color(0xFFDCE8E2),
            iconTint = primaryColor,
            title = "Create a household",
            subtitle = "Start a new space and invite your roommates",
            onClick = onCreateClick
        )
        Divider1dp()
        HouseholdOptionRow(
            icon = Icons.Outlined.Group,
            tileColor = Color(0xFFF6EAD2),
            iconTint = Color(0xFF8A6A1F),
            title = "Join a household",
            subtitle = "Use an invitation code or link",
            onClick = onJoinClick
        )
        Divider1dp()

        Spacer(modifier = Modifier.height(24.dp))

        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(Color(0xFFA8C5B5))
            )
            Column(modifier = Modifier.padding(start = 14.dp)) {
                Text(
                    text = "Good to know",
                    fontSize = 13.sp,
                    color = titleColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Each household keeps expenses, budgets and repayments in one private shared space.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun CreateHouseholdBody(
    state: CreateHouseholdUiState,
    onNameChange: (String) -> Unit = {},
    onCopyClick: () -> Unit = {},
    onCreateClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val backgroundColor = Color(0xFFFEF9F0)
    val primaryColor = Color(0xFF0F625C)
    val titleColor = Color(0xFF163B38)
    val errorColor = Color(0xFFC62828)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        errorContainerColor = Color.White,
        focusedBorderColor = primaryColor,
        unfocusedBorderColor = Color(0xFFC5CCCB),
        errorBorderColor = errorColor,
        focusedTextColor = Color.Black,
        unfocusedTextColor = Color.Black,
        errorTextColor = Color.Black,
        errorCursorColor = errorColor,
        errorSupportingTextColor = errorColor
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(40.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = titleColor,
                modifier = Modifier
                    .size(24.dp)
                    .clickable { onBackClick() }
            )
            StepPill(text = "2 of 2")
        }

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = "MAKE IT YOURS",
            fontSize = 12.sp,
            color = primaryColor,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )
        Text(
            text = "Name your household",
            fontSize = 24.sp,
            color = titleColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = "Something everyone at home will recognise.",
            fontSize = 13.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 5.dp)
        )

        Spacer(modifier = Modifier.height(25.dp))

        Text(
            text = "Household name",
            fontSize = 12.sp,
            color = titleColor,
            fontWeight = FontWeight.SemiBold
        )
        OutlinedTextField(
            value = state.name,
            onValueChange = onNameChange,
            placeholder = {
                Text(
                    "e.g. Kupondole Flat",
                    fontSize = 13.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.SemiBold
                )
            },
            textStyle = TextStyle(fontSize = 14.sp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            isError = state.isNameError,
            supportingText = {
                state.nameError?.let {
                    Text(text = it, fontSize = 12.sp, color = errorColor)
                }
            },
            colors = fieldColors
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFDCE8E2))
                .padding(start = 18.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "Your invite code", fontSize = 12.sp, color = Color.Gray)
                Text(
                    text = state.inviteCode,
                    fontSize = 17.sp,
                    color = primaryColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            IconButton(onClick = onCopyClick) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Copy invite code",
                    tint = titleColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onCreateClick,
            enabled = state.canSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = primaryColor,
                disabledContainerColor = Color(0xFFA3B2AA),
                disabledContentColor = Color.White
            )
        ) {
            Text(
                text = if (state.isLoading) "Creating..." else "Create household",
                fontSize = 14.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun JoinHouseholdBody(
    state: JoinHouseholdUiState,
    onCodeChange: (String) -> Unit = {},
    onJoinClick: () -> Unit = {},
    onHouseholdClick: (String) -> Unit = {},
    onRetryHouseholds: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current

    val backgroundColor = Color(0xFFFEF9F0)
    val primaryColor = Color(0xFF0F625C)
    val titleColor = Color(0xFF163B38)
    val errorColor = Color(0xFFC62828)

    val householdsError = state.householdsError

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        errorContainerColor = Color.White,
        focusedBorderColor = primaryColor,
        unfocusedBorderColor = Color(0xFFC5CCCB),
        errorBorderColor = errorColor,
        focusedTextColor = Color.Black,
        unfocusedTextColor = Color.Black,
        errorTextColor = Color.Black,
        errorCursorColor = errorColor,
        errorSupportingTextColor = errorColor
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(40.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = titleColor,
                modifier = Modifier
                    .size(24.dp)
                    .clickable { onBackClick() }
            )
            StepPill(text = "2 of 2")
        }

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = "JOIN YOUR HOME",
            fontSize = 12.sp,
            color = primaryColor,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )
        Text(
            text = "Join a household",
            fontSize = 24.sp,
            color = titleColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = if (state.households.isEmpty()) {
                "Ask a housemate for the code shown when they created the household."
            } else {
                "Open one of your households, or join another with an invite code."
            },
            fontSize = 13.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 5.dp)
        )

        Spacer(modifier = Modifier.height(25.dp))

        when {
            state.isLoadingHouseholds -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = primaryColor,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "Loading your households...",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            householdsError != null -> {
                Text(text = householdsError, fontSize = 13.sp, color = errorColor)
                Text(
                    text = "Try again",
                    fontSize = 13.sp,
                    color = primaryColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { onRetryHouseholds() }
                        .padding(vertical = 8.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            state.households.isNotEmpty() -> {
                Text(
                    text = "YOUR HOUSEHOLDS",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Divider1dp()
                state.households.forEach { household ->
                    HouseholdOptionRow(
                        icon = Icons.Outlined.Home,
                        tileColor = Color(0xFFDCE8E2),
                        iconTint = primaryColor,
                        title = household.name,
                        subtitle = if (household.isOwner) "Owner" else "Member",
                        onClick = { onHouseholdClick(household.id) }
                    )
                    Divider1dp()
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "JOIN ANOTHER WITH A CODE",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        Text(
            text = "Invite code",
            fontSize = 12.sp,
            color = titleColor,
            fontWeight = FontWeight.SemiBold
        )
        OutlinedTextField(
            value = state.code,
            onValueChange = onCodeChange,
            placeholder = {
                Text(
                    "e.g. KTM-7248",
                    fontSize = 13.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.SemiBold
                )
            },
            textStyle = TextStyle(
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            isError = state.isCodeError,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    if (state.canSubmit) onJoinClick()
                }
            ),
            supportingText = {
                state.codeError?.let {
                    Text(text = it, fontSize = 12.sp, color = errorColor)
                }
            },
            colors = fieldColors
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onJoinClick,
            enabled = state.canSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = primaryColor,
                disabledContainerColor = Color(0xFFA3B2AA),
                disabledContentColor = Color.White
            )
        ) {
            Text(
                text = if (state.isLoading) "Joining..." else "Join household",
                fontSize = 14.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun StepPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFFDCE8E2))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = Color(0xFF163B38),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun HouseholdOptionRow(
    icon: ImageVector,
    tileColor: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(tileColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                color = Color(0xFF163B38),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color.Gray,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color(0xFF163B38)
        )
    }
}

@Composable
private fun Divider1dp() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0xFFE6E2DA))
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HouseholdChoicePreview() {
    SplitStayTheme { HouseholdChoiceBody() }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun CreateHouseholdPreview() {
    SplitStayTheme {
        CreateHouseholdBody(state = CreateHouseholdUiState(inviteCode = "KTM-7248"))
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun JoinHouseholdPreview() {
    SplitStayTheme {
        JoinHouseholdBody(
            state = JoinHouseholdUiState(
                code = "KTM-7248",
                isLoadingHouseholds = false,
                households = listOf(
                    JoinedHousehold("1", "Kupondole Flat", "owner"),
                    JoinedHousehold("2", "Lalitpur Office", "member")
                )
            )
        )
    }
}