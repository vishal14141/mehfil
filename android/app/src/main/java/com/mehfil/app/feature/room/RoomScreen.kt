package com.mehfil.app.feature.room

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.mehfil.app.core.designsystem.CardNavy
import com.mehfil.app.core.designsystem.Danger
import com.mehfil.app.core.designsystem.ElectricBlue
import com.mehfil.app.core.designsystem.Gold
import com.mehfil.app.core.designsystem.GoldButton
import com.mehfil.app.core.designsystem.Orange
import com.mehfil.app.core.designsystem.RoyalBlue
import com.mehfil.app.core.designsystem.SeatBlue
import com.mehfil.app.core.designsystem.SoftWhite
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
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class MicUi(
    val index: Int,
    val locked: Boolean,
    val userId: String?,
    val username: String?,
    val muted: Boolean,
)

data class MicRequestUi(val userId: String, val username: String)

data class ChatLine(val id: String, val author: String, val body: String, val mine: Boolean, val system: Boolean)

private fun JSONObject.optId(key: String): String? {
    if (!has(key) || isNull(key)) return null
    val value = optString(key)
    return value.takeIf { it.isNotBlank() && it != "null" }
}

private fun JSONArray?.slots(): List<MicUi> {
    if (this == null) return emptyList()
    return buildList {
        for (i in 0 until length()) {
            val slot = optJSONObject(i) ?: continue
            add(
                MicUi(
                    index = slot.optInt("index", i),
                    locked = slot.optBoolean("locked"),
                    userId = slot.optId("userId"),
                    username = slot.optId("username"),
                    muted = slot.optBoolean("muted"),
                ),
            )
        }
    }
}

