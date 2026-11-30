// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// A movie or show: its story, and the streams your add-ons have for it. Shows pick a season and episode first.

package com.casanova.casaplaytv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Episode(val number: Int, val name: String)

@Composable
fun DetailScreen(model: AppModel, title: TmdbTitle, onPlay: (StreamOption) -> Unit) {
    var imdb by remember(title.id) { mutableStateOf<String?>(null) }
    var imdbChecked by remember(title.id) { mutableStateOf(false) }
    var seasons by remember(title.id) { mutableStateOf<List<Int>>(emptyList()) }
    var season by remember(title.id) { mutableIntStateOf(1) }
    var episodes by remember(title.id) { mutableStateOf<List<Episode>>(emptyList()) }
    var episode by remember(title.id) { mutableStateOf<Episode?>(null) }
    var streams by remember(title.id) { mutableStateOf<List<StreamOption>>(emptyList()) }
    var loading by remember(title.id) { mutableStateOf(false) }
    var searched by remember(title.id) { mutableStateOf(false) }

    LaunchedEffect(title.id) {
        imdb = Streams.imdbId(model, title)
        imdbChecked = true
        if (title.isShow) {
            try {
                val array = model.tmdb.json("tv/${title.id}").getJSONArray("seasons")
                seasons = (0 until array.length()).map { array.getJSONObject(it).optInt("season_number") }.filter { it > 0 }
                season = seasons.firstOrNull() ?: 1
            } catch (_: Exception) {}
        }
    }
    LaunchedEffect(title.id, season) {
        if (!title.isShow) return@LaunchedEffect
        episode = null
        streams = emptyList()
        searched = false
        episodes = try {
            val array = model.tmdb.json("tv/${title.id}/season/$season").getJSONArray("episodes")
            (0 until array.length()).map { Episode(array.getJSONObject(it).optInt("episode_number"), array.getJSONObject(it).optString("name")) }
        } catch (_: Exception) { emptyList() }
    }
    LaunchedEffect(imdb) {
        val id = imdb ?: return@LaunchedEffect
        if (title.isShow) return@LaunchedEffect
        loading = true
        streams = Streams.find(model.addonLinks(), "movie", id)
        loading = false
        searched = true
    }
    LaunchedEffect(episode?.number, season) {
        val id = imdb
        val chosen = episode
        if (!title.isShow || id == null || chosen == null) return@LaunchedEffect
        loading = true
        searched = false
        streams = Streams.find(model.addonLinks(), "series", "$id:$season:${chosen.number}")
        loading = false
        searched = true
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 14.dp)) {
        Text(title.name, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            listOfNotNull(if (title.isShow) "TV Show" else "Movie", title.year, title.rating.takeIf { it > 0 }?.let { String.format("%.1f", it) }).joinToString("  ·  "),
            color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        )
        Text(title.overview, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(560.dp).padding(vertical = 6.dp))

        if (title.isShow && seasons.isNotEmpty()) {
            OptionRow("Season", seasons.map { "Season $it" }, "Season $season") { season = it.removePrefix("Season ").toInt() }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                items(episodes, key = { it.number }) { item ->
                    FocusCard(onClick = { episode = item }, modifier = Modifier.width(150.dp)) {
                        Column(Modifier.background(if (item == episode) Kairo.accentDeep else Kairo.card).padding(8.dp)) {
                            Text("Episode ${item.number}", color = Kairo.accent.takeIf { item != episode } ?: Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(item.name, color = Color.White, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        val waiting = title.isShow && episode == null
        Text(
            when {
                waiting -> "Pick an episode to find streams."
                loading || !imdbChecked -> "Looking through your add-ons…"
                imdb == null -> "Couldn't find an IMDb id for this title, so add-ons can't be asked."
                searched && streams.isEmpty() -> "Your add-ons have no direct streams for this one."
                else -> "${streams.size} streams"
            },
            color = Kairo.secondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp),
        )
        LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(streams) { option ->
                FocusCard(onClick = { onPlay(option) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().background(Kairo.card).padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(option.addon, color = Kairo.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(110.dp))
                        Text(option.title, color = Color.White, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
