package com.mehfil.app.feature.social

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mehfil.app.core.designsystem.Avatar
import com.mehfil.app.core.designsystem.EmptyState
import com.mehfil.app.core.designsystem.GoldButton
import com.mehfil.app.core.designsystem.Muted
import com.mehfil.app.core.designsystem.PremiumCard
import com.mehfil.app.core.designsystem.ScreenHeader
import com.mehfil.app.core.designsystem.SoftWhite
import com.mehfil.app.data.remote.MehfilApi
import com.mehfil.app.domain.model.Friend
import com.mehfil.app.domain.model.InboxPayload
import com.mehfil.app.domain.model.SessionUser
import kotlinx.coroutines.launch

@Composable
fun FriendsScreen(api: MehfilApi, addaId: String? = null, onBack: () -> Unit = {}) {
    var query by remember { mutableStateOf("") }
    var friends by remember { mutableStateOf<List<Friend>>(emptyList()) }
    var results by remember { mutableStateOf<List<SessionUser>>(emptyList()) }
    var shareId by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    LaunchedEffect(addaId) {
        friends = api.friends()
        if (!addaId.isNullOrBlank()) shareId = runCatching { api.adda(addaId).addaId }.getOrDefault("")
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader("Invite Friends", onBack = onBack)
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF1E5BFF)).padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) { Text("BUDDIES", color = Color.White, fontWeight = FontWeight.Black) }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(top = 10.dp), placeholder = { Text("Search your buddy…") }, singleLine = true)
        GoldButton("Search", Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            scope.launch { results = api.searchUsers(query) }
        }
        status?.let { Text(it, color = SoftWhite, modifier = Modifier.padding(bottom = 6.dp)) }
        LazyColumn(Modifier.weight(1f)) {
            items(results) { user ->
                BuddyRow(user.username, user.photoUrl, if (addaId.isNullOrBlank()) "Add" else "Invite") {
                    scope.launch {
                        if (addaId.isNullOrBlank()) {
                            runCatching { api.sendFriend(mapOf("userId" to user.id)) }.onSuccess { status = "Request sent to ${user.username}" }
                        } else {
                            runCatching { api.invite(mapOf("addaId" to addaId, "userId" to user.id)) }
                                .onSuccess { status = "Invited ${user.username}" }
                                .onFailure { status = it.message }
                        }
                    }
                }
            }
            if (friends.isEmpty() && results.isEmpty()) item { EmptyState("No friends yet", "Search a username or MEHFIL ID.") }
            items(friends) { friend ->
                BuddyRow(friend.username, friend.photoUrl, if (addaId.isNullOrBlank()) "Remove" else "Invite") {
                    scope.launch {
                        if (addaId.isNullOrBlank()) friends = api.removeFriend(friend.id)
                        else runCatching { api.invite(mapOf("addaId" to addaId, "userId" to friend.id)) }
                            .onSuccess { status = "Invited ${friend.username}" }
                            .onFailure { status = it.message }
                    }
                }
            }
        }
        if (shareId.isNotBlank()) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF102868)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("SHARE ID:", color = Color(0xFFFFE08A), fontWeight = FontWeight.Bold)
                    Text(shareId, color = Color.White, fontWeight = FontWeight.Black)
                }
                GoldButton("Share") {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Join my MEHFIL Adda · ID $shareId")
                    }
                    context.startActivity(Intent.createChooser(send, "Share Adda ID"))
                }
            }
        }
    }
}

@Composable
private fun BuddyRow(name: String, photo: String?, action: String, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF1B4ED6)).border(1.dp, Color(0xFF8FBEFF), RoundedCornerShape(14.dp)).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(photo, name, 42)
        Text(name, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
        Box(
            Modifier.clip(RoundedCornerShape(16.dp)).border(1.dp, Color(0xFFFFC14D), RoundedCornerShape(16.dp)).clickable(onClick = onAction).padding(horizontal = 14.dp, vertical = 6.dp),
        ) { Text(action, color = Color(0xFFFFE08A), fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun InboxScreen(api: MehfilApi, onOpenAdda: (String) -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var inbox by remember { mutableStateOf<InboxPayload?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { inbox = api.inbox() }
    Box(Modifier.fillMaxSize().background(Color(0x99081440)).padding(16.dp)) {
        Column(
            Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Color(0xFF0E3A9A)).border(2.dp, Color(0xFFFFC14D), RoundedCornerShape(18.dp)).padding(12.dp),
        ) {
            ScreenHeader("Inbox")
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF1E6FE8)).padding(4.dp)) {
                InboxTab("REQUESTS", tab == 0, Modifier.weight(1f)) { tab = 0 }
                InboxTab("REPORT", tab == 1, Modifier.weight(1f)) { tab = 1 }
            }
            val data = inbox
            if (data == null) Text("Loading inbox…", color = Muted, modifier = Modifier.padding(16.dp))
            else if (tab == 0) {
                LazyColumn {
                    if (data.friendRequests.incoming.isEmpty() && data.invitations.isEmpty() && data.notifications.isEmpty()) {
                        item { EmptyState("NO MESSAGE AVAILABLE", "Friend requests and room invitations will land here.") }
                    }
                    items(data.friendRequests.incoming) { request ->
                        PremiumCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(request.user?.username ?: "Someone")
                            Row {
                                TextButton(onClick = { scope.launch { api.acceptFriend(request.id); inbox = api.inbox() } }) { Text("Accept") }
                                TextButton(onClick = { scope.launch { api.rejectFriend(request.id); inbox = api.inbox() } }) { Text("Reject") }
                            }
                        }
                    }
                    items(data.invitations) { invite ->
                        PremiumCard(Modifier.fillMaxWidth().padding(vertical = 4.dp), onClick = {
                            invite["addaId"]?.toString()?.let(onOpenAdda)
                        }) { Text("Invitation to ${invite["addaName"] ?: "Adda"}") }
                    }
                    items(data.notifications) { note ->
                        PremiumCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(note["title"]?.toString() ?: "Notification")
                            Text(note["body"]?.toString() ?: "", color = Muted)
                        }
                    }
                }
            } else {
                LazyColumn {
                    if (data.reports.isEmpty()) item { EmptyState("NO MESSAGE AVAILABLE", "Reports you file will show status here.") }
                    items(data.reports) { report ->
                        PremiumCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(report["reason"]?.toString() ?: "Report")
                            Text("Status: ${report["status"]}", color = Muted)
                            Text(report["details"]?.toString() ?: "", color = Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InboxTab(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(16.dp)).background(if (selected) Color(0xFFFFC14D) else Color.Transparent).clickable(onClick = onClick).padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = if (selected) Color(0xFF3A2200) else Color.White, fontWeight = FontWeight.Black) }
}
