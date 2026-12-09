// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// A movie or show: its story, and the streams your add-ons have for it. Shows pick a season and episode first.

package com.casanova.casaplaytv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Episode(val number: Int, val name: String, val still: String?, val runtime: Int?, val airDate: String?)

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
            (0 until array.length()).map {
                val item = array.getJSONObject(it)
                Episode(
                    number = item.optInt("episode_number"),
                    name = item.optString("name"),
                    still = item.optString("still_path").takeIf { path -> path.isNotBlank() && path != "null" }?.let { path -> "https://image.tmdb.org/t/p/w300$path" },
                    runtime = item.optInt("runtime", 0).takeIf { minutes -> minutes > 0 },
                    airDate = item.optString("air_date").takeIf { date -> date.isNotBlank() && date != "null" },
                )
            }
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
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.width(96.dp).height(144.dp).clip(RoundedCornerShape(8.dp)).background(Kairo.card)) {
                AsyncImage(model = title.poster, contentDescription = title.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Column {
                Text(title.name, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(if (title.isShow) "TV Show" else "Movie", title.year, title.rating.takeIf { it > 0 }?.let { String.format("%.1f", it) }).joinToString("  ·  "),
                    color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
                Text(title.overview, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(560.dp).padding(vertical = 6.dp))
            }
        }
        Box(Modifier.height(8.dp))

        if (title.isShow && seasons.isNotEmpty()) {
            OptionRow("Season", seasons.map { "Season $it" }, "Season $season") { season = it.removePrefix("Season ").toInt() }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                items(episodes, key = { it.number }) { item ->
                    FocusCard(onClick = { episode = item }, modifier = Modifier.width(168.dp)) {
                        Column(Modifier.background(if (item == episode) Kairo.accentDeep else Kairo.card)) {
                            Box(Modifier.fillMaxWidth().height(94.dp).background(Kairo.pill)) {
                                AsyncImage(model = item.still, contentDescription = item.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                Text(
                                    "E${item.number}" + (item.runtime?.let { " · $it min" } ?: ""),
                                    color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                                        .clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = 0.65f)).padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                            Column(Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                                Text(item.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.airDate?.let { "Aired $it" } ?: "Air date unknown", color = Kairo.secondary, fontSize = 10.sp, maxLines = 1)
                            }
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
