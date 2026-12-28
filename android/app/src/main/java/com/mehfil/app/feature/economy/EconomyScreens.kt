package com.mehfil.app.feature.economy

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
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
import com.mehfil.app.core.designsystem.Gold
import com.mehfil.app.core.designsystem.GoldButton
import com.mehfil.app.core.designsystem.Muted
import com.mehfil.app.core.designsystem.PremiumCard
import com.mehfil.app.data.remote.LeaderboardResponse
import com.mehfil.app.data.remote.MehfilApi
import com.mehfil.app.domain.model.EffectItem
import com.mehfil.app.domain.model.ShopProduct
import com.mehfil.app.domain.model.VipPlan
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun EffectsScreen(api: MehfilApi, onBack: () -> Unit = {}) {
    var entry by remember { mutableStateOf<List<EffectItem>>(emptyList()) }
    var chat by remember { mutableStateOf<List<EffectItem>>(emptyList()) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        entry = api.entryEffects()
        chat = api.chatEffects()
    }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        item { AppTopBar("Effects", onBack) }
        status?.let { item { Text(it, color = Muted) } }
        items(entry) { effect ->
            PremiumCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(effect.name)
                Text("${effect.rarity} · ${effect.unlockRequirement} · ${effect.price} coins", color = Muted)
                GoldButton("Purchase") {
                    scope.launch {
                        runCatching { api.purchaseEffect(mapOf("itemType" to "entry_effect", "itemId" to effect.id, "idempotencyKey" to UUID.randomUUID().toString())) }
                            .onSuccess { status = "Unlocked ${effect.name}" }
                            .onFailure { status = it.message ?: "Request failed" }
                    }
                }
                GoldButton("Equip", Modifier.padding(top = 6.dp)) {
                    scope.launch {
                        runCatching { api.equip(mapOf("itemType" to "entry_effect", "itemId" to effect.id)) }
                            .onSuccess { status = "Equipped ${effect.name}" }
                            .onFailure { status = it.message ?: "Request failed" }
                    }
                }
            }
        }
        items(chat) { effect ->
            PremiumCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(effect.name)
                Text("${effect.kind} · ${effect.price} coins", color = Muted)
                GoldButton("Purchase") {
                    scope.launch {
                        runCatching { api.purchaseEffect(mapOf("itemType" to "chat_effect", "itemId" to effect.id, "idempotencyKey" to UUID.randomUUID().toString())) }
                            .onSuccess { status = "Unlocked ${effect.name}" }
                            .onFailure { status = it.message ?: "Request failed" }
                    }
                }
                GoldButton("Equip", Modifier.padding(top = 6.dp)) {
                    scope.launch { api.equip(mapOf("itemType" to "chat_effect", "itemId" to effect.id)); status = "Equipped ${effect.name}" }
                }
                TextButton(onClick = { scope.launch { api.equip(mapOf("itemType" to "chat_effect", "itemId" to null)); status = "Effect removed" } }) { Text("Remove") }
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
    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        item { AppTopBar("Adda Shop", onBack) }
        status?.let { item { Text(it) } }
        items(products) { product ->
            PremiumCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(product.name)
                Text(product.description, color = Muted)
                Text("${product.price} coins", color = Gold)
                GoldButton("Purchase") { confirm = product }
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
        TabRow(tab) { periods.forEachIndexed { index, label -> Tab(tab == index, { tab = index }, text = { Text(label.replaceFirstChar { it.uppercase() }) }) } }
        val rows = data?.items.orEmpty()
        if (rows.isEmpty()) EmptyState("No rankings yet", "Gift earnings from the backend will appear here.")
        rows.take(3).forEach { Text("#${it.rank} ${it.username} · ${it.giftEarnings}", color = Gold, modifier = Modifier.padding(top = 8.dp)) }
        rows.forEach { row ->
            PremiumCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text("#${row.rank} ${row.username}${if (row.highlight) " · You" else ""}")
                Text("${row.role} · Lv ${row.level} · ${row.giftEarnings} · ${row.badge ?: ""}", color = Muted)
            }
        }
    }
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
