package com.mehfil.app.feature.adda

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mehfil.app.core.designsystem.AppTopBar
import com.mehfil.app.core.designsystem.ErrorState
import com.mehfil.app.core.designsystem.GoldButton
import com.mehfil.app.core.designsystem.LoadingState
import com.mehfil.app.core.designsystem.Muted
import com.mehfil.app.core.designsystem.PremiumCard
import com.mehfil.app.data.remote.MehfilApi
import com.mehfil.app.domain.model.AddaDetail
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
) {
    var detail by remember { mutableStateOf<AddaDetail?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var password by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(id) {
        runCatching { detail = api.adda(id) }.onFailure { error = it.message }
    }

    when {
        error != null && detail == null -> ErrorState(error ?: "Unable to open Adda") {
            scope.launch { runCatching { detail = api.adda(id) }.onFailure { error = it.message } }
        }
        detail == null -> LoadingState()
        else -> {
            val adda = detail!!
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                AppTopBar(adda.name, onBack)
                Text("ID ${adda.addaId}  ·  ${adda.ownerName}  ·  ${if (adda.isPrivate) "Private" else "Public"}", color = Muted)
                PremiumCard(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    Text(adda.description.ifBlank { "A live MEHFIL gathering." })
                    Text("${adda.memberCount}/${adda.capacity} members  ·  Level ${adda.level}", color = Muted)
                    Text(adda.topics.joinToString(" · "), color = Muted)
                }
                if (adda.hasPassword) {
                    OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Room password") })
                }
                error?.let { Text(it, color = androidx.compose.ui.graphics.Color(0xFFFF5D73)) }
                GoldButton("Enter Room", Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    scope.launch {
                        runCatching { api.join(adda.id, if (password.isBlank()) emptyMap() else mapOf("password" to password)) }
                            .onSuccess { onEnter(adda.id) }
                            .onFailure { error = it.message }
                    }
                }
                if (adda.isPrivate) {
                    GoldButton("Request Access", Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        scope.launch { runCatching { api.requestAccess(adda.id) }.onFailure { error = it.message } }
                    }
                }
                Row(Modifier.padding(top = 8.dp)) {
                    GoldButton("Shop", Modifier.weight(1f).padding(end = 6.dp)) { onShop(adda.id) }
                    GoldButton("Ranks", Modifier.weight(1f).padding(start = 6.dp)) { onLeaderboard(adda.id) }
                }
                if (adda.role in listOf("owner", "admin", "moderator")) {
                    GoldButton("Manage Adda", Modifier.fillMaxWidth().padding(top = 8.dp)) { onManage(adda.id) }
                }
                GoldButton("Share Adda ID", Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Join my MEHFIL Adda ${adda.name} · ID ${adda.addaId} · mehfil://adda/${adda.id}")
                    }
                    context.startActivity(Intent.createChooser(send, "Share Adda"))
                }
            }
        }
    }
}
