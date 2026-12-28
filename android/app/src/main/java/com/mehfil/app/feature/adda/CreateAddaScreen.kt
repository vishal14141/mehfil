package com.mehfil.app.feature.adda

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.mehfil.app.core.designsystem.CardNavy
import com.mehfil.app.core.designsystem.Chip
import com.mehfil.app.core.designsystem.Danger
import com.mehfil.app.core.designsystem.GreenButton
import com.mehfil.app.core.designsystem.Orange
import com.mehfil.app.core.designsystem.ScreenHeader
import com.mehfil.app.core.designsystem.SoftWhite
import com.mehfil.app.data.remote.MehfilApi
import kotlinx.coroutines.launch

private val TopicChoices = listOf("Family", "Games", "Music", "Gossip", "Office", "Sports", "Friends", "Poetry")
private val Countries = listOf("India", "UAE", "USA", "UK")

@Composable
fun CreateAddaScreen(api: MehfilApi, onBack: (() -> Unit)? = null, onCreated: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("India") }
    var announcement by remember { mutableStateOf("") }
    val topics = remember { mutableStateListOf<String>() }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        ScreenHeader("Create Adda", onBack = onBack)
        Spacer(Modifier.height(8.dp))
        Text("LOGO & POSTER", color = Color(0xFFFFE08A), fontWeight = FontWeight.Bold)
        Box(
            Modifier.padding(top = 8.dp).size(128.dp).clip(RoundedCornerShape(16.dp)).background(CardNavy).border(2.dp, Color(0xFF8FBEFF), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) { Text(name.take(1).ifBlank { "M" }, color = Orange, fontWeight = FontWeight.Black) }
        Text("NAME", color = Color(0xFFFFE08A), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), placeholder = { Text("TYPE ADDA NAME") }, singleLine = true)
        Text("COUNTRY", color = Color(0xFFFFE08A), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Countries.forEach { option -> Chip(option, country == option) { country = option } }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("ADDA TOPIC", color = Color(0xFFFFE08A), fontWeight = FontWeight.Bold)
            Text("${topics.size}/3", color = SoftWhite)
        }
        Text("SELECT UPTO 3", color = SoftWhite, modifier = Modifier.padding(vertical = 6.dp))
        TopicChoices.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { topic ->
                    val selected = topic in topics
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (selected) Orange else Color(0xFF2F74E8)).clickable {
                            if (selected) topics.remove(topic) else if (topics.size < 3) topics.add(topic)
                        }.padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(topic.uppercase(), color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
        Text("ADDA ANNOUNCEMENT", color = Color(0xFFFFE08A), fontWeight = FontWeight.Bold)
        OutlinedTextField(
            announcement,
            { if (it.length <= 150) announcement = it },
            Modifier.fillMaxWidth().padding(top = 6.dp),
            placeholder = { Text("Type Adda announcement here") },
            supportingText = { Text("${announcement.length}/150") },
        )
        error?.let { Text(it, color = Danger, modifier = Modifier.padding(top = 8.dp)) }
        GreenButton(
            if (saving) "CREATING…" else "CREATE ADDA",
            Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp).height(52.dp),
            enabled = !saving && name.trim().length >= 3,
        ) {
            scope.launch {
                saving = true
                error = null
                runCatching {
                    api.createAdda(
                        mapOf(
                            "name" to name.trim(),
                            "description" to announcement,
                            "country" to country,
                            "language" to "Hindi",
                            "topics" to topics.toList(),
                            "category" to (topics.firstOrNull() ?: "Social"),
                            "capacity" to 50,
                            "isPrivate" to false,
                            "logoUrl" to "",
                            "posterUrl" to "",
                        ),
                    )
                }.onSuccess { created ->
                    if (announcement.isNotBlank()) runCatching { api.updateAdda(created.id, mapOf("announcement" to announcement)) }
                    onCreated(created.id)
                }.onFailure { error = it.message }
                saving = false
            }
        }
    }
}
