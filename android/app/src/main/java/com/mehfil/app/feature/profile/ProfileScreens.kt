package com.mehfil.app.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mehfil.app.core.designsystem.AppTopBar
import com.mehfil.app.core.designsystem.Avatar
import com.mehfil.app.core.designsystem.Gold
import com.mehfil.app.core.designsystem.GoldButton
import com.mehfil.app.core.designsystem.Muted
import com.mehfil.app.core.designsystem.PremiumCard
import com.mehfil.app.data.remote.MehfilApi
import com.mehfil.app.domain.model.SessionUser
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(user: SessionUser, onEdit: () -> Unit, onEffects: () -> Unit, onFriends: () -> Unit, onSettings: () -> Unit, onLogout: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Avatar(user.photoUrl, user.username, 84)
        Text(user.username, color = Gold)
        Text("ID ${user.mehfilId}", color = Muted)
        Text(user.email, color = Muted)
        Text("${user.country} · Level ${user.level} · ${user.xp} XP")
        if (user.vipLevel > 0) Text("VIP ${user.vipLevel}", color = Gold)
        PremiumCard(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Text(user.bio.ifBlank { "Add a bio so the adda knows your vibe." })
            Text("Entry: ${user.equippedEntryEffectId ?: "None"}", color = Muted)
            Text("Chat: ${user.equippedBubbleEffectId ?: user.equippedUsernameEffectId ?: "None"}", color = Muted)
        }
        GoldButton("Edit Profile", Modifier.fillMaxWidth(), onClick = onEdit)
        GoldButton("Effects Collection", Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onEffects)
        GoldButton("Friends", Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onFriends)
        GoldButton("Settings", Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onSettings)
        GoldButton("Sign out", Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onLogout)
    }
}

@Composable
fun EditProfileScreen(user: SessionUser, api: MehfilApi, onSaved: () -> Unit, onBack: (() -> Unit)? = null) {
    var username by remember { mutableStateOf(user.username) }
    var country by remember { mutableStateOf(user.country) }
    var bio by remember { mutableStateOf(user.bio) }
    var photo by remember { mutableStateOf(user.photoUrl.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        AppTopBar("Edit Profile", onBack)
        OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(), label = { Text("Username") })
        OutlinedTextField(photo, { photo = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Profile Picture URL") })
        OutlinedTextField(country, { country = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Country") })
        OutlinedTextField(bio, { bio = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Bio") })
        error?.let { Text(it) }
        GoldButton("Save", Modifier.fillMaxWidth().padding(top = 12.dp)) {
            scope.launch {
                runCatching { api.updateMe(mapOf("username" to username, "country" to country, "bio" to bio, "photoUrl" to photo)) }
                    .onSuccess { onSaved() }
                    .onFailure { error = it.message }
            }
        }
    }
}

@Composable
fun SetupProfileScreen(user: SessionUser, api: MehfilApi, onDone: () -> Unit) {
    EditProfileScreen(user, api, onDone)
}

@Composable
fun SettingsScreen(api: MehfilApi, onBack: () -> Unit = {}) {
    var friendRequests by remember { mutableStateOf(true) }
    var gifts by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        AppTopBar("Settings", onBack)
        Text("Notification preferences")
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text("Friend requests", Modifier.weight(1f))
            Switch(checked = friendRequests, onCheckedChange = { friendRequests = it })
        }
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text("Gifts", Modifier.weight(1f))
            Switch(checked = gifts, onCheckedChange = { gifts = it })
        }
        GoldButton("Save preferences", Modifier.fillMaxWidth()) {
            scope.launch { api.prefs(mapOf("friendRequests" to friendRequests, "gifts" to gifts)) }
        }
        Text("Firebase Cloud Messaging tokens are stored when a google-services.json is configured.", color = Muted, modifier = Modifier.padding(top = 16.dp))
    }
}
