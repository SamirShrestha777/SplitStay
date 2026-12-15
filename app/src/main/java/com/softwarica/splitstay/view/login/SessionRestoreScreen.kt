package com.softwarica.splitstay.view.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.view.register.AppLogo

private val SplashBackground = Color(0xFFFEF9F0)
private val SplashPrimaryGreen = Color(0xFF0F625C)
private val SplashTitleGreen = Color(0xFF183B38)
private val SplashSubtitleGray = Color(0xFF6B7A74)

/**
 * Splash/loading view shown while waiting for Supabase session status initialization
 * so logged-in users never see a flash of the Welcome screen.
 */
@Composable
fun SessionLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AppLogo(size = 56.dp)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "SplitStay",
                color = SplashTitleGreen,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(24.dp))
            CircularProgressIndicator(
                color = SplashPrimaryGreen,
                modifier = Modifier.size(32.dp),
                strokeWidth = 3.dp
            )
        }
    }
}

/**
 * Friendly retry state shown when restoring a logged-in user's households fails due to network error.
 */
@Composable
fun SessionErrorRetryScreen(
    message: String,
    onRetryClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AppLogo(size = 48.dp)
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = message,
                color = SplashSubtitleGray,
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onRetryClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SplashPrimaryGreen,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Try again",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SessionLoadingPreview() {
    SplitStayTheme {
        SessionLoadingScreen()
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SessionErrorRetryPreview() {
    SplitStayTheme {
        SessionErrorRetryScreen(
            message = "Couldn't load your household. Check your connection and try again.",
            onRetryClick = {}
        )
    }
}
