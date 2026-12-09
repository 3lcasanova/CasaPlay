// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// Movies and Series: TMDB lists and genres. The picture of what you look at fills the screen behind.

package com.casanova.casaplaytv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

private data class Shelf(val name: String, val path: String, val extra: Map<String, String> = emptyMap())

private fun shelves(isShow: Boolean): List<Shelf> {
    val kind = if (isShow) "tv" else "movie"
    val lists = if (isShow) listOf(
        Shelf("Trending", "trending/tv/week"), Shelf("Popular", "tv/popular"), Shelf("Top rated", "tv/top_rated"),
        Shelf("On the air", "tv/on_the_air"), Shelf("Airing today", "tv/airing_today"),
    ) else listOf(
        Shelf("Trending", "trending/movie/week"), Shelf("Popular", "movie/popular"), Shelf("Top rated", "movie/top_rated"),
        Shelf("Now playing", "movie/now_playing"), Shelf("Coming soon", "movie/upcoming"),
    )
    val genres = if (isShow) listOf(
        "Action & Adventure" to "10759", "Comedy" to "35", "Drama" to "18", "Sci-Fi & Fantasy" to "10765",
        "Animation" to "16", "Crime" to "80", "Documentary" to "99",
    ) else listOf(
        "Action" to "28", "Comedy" to "35", "Drama" to "18", "Horror" to "27", "Sci-Fi" to "878",
        "Animation" to "16", "Thriller" to "53", "Family" to "10751",
    )
    return lists + genres.map { (name, id) ->
        Shelf(name, "discover/$kind", mapOf("with_genres" to id, "sort_by" to "popularity.desc"))
    }
}

@Composable
fun BrowseScreen(model: AppModel, isShow: Boolean, onBackdrop: (String?) -> Unit, onOpen: (TmdbTitle) -> Unit) {
    val options = remember(isShow) { shelves(isShow) }
    var selected by remember(isShow) { mutableStateOf(options.first()) }
    var titles by remember { mutableStateOf<List<TmdbTitle>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var focused by remember { mutableStateOf<TmdbTitle?>(null) }

    LaunchedEffect(selected, isShow) {
        loading = true
        focused = null
        titles = try { model.tmdb.list(selected.path, isShow, selected.extra) } catch (_: Exception) { emptyList() }
        loading = false
    }
    val shown = focused ?: titles.firstOrNull()
    LaunchedEffect(shown?.id) { onBackdrop(shown?.backdrop) }
    DisposableEffect(Unit) { onDispose { onBackdrop(null) } }

    Column(Modifier.fillMaxSize().padding(horizontal = 40.dp)) {
        ScreenTitle(if (isShow) "Series" else "Movies")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
            items(options) { option -> Pill(option.name, selected = option == selected, onClick = { selected = option }) }
        }
        if (shown != null) {
            Text(shown.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(if (isShow) "TV Show" else "Movie", shown.year, shown.rating.takeIf { it > 0 }?.let { String.format("%.1f", it) }).joinToString("  ·  "),
                color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            )
            Text(shown.overview, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 6.dp))
        }
        when {
            !model.tmdb.isConfigured -> Text("Add your TMDB key to browse titles.", color = Kairo.secondary, fontSize = 14.sp)
            loading -> Text("Loading…", color = Kairo.secondary, fontSize = 14.sp)
            titles.isEmpty() -> Text("Nothing to show.", color = Kairo.secondary, fontSize = 14.sp)
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(96.dp),
                contentPadding = PaddingValues(bottom = 60.dp, top = 4.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(titles, key = { it.id }) { item ->
                    FocusCard(onClick = { onOpen(item) }, onFocus = { focused = item }, modifier = Modifier.fillMaxWidth().height(144.dp)) {
                        Box(Modifier.fillMaxSize().background(Kairo.card))
                        AsyncImage(model = item.poster, contentDescription = item.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        if (item.rating > 0) {
                            Text(
                                String.format("%.1f", item.rating), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                                    .clip(RoundedCornerShape(4.dp)).background(Kairo.accentDeep).padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
