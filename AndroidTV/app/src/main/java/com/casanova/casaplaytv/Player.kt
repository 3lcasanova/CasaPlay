// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// Plays a live channel. It identifies itself as VLC, follows https-to-http redirects (providers often send
// the stream to another address) and tries the .ts stream if the .m3u8 one fails.

package com.casanova.casaplaytv

import android.content.Context
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

@OptIn(UnstableApi::class)
private fun buildPlayer(context: Context, url: String, muted: Boolean): ExoPlayer {
    val http = DefaultHttpDataSource.Factory()
        .setUserAgent(PLAYER_AGENT)
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(15_000)
        .setReadTimeoutMs(20_000)
    val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(3_000, 15_000, 1_000, 2_000)
        .build()
    return ExoPlayer.Builder(context)
        .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, http)))
        .setLoadControl(loadControl)
        .build()
        .apply {
            setMediaItem(MediaItem.fromUri(url))
            volume = if (muted) 0f else 1f
            playWhenReady = true
            prepare()
        }
}

@OptIn(UnstableApi::class)
@Composable
fun LivePlayer(
    channel: Channel,
    xtream: XtreamClient,
    muted: Boolean,
    fill: Boolean,
    modifier: Modifier = Modifier,
    onError: (String) -> Unit = {},
    onPlaying: () -> Unit = {},
) {
    val context = LocalContext.current
    val player = remember(channel.id) { buildPlayer(context, xtream.liveUrl(channel.id), muted) }
    var triedTs by remember(channel.id) { mutableStateOf(false) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (!triedTs) {
                    triedTs = true
                    player.setMediaItem(MediaItem.fromUri(xtream.liveUrl(channel.id, "ts")))
                    player.prepare()
                    player.play()
                } else {
                    onError(error.message ?: "The stream could not be opened.")
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) onPlaying()
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { PlayerView(it).apply {
            useController = false
            this.player = player
            resizeMode = if (fill) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
        } },
        update = { it.player = player },
    )
}

/** Plays a movie or episode link, with the usual transport controls (centre button shows them). */
@OptIn(UnstableApi::class)
@Composable
fun VodPlayer(stream: StreamOption, modifier: Modifier = Modifier, onError: (String) -> Unit = {}) {
    val context = LocalContext.current
    val player = remember(stream.url) {
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(PLAYER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(stream.headers)
            .setConnectTimeoutMs(20_000)
            .setReadTimeoutMs(30_000)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, http)))
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(stream.url))
                playWhenReady = true
                prepare()
            }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                onError(error.message ?: "The stream could not be opened.")
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    AndroidView(
        modifier = modifier,
        factory = { PlayerView(it).apply {
            useController = true
            controllerShowTimeoutMs = 4_000
            this.player = player
            isFocusable = true
            requestFocus()
        } },
        update = { it.player = player },
    )
}