private fun JSONArray?.requests(): List<MicRequestUi> {
    if (this == null) return emptyList()
    return buildList {
        for (i in 0 until length()) {
            val row = optJSONObject(i) ?: continue
            val id = row.optId("userId") ?: continue
            add(MicRequestUi(id, row.optString("username").ifBlank { "Guest" }))
        }
    }
}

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
    onInvite: () -> Unit = {},
) {
    var detail by remember { mutableStateOf<AddaDetail?>(null) }
    val messages = remember { mutableStateListOf<ChatLine>() }
    val slots = remember { mutableStateListOf<MicUi>() }
    val requests = remember { mutableStateListOf<MicRequestUi>() }
    val roster = remember { mutableStateListOf<Member>() }
    var online by remember { mutableStateOf(0) }
    var text by remember { mutableStateOf("") }
    var giftOpen by remember { mutableStateOf(false) }
    var membersOpen by remember { mutableStateOf(false) }
    var announceOpen by remember { mutableStateOf(false) }
    var announcementDraft by remember { mutableStateOf("") }
    var gifts by remember { mutableStateOf<List<Gift>>(emptyList()) }
    var entry by remember { mutableStateOf<String?>(null) }
    var voiceStatus by remember { mutableStateOf("Connecting voice…") }
    var announcement by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("member") }
    var notice by remember { mutableStateOf<String?>(null) }
    var micPending by remember { mutableStateOf(false) }
    var levels by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }
    var giftShow by remember { mutableStateOf<GiftShow?>(null) }
    val leftAdda = remember { booleanArrayOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val staff = role in setOf("owner", "admin", "moderator")
    val admin = role in setOf("owner", "admin")
    val mine = slots.firstOrNull { it.userId == user.id }
    val onMic = mine != null

    fun applyRoom(json: JSONObject) {
        json.optJSONArray("slots")?.slots()?.let {
            if (it.isNotEmpty() || json.has("slots")) {
                slots.clear()
                slots.addAll(it)
            }
        }
        if (json.has("requests")) {
            requests.clear()
            requests.addAll(json.optJSONArray("requests").requests())
            micPending = requests.any { it.userId == user.id }
        }
        if (json.has("online")) online = json.optInt("online")
        if (json.has("members")) {
            val arr = json.optJSONArray("members")
            if (arr != null) {
                roster.clear()
                for (i in 0 until arr.length()) {
                    val row = arr.optJSONObject(i) ?: continue
                    val id = row.optId("userId") ?: continue
                    roster.add(
                        Member(
                            userId = id,
                            username = row.optString("username").ifBlank { "Guest" },
                            photoUrl = row.optId("photoUrl"),
                            role = row.optString("role").ifBlank { "member" },
                            online = row.optBoolean("online", true),
                        ),
                    )
                }
            }
        }
        val speakers = slots.mapNotNull { it.userId }
        val listeners = (roster.map { it.userId } + speakers).distinct()
        voice.sync(listeners, speakers, speakers.contains(user.id))
        voiceStatus = voice.status
    }

    fun push(author: String, body: String, mine: Boolean = false, system: Boolean = false) {
        if (body.isBlank()) return
        messages.add(ChatLine(UUID.randomUUID().toString(), author, body, mine, system))
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            voice.start()
            voice.sync(
                roster.map { it.userId },
                slots.mapNotNull { it.userId },
                slots.any { it.userId == user.id },
            )
            voiceStatus = voice.status
        } else {
            voiceStatus = "Microphone permission denied"
        }
    }

    LaunchedEffect(addaId) {
        runCatching { api.adda(addaId) }.onSuccess { loaded ->
            detail = loaded
            role = loaded.role.ifBlank { role }
            announcement = loaded.announcement
        }
        runCatching { gifts = api.gifts() }
        voice.onStatus = { voiceStatus = it }
        voice.onLevels = { levels = it }
        voice.bind(user.id) { event, payload ->
            payload.put("addaId", addaId)
            socket.emit(event, payload)
        }
        val token = sessionStore.token.first().orEmpty()
        val serverUrl = sessionStore.apiUrl.first()
        socket.connect(token, serverUrl) { first ->
            if (!first) {
                socket.emit("join_adda", JSONObject().put("addaId", addaId).put("eventId", UUID.randomUUID().toString()))
                return@connect
            }
            socket.on("room_snapshot") { json ->
                role = json.optString("role").ifBlank { role }
                announcement = json.optString("announcement")
                applyRoom(json)
                val history = json.optJSONArray("messages")
                if (history != null && messages.isEmpty()) {
                    for (i in 0 until history.length()) {
                        val row = history.optJSONObject(i) ?: continue
                        val author = row.optJSONObject("metadata")?.optString("username").orEmpty().ifBlank { "Guest" }
                        push(author, row.optString("body"), mine = row.optId("userId") == user.id, system = row.optString("kind") != "text")
                    }
                }
            }
            socket.on("room_updated") { applyRoom(it) }
            socket.on("member_joined") { json ->
                applyRoom(json)
                val name = json.optJSONObject("user")?.optString("username").orEmpty().ifBlank { "Guest" }
                push("Room", "$name joined", system = true)
            }
            socket.on("member_left") { json ->
                applyRoom(json)
                val away = json.optBoolean("away", true)
                push("Room", if (away) "Someone went offline" else "Someone left the Adda", system = true)
            }
            socket.on("receive_message") { json ->
                val author = json.optJSONObject("metadata")?.optString("username").orEmpty().ifBlank { "Guest" }
                push(author, json.optString("body"), mine = json.optId("userId") == user.id, system = json.optString("kind") == "gift")
            }
            socket.on("receive_gift") { json ->
                val gift = json.optJSONObject("gift")
                val giftName = gift?.optString("name").orEmpty().ifBlank { "Gift" }
                val giftId = gift?.optString("id").orEmpty().ifBlank { gift?.optString("imageKey").orEmpty() }
                val sender = json.optJSONObject("sender")?.optString("username").orEmpty().ifBlank { "Someone" }
                giftShow = GiftShow(UUID.randomUUID().toString(), giftId, giftName, sender)
                push("Gift", "$sender sent $giftName", system = true)
            }
            socket.on("play_entry_effect") { json -> entry = json.optString("effectId").ifBlank { null } }
            socket.on("mic_request") { json ->
                requests.clear()
                requests.addAll(json.optJSONArray("requests").requests())
                micPending = requests.any { it.userId == user.id }
            }
            socket.on("mic_accepted") { applyRoom(it); micPending = false }
            socket.on("mic_rejected") { json ->
                if (json.optId("userId") == user.id) {
                    micPending = false
                    notice = "The host declined your microphone request"
                }
                requests.clear()
                requests.addAll(json.optJSONArray("requests").requests())
            }
            socket.on("mic_muted") { applyRoom(it) }
            socket.on("mic_unmuted") { applyRoom(it) }
            socket.on("room_announcement") { announcement = it.optString("text") }
            socket.on("user_banned") { json ->
                if (json.optId("userId") == user.id) {
                    notice = "You were removed from this Adda"
                    onExit()
                }
            }
            socket.on("error_event") { notice = it.optString("message").ifBlank { "Something went wrong" } }
            socket.on("webrtc_offer") { json -> voice.onOffer(json.optString("fromUserId"), json.optString("sdp")) }
            socket.on("webrtc_answer") { json -> voice.onAnswer(json.optString("fromUserId"), json.optString("sdp")) }
            socket.on("webrtc_ice") { json ->
                voice.onIce(json.optString("fromUserId"), json.optString("candidate"), json.optString("sdpMid"), json.optInt("sdpMLineIndex"))
            }
            socket.emit("join_adda", JSONObject().put("addaId", addaId).put("eventId", UUID.randomUUID().toString()))
        }
        permission.launch(Manifest.permission.RECORD_AUDIO)
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!leftAdda[0]) socket.emit("room_away", JSONObject().put("addaId", addaId))
            socket.disconnect()
            voice.onStatus = null
            voice.onLevels = null
            voice.stop()
        }
    }

    val adda = detail
    val display = if (slots.isEmpty()) List(15) { MicUi(it, it >= 5, null, null, false) } else slots.toList()

    Box(Modifier.fillMaxSize()) {
        com.mehfil.app.core.designsystem.RoomBackdrop()
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(Color(0xE6102868)).padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF1B4ED6)).border(2.dp, Orange, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                        Text((adda?.name ?: "M").take(1), color = Color(0xFFFFE08A), fontWeight = FontWeight.Black)
                    }
                    Column(Modifier.padding(start = 8.dp)) {
                        Text(adda?.name ?: "Live Adda", color = Color(0xFFFFE08A), fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("ID: ${adda?.addaId ?: ""}", color = SoftWhite)
                    }
                }
                Spacer(Modifier.width(6.dp))
                RoomIcon("Shop", onShop)
                RoomIcon("People") { membersOpen = true }
                RoomIcon("Exit", onExit)
            }
            Text("$online listening  ·  ${role.replaceFirstChar { it.uppercase() }}  ·  $voiceStatus", color = Color.White, modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFFFC14D)), contentAlignment = Alignment.Center) {
                    Text("i", color = Color(0xFF5A3200), fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFC14D)).clickable { giftOpen = true }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text("Gift ME", color = Color(0xFF5A3200), fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White).clickable(onClick = onInvite).padding(6.dp)) {
                    Text("+", color = Color(0xFF1B4ED6), fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(6.dp))
                com.mehfil.app.core.designsystem.Avatar(user.photoUrl, user.username, 36)
            }
            entry?.let { effect ->
                val composition by rememberLottieComposition(LottieCompositionSpec.Asset("lottie/entry_royal.json"))
                val progress by animateLottieCompositionAsState(composition)
                LottieAnimation(composition, progress = { progress }, modifier = Modifier.fillMaxWidth().height(56.dp))
                LaunchedEffect(progress) { if (progress == 1f) entry = null }
                Text("Entry · $effect", color = Gold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(8.dp))
            display.chunked(5).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { slot ->
                        MicSeat(slot, slot.userId == user.id, (levels[slot.userId] ?: 0f) > 0.02f && !slot.muted, Modifier.weight(1f)) {
                            when {
                                slot.locked && admin -> socket.emit("mic_unlock", JSONObject().put("addaId", addaId))
                                slot.userId == user.id -> {
                                    val next = !(mine?.muted ?: false)
                                    voice.setMuted(next)
                                    socket.emit(if (next) "mic_muted" else "mic_unmuted", JSONObject().put("addaId", addaId).put("muted", next))
                                    voiceStatus = voice.status
                                }
                                slot.userId == null && !slot.locked && !onMic -> {
                                    socket.emit("mic_request", JSONObject().put("addaId", addaId))
                                    if (!staff) micPending = true
                                }
                            }
                        }
                    }
                    repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (staff && requests.isNotEmpty()) {
                Text("Microphone requests", color = Gold, modifier = Modifier.padding(top = 6.dp), fontWeight = FontWeight.SemiBold)
                requests.forEach { request ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(request.username, Modifier.weight(1f), color = Color.White)
                        TextButton(onClick = {
                            socket.emit("mic_accepted", JSONObject().put("addaId", addaId).put("userId", request.userId))
                        }) { Text("Accept") }
                        TextButton(onClick = {
                            socket.emit("mic_rejected", JSONObject().put("addaId", addaId).put("userId", request.userId))
                        }) { Text("Decline") }
                    }
                }
            } else if (micPending && !onMic) {
                Text("Waiting for the host to give you the mic", color = Color.White, modifier = Modifier.padding(top = 4.dp))
            }
            notice?.let { Text(it, color = Danger, modifier = Modifier.padding(top = 4.dp)) }
            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xF2FFFFFF)).border(2.dp, Color(0xFF8FBEFF), RoundedCornerShape(14.dp)).padding(12.dp),
            ) {
                Text("ANNOUNCEMENT", color = Color(0xFF1B4ED6), fontWeight = FontWeight.Black)
                Text("Welcome To Adda!", color = Color(0xFF16325C), modifier = Modifier.padding(top = 2.dp))
                Text("OWNER. ${adda?.ownerName ?: "Host"}", color = Color(0xFF16325C), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                Text(announcement.ifBlank { "Treat others kindly and keep it fun." }, color = Color(0xFF16325C), modifier = Modifier.padding(top = 4.dp))
                Text("ADDA GUIDELINES: TREAT OTHERS KINDLY & REPORT MISCONDUCT TO KEEP IT FUN FOR ALL", color = Color(0xFF3D5A80), modifier = Modifier.padding(top = 6.dp))
            }
            LazyColumn(state = listState, modifier = Modifier.weight(1f).padding(vertical = 6.dp)) {
                items(messages, key = { it.id }) { line ->
                    if (line.system) {
                        Text(line.body, color = Color.White, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), textAlign = TextAlign.Center)
                    } else {
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = if (line.mine) Arrangement.End else Arrangement.Start) {
                            Column(
                                Modifier
                                    .fillMaxWidth(0.82f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (line.mine) Color(0xCC1B4DFF) else Color(0xCC102868))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                if (!line.mine) Text(line.author, color = Gold, fontWeight = FontWeight.SemiBold)
                                Text(line.body, color = Color.White)
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GoldButton(
                    when {
                        onMic -> "Leave mic"
                        micPending -> "Requested"
                        else -> "Request mic"
                    },
                    Modifier.weight(1f),
                    enabled = onMic || !micPending,
                ) {
                    if (onMic) socket.emit("mic_leave", JSONObject().put("addaId", addaId))
                    else {
                        socket.emit("mic_request", JSONObject().put("addaId", addaId))
                        if (!staff) micPending = true
                    }
                }
                GoldButton(if (mine?.muted == true || voice.muted) "Unmute" else "Mute", Modifier.weight(1f), enabled = onMic) {
                    val next = !(mine?.muted ?: voice.muted)
                    voice.setMuted(next)
                    socket.emit(if (next) "mic_muted" else "mic_unmuted", JSONObject().put("addaId", addaId).put("muted", next))
                    voiceStatus = voice.status
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xCC102868)), contentAlignment = Alignment.Center) {
                    Text(if (voice.muted) "Mute" else "Mic", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(6.dp))
                OutlinedTextField(
                    text,
                    { text = it },
                    Modifier.weight(1f),
                    placeholder = { Text("Write a message…") },
                    singleLine = true,
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(RoyalBlue).clickable {
                        if (text.isNotBlank()) {
                            socket.emit("send_message", JSONObject().put("addaId", addaId).put("text", text.trim()).put("eventId", UUID.randomUUID().toString()))
                            text = ""
                        }
                    },
                    contentAlignment = Alignment.Center,
                ) { Text("➤", color = Color.White, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(6.dp))
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFFF4D8D)).clickable { giftOpen = true }, contentAlignment = Alignment.Center) {
                    Text("Gift", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (staff) {
                    TextButton(onClick = { announcementDraft = announcement; announceOpen = true }) { Text("Edit announcement", color = Color(0xFFFFE08A)) }
                }
                TextButton(onClick = {
                    leftAdda[0] = true
                    socket.emit("leave_adda", JSONObject().put("addaId", addaId))
                    onExit()
                }) { Text("Leave Adda", color = Color(0xFFFFE08A), fontWeight = FontWeight.Bold) }
            }
        }
        giftShow?.let { show ->
            GiftAnimationOverlay(show) { if (giftShow?.id == show.id) giftShow = null }
        }
    }

    if (giftOpen) {
        AlertDialog(
            onDismissRequest = { giftOpen = false },
            title = { Text("Send a gift") },
            text = {
                Column {
                    val people = (roster.ifEmpty { adda?.members.orEmpty() }).filter { it.userId != user.id }
                    if (people.isEmpty()) Text("Wait for someone else to join before sending a gift.", color = Muted)
                    gifts.forEach { gift ->
                        Text("${gift.name} · ${gift.price} coins", color = Gold, modifier = Modifier.padding(top = 8.dp))
                        people.forEach { person ->
                            TextButton(onClick = {
                                socket.emit(
                                    "send_gift",
                                    JSONObject()
                                        .put("addaId", addaId)
                                        .put("recipientId", person.userId)
                                        .put("giftId", gift.id)
                                        .put("quantity", 1)
                                        .put("eventId", UUID.randomUUID().toString()),
                                )
                                giftOpen = false
                            }) { Text("Send to ${person.username}") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { giftOpen = false }) { Text("Close") } },
        )
    }
    if (membersOpen) {
        val people = roster.ifEmpty { adda?.members.orEmpty() }
        AlertDialog(
            onDismissRequest = { membersOpen = false },
            title = { Text("In this Adda") },
            text = {
                Column {
                    if (people.isEmpty()) Text("Members appear here once they join.", color = Muted)
                    people.forEach { member ->
                        val seated = slots.any { it.userId == member.userId }
                        Text("${member.username} · ${member.role}${if (!member.online) " · Offline" else ""}${if (seated) " · on mic" else ""}", modifier = Modifier.padding(top = 8.dp))
                        if (staff && member.userId != user.id) {
                            Row {
                                if (!seated) {
                                    TextButton(onClick = {
                                        socket.emit("mic_accepted", JSONObject().put("addaId", addaId).put("userId", member.userId))
                                    }) { Text("Give mic") }
                                } else {
                                    TextButton(onClick = {
                                        socket.emit("mic_remove", JSONObject().put("addaId", addaId).put("userId", member.userId))
                                    }) { Text("Remove") }
                                    TextButton(onClick = {
                                        socket.emit("mic_muted", JSONObject().put("addaId", addaId).put("userId", member.userId).put("muted", true))
                                    }) { Text("Mute") }
                                }
                                TextButton(onClick = {
                                    socket.emit("user_banned", JSONObject().put("addaId", addaId).put("userId", member.userId).put("reason", "Room moderation"))
                                }) { Text("Ban") }
                            }
                        }
                    }
                    TextButton(onClick = {
                        scope.launch {
                            runCatching { api.report(mapOf("targetType" to "adda", "targetId" to addaId, "reason" to "Abuse", "details" to "Reported from room")) }
                                .onSuccess { notice = "Report sent" }
                                .onFailure { notice = it.message }
                        }
                    }) { Text("Report Adda") }
                }
            },
            confirmButton = { TextButton(onClick = { membersOpen = false }) { Text("Close") } },
        )
    }
    if (announceOpen) {
        AlertDialog(
            onDismissRequest = { announceOpen = false },
            title = { Text("Room announcement") },
            text = { OutlinedTextField(announcementDraft, { announcementDraft = it }, label = { Text("Announcement") }) },
            confirmButton = {
                TextButton(onClick = {
                    socket.emit("room_announcement", JSONObject().put("addaId", addaId).put("text", announcementDraft))
                    announcement = announcementDraft
                    announceOpen = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { announceOpen = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun RoomIcon(label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 3.dp)) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF1E5BFF)).border(1.dp, Color(0xFFB9D6FF), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) { Text(label.take(1), color = Color.White, fontWeight = FontWeight.Black) }
    }
}

@Composable
private fun MicSeat(slot: MicUi, self: Boolean, speaking: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "mic")
    val ring by pulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(520),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ring",
    )
    Column(modifier.padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            if (speaking) {
                Box(
                    Modifier
                        .size((62f * ring).dp)
                        .clip(CircleShape)
                        .border(3.dp, Color(0xFF7CFFB2).copy(alpha = 0.85f), CircleShape),
                )
            }
        Box(
            Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (speaking) Color(0xFFE7FFF1) else if (slot.userId != null) Color(0xFFD7ECFF) else Color(0xFFB9DCFF))
                .border(2.dp, if (speaking) Color(0xFF3DDC84) else if (slot.userId != null && !slot.muted) Color.White else Color(0xFFE7F4FF), RoundedCornerShape(14.dp))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            when {
                slot.locked -> Icon(Icons.Filled.Lock, contentDescription = "Locked seat", tint = Color(0xFFFFC107))
                slot.userId == null -> Icon(Icons.Filled.Mic, contentDescription = "Empty seat", tint = Color.White)
                slot.muted -> Icon(Icons.Filled.MicOff, contentDescription = "Muted", tint = Danger)
                else -> Text((slot.username ?: "M").take(1).uppercase(), color = Color(0xFF16325C), fontWeight = FontWeight.Bold)
            }
        }
        }
        Text(
            when {
                slot.userId != null && self -> "You"
                slot.userId != null -> slot.username ?: "Speaker"
                else -> "${slot.index + 1}"
            },
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
