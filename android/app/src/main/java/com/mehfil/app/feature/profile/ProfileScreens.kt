package com.mehfil.app.feature.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mehfil.app.core.designsystem.AppTopBar
import com.mehfil.app.core.designsystem.Avatar
import com.mehfil.app.core.designsystem.CardNavy
import com.mehfil.app.core.designsystem.CurrencyBar
import com.mehfil.app.core.designsystem.GoldButton
import com.mehfil.app.core.designsystem.HexBadge
import com.mehfil.app.core.designsystem.Muted
import com.mehfil.app.core.designsystem.Orange
import com.mehfil.app.core.designsystem.Panel
import com.mehfil.app.core.designsystem.ProfileCover
import com.mehfil.app.core.designsystem.RibbonTitle
import com.mehfil.app.core.designsystem.SectionBanner
import com.mehfil.app.core.designsystem.SoftWhite
import com.mehfil.app.core.designsystem.levelProgress
import com.mehfil.app.data.remote.MehfilApi
import com.mehfil.app.domain.model.AddaCard
import com.mehfil.app.domain.model.Gift
import com.mehfil.app.domain.model.SessionUser
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    user: SessionUser,
    api: MehfilApi,
    onEdit: () -> Unit,
    onEffects: () -> Unit,
    onFriends: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
) {
    var joined by remember { mutableStateOf<List<AddaCard>>(emptyList()) }
    var gifts by remember { mutableStateOf<List<Gift>>(emptyList()) }
    var crowns by remember { mutableStateOf<List<Map<String, Any?>>>(emptyList()) }
    val context = LocalContext.current
    LaunchedEffect(user.id) {
        runCatching { joined = api.home().recent }
        runCatching { gifts = api.gifts() }
        runCatching { crowns = api.achievements() }
    }
    val (into, span) = levelProgress(user.level, user.xp)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().background(Color(0xFF0A2A86)).padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
            RibbonTitle("Player Profile")
        }
        Box {
            ProfileCover()
            Column(Modifier.fillMaxWidth().padding(top = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.border(3.dp, Color(0xFFFFE08A), RoundedCornerShape(18.dp)).padding(3.dp)) {
                    Avatar(user.photoUrl, user.username, 84)
                }
                Text(user.username.uppercase(), color = Color(0xFFFFE08A), fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 8.dp))
                Text(
                    "User ID: ${user.mehfilId}",
                    color = SoftWhite,
                    modifier = Modifier.padding(top = 2.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x66000000)).padding(horizontal = 8.dp, vertical = 2.dp),
                )
                Text("LEVEL ${user.level}", color = Color(0xFFFFE08A), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                LinearProgressIndicator(
                    progress = { (into / span.toFloat()).coerceIn(0.04f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 36.dp, vertical = 8.dp).height(14.dp).clip(RoundedCornerShape(8.dp)),
                    color = Orange,
                    trackColor = Color(0xFF102868),
                )
                Text("$into/$span XP", color = SoftWhite)
            }
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            CurrencyBar(user.wallet.diamonds, user.wallet.coins)
            SectionBanner("Player Stats")
            Panel {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("LEVEL", user.level.toString(), Modifier.weight(1f))
                    StatTile("COINS", user.wallet.coins.toString(), Modifier.weight(1f))
                    StatTile("DIAMONDS", user.wallet.diamonds.toString(), Modifier.weight(1f))
                    StatTile("VIP", if (user.vipLevel > 0) user.vipLevel.toString() else "0", Modifier.weight(1f))
                }
            }
            SectionBanner("Crowns")
            Panel {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val shown = crowns.take(4).ifEmpty { listOf(mapOf("name" to "Crown", "unlocked" to false)) }
                    shown.forEach { crown ->
                        val unlocked = crown["unlocked"] == true
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)).background(if (unlocked) Color(0xFF2F74E8) else Color(0xFF0C2478)),
                                contentAlignment = Alignment.Center,
                            ) { Text(if (unlocked) "♛" else "♕", color = if (unlocked) Color(0xFFFFE08A) else Muted, fontWeight = FontWeight.Black) }
                            Text(crown["name"]?.toString() ?: "Crown", color = SoftWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            SectionBanner("Gifts")
            GiftRow(gifts.take(4))
            if (gifts.size > 4) {
                SectionBanner("More Gifts")
                GiftRow(gifts.drop(4).take(4))
            }
            SectionBanner("Joined Adda")
            Panel {
                if (joined.isEmpty()) {
                    Text("No Adda visited yet", color = Muted, modifier = Modifier.padding(8.dp))
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        joined.take(4).forEach { adda ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                HexBadge(adda.name)
                                Text(adda.name, color = SoftWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            Text(user.bio.ifBlank { "Add a bio so the adda knows your vibe." }, color = SoftWhite, modifier = Modifier.padding(top = 12.dp))
            GoldButton("Edit Profile", Modifier.fillMaxWidth().padding(top = 12.dp), onClick = onEdit)
            GoldButton("Backpack", Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onEffects)
            GoldButton("Friends", Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onFriends)
            GoldButton("Settings", Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onSettings)
            GoldButton("Copy user ID", Modifier.fillMaxWidth().padding(top = 8.dp)) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("MEHFIL ID", user.mehfilId))
            }
            GoldButton("Sign out", Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp), onClick = onLogout)
        }
    }
}

@Composable
private fun GiftRow(gifts: List<Gift>) {
    Panel {
        if (gifts.isEmpty()) Text("Gifts appear here after the catalog loads.", color = Muted)
        else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            gifts.forEach { gift ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF2F74E8)), contentAlignment = Alignment.Center) {
                        Text(gift.name.take(1), color = Color.White, fontWeight = FontWeight.Black)
                    }
                    Text(gift.name, color = SoftWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${gift.price}", color = Color(0xFFFFE08A))
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(CardNavy).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color.White, fontWeight = FontWeight.Bold)
        Text(label, color = Muted)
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
        Text("Notification preferences", color = SoftWhite)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Friend requests", Modifier.weight(1f), color = SoftWhite)
            Switch(checked = friendRequests, onCheckedChange = { friendRequests = it })
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Gifts", Modifier.weight(1f), color = SoftWhite)
            Switch(checked = gifts, onCheckedChange = { gifts = it })
        }
        GoldButton("Save preferences", Modifier.fillMaxWidth()) {
            scope.launch { api.prefs(mapOf("friendRequests" to friendRequests, "gifts" to gifts)) }
        }
    }
}
