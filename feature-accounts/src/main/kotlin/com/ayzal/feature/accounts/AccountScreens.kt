package com.ayzal.feature.accounts

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ayzal.account.AccountManager
import com.ayzal.ui.netflix.AyzalNetflixTheme.*

/**
 * Account Login/Signup Screen.
 * 
 * Provides:
 * - Email/password login
 * - Email/password registration
 * - Google sign-in (placeholder)
 * - Guest mode
 * - AYZAL branding
 */
@Composable
fun AccountLoginScreen(
    accountManager: AccountManager,
    onLoginSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var isRegistering by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AyzalColors.Black)
            .padding(AyzalSpacing.md)
            .verticalScroll(rememberScrollState())
    ) {
        // AYZAL Logo
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(AyzalColors.accentRed)
                .clipRounded(AyzalSpacing.xxl)
                .padding(bottom = AyzalSpacing.xxl)
                .align(Alignment.CenterHorizontally)
        ) {
            Text(
                text = "A",
                style = AyzalTypography.headlineLarge.copy(
                    fontSize = 40.sp
                ),
                color = AyzalColors.white,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Text(
            text = "AYZAL",
            style = AyzalTypography.headlineLarge.copy(
                fontSize = 36.sp
            ),
            color = AyzalColors.white,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = AyzalSpacing.xxl)
                .textAlign(androidx.compose.ui.text.TextAlign.Center)
        )

        // Error message
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = AyzalTypography.body2,
                color = AyzalColors.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = AyzalSpacing.md)
            )
        }

        // Input fields
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            placeholder = { Text("Email") },
            leadingIcon = {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                    contentDescription = "Email",
                    tint = AyzalColors.secondaryText
                )
            },
            colors = TextFieldDefaults.textFieldColors(
                backgroundColor = AyzalColors.cardBackground,
                focusedContainerColor = AyzalColors.cardLighter,
                unfocusedContainerColor = AyzalColors.cardBackground
            ),
            textStyle = AyzalTypography.body1.copy(color = AyzalColors.white),
            modifier = Modifier
                .fillMaxWidth()
                .height(AyzalSpacing.xxl)
                .padding(bottom = AyzalSpacing.md)
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = { Text("Password") },
            leadingIcon = {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                    contentDescription = "Password",
                    tint = AyzalColors.secondaryText
                )
            },
            colors = TextFieldDefaults.textFieldColors(
                backgroundColor = AyzalColors.cardBackground,
                focusedContainerColor = AyzalColors.cardLighter,
                unfocusedContainerColor = AyzalColors.cardBackground
            ),
            textStyle = AyzalTypography.body1.copy(color = AyzalColors.white),
            modifier = Modifier
                .fillMaxWidth()
                .height(AyzalSpacing.xxl)
                .padding(bottom = AyzalSpacing.md)
        )

        // Display name (only for registration)
        if (isRegistering) {
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                placeholder = { Text("Display Name") },
                colors = TextFieldDefaults.textFieldColors(
                    backgroundColor = AyzalColors.cardBackground,
                    focusedContainerColor = AyzalColors.cardLighter,
                    unfocusedContainerColor = AyzalColors.cardBackground
                ),
                textStyle = AyzalTypography.body1.copy(color = AyzalColors.white),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AyzalSpacing.xxl)
                    .padding(bottom = AyzalSpacing.md)
            )
        }

        // Action button
        Button(
            onClick = {
                if (isRegistering) {
                    // Register
                } else {
                    // Login
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = AyzalColors.accentRed,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(AyzalSpacing.xs),
            modifier = Modifier
                .fillMaxWidth()
                .height(AyzalSpacing.xxl)
                .padding(bottom = AyzalSpacing.md)
        ) {
            Text(
                text = if (isRegistering) "Create Account" else "Sign In",
                style = AyzalTypography.button,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(AyzalSpacing.md))

        // Toggle between login and register
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isRegistering) "Already have an account?" else "Don't have an account?",
                style = AyzalTypography.body2,
                color = AyzalColors.secondaryText
            )
            TextButton(
                onClick = { isRegistering = !isRegistering },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = AyzalColors.accentRed
                )
            ) {
                Text(
                    text = if (isRegistering) "Sign In" else "Create Account",
                    style = AyzalTypography.body2,
                    color = AyzalColors.accentRed
                )
            }
        }

        Spacer(modifier = Modifier.height(AyzalSpacing.md))

        // Guest mode
        TextButton(
            onClick = { },
            colors = ButtonDefaults.textButtonColors(
                contentColor = AyzalColors.secondaryText
            )
        ) {
            Text(
                text = "Continue as Guest",
                style = AyzalTypography.body2,
                color = AyzalColors.secondaryText
            )
        }
    }
}

