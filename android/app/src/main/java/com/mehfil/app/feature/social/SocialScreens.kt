package com.mehfil.app.feature.social

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mehfil.app.core.designsystem.AppTopBar
import com.mehfil.app.core.designsystem.EmptyState
import com.mehfil.app.core.designsystem.GoldButton
import com.mehfil.app.core.designsystem.Muted
import com.mehfil.app.core.designsystem.PremiumCard
import com.mehfil.app.data.remote.MehfilApi
import com.mehfil.app.domain.model.Friend
import com.mehfil.app.domain.model.InboxPayload
import com.mehfil.app.domain.model.SessionUser
import kotlinx.coroutines.launch

@Composable
fun FriendsScreen(api: MehfilApi, onBack: () -> Unit = {}) {
    var query by remember { mutableStateOf("") }
    var friends by remember { mutableStateOf<List<Friend>>(emptyList()) }
    var results by remember { mutableStateOf<List<SessionUser>>(emptyList()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { friends = api.friends() }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        AppTopBar("Friends", onBack)
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Search friends") })
        GoldButton("Search", Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            scope.launch { results = api.searchUsers(query) }
        }
        LazyColumn {
            items(results) { user ->
                PremiumCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(user.username)
                    Text(user.mehfilId, color = Muted)
                    TextButton(onClick = { scope.launch { api.sendFriend(mapOf("userId" to user.id)) } }) { Text("Add Friend") }
                }
            }
            if (friends.isEmpty() && results.isEmpty()) item { EmptyState("No friends yet", "Search a username or MEHFIL ID.") }
            items(friends) { friend ->
                PremiumCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text("${friend.username} · ${if (friend.online) "Online" else "Offline"}")
                    Row {
                        TextButton(onClick = { scope.launch { friends = api.removeFriend(friend.id) } }) { Text("Remove") }
                        TextButton(onClick = { scope.launch { api.block(friend.id); friends = api.friends() } }) { Text("Block") }
                    }
                }
            }
        }
    }
}

@Composable
fun InboxScreen(api: MehfilApi, onOpenAdda: (String) -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var inbox by remember { mutableStateOf<InboxPayload?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { inbox = api.inbox() }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Inbox")
        TabRow(tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Requests") })
            Tab(tab == 1, { tab = 1 }, text = { Text("Reports") })
        }
        val data = inbox
        if (data == null) Text("Loading inbox…", color = Muted, modifier = Modifier.padding(16.dp))
        else if (tab == 0) {
            LazyColumn {
                if (data.friendRequests.incoming.isEmpty() && data.invitations.isEmpty() && data.notifications.isEmpty()) {
                    item { EmptyState("No requests", "Friend requests and room invitations will land here.") }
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
                if (data.reports.isEmpty()) item { EmptyState("No reports", "Reports you file will show status here.") }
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
