package com.mehfil.app.feature.economy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mehfil.app.core.designsystem.AppTopBar
import com.mehfil.app.core.designsystem.Avatar
import com.mehfil.app.core.designsystem.BackpackCard
import com.mehfil.app.core.designsystem.CurrencyBar
import com.mehfil.app.core.designsystem.EmptyState
import com.mehfil.app.core.designsystem.GoldButton
import com.mehfil.app.core.designsystem.Muted
import com.mehfil.app.core.designsystem.PremiumCard
import com.mehfil.app.core.designsystem.ScreenHeader
import com.mehfil.app.core.designsystem.ShopRow
import com.mehfil.app.data.remote.LeaderboardResponse
import com.mehfil.app.data.remote.MehfilApi
import com.mehfil.app.domain.model.EffectItem
import com.mehfil.app.domain.model.Gift
import com.mehfil.app.domain.model.ShopProduct
import com.mehfil.app.domain.model.VipPlan
import com.mehfil.app.domain.model.Wallet
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun EffectsScreen(api: MehfilApi, onBack: () -> Unit = {}) {
    var entry by remember { mutableStateOf<List<EffectItem>>(emptyList()) }
    var chat by remember { mutableStateOf<List<EffectItem>>(emptyList()) }
    var gifts by remember { mutableStateOf<List<Gift>>(emptyList()) }
    var wallet by remember { mutableStateOf(Wallet()) }
    var equippedEntry by remember { mutableStateOf<String?>(null) }
    var equippedChat by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        runCatching { entry = api.entryEffects() }
        runCatching { chat = api.chatEffects() }
        runCatching { gifts = api.gifts() }
        runCatching { wallet = api.wallet() }
        runCatching {
            val me = api.me()
            equippedEntry = me.equippedEntryEffectId
            equippedChat = me.equippedChatEffectId
            wallet = me.wallet
        }
    }
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Chat", "Entry", "Gifts", "Frames", "Covers")
    val section = when (tab) {
        0 -> "CHAT"
        1 -> "ENTRY EFFECT"
        2 -> "GIFTS"
        3 -> "ORNAMENT"
        else -> "PROFILE COVER"
    }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        item {
            CurrencyBar(wallet.diamonds, wallet.coins)
            ScreenHeader("Backpack", onBack = onBack)
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { index, label ->
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (tab == index) Color(0xFF3D86FF) else Color(0xFF102868)).border(1.dp, Color(0xFF8FBEFF), RoundedCornerShape(12.dp)).clickable { tab = index }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(label.uppercase(), color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF4EA0FF)).padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                Text(section, color = Color.White, fontWeight = FontWeight.Black)
            }
        }
        status?.let { item { Text(it, color = Muted, modifier = Modifier.padding(top = 8.dp)) } }
        if (tab <= 1) {
            val shown = if (tab == 0) chat else entry
            items(shown.chunked(2)) { pair ->
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { effect ->
                        val selected = if (tab == 0) effect.id == equippedChat else effect.id == equippedEntry
                        BackpackCard(
                            title = effect.name,
                            preview = effect.name.take(1),
                            action = "Equip",
                            locked = false,
                            selected = selected,
                            modifier = Modifier.weight(1f),
                        ) {
                            scope.launch {
                                val type = if (tab == 0) "chat_effect" else "entry_effect"
                                runCatching { api.equip(mapOf("itemType" to type, "itemId" to effect.id)) }
                                    .onFailure {
                                        runCatching { api.purchaseEffect(mapOf("itemType" to type, "itemId" to effect.id, "idempotencyKey" to UUID.randomUUID().toString())) }
                                            .onSuccess {
                                                api.equip(mapOf("itemType" to type, "itemId" to effect.id))
                                                if (tab == 0) equippedChat = effect.id else equippedEntry = effect.id
                                                status = "Equipped ${effect.name}"
                                                wallet = api.wallet()
                                            }
                                            .onFailure { status = it.message ?: "Request failed" }
                                    }
                                    .onSuccess {
                                        if (tab == 0) equippedChat = effect.id else equippedEntry = effect.id
                                        status = "Equipped ${effect.name}"
                                    }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else if (tab == 2) {
            items(gifts.chunked(2)) { pair ->
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { gift ->
                        BackpackCard(gift.name, gift.name.take(1), "${gift.price} coins", locked = true, selected = false, modifier = Modifier.weight(1f)) {}
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            item {
                EmptyState(
                    if (tab == 3) "Frames unlock with level" else "Covers unlock with level",
                    "Keep hosting and gifting to unlock the next backpack slot.",
                )
            }
        }
    }
}

@Composable
fun ShopScreen(addaId: String, api: MehfilApi, onBack: () -> Unit = {}) {
    var products by remember { mutableStateOf<List<ShopProduct>>(emptyList()) }
    var confirm by remember { mutableStateOf<ShopProduct?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { products = api.shop() }
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFFFF8AB5), Color(0xFFFFC1D8), Color(0xFFFF8AB5)))).padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            ScreenHeader("Shop", onClose = onBack)
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            status?.let { item { Text(it, color = Color.White, modifier = Modifier.padding(vertical = 8.dp)) } }
            items(products) { product ->
                ShopRow(product.name, "${product.description}   ·   ${product.price} coins") { confirm = product }
            }
        }
    }
    confirm?.let { product ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Confirm purchase") },
            text = { Text("Buy ${product.name} for ${product.price} coins?") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching {
                            api.purchaseShop(mapOf("addaId" to addaId, "productId" to product.id, "idempotencyKey" to UUID.randomUUID().toString(), "password" to "mehfil"))
                        }.onSuccess { status = "Purchased ${product.name}" }.onFailure { status = it.message ?: "Request failed" }
                        confirm = null
                    }
                }) { Text("Buy") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun LeaderboardScreen(addaId: String, api: MehfilApi, onBack: () -> Unit = {}) {
    var tab by remember { mutableIntStateOf(0) }
    val periods = listOf("daily", "weekly", "monthly")
    var data by remember { mutableStateOf<LeaderboardResponse?>(null) }
    LaunchedEffect(tab) { data = api.leaderboard(addaId, periods[tab]) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        AppTopBar("Leaderboard", onBack)
        RankTabs(tab) { tab = it }
        val rows = data?.items.orEmpty()
        if (rows.isEmpty()) EmptyState("No rankings yet", "Gift earnings from the backend will appear here.")
        LazyColumn(Modifier.weight(1f)) {
            items(rows) { row -> RankRow(row.rank, row.username, row.photoUrl, row.role, row.giftEarnings, row.highlight) }
        }
    }
}

@Composable
fun RankTabs(selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("DAILY", "WEEKLY", "MONTHLY").forEachIndexed { index, label ->
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (selected == index) Color(0xFFFFC14D) else Color(0xFF1E5BFF)).clickable { onSelect(index) }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, color = if (selected == index) Color(0xFF3A2200) else Color.White, fontWeight = FontWeight.Black) }
        }
    }
}

