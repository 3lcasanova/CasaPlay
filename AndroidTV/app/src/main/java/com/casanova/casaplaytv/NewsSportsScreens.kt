// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// The News and Sports screens, and the small cards the Home shelves reuse.

package com.casanova.casaplaytv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun timeAgo(seconds: Long): String {
    val minutes = ((System.currentTimeMillis() / 1000 - seconds) / 60).coerceAtLeast(0)
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 48 * 60 -> "${minutes / 60} h ago"
        else -> "${minutes / (24 * 60)} d ago"
    }
}

// MARK: News

@Composable
fun StoryCard(story: NewsStory, modifier: Modifier = Modifier) {
    Column(modifier.background(Kairo.card)) {
        Box(Modifier.fillMaxWidth().height(78.dp).background(Kairo.pill)) {
            story.items.firstNotNullOfOrNull { it.image }?.let {
                AsyncImage(model = it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(story.headline.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(
                (if (story.sources.size > 1) "${story.sources.size} sources · " else "") + story.sources.joinToString(", ") + " · " + timeAgo(story.headline.published),
                color = Kairo.secondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun NewsScreen(model: AppModel) {
    LaunchedEffect(Unit) { if (model.news.isEmpty()) model.refreshNews() }
    var focused by remember { mutableStateOf<NewsStory?>(null) }
    val story = focused ?: model.news.firstOrNull()

    Column(Modifier.fillMaxSize().padding(horizontal = 40.dp)) {
        ScreenTitle("News", "One story shows once, with every outlet that covered it")
        if (story != null) {
            Text(story.headline.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                story.items.joinToString("  ·  ") { it.source + ": " + it.title }.take(220),
                color = Kairo.secondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        } else {
            Text("Loading the news…", color = Kairo.secondary, fontSize = 14.sp)
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(190.dp),
            contentPadding = PaddingValues(bottom = 60.dp, top = 4.dp, start = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(model.news) { item ->
                FocusCard(onClick = { focused = item }, onFocus = { focused = item }, modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    StoryCard(item, Modifier.fillMaxSize())
                }
            }
        }
    }
}

// MARK: Sports

private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
private val dayTimeFormat = SimpleDateFormat("EEE h:mm a", Locale.getDefault())

private fun startText(game: Game): String {
    val date = Date(game.start * 1000)
    val sameDay = SimpleDateFormat("yyyyMMdd", Locale.US).let { it.format(date) == it.format(Date()) }
    return (if (sameDay) timeFormat else dayTimeFormat).format(date)
}

@Composable
fun GameCard(game: Game, spoilerFree: Boolean, modifier: Modifier = Modifier) {
    Column(modifier.background(Kairo.card).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(game.league, color = Kairo.secondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            when {
                game.isLive -> Text("LIVE", color = Kairo.live, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                game.isFinal -> Text("Final", color = Kairo.secondary, fontSize = 11.sp)
                else -> Text(startText(game), color = Kairo.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        listOf(game.away, game.home).forEach { side ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (side.logo != null) {
                    AsyncImage(model = side.logo, contentDescription = side.name, modifier = Modifier.size(22.dp))
                } else {
                    Spacer(Modifier.size(22.dp))
                }
                Text(side.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp))
                if (!game.state.equals("pre")) {
                    Text(if (spoilerFree) "–" else (side.score ?: ""), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (game.watch != null) {
            Text("Watch: ${game.watch}", color = Kairo.secondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun SportsScreen(model: AppModel) {
    var league by remember { mutableStateOf(Sports.leagues.first()) }
    var games by remember { mutableStateOf<List<Game>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var spoilerFree by remember { mutableStateOf(model.setting("spoilerFree", "off") == "on") }

    LaunchedEffect(league) {
        loading = true
        failed = false
        games = emptyList()
        try { games = Sports.games(league) } catch (_: Exception) { failed = true }
        loading = false
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 40.dp)) {
        ScreenTitle("Sports", "Times are in your time zone, with where to watch")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
            items(Sports.leagues) { item -> Pill(item.name, selected = item == league, onClick = { league = item }) }
            item {
                Pill(if (spoilerFree) "Spoiler-free: On" else "Spoiler-free: Off", selected = spoilerFree, onClick = {
                    spoilerFree = !spoilerFree
                    model.saveSetting("spoilerFree", if (spoilerFree) "on" else "off")
                })
            }
        }
        when {
            loading -> Text("Loading scores…", color = Kairo.secondary, fontSize = 14.sp)
            failed -> Text("Couldn't load scores. Check the connection.", color = Kairo.secondary, fontSize = 14.sp)
            games.isEmpty() -> Text("No games right now in ${league.name}.", color = Kairo.secondary, fontSize = 14.sp)
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(250.dp),
                contentPadding = PaddingValues(bottom = 60.dp, top = 4.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(games, key = { it.id }) { game ->
                    FocusCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                        GameCard(game, spoilerFree, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}
