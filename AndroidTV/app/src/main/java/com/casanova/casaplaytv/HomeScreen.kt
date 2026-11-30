// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// Home: an "ON NOW" area at the top that follows whatever you look at, with shelves under it. Move onto a
// channel and the top plays it; move onto a film and the whole screen shows its picture.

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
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
import java.text.DateFormat
import java.util.Date

private sealed interface Hero {
    data class OfChannel(val channel: Channel) : Hero
    data class OfTitle(val title: TmdbTitle) : Hero
}

@Composable
fun HomeScreen(model: AppModel, onPlay: (Channel) -> Unit, onBackdrop: (String?) -> Unit, onOpen: (TmdbTitle) -> Unit, onOpenGuide: () -> Unit) {
    var movies by remember { mutableStateOf<List<TmdbTitle>>(emptyList()) }
    var shows by remember { mutableStateOf<List<TmdbTitle>>(emptyList()) }
    var focused by remember { mutableStateOf<Hero?>(null) }
    var more by remember { mutableStateOf<List<Pair<String, List<TmdbTitle>>>>(emptyList()) }

    LaunchedEffect(Unit) {
        try { movies = model.tmdb.trending("movie") } catch (_: Exception) {}
        try { shows = model.tmdb.trending("tv") } catch (_: Exception) {}
        val extra = listOf(
            "Popular movies" to ("movie/popular" to false), "Top rated movies" to ("movie/top_rated" to false),
            "Top rated shows" to ("tv/top_rated" to true), "On TV tonight" to ("tv/airing_today" to true),
            "Now playing" to ("movie/now_playing" to false), "Coming soon" to ("movie/upcoming" to false),
        )
        for ((name, spec) in extra) {
            try { more = more + (name to model.tmdb.list(spec.first, spec.second)) } catch (_: Exception) {}
        }
    }
    LaunchedEffect(Unit) {
        model.refreshTonight()
        model.refreshNews()
    }
    val spoilerFree = model.setting("spoilerFree", "off") == "on"
    LaunchedEffect(model.recent.size) {
        model.recent.take(8).forEach { model.loadGuide(it) }
    }

    val hero: Hero? = focused
        ?: model.recent.firstOrNull()?.let { Hero.OfChannel(it) }
        ?: movies.firstOrNull()?.let { Hero.OfTitle(it) }

    val backdrop = (hero as? Hero.OfTitle)?.title?.backdrop
    LaunchedEffect(backdrop) { onBackdrop(backdrop) }
    DisposableEffect(Unit) { onDispose { onBackdrop(null) } }

    Column(Modifier.fillMaxSize()) {
        HeroArea(hero, model, onPlay, onOpenGuide)
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(top = 6.dp, bottom = 60.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (model.recent.isNotEmpty()) {
                shelf("Recently watched") {
                    items(model.recent, key = { it.id }) { channel ->
                        FocusCard(
                            onClick = { onPlay(channel) },
                            onFocus = { focused = Hero.OfChannel(channel) },
                            onLongClick = { model.toggleFavorite(channel) },
                            modifier = Modifier.width(150.dp).height(108.dp),
                        ) { ChannelTile(channel, model.guide[channel.id]) }
                    }
                }
            }
            if (model.tonight.isNotEmpty()) {
                shelf("Live & tonight") {
                    items(model.tonight, key = { it.id }) { game ->
                        FocusCard(onClick = {}, modifier = Modifier.width(230.dp)) { GameCard(game, spoilerFree, Modifier.fillMaxWidth()) }
                    }
                }
            }
            if (model.news.isNotEmpty()) {
                shelf("News briefing") {
                    items(model.news.take(10)) { story ->
                        FocusCard(onClick = {}, modifier = Modifier.width(190.dp).height(150.dp)) { StoryCard(story, Modifier.fillMaxSize()) }
                    }
                }
            }
            titleShelf("Trending movies", movies, onOpen) { focused = Hero.OfTitle(it) }
            titleShelf("Trending shows", shows, onOpen) { focused = Hero.OfTitle(it) }
            more.forEach { (name, list) -> titleShelf(name, list, onOpen) { focused = Hero.OfTitle(it) } }
            if (model.recent.isEmpty() && movies.isEmpty()) {
                item {
                    Text(
                        "Open Live TV, pick a channel, and it shows up here.",
                        color = Kairo.secondary, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 40.dp),
                    )
                }
            }
        }
    }
}

