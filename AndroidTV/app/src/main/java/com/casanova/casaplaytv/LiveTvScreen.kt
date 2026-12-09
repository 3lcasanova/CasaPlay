// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// Live TV: the IPTV categories on the left, the channels of the chosen category on the right, each with
// what is on now and how far through it is.

package com.casanova.casaplaytv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LiveTvScreen(model: AppModel, onPlay: (Channel) -> Unit) {
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var selected by remember { mutableStateOf<Category?>(null) }
    var channels by remember { mutableStateOf<List<Channel>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!model.xtream.isConfigured) {
            error = "No IPTV login yet. Add it to AndroidTV/secrets.properties and rebuild."
            return@LaunchedEffect
        }
        try {
            categories = model.xtream.categories()
            selected = categories.firstOrNull()
        } catch (e: Exception) {
            error = "Couldn't load the channel list. ${e.message ?: ""}"
        }
    }
    LaunchedEffect(selected?.id) {
        val category = selected ?: return@LaunchedEffect
        channels = emptyList()
        loading = true
        error = null
        try {
            channels = model.xtream.channels(category.id)
        } catch (e: Exception) {
            error = "Couldn't load channels. ${e.message ?: ""}"
        }
        loading = false
    }

    Row(Modifier.fillMaxSize().padding(start = 40.dp, end = 40.dp, top = 4.dp)) {
        LazyColumn(
            Modifier.width(190.dp).fillMaxSize(),
            contentPadding = PaddingValues(bottom = 60.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(categories, key = { it.id }) { category ->
                val isSelected = category.id == selected?.id
                FocusCard(onClick = { selected = category }, modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().background(if (isSelected) Kairo.accentDeep else Kairo.pill).padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            category.name, color = if (isSelected) Color.White else Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Column(Modifier.weight(1f).fillMaxSize().padding(start = 20.dp)) {
            Text(
                selected?.name ?: "Live TV", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill("All Channels", selected = !favoritesOnly, onClick = { favoritesOnly = false })
                Pill("Favorites (${model.favorites.size})", selected = favoritesOnly, onClick = { favoritesOnly = true })
                TextBox("", search, { search = it }, Modifier.width(220.dp))
            }
            val shown = (if (favoritesOnly) model.favorites.toList() else channels)
                .filter { search.isBlank() || it.name.contains(search.trim(), ignoreCase = true) }
            when {
                favoritesOnly && shown.isEmpty() -> Text("Press and hold a channel, then it joins your favorites.", color = Kairo.secondary, fontSize = 14.sp)
                !favoritesOnly && error != null && channels.isEmpty() -> Text(error ?: "", color = Kairo.secondary, fontSize = 14.sp)
                !favoritesOnly && loading -> Text("Loading channels…", color = Kairo.secondary, fontSize = 14.sp)
                shown.isEmpty() -> Text("No channels found.", color = Kairo.secondary, fontSize = 14.sp)
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    contentPadding = PaddingValues(bottom = 60.dp, top = 4.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(shown, key = { it.id }) { channel ->
                        LaunchedEffect(channel.id) { model.loadGuide(channel) }
                        FocusCard(
                            onClick = { onPlay(channel) },
                            onLongClick = { model.toggleFavorite(channel) },
                            modifier = Modifier.fillMaxWidth().height(108.dp),
                        ) { ChannelTile(channel, model.guide[channel.id]) }
                    }
                }
            }
        }
    }
}
