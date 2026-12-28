package com.mehfil.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mehfil.app.core.designsystem.AddaCardView
import com.mehfil.app.core.designsystem.CurrencyBar
import com.mehfil.app.core.designsystem.Avatar
import com.mehfil.app.core.designsystem.EmptyState
import com.mehfil.app.core.designsystem.ErrorState
import com.mehfil.app.core.designsystem.Gold
import com.mehfil.app.core.designsystem.GoldButton
import com.mehfil.app.core.designsystem.LoadingState
import com.mehfil.app.core.designsystem.Muted
import com.mehfil.app.core.designsystem.PremiumCard
import com.mehfil.app.core.designsystem.SectionTitle
import com.mehfil.app.core.designsystem.StatPill
import com.mehfil.app.data.remote.MehfilApi
import com.mehfil.app.domain.model.AddaCard
import com.mehfil.app.domain.model.Friend
import com.mehfil.app.domain.model.HomeFeed
import com.mehfil.app.domain.model.SessionUser

@Composable
fun HomeScreen(
    user: SessionUser,
    api: MehfilApi,
    onOpenAdda: (String) -> Unit,
    onDiscover: () -> Unit,
    onCreate: () -> Unit,
    onRewards: () -> Unit,
    onVip: () -> Unit,
    onInbox: () -> Unit,
    onFriends: () -> Unit,
) {
    var feed by remember { mutableStateOf<HomeFeed?>(null) }
    var friends by remember { mutableStateOf<List<Friend>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    fun load() {
        loading = true
        error = null
    }
    LaunchedEffect(loading) {
        if (!loading) return@LaunchedEffect
        runCatching {
            feed = api.home()
            friends = api.friends()
        }.onFailure { error = it.message }
        loading = false
    }

    when {
        loading -> LoadingState()
        error != null -> ErrorState(error ?: "Could not load home") { load() }
        else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                CurrencyBar(user.wallet.diamonds, user.wallet.coins, Modifier.padding(top = 12.dp))
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("MEHFIL", color = Color(0xFFFFE08A), style = MaterialTheme.typography.headlineMedium)
                        Text("Tonight’s adda is live", color = Muted)
                    }
                    IconButton(onClick = onInbox) { Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = Gold) }
                }
                PremiumCard(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(user.photoUrl, user.username, 56)
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Text(user.username, style = MaterialTheme.typography.titleLarge)
                            Text("ID ${user.mehfilId}  ·  Lv ${user.level}", color = Muted)
                            LinearProgressIndicator(progress = { ((user.xp % 100) / 100f).coerceIn(0.05f, 1f) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), color = Gold)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatPill("Coins", user.wallet.coins.toString())
                        StatPill("Diamonds", user.wallet.diamonds.toString())
                        StatPill("VIP", if (user.vipLevel > 0) "VIP ${user.vipLevel}" else "Guest")
                    }
                }
                PremiumCard(Modifier.fillMaxWidth().padding(top = 12.dp), onVip) {
                    Text("VIP Membership", color = Gold, style = MaterialTheme.typography.titleLarge)
                    Text("Unlock royal entry, gold usernames, and exclusive gifts.", color = Muted)
                }
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldButton("Search Adda", Modifier.weight(1f), onClick = onDiscover)
                    GoldButton("Create Adda", Modifier.weight(1f), onClick = onCreate)
                }
                GoldButton("Daily Rewards", Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onRewards)
                SectionTitle("Friends online")
                if (friends.isEmpty()) EmptyState("No friends yet", "Search people and send a request from Friends.")
                else LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(friends) { friend ->
                        PremiumCard(onClick = onFriends) {
                            Avatar(friend.photoUrl, friend.username)
                            Text(friend.username)
                        }
                    }
                }
                AddaSection("Featured Adda", feed?.featured.orEmpty(), onOpenAdda)
                AddaSection("Trending Adda", feed?.trending.orEmpty(), onOpenAdda)
                AddaSection("Popular Adda", feed?.popular.orEmpty(), onOpenAdda)
                AddaSection("Recommended Adda", feed?.recommended.orEmpty(), onOpenAdda)
                AddaSection("Recently visited", feed?.recent.orEmpty(), onOpenAdda)
            }
        }
    }
}

@Composable
private fun AddaSection(title: String, items: List<AddaCard>, onOpen: (String) -> Unit) {
    SectionTitle(title)
    if (items.isEmpty()) EmptyState("Nothing here yet", "Create an Adda or check discovery.")
    else items.forEach { AddaCardView(it) { onOpen(it.id) } }
}
