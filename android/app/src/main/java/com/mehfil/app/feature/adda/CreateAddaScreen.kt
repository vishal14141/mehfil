package com.mehfil.app.feature.adda

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mehfil.app.core.designsystem.GoldButton
import com.mehfil.app.core.designsystem.Muted
import com.mehfil.app.data.remote.MehfilApi
import kotlinx.coroutines.launch

@Composable
fun CreateAddaScreen(api: MehfilApi, onCreated: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("India") }
    var language by remember { mutableStateOf("Hindi") }
    var topics by remember { mutableStateOf("Music, Friends") }
    var category by remember { mutableStateOf("Social") }
    var capacity by remember { mutableStateOf("50") }
    var password by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Create Adda")
        Text("You become the owner. The backend assigns a unique Adda ID.", color = Muted, modifier = Modifier.padding(bottom = 12.dp))
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Adda Name") })
        OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Description") })
        OutlinedTextField(country, { country = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Country") })
        OutlinedTextField(language, { language = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Language") })
        OutlinedTextField(topics, { topics = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Topics") })
        OutlinedTextField(category, { category = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Category") })
        OutlinedTextField(capacity, { capacity = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Room Capacity") })
        OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Password Protection") })
        androidx.compose.foundation.layout.Row(Modifier.padding(vertical = 8.dp)) {
            Text("Private Adda", Modifier.weight(1f).padding(top = 12.dp))
            Switch(isPrivate, { isPrivate = it })
        }
        error?.let { Text(it, color = androidx.compose.ui.graphics.Color(0xFFFF5D73)) }
        GoldButton(if (saving) "Creating…" else "Create Adda", Modifier.fillMaxWidth(), enabled = !saving) {
            scope.launch {
                saving = true
                error = null
                runCatching {
                    api.createAdda(
                        mapOf(
                            "name" to name,
                            "description" to description,
                            "country" to country,
                            "language" to language,
                            "topics" to topics.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                            "category" to category,
                            "capacity" to (capacity.toIntOrNull() ?: 50),
                            "isPrivate" to isPrivate,
                            "password" to password.ifBlank { null },
                            "logoUrl" to "",
                            "posterUrl" to "",
                        ),
                    )
                }.onSuccess { onCreated(it.id) }.onFailure { error = it.message }
                saving = false
            }
        }
    }
}