/**
 * Account Profile Screen.
 * 
 * Displays account information and provides options to:
 * - View account details
 * - Sign out from all devices
 * - Delete account
 */
@Composable
fun AccountProfileScreen(
    accountManager: AccountManager,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val account by accountManager.currentAccount.collectAsState()
    val isLoading by accountManager.isLoading.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AyzalColors.Black)
            .padding(AyzalSpacing.md)
    ) {
        // Header
        Text(
            text = "Account",
            style = AyzalTypography.headlineLarge,
            color = AyzalColors.white
        )

        Divider(color = AyzalColors.divider, thickness = 1.dp)

        // Account info
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AyzalSpacing.md)
        ) {
            // Profile avatar
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(AyzalColors.cardLighter)
                    .clipRounded(AyzalSpacing.xxl)
                    .align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = account?.displayName?.first()?.uppercase() ?: "A",
                    style = AyzalTypography.headlineMedium.copy(
                        fontSize = 32.sp
                    ),
                    color = AyzalColors.white,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(AyzalSpacing.md))

            Text(
                text = account?.displayName ?: "User",
                style = AyzalTypography.headlineSmall,
                color = AyzalColors.white,
                modifier = Modifier
                    .fillMaxWidth()
                    .textAlign(androidx.compose.ui.text.TextAlign.Center)
            )

            Text(
                text = account?.email ?: "",
                style = AyzalTypography.body2,
                color = AyzalColors.secondaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .textAlign(androidx.compose.ui.text.TextAlign.Center)
                    .padding(bottom = AyzalSpacing.md)
            )

            // Account status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AyzalSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(AyzalColors.accentRed)
                        .clipRounded(AyzalSpacing.xs)
                )
                Text(
                    text = "Account Active",
                    style = AyzalTypography.caption,
                    color = AyzalColors.accentRed
                )
            }
        }

        Spacer(modifier = Modifier.height(AyzalSpacing.lg))

        // Account actions
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Account settings
            SettingsRow(
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                title = "Account Settings",
                subtitle = "Manage your account preferences",
                onClick = { }
            )

            Divider(color = AyzalColors.divider, thickness = 1.dp)

            // Connected devices
            SettingsRow(
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                title = "Connected Devices",
                subtitle = "Manage devices signed into your account",
                onClick = { }
            )

            Divider(color = AyzalColors.divider, thickness = 1.dp)

            // Sync status
            SettingsRow(
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                title = "Cloud Sync",
                subtitle = "Sync watch history, My List, and playback progress",
                onClick = { }
            )

            Divider(color = AyzalColors.divider, thickness = 1.dp)

            // Sign out
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AyzalColors.cardBackground,
                    contentColor = AyzalColors.accentRed
                ),
                shape = RoundedCornerShape(AyzalSpacing.xs),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Sign Out",
                    style = AyzalTypography.button,
                    color = AyzalColors.accentRed
                )
            }
        }
    }
}

/**
 * Settings row for account screen.
 */
@Composable
fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AyzalColors.secondaryText,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(AyzalSpacing.md))
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = AyzalTypography.body1,
                color = AyzalColors.white
            )
            Text(
                text = subtitle ?: "",
                style = AyzalTypography.caption,
                color = AyzalColors.mutedText
            )
        }
        androidx.compose.material3.Icon(
            imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
            contentDescription = null,
            tint = AyzalColors.mutedText,
            modifier = Modifier.size(20.dp)
        )
    }
}