private fun LazyListScope.shelf(title: String, content: LazyListScope.() -> Unit) {
    item {
        Column {
            Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 40.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 40.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) { content() }
        }
    }
}

private fun LazyListScope.titleShelf(title: String, titles: List<TmdbTitle>, onOpen: (TmdbTitle) -> Unit, onFocus: (TmdbTitle) -> Unit) {
    if (titles.isEmpty()) return
    shelf(title) {
        items(titles, key = { it.id }) { item ->
            FocusCard(
                onClick = { onOpen(item) },
                onFocus = { onFocus(item) },
                modifier = Modifier.width(100.dp).height(150.dp),
            ) {
                Box(Modifier.fillMaxSize().background(Kairo.card))
                AsyncImage(
                    model = item.poster, contentDescription = item.name,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                )
                if (item.rating > 0) {
                    Text(
                        String.format("%.1f", item.rating),
                        color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                            .clip(RoundedCornerShape(4.dp)).background(Kairo.accentDeep).padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

/** A channel: its logo, its name, what is on now, and how far through it is. */
@Composable
fun ChannelTile(channel: Channel, nowNext: NowNext?) {
    Column(
        Modifier.fillMaxSize().background(Kairo.card).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.Center) {
            if (channel.logo != null) {
                AsyncImage(model = channel.logo, contentDescription = channel.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            } else {
                Text(channel.name.take(2).uppercase(), color = Kairo.secondary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(channel.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val now = nowNext?.now
        Text(now?.title ?: " ", color = Kairo.secondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(nowNext?.next?.let { "Next: " + it.title } ?: " ", color = Kairo.secondary.copy(alpha = 0.8f), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.weight(1f))
        if (now != null) ProgressLine(now.progress(System.currentTimeMillis() / 1000))
    }
}

@Composable
private fun HeroArea(hero: Hero?, model: AppModel, onPlay: (Channel) -> Unit, onOpenGuide: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(206.dp).padding(horizontal = 40.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(Modifier.width(560.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val timeFormat = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }
            when (hero) {
                is Hero.OfChannel -> {
                    val now = model.guide[hero.channel.id]?.now
                    Label("ON NOW")
                    HeroTitle(now?.title ?: hero.channel.name)
                    Text(
                        hero.channel.name + (now?.let { "   " + timeFormat.format(Date(it.start * 1000)) + " – " + timeFormat.format(Date(it.end * 1000)) } ?: ""),
                        color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    )
                    if (now != null) ProgressLine(now.progress(System.currentTimeMillis() / 1000), Modifier.width(260.dp))
                    HeroBody(now?.detail ?: "")
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionButton("Watch", primary = true) { onPlay(hero.channel) }
                        ActionButton("Open guide", primary = false) { onOpenGuide() }
                    }
                }
                is Hero.OfTitle -> {
                    Label("TRENDING")
                    HeroTitle(hero.title.name)
                    Text(
                        listOfNotNull(if (hero.title.isShow) "TV Show" else "Movie", hero.title.year,
                            hero.title.rating.takeIf { it > 0 }?.let { String.format("%.1f", it) }).joinToString("  ·  "),
                        color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    )
                    HeroBody(hero.title.overview)
                }
                null -> {
                    Label("WELCOME")
                    HeroTitle("CasaPlay")
                    HeroBody("Your live channels, movies and shows in one place.")
                }
            }
        }
    }
}

@Composable
private fun Label(text: String) =
    Text(text, color = Kairo.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)

@Composable
private fun HeroTitle(text: String) =
    Text(text, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)

@Composable
private fun HeroBody(text: String) {
    if (text.isNotBlank()) {
        Text(text, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}
