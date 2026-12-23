package com.lostpawfinder.app.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.lostpawfinder.app.ui.components.PawLogo
import com.lostpawfinder.app.ui.navigation.Dest
import com.lostpawfinder.app.ui.theme.OrangePrimary
import kotlinx.coroutines.launch

private data class OnboardPage(val title: String, val body: String, val icon: ImageVector)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    onSignIn: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val pages = listOf(
        OnboardPage(
            "Every Paw Deserves\nto Come Home.",
            "Report a missing pet in minutes, share it with your neighbourhood, and let our photo-matching look for lookalikes.",
            Icons.Filled.Pets
        ),
        OnboardPage(
            "Found a pet?\nYou are not alone.",
            "Post a found report with a photo and location. Nearby owners are alerted instantly and matches are suggested automatically.",
            Icons.Filled.Favorite
        ),
        OnboardPage(
            "Sightings that\nbring them home.",
            "Community sightings, distance-aware alerts and secure messaging help turn a sighting into a reunion.",
            Icons.Filled.LocationOn
        )
    )
    var page by remember { mutableIntStateOf(0) }
    val current = pages[page]

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = {
                viewModel.setOnboardingSeen()
                onFinish()
            }) { Text("Skip") }
        }
        Spacer(Modifier.height(24.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier.size(180.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PawLogo(size = 84.dp)
                    Spacer(Modifier.height(10.dp))
                    Icon(
                        current.icon, contentDescription = null,
                        tint = OrangePrimary, modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(32.dp))
        Text(
            current.title,
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(14.dp))
        Text(
            current.body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pages.indices.forEach { index ->
                Box(
                    modifier = Modifier.size(if (index == page) 28.dp else 10.dp, 10.dp)
                        .clip(CircleShape)
                        .background(if (index == page) OrangePrimary else MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = {
                if (page < pages.lastIndex) {
                    page++
                } else {
                    viewModel.setOnboardingSeen()
                    onFinish()
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
        ) {
            Text(if (page < pages.lastIndex) "Continue" else "Get Started", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        TextButton(
            onClick = { onSignIn() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("I already have an account — Sign in")
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Lost Paw Finder • Every Paw Deserves to Come Home.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun LoginScreen(
    onSuccess: () -> Unit,
    onGoRegister: () -> Unit,
    onGoForgot: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        PawLogo(size = 64.dp)
        Spacer(Modifier.height(16.dp))
        Text("Welcome back", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
        Text(
            "Sign in to track alerts, matches and your reports.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(24.dp))
        ErrorBanner(error)
        SuccessBanner(info)
        LabeledField("Email", email, { email = it }, "you@example.com", keyboardType = KeyboardType.Email)
        Spacer(Modifier.height(14.dp))
        PasswordField("Password", password, { password = it })
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onGoForgot) { Text("Forgot password?") }
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                if (email.isBlank() || password.isBlank()) {
                    error = "Enter both email and password."
                    return@Button
                }
                busy = true; error = null
                scope.launch {
                    val result = viewModel.login(email, password)
                    busy = false
                    result.fold(
                        onSuccess = { onSuccess() },
                        onFailure = { error = it.message ?: "Sign-in failed. Please try again." }
                    )
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
        ) {
            if (busy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
            else Text("Sign in", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                info = if (viewModel.isFirebaseConfigured) {
                    "Firebase is connected, but Google Sign-In also needs an OAuth Web Client ID " +
                        "configured in Firebase Console (see SETUP.md). Email sign-in above is fully functional."
                } else {
                    "Google Sign-In activates once Firebase credentials are added " +
                        "(app/google-services.json — see SETUP.md). Until then, use email sign-in " +
                        "or continue as guest below; nothing is being faked."
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Continue with Google", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = {
                busy = true
                scope.launch {
                    viewModel.continueAsGuest()
                    busy = false
                    onSuccess()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Continue as community guest")
        }
        Spacer(Modifier.height(16.dp))
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Demo / preview account (seeded sample data)", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Email: member@lostpawfinder.local")
                Text("Password: LostPaw2026!")
                Spacer(Modifier.height(8.dp))
                Text(
                    "Tap to fill these in",
                    color = OrangePrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        email = "member@lostpawfinder.local"
                        password = "LostPaw2026!"
                    }.padding(4.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Text("New to Lost Paw Finder? ")
            Text(
                "Create account",
                color = OrangePrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onGoRegister() }.padding(4.dp)
            )
        }
    }
}

@Composable
fun RegisterScreen(
    onSuccess: () -> Unit,
    onGoLogin: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        PawLogo(size = 64.dp)
        Spacer(Modifier.height(16.dp))
        Text("Create account", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
        Text(
            "Join the community that brings pets home.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(24.dp))
        ErrorBanner(error)
        LabeledField("Full name", name, { name = it }, "Your name")
        Spacer(Modifier.height(14.dp))
        LabeledField("Email", email, { email = it }, "you@example.com", keyboardType = KeyboardType.Email)
        Spacer(Modifier.height(14.dp))
        LabeledField("Phone (optional, for reunions)", phone, { phone = it }, "+1 555 000 0000", keyboardType = KeyboardType.Phone)
        Spacer(Modifier.height(14.dp))
        PasswordField("Password", password, { password = it }, "At least 6 characters")
        Spacer(Modifier.height(14.dp))
        PasswordField("Confirm password", confirm, { confirm = it })
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                when {
                    name.trim().length < 2 -> error = "Please enter your name."
                    !email.contains("@") -> error = "Enter a valid email address."
                    password.length < 6 -> error = "Password must be at least 6 characters."
                    password != confirm -> error = "Passwords do not match."
                    else -> {
                        busy = true; error = null
                        scope.launch {
                            val result = viewModel.register(name, email, phone, password)
                            busy = false
                            result.fold(
                                onSuccess = { onSuccess() },
                                onFailure = { error = it.message ?: "Registration failed." }
                            )
                        }
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
        ) {
            if (busy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
            else Text("Create account", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Text("Already have an account? ")
            Text(
                "Sign in",
                color = OrangePrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onGoLogin() }.padding(4.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Accounts are stored securely on this device (salted SHA-256). When Firebase is configured (see SETUP.md), registration also syncs to Firebase Auth/Firestore.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ForgotPasswordScreen(
    onBackToLogin: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    var email by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
    ) {
        TextButton(onClick = onBackToLogin) { Text("‹ Back to sign in") }
        Spacer(Modifier.height(12.dp))
        Text("Forgot password?", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Text(
            if (viewModel.isFirebaseConfigured) {
                "Enter your account email and we will send a Firebase reset email."
            } else {
                "Enter your account email and choose a new password. " +
                    "(With Firebase configured this sends a reset email instead — see SETUP.md.)"
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(20.dp))
        ErrorBanner(error)
        SuccessBanner(success)
        LabeledField("Email", email, { email = it }, "you@example.com", keyboardType = KeyboardType.Email)
        if (!viewModel.isFirebaseConfigured) {
            Spacer(Modifier.height(14.dp))
            PasswordField("New password", newPassword, { newPassword = it }, "At least 6 characters")
            Spacer(Modifier.height(14.dp))
            PasswordField("Confirm new password", confirm, { confirm = it })
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                if (!email.contains("@")) {
                    error = "Enter a valid email address."
                    return@Button
                }
                if (!viewModel.isFirebaseConfigured &&
                    (newPassword.length < 6 || newPassword != confirm)
                ) {
                    error = if (newPassword.length < 6) "Password must be at least 6 characters." else "Passwords do not match."
                    return@Button
                }
                busy = true; error = null; success = null
                scope.launch {
                    if (viewModel.isFirebaseConfigured) {
                        val result = viewModel.sendFirebaseReset(email)
                        busy = false
                        result.fold(
                            onSuccess = { success = "Password reset email sent to $email. Check your inbox." },
                            onFailure = { error = it.message ?: "Could not send reset email." }
                        )
                    } else {
                        val result = viewModel.resetPassword(email, newPassword)
                        busy = false
                        result.fold(
                            onSuccess = { success = "Password updated. You can now sign in with the new password." },
                            onFailure = { error = it.message ?: "Could not reset password." }
                        )
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
        ) {
            if (busy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
            else Text(
                if (viewModel.isFirebaseConfigured) "Send reset email" else "Reset password",
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onBackToLogin, modifier = Modifier.fillMaxWidth()) {
            Text("Back to sign in")
        }
    }
}
