package com.mehfil.app.feature.auth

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mehfil.app.BuildConfig
import com.mehfil.app.R
import com.mehfil.app.core.designsystem.ElectricBlue
import com.mehfil.app.core.designsystem.Gold
import com.mehfil.app.core.designsystem.GoldButton
import com.mehfil.app.core.designsystem.MehfilGradient
import com.mehfil.app.core.designsystem.Muted
import com.mehfil.app.core.designsystem.Navy
import com.mehfil.app.core.designsystem.SoftWhite

private data class DevGoogleAccount(val uid: String, val email: String, val name: String)

@Composable
fun LoginScreen(
    state: AuthState,
    apiUrl: String,
    onApiUrlChange: (String) -> Unit,
    onDevGoogle: (String, String, String) -> Unit,
) {
    var picker by remember { mutableStateOf(false) }
    var legal by remember { mutableStateOf<String?>(null) }
    var backend by remember(apiUrl) { mutableStateOf(apiUrl) }
    val accounts = listOf(
        DevGoogleAccount("google-uid-aarav", "aarav.sharma@gmail.com", "Aarav Sharma"),
        DevGoogleAccount("google-uid-meera", "meera.kapoor@gmail.com", "Meera Kapoor"),
        DevGoogleAccount("google-uid-kabir", "kabir.khan@gmail.com", "Kabir Khan"),
    )
    Box(Modifier.fillMaxSize().background(MehfilGradient).padding(24.dp)) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(96.dp).clip(CircleShape).background(Gold), contentAlignment = Alignment.Center) {
                Text("M", color = Navy, fontSize = 42.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(20.dp))
            Text("MEHFIL", color = Gold, fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 6.sp)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.welcome), style = MaterialTheme.typography.headlineMedium, color = SoftWhite)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.tagline), color = Muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = backend,
                onValueChange = {
                    backend = it
                    onApiUrlChange(it)
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Backend URL") },
                supportingText = { Text("Phone: http://YOUR_COMPUTER_IP:3847   Emulator: http://10.0.2.2:3847") },
            )
            Spacer(Modifier.height(16.dp))
            GoldButton(stringResource(R.string.continue_google), Modifier.fillMaxWidth(), enabled = !state.loading) {
                picker = true
            }
            if (state.loading) {
                Spacer(Modifier.height(16.dp))
                Text("Opening your MEHFIL session…", color = ElectricBlue)
            }
            state.error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = Color(0xFFFF5D73), textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text(stringResource(R.string.privacy), color = Muted, modifier = Modifier.clickable { legal = "privacy" })
                Text(stringResource(R.string.terms), color = Muted, modifier = Modifier.clickable { legal = "terms" })
            }
            if (BuildConfig.ALLOW_DEV_GOOGLE_AUTH && BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
                Spacer(Modifier.height(16.dp))
                Text("Local Google account picker is enabled until Firebase client IDs are added.", color = Muted, textAlign = TextAlign.Center, fontSize = 12.sp)
            }
        }
    }
    if (picker) {
        AlertDialog(
            onDismissRequest = { picker = false },
            title = { Text("Choose a Google account") },
            text = {
                Column {
                    accounts.forEach { account ->
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                picker = false
                                onDevGoogle(account.uid, account.email, account.name)
                            }.padding(12.dp),
                        ) {
                            Text(account.name, fontWeight = FontWeight.Bold)
                            Text(account.email, color = Muted)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { picker = false }) { Text("Cancel") } },
        )
    }
    legal?.let { kind ->
        AlertDialog(
            onDismissRequest = { legal = null },
            title = { Text(if (kind == "privacy") "Privacy Policy" else "Terms & Conditions") },
            text = {
                Text(
                    if (kind == "privacy")
                        "MEHFIL uses your Google account only to create and restore your profile. We store your Google UID, display name, email, and profile photo. We never store Google passwords."
                    else
                        "MEHFIL is a social entertainment adda. Be respectful in rooms, gifts, and chat. Wallet balances and rankings are controlled by the server.",
                )
            },
            confirmButton = { TextButton(onClick = { legal = null }) { Text("Close") } },
        )
    }
}
