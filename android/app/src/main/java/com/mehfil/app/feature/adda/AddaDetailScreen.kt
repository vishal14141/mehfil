package com.mehfil.app.feature.adda

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.mehfil.app.core.designsystem.Chip
import com.mehfil.app.core.designsystem.ErrorState
import com.mehfil.app.core.designsystem.GoldButton
import com.mehfil.app.core.designsystem.HexBadge
import com.mehfil.app.core.designsystem.LoadingState
import com.mehfil.app.core.designsystem.Muted
import com.mehfil.app.core.designsystem.Orange
import com.mehfil.app.core.designsystem.ScreenHeader
import com.mehfil.app.core.designsystem.SoftWhite
import com.mehfil.app.data.remote.LeaderboardResponse
import com.mehfil.app.data.remote.MehfilApi
import com.mehfil.app.domain.model.AddaDetail
import com.mehfil.app.feature.economy.RankRow
import com.mehfil.app.feature.economy.RankTabs
import com.mehfil.app.feature.economy.formatCoins
import kotlinx.coroutines.launch

@Composable
fun AddaDetailScreen(
    id: String,
    api: MehfilApi,
    onBack: () -> Unit,
    onEnter: (String) -> Unit,
    onManage: (String) -> Unit,
    onShop: (String) -> Unit,
    onLeaderboard: (String) -> Unit,
    onLeaveAdda: (String) -> Unit = { onBack() },
) {
    var detail by remember { mutableStateOf<AddaDetail?>(null) }
    var board by remember { mutableStateOf<LeaderboardResponse?>(null) }
    var tab by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var password by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var banned by remember { mutableStateOf<List<Map<String, Any?>>>(emptyList()) }
    var showBanned by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val periods = listOf("daily", "weekly", "monthly")

    LaunchedEffect(id) {
        runCatching { detail = api.adda(id) }.onFailure { error = it.message }
    }
    LaunchedEffect(id, tab) {
        runCatching { board = api.leaderboard(id, periods[tab]) }
    }

    when {
        error != null && detail == null -> ErrorState(error ?: "Unable to open Adda") {
            scope.launch { runCatching { detail = api.adda(id) }.onFailure { error = it.message } }
        }
        detail == null -> LoadingState()
        else -> {
            val adda = detail!!
            val earning = board?.items.orEmpty().sumOf { it.giftEarnings }
            Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                ScreenHeader(adda.name, onBack = onBack)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(adda.country.ifBlank { "India" }, color = SoftWhite, fontWeight = FontWeight.Bold)
                    Text("ID: ${adda.addaId}", color = Color(0xFFFFE08A), fontWeight = FontWeight.Bold)
                }
                Text("LEVEL ${adda.level}", color = Color(0xFFFFE08A), fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp))
                LinearProgressIndicator(
                    progress = { (adda.level / 30f).coerceIn(0.08f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp),
                    color = Orange,
                    trackColor = Color(0xFF102868),
                )
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.Top) {
                    HexBadge(adda.name)
                    Column(
                        Modifier.weight(1f).padding(start = 8.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(10.dp),
                    ) {
                        Text("ADDA ANNOUNCEMENT", color = Color(0xFF1B4ED6), fontWeight = FontWeight.Black)
                        Text("Welcome To Adda!", color = Color(0xFF16325C))
                        Text("OWNER. ${adda.ownerName}", color = Color(0xFF16325C), fontWeight = FontWeight.Bold)
                        Text(adda.announcement.ifBlank { adda.description.ifBlank { "Treat others kindly and keep it fun." } }, color = Color(0xFF16325C))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF123A9A)).padding(10.dp)) {
                        Text("${periods[tab].uppercase()} ADDA", color = Color(0xFFFFE08A), fontWeight = FontWeight.Bold)
                        Text("EARNING", color = SoftWhite)
                        Text(formatCoins(earning), color = Color.White, fontWeight = FontWeight.Black)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("TOPICS", color = Color(0xFFFFE08A), fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                            adda.topics.take(3).forEach { Chip(it, true) {} }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(adda.ownerName, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("ADDA OWNER", color = Color(0xFFFFE08A))
                    }
                    Column(Modifier.weight(1f)) {
                        Text("MEMBERS", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("${adda.memberCount}/${adda.capacity}", color = SoftWhite)
                    }
                    Box {
                        Text("⚙", color = Color.White, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF1E5BFF)).clickable { menu = !menu }.padding(8.dp))
                        if (menu) {
                            Column(Modifier.align(Alignment.TopEnd).padding(top = 36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF102868)).padding(8.dp)) {
                                Text("Banned User", color = Color.White, modifier = Modifier.clickable {
                                    menu = false
                                    showBanned = true
                                    scope.launch { banned = runCatching { api.banned(adda.id) }.getOrDefault(emptyList()) }
                                }.padding(8.dp))
                                Text("Report Adda", color = Color.White, modifier = Modifier.clickable {
                                    menu = false
                                    scope.launch {
                                        runCatching { api.report(mapOf("targetType" to "adda", "targetId" to adda.id, "reason" to "Abuse", "details" to "Reported from Adda profile")) }
                                            .onSuccess { error = "Report sent" }
                                            .onFailure { error = it.message }
                                    }
                                }.padding(8.dp))
                            }
                        }
                    }
                }
                if (showBanned) {
                    Text(if (banned.isEmpty()) "No banned users" else banned.joinToString { it["username"]?.toString() ?: it["userId"]?.toString() ?: "User" }, color = Muted, modifier = Modifier.padding(top = 6.dp))
                }
                RankTabs(tab) { tab = it }
                LazyColumn(Modifier.weight(1f)) {
                    val rows = board?.items.orEmpty()
                    if (rows.isEmpty()) item { Text("No rankings yet", color = Muted, modifier = Modifier.padding(12.dp)) }
                    items(rows) { row -> RankRow(row.rank, row.username, row.photoUrl, row.role, row.giftEarnings, row.highlight) }
                }
                if (adda.hasPassword) {
                    OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Room password") })
                }
                error?.let { Text(it, color = Color(0xFFFF5D73)) }
                GoldButton("Enter Room", Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    scope.launch {
                        runCatching { api.join(adda.id, if (password.isBlank()) emptyMap() else mapOf("password" to password)) }
                            .onSuccess { onEnter(adda.id) }
                            .onFailure { error = it.message }
                    }
                }
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldButton("Shop", Modifier.weight(1f)) { onShop(adda.id) }
                    GoldButton("Ranks", Modifier.weight(1f)) { onLeaderboard(adda.id) }
                }
                if (adda.role in listOf("owner", "admin", "moderator")) {
                    GoldButton("Manage Adda", Modifier.fillMaxWidth().padding(top = 6.dp)) { onManage(adda.id) }
                }
                GoldButton("Share Adda ID", Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Join my MEHFIL Adda ${adda.name} · ID ${adda.addaId}")
                    }
                    context.startActivity(Intent.createChooser(send, "Share Adda"))
                }
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFFF7A1A)).clickable { onLeaveAdda(adda.id) }.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("LEAVE ADDA", color = Color.White, fontWeight = FontWeight.Black) }
            }
        }
    }
}