@Composable
fun RankRow(rank: Int, name: String, photo: String?, role: String, earnings: Int, highlight: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp)).background(if (highlight) Color(0xFF1FA34A) else Color(0xFF1B4ED6)).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFFFC14D)), contentAlignment = Alignment.Center) {
            Text("$rank", color = Color(0xFF3A2200), fontWeight = FontWeight.Black)
        }
        Avatar(photo, name, 36)
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Text(if (highlight) "$name  You" else name, color = Color.White, fontWeight = FontWeight.Bold)
            Text(role.uppercase(), color = Color(0xFFFFE08A))
        }
        Text(formatCoins(earnings), color = Color.White, fontWeight = FontWeight.Black)
    }
}

fun formatCoins(value: Int): String = when {
    value >= 1000 -> String.format("%.2fK", value / 1000f).replace(".00K", "K")
    else -> value.toString()
}

@Composable
fun VipScreen(api: MehfilApi, onBack: () -> Unit = {}) {
    var plans by remember { mutableStateOf<List<VipPlan>>(emptyList()) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { plans = api.vip() }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        item { AppTopBar("VIP", onBack) }
        status?.let { item { Text(it) } }
        items(plans) { plan ->
            PremiumCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(plan.name)
                Text("${plan.priceDiamonds} diamonds · benefits configured by backend", color = Muted)
                GoldButton("Activate") {
                    scope.launch {
                        runCatching { api.buyVip(mapOf("level" to plan.level, "idempotencyKey" to UUID.randomUUID().toString())) }
                            .onSuccess { status = "${plan.name} activated" }
                            .onFailure { status = it.message ?: "Request failed" }
                    }
                }
            }
        }
    }
}

@Composable
fun RewardsScreen(api: MehfilApi, onBack: () -> Unit = {}) {
    var status by remember { mutableStateOf("Loading rewards…") }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        val rewards = api.rewards()
        status = if (rewards["claimedToday"] == true) "Today’s reward is already claimed." else "Daily reward ready."
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        AppTopBar("Daily Rewards", onBack)
        Text(status, color = Muted, modifier = Modifier.padding(vertical = 12.dp))
        GoldButton("Claim today’s reward", Modifier.fillMaxWidth()) {
            scope.launch {
                runCatching { api.claimDaily() }.onSuccess { status = "Reward claimed." }.onFailure { status = it.message ?: "Request failed" }
            }
        }
    }
}

@Composable
fun ManageScreen(addaId: String, api: MehfilApi, onBack: () -> Unit = {}) {
    var announcement by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        AppTopBar("Manage Adda", onBack)
        androidx.compose.material3.OutlinedTextField(announcement, { announcement = it }, Modifier.fillMaxWidth(), label = { Text("Room announcement") })
        GoldButton("Save announcement", Modifier.fillMaxWidth().padding(top = 8.dp)) {
            scope.launch {
                runCatching { api.updateAdda(addaId, mapOf("announcement" to announcement)) }
                    .onSuccess { status = "Announcement updated" }
                    .onFailure { status = it.message ?: "Request failed" }
            }
        }
        GoldButton("Make room private", Modifier.fillMaxWidth().padding(top = 8.dp)) {
            scope.launch { api.updateAdda(addaId, mapOf("isPrivate" to true)); status = "Privacy updated" }
        }
        status?.let { Text(it, color = Muted, modifier = Modifier.padding(top = 8.dp)) }
    }
}
