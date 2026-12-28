package com.mehfil.app.feature.room

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition
import com.mehfil.app.core.designsystem.CardNavy
import com.mehfil.app.core.designsystem.ElectricBlue
import com.mehfil.app.core.designsystem.Gold
import com.mehfil.app.core.designsystem.GoldButton
import com.mehfil.app.core.designsystem.Muted
import com.mehfil.app.core.designsystem.PremiumCard
import com.mehfil.app.data.local.SessionStore
import com.mehfil.app.data.remote.MehfilApi
import com.mehfil.app.data.remote.RoomSocket
import com.mehfil.app.domain.model.AddaDetail
import com.mehfil.app.domain.model.Gift
import com.mehfil.app.domain.model.Member
import com.mehfil.app.domain.model.SessionUser
import com.mehfil.app.services.VoiceEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

data class MicUi(val index: Int, val locked: Boolean, val userId: String?, val muted: Boolean)

@Composable
fun RoomScreen(
    addaId: String,
    user: SessionUser,
    api: MehfilApi,
    socket: RoomSocket,
    sessionStore: SessionStore,
    voice: VoiceEngine,
    onExit: () -> Unit,
    onShop: () -> Unit,
) {
    var detail by remember { mutableStateOf<AddaDetail?>(null) }
    val messages = remember { mutableStateListOf<String>() }
    val slots = remember { mutableStateListOf<MicUi>() }
    var online by remember { mutableStateOf(0) }
    var text by remember { mutableStateOf("") }
    var giftOpen by remember { mutableStateOf(false) }
    var membersOpen by remember { mutableStateOf(false) }
    var gifts by remember { mutableStateOf<List<Gift>>(emptyList()) }
    var entry by remember { mutableStateOf<String?>(null) }
    var voiceStatus by remember { mutableStateOf("Voice idle") }
    var announcement by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            voice.start()
            voiceStatus = voice.status
        } else voiceStatus = "Microphone permission denied"
    }

    LaunchedEffect(addaId) {
        detail = api.adda(addaId)
        gifts = api.gifts()
        val token = sessionStore.token.first().orEmpty()
        val serverUrl = sessionStore.apiUrl.first()
        socket.connect(token, serverUrl)
        socket.on("room_snapshot") { json ->
            online = json.optInt("online")
            announcement = json.optString("announcement")
        }
        socket.on("member_joined") { json ->
            online = json.optInt("online")
            messages.add("${json.optJSONObject("user")?.optString("username") ?: "Guest"} entered the Adda")
        }
        socket.on("member_left") { json -> online = json.optInt("online") }
        socket.on("receive_message") { json ->
            messages.add("${json.optJSONObject("metadata")?.optString("username") ?: "Guest"}: ${json.optString("body")}")
        }
        socket.on("receive_gift") { json ->
            messages.add("Gift · ${json.optJSONObject("gift")?.optString("name") ?: "Gift"} sent")
        }
        socket.on("play_entry_effect") { json -> entry = json.optString("effectId") }
        socket.on("mic_accepted") { json ->
            slots.clear()
            val arr = json.optJSONArray("slots")
            if (arr != null) for (i in 0 until arr.length()) {
                val s = arr.getJSONObject(i)
                slots.add(MicUi(s.optInt("index"), s.optBoolean("locked"), s.optString("userId").ifBlank { null }, s.optBoolean("muted")))
            }
        }
        socket.on("room_updated") { json ->
            val arr = json.optJSONArray("slots") ?: return@on
            slots.clear()
            for (i in 0 until arr.length()) {
                val s = arr.getJSONObject(i)
                slots.add(MicUi(s.optInt("index"), s.optBoolean("locked"), s.optString("userId").ifBlank { null }, s.optBoolean("muted")))
            }
        }
        socket.emit("join_adda", JSONObject().put("addaId", addaId).put("eventId", UUID.randomUUID().toString()))
        permission.launch(Manifest.permission.RECORD_AUDIO)
    }

    DisposableEffect(Unit) {
        onDispose {
            socket.emit("leave_adda", JSONObject().put("addaId", addaId))
            socket.disconnect()
            voice.stop()
        }
    }

    val adda = detail
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(adda?.name ?: "Live Adda", color = Gold)
                Text("ID ${adda?.addaId ?: ""}  ·  Lv ${adda?.level ?: 1}  ·  $online online", color = Muted)
                Text(voiceStatus, color = ElectricBlue)
            }
            TextButton(onClick = onShop) { Text("Shop") }
            TextButton(onClick = onExit) { Text("Exit") }
        }
        if (announcement.isNotBlank()) Text("Announcement: $announcement", color = Gold)
        entry?.let {
            val composition by rememberLottieComposition(LottieCompositionSpec.Asset("lottie/entry_royal.json"))
            LottieAnimation(composition, modifier = Modifier.fillMaxWidth().height(90.dp))
            Text("Entry effect: $it", color = Gold)
        }
        LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.height(180.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val display = if (slots.isEmpty()) (0 until 8).map { MicUi(it, it >= 4, null, false) } else slots
            items(display) { slot ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(4.dp)) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(if (slot.locked) Color.DarkGray else CardNavy), contentAlignment = Alignment.Center) {
                        Text(if (slot.locked) "🔒" else if (slot.userId == null) "+" else "🎙")
                    }
                    Text(if (slot.locked) "Locked" else "Mic ${slot.index + 1}", color = Muted)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoldButton("Request Mic", Modifier.weight(1f)) { socket.emit("mic_request", JSONObject().put("addaId", addaId)) }
            GoldButton(if (voice.muted) "Unmute" else "Mute", Modifier.weight(1f)) {
                voice.setMuted(!voice.muted)
                socket.emit(if (voice.muted) "mic_muted" else "mic_unmuted", JSONObject().put("addaId", addaId).put("muted", voice.muted))
                voiceStatus = voice.status
            }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoldButton("Gifts", Modifier.weight(1f)) { giftOpen = true }
            GoldButton("Members", Modifier.weight(1f)) { membersOpen = true }
            GoldButton("Unlock Mic", Modifier.weight(1f)) { socket.emit("mic_unlock", JSONObject().put("addaId", addaId)) }
        }
        LazyColumn(Modifier.weight(1f).padding(vertical = 8.dp)) {
            items(messages) { PremiumCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text(it) } }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(text, { text = it }, Modifier.weight(1f), label = { Text("Message") })
            Spacer(Modifier.size(8.dp))
            GoldButton("Send") {
                if (text.isNotBlank()) {
                    socket.emit(
                        "send_message",
                        JSONObject().put("addaId", addaId).put("text", text).put("eventId", UUID.randomUUID().toString()),
                    )
                    text = ""
                }
            }
        }
    }

    if (giftOpen) {
        AlertDialog(
            onDismissRequest = { giftOpen = false },
            title = { Text("Send a gift") },
            text = {
                Column {
                    gifts.forEach { gift ->
                        TextButton(onClick = {
                            val recipient = adda?.members?.firstOrNull { it.userId != user.id }?.userId ?: adda?.members?.firstOrNull()?.userId
                            if (recipient != null) {
                                scope.launch {
                                    runCatching {
                                        api.sendGift(
                                            mapOf(
                                                "addaId" to addaId,
                                                "recipientId" to recipient,
                                                "giftId" to gift.id,
                                                "quantity" to 1,
                                                "idempotencyKey" to UUID.randomUUID().toString(),
                                            ),
                                        )
                                    }
                                }
                            }
                            giftOpen = false
                        }) { Text("${gift.name} · ${gift.price} coins · ${gift.rarity}") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { giftOpen = false }) { Text("Close") } },
        )
    }
    if (membersOpen) {
        AlertDialog(
            onDismissRequest = { membersOpen = false },
            title = { Text("Members") },
            text = {
                Column {
                    adda?.members.orEmpty().forEach { member: Member ->
                        Text("${member.username} · ${member.role} · Lv ${member.level}")
                        Row {
                            TextButton(onClick = {
                                socket.emit("mic_accepted", JSONObject().put("addaId", addaId).put("userId", member.userId))
                            }) { Text("Accept mic") }
                            TextButton(onClick = {
                                socket.emit("mic_rejected", JSONObject().put("addaId", addaId).put("userId", member.userId))
                            }) { Text("Reject") }
                            TextButton(onClick = {
                                socket.emit("mic_remove", JSONObject().put("addaId", addaId).put("userId", member.userId))
                            }) { Text("Remove") }
                            TextButton(onClick = {
                                scope.launch { api.ban(addaId, mapOf("userId" to member.userId, "reason" to "Room moderation")) }
                            }) { Text("Ban") }
                        }
                    }
                    TextButton(onClick = {
                        scope.launch { api.report(mapOf("targetType" to "adda", "targetId" to addaId, "reason" to "Abuse", "details" to "Reported from room")) }
                    }) { Text("Report Adda") }
                }
            },
            confirmButton = { TextButton(onClick = { membersOpen = false }) { Text("Close") } },
        )
    }
}
