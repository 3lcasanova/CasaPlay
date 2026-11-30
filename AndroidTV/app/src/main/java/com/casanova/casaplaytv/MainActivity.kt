// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα

package com.casanova.casaplaytv

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            val model = remember { AppModel(applicationContext) }
            CasaApp(model)
        }
    }
}

private enum class Section(val title: String) {
    Home("Home"), LiveTv("TV & IPTV"), Movies("Movies"), Series("Series"), News("News"),
    Sports("Sports"), Extensions("Extensions"), Servers("Servers"), Profile("Profile")
}

@Composable
private fun CasaApp(model: AppModel) {
    var section by remember { mutableStateOf(Section.Home) }
    var playing by remember { mutableStateOf<Channel?>(null) }
    var backdrop by remember { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf<TmdbTitle?>(null) }
    var stream by remember { mutableStateOf<StreamOption?>(null) }

    BackHandler(enabled = playing == null && stream == null && detail != null) { detail = null }
    BackHandler(enabled = stream != null) { stream = null }
    BackHandler(enabled = playing != null) { playing = null }
    BackHandler(enabled = playing == null && stream == null && detail == null && section != Section.Home) { section = Section.Home }

    val play: (Channel) -> Unit = { channel ->
        model.record(channel)
        playing = channel
    }

    val pictureSection = section == Section.Home || section == Section.Movies || section == Section.Series
    KairoBackground(detail?.backdrop ?: if (pictureSection && playing == null) backdrop else null) {
        val channel = playing
        val chosen = stream
        val opened = detail
        if (channel != null) {
            PlayerScreen(channel, model)
        } else if (chosen != null) {
            VodScreen(chosen)
        } else if (opened != null) {
            DetailScreen(model, opened, onPlay = { stream = it })
        } else {
            Column(Modifier.fillMaxSize()) {
                TopBar(section) { section = it }
                LaunchedEffect(model.xtream) { model.refreshAccount() }
                model.account?.let { account ->
                    if (!account.active) {
                        val ended = account.expires?.let {
                            " on " + java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(it * 1000))
                        } ?: ""
                        Notice("Your IPTV subscription is ${account.status.lowercase()}$ended. Renew it with your provider; channels and movies won't play until then.")
                    }
                }
                when (section) {
                    Section.Home -> HomeScreen(model, onPlay = play, onBackdrop = { backdrop = it }, onOpen = { detail = it }, onOpenGuide = { section = Section.LiveTv })
                    Section.LiveTv -> LiveTvScreen(model, onPlay = play)
                    Section.Movies -> BrowseScreen(model, isShow = false, onBackdrop = { backdrop = it }, onOpen = { detail = it })
                    Section.Series -> BrowseScreen(model, isShow = true, onBackdrop = { backdrop = it }, onOpen = { detail = it })
                    Section.News -> NewsScreen(model)
                    Section.Sports -> SportsScreen(model)
                    Section.Extensions -> ExtensionsScreen(model)
                    Section.Servers -> ServersScreen(model)
                    Section.Profile -> ProfileScreen(model)
                }
            }
        }
    }
}

@Composable
private fun TopBar(current: Section, onSelect: (Section) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 40.dp, top = 14.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("casaplay", color = Kairo.accent, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(end = 14.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 40.dp)) {
            items(Section.values().toList()) { item ->
                Pill(item.title, selected = item == current, onClick = { onSelect(item) })
            }
        }
    }
}

@Composable
private fun PlayerScreen(channel: Channel, model: AppModel) {
    var error by remember { mutableStateOf<String?>(null) }
    var showTitle by remember { mutableStateOf(true) }
    LaunchedEffect(channel.id) {
        delay(4000)
        showTitle = false
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        LivePlayer(
            channel = channel, xtream = model.xtream, muted = false, fill = false,
            modifier = Modifier.fillMaxSize(), onError = { error = it },
        )
        if (showTitle || error != null) {
            Column(
                Modifier.align(Alignment.BottomStart).padding(40.dp)
                    .clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.6f)).padding(14.dp),
            ) {
                Text(channel.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                val now = model.guide[channel.id]?.now
                if (now != null) Text(now.title, color = Kairo.secondary, fontSize = 13.sp)
                if (error != null) {
                    Text("Can't play this: $error", color = Kairo.accent, fontSize = 13.sp)
                    Text("Press Back to return.", color = Kairo.secondary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun VodScreen(stream: StreamOption) {
    var error by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        VodPlayer(stream, Modifier.fillMaxSize(), onError = { error = it })
        if (error != null) {
            Column(
                Modifier.align(Alignment.BottomStart).padding(40.dp)
                    .clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.7f)).padding(14.dp),
            ) {
                Text("Can't play this: $error", color = Kairo.accent, fontSize = 13.sp)
                Text("Press Back and try another stream.", color = Kairo.secondary, fontSize = 12.sp)
            }
        }
    }
}
