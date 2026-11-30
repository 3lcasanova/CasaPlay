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
import androidx.compose.foundation.layout.Row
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

private enum class Section(val title: String) { Home("Home"), LiveTv("Live TV") }

@Composable
private fun CasaApp(model: AppModel) {
    var section by remember { mutableStateOf(Section.Home) }
    var playing by remember { mutableStateOf<Channel?>(null) }
    var backdrop by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = playing != null) { playing = null }
    BackHandler(enabled = playing == null && section != Section.Home) { section = Section.Home }

    val play: (Channel) -> Unit = { channel ->
        model.record(channel)
        playing = channel
    }

    KairoBackground(if (section == Section.Home && playing == null) backdrop else null) {
        val channel = playing
        if (channel != null) {
            PlayerScreen(channel, model)
        } else {
            Column(Modifier.fillMaxSize()) {
                TopBar(section) { section = it }
                when (section) {
                    Section.Home -> HomeScreen(model, onPlay = play, onBackdrop = { backdrop = it })
                    Section.LiveTv -> LiveTvScreen(model, onPlay = play)
                }
            }
        }
    }
}

@Composable
private fun TopBar(current: Section, onSelect: (Section) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("casaplay", color = Kairo.accent, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(end = 12.dp))
        Section.values().forEach { item ->
            Pill(item.title, selected = item == current, onClick = { onSelect(item) })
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
