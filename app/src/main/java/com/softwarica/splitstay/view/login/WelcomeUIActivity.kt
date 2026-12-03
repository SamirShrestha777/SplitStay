package com.softwarica.splitstay.view.login

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.R
import com.softwarica.splitstay.navigation.AppNavigator
import com.softwarica.splitstay.repository.startGoogleSignIn
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.view.register.AppLogo
import com.softwarica.splitstay.viewmodel.login.SessionRestoreDestination
import com.softwarica.splitstay.viewmodel.login.SessionRestoreViewModel
import kotlinx.coroutines.launch

class WelcomeUIActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SplitStayTheme {
                val restoreViewModel: SessionRestoreViewModel = viewModel()
                val restoreState by restoreViewModel.uiState.collectAsState()

                LaunchedEffect(restoreState.destination) {
                    when (val dest = restoreState.destination) {
                        is SessionRestoreDestination.HouseholdDetails -> {
                            AppNavigator.toHouseholdDetails(
                                context = this@WelcomeUIActivity,
                                householdId = dest.householdId,
                                finishCurrent = true
                            )
                        }

                        SessionRestoreDestination.CreateHousehold -> {
                            AppNavigator.toCreateHousehold(this@WelcomeUIActivity)
                            finish()
                        }

                        SessionRestoreDestination.Welcome, null -> Unit
                    }
                }

                val networkError = restoreState.networkError
                when {
                    restoreState.isChecking -> {
                        SessionLoadingScreen()
                    }

                    networkError != null -> {
                        SessionErrorRetryScreen(
                            message = networkError,
                            onRetryClick = restoreViewModel::retry
                        )
                    }

                    restoreState.destination == SessionRestoreDestination.Welcome -> {
                        WelcomeBody(
                            onGetStartedClick = { AppNavigator.toRegister(this) },
                            onSignInClick = { AppNavigator.toLogin(this) },
                            onGoogleClick = {
                                lifecycleScope.launch {
                                    startGoogleSignIn().onFailure {
                                        Toast.makeText(
                                            this@WelcomeUIActivity,
                                            "Google sign-in failed. Check your connection and try again.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        )
                    }

                    else -> {
                        SessionLoadingScreen()
                    }
                }
            }
        }
    }
}

@Composable
fun WelcomeBody(
    onGetStartedClick: () -> Unit = {},
    onSignInClick: () -> Unit = {},
    onGoogleClick: () -> Unit = {}
) {
    val backgroundColor = Color(0xFFFEF9F0)
    val primaryColor = Color(0xFF0F625C)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(40.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLogo(size = 40.dp)
        }

        Spacer(modifier = Modifier.height(60.dp))

        Text(
            text = "Shared costs, sorted.",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF183B38)
        )

        Text(
            text = "Track rent, groceries and bills with your\nhousemates.",
            fontSize = 12.sp,
            color = Color.Gray,
            lineHeight = 17.sp,
            modifier = Modifier.padding(top = 8.dp)
        )

        Image(
            painter = painterResource(id = R.drawable.welcometoapp),
            contentDescription = "Housemates sharing expenses",
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .padding(top = 35.dp)
        )

        Spacer(modifier = Modifier.height(45.dp))

        Button(
            onClick = onGetStartedClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(9.dp),
            colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
        ) {
            Text(
                text = "Get started",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Button(
            onClick = onSignInClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(top = 6.dp),
            shape = RoundedCornerShape(9.dp),
            colors = ButtonDefaults.buttonColors(containerColor = backgroundColor),
            border = BorderStroke(1.dp, primaryColor)
        ) {
            Text(
                text = "Sign in",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = primaryColor
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(top = 6.dp)
                .clickable { onGoogleClick() },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.google),
                contentDescription = "Google logo",
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Continue with Google",
                fontSize = 12.sp,
                color = primaryColor,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Text(
            text = "By continuing, you agree to our Terms and Privacy Policy.",
            fontSize = 8.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 10.dp)
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun WelcomePreview() {
    SplitStayTheme { WelcomeBody() }
}