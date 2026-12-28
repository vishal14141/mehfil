package com.mehfil.app.feature.adda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mehfil.app.core.designsystem.AddaCardView
import com.mehfil.app.core.designsystem.Chip
import com.mehfil.app.core.designsystem.EmptyState
import com.mehfil.app.core.designsystem.ErrorState
import com.mehfil.app.core.designsystem.LoadingState
import com.mehfil.app.data.remote.MehfilApi
import com.mehfil.app.domain.model.AddaCard

@Composable
fun DiscoverScreen(api: MehfilApi, onOpen: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf("popular") }
    var visibility by remember { mutableStateOf<String?>(null) }
    var category by remember { mutableStateOf<String?>(null) }
    var country by remember { mutableStateOf<String?>(null) }
    var language by remember { mutableStateOf<String?>(null) }
    var items by remember { mutableStateOf<List<AddaCard>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(query, sort, visibility, category, country, language, reload) {
        loading = true
        error = null
        runCatching {
            items = api.addas(query.ifBlank { null }, category, country, language, visibility, sort).items
        }.onFailure { error = it.message }
        loading = false
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        com.mehfil.app.core.designsystem.ScreenHeader("Discover Adda")
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(vertical = 8.dp), label = { Text("Search by name or Adda ID") })
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("popular", "trending", "new", "featured")) { Chip(it.replaceFirstChar { c -> c.uppercase() }, sort == it) { sort = it } }
        }
        LazyRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Public" to "public", "Private" to "private")) { Chip(it.first, visibility == it.second) { visibility = if (visibility == it.second) null else it.second } }
            items(listOf("Social", "Music", "VIP", "Culture", "Party")) { Chip(it, category == it) { category = if (category == it) null else it } }
            items(listOf("India", "UAE")) { Chip(it, country == it) { country = if (country == it) null else it } }
            items(listOf("Hindi", "English")) { Chip(it, language == it) { language = if (language == it) null else it } }
        }
        when {
            loading -> LoadingState()
            error != null -> ErrorState(error ?: "Search failed") { reload += 1 }
            items.isEmpty() -> EmptyState("No Adda found", "Try another name, ID, or filter.")
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 96.dp, top = 8.dp)) {
                items(items, key = { it.id }) { AddaCardView(it) { onOpen(it.id) } }
            }
        }
    }
}
