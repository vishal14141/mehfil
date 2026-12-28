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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.mehfil.app.core.designsystem.AppTopBar
import com.mehfil.app.core.designsystem.CardNavy
import com.mehfil.app.core.designsystem.Danger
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
                push("Room", "Someone left the Adda", system = true)
            }
            socket.on("receive_message") { json ->
                val author = json.optJSONObject("metadata")?.optString("username").orEmpty().ifBlank { "Guest" }
                push(author, json.optString("body"), mine = json.optId("userId") == user.id, system = json.optString("kind") == "gift")
            }
            socket.on("receive_gift") { json ->
                val gift = json.optJSONObject("gift")?.optString("name").orEmpty().ifBlank { "Gift" }
                val sender = json.optJSONObject("sender")?.optString("username").orEmpty().ifBlank { "Someone" }
                push("Gift", "$sender sent $gift", system = true)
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
            socket.emit("leave_adda", JSONObject().put("addaId", addaId))
            socket.disconnect()
            voice.onStatus = null
            voice.stop()
        }
    }

    val adda = detail
    val display = if (slots.isEmpty()) List(8) { MicUi(it, it >= 4, null, null, false) } else slots.toList()

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        AppTopBar(adda?.name ?: "Live Adda", onExit)
        Text(
            "ID ${adda?.addaId ?: ""}  ·  $online listening  ·  ${role.replaceFirstChar { it.uppercase() }}",
            color = Muted,
        )
        Text(voiceStatus, color = if (voiceStatus.startsWith("Voice") || voiceStatus.contains("denied")) Danger else ElectricBlue)
        if (announcement.isNotBlank()) {
            PremiumCard(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text("Announcement", color = Gold, fontWeight = FontWeight.Bold)
                Text(announcement)
            }
        }
        entry?.let { effect ->
            val composition by rememberLottieComposition(LottieCompositionSpec.Asset("lottie/entry_royal.json"))
            val progress by animateLottieCompositionAsState(composition)
            LottieAnimation(composition, progress = { progress }, modifier = Modifier.fillMaxWidth().height(72.dp))
            LaunchedEffect(progress) { if (progress == 1f) entry = null }
            Text("Entry · $effect", color = Gold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(8.dp))
        display.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { slot ->
                    MicSeat(slot, slot.userId == user.id, Modifier.weight(1f)) {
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
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (staff && requests.isNotEmpty()) {
            Text("Microphone requests", color = Gold, modifier = Modifier.padding(top = 8.dp), fontWeight = FontWeight.SemiBold)
            requests.forEach { request ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(request.username, Modifier.weight(1f))
                    TextButton(onClick = {
                        socket.emit("mic_accepted", JSONObject().put("addaId", addaId).put("userId", request.userId))
                    }) { Text("Accept") }
                    TextButton(onClick = {
                        socket.emit("mic_rejected", JSONObject().put("addaId", addaId).put("userId", request.userId))
                    }) { Text("Decline") }
                }
            }
        } else if (micPending && !onMic) {
            Text("Waiting for the host to give you the mic", color = Muted, modifier = Modifier.padding(top = 8.dp))
        }
        notice?.let {
            Text(it, color = Danger, modifier = Modifier.padding(top = 4.dp))
        }
        LazyColumn(state = listState, modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
            items(messages, key = { it.id }) { line ->
                if (line.system) {
                    Text(line.body, color = Muted, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), textAlign = TextAlign.Center)
                } else {
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = if (line.mine) Arrangement.End else Arrangement.Start) {
                        Column(
                            Modifier
                                .fillMaxWidth(0.82f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (line.mine) Color(0xFF1B4DFF) else CardNavy)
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
                if (onMic) {
                    socket.emit("mic_leave", JSONObject().put("addaId", addaId))
                } else {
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
            OutlinedTextField(text, { text = it }, Modifier.weight(1f), label = { Text("Message") }, singleLine = true)
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = {
                if (text.isNotBlank()) {
                    socket.emit("send_message", JSONObject().put("addaId", addaId).put("text", text.trim()).put("eventId", UUID.randomUUID().toString()))
                    text = ""
                }
            }) { Text("Send", color = Gold, fontWeight = FontWeight.Bold) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = { giftOpen = true }) {
                Icon(Icons.Filled.CardGiftcard, contentDescription = "Gifts", tint = Gold)
                Text("Gifts", color = Gold)
            }
            TextButton(onClick = { membersOpen = true }) {
                Icon(Icons.Filled.People, contentDescription = "Members", tint = Gold)
                Text("Members", color = Gold)
            }
            if (staff) {
                TextButton(onClick = { announcementDraft = announcement; announceOpen = true }) {
                    Icon(Icons.Outlined.Campaign, contentDescription = "Announcement", tint = Gold)
                    Text("Announce", color = Gold)
                }
            }
            TextButton(onClick = onShop) { Text("Shop", color = Gold) }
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
                        Text("${member.username} · ${member.role}${if (seated) " · on mic" else ""}", modifier = Modifier.padding(top = 8.dp))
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
private fun MicSeat(slot: MicUi, self: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val ring = when {
        slot.locked -> Color.DarkGray
        slot.userId != null && !slot.muted -> ElectricBlue
        slot.userId != null -> Danger
        else -> Gold.copy(alpha = 0.45f)
    }
    Column(modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(CardNavy)
                .border(2.dp, ring, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            when {
                slot.locked -> Icon(Icons.Filled.Lock, contentDescription = "Locked seat", tint = Muted)
                slot.userId == null -> Icon(Icons.Filled.Mic, contentDescription = "Empty seat", tint = Gold)
                slot.muted -> Icon(Icons.Filled.MicOff, contentDescription = "Muted", tint = Danger)
                else -> Text((slot.username ?: "M").take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            when {
                slot.locked -> "Locked"
                slot.userId == null -> "Seat ${slot.index + 1}"
                self -> "You"
                else -> slot.username ?: "Speaker"
            },
            color = Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
