// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// The CasaPlay look on Android TV: black ground, a warm gold glow in the top-left corner, gold accents,
// pill navigation and white-ringed cards. Colours live here so the whole app changes in one place.

package com.casanova.casaplaytv

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

object Kairo {
    val ground = Color(0xFF0A0805)
    val glow = Color(0xFF8C590D)
    val accent = Color(0xFFF0A040)
    val accentDeep = Color(0xFFBF7827)
    val pill = Color(0xFF2E2314)
    val card = Color(0xFF241C12)
    val secondary = Color(0xFFB3A68C)
    val onWhite = Color(0xFF0F0A05)
    val live = Color(0xFFE01C29)
    val gradient = Brush.horizontalGradient(listOf(accent, accentDeep))
}

/** Black with a gold glow top-left. With a picture, the picture fills the screen, darkened so text stays readable. */
@Composable
fun KairoBackground(backdrop: String?, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Kairo.ground)) {
        if (backdrop != null) {
            AsyncImage(
                model = backdrop,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.50f), Color.Black.copy(alpha = 0.62f), Color.Black.copy(alpha = 0.92f)))
                )
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent))
                )
            )
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.radialGradient(
                        colors = listOf(Kairo.glow.copy(alpha = 0.75f), Color.Transparent),
                        center = Offset(0f, 0f),
                        radius = 1400f,
                    )
                )
            )
        }
        content()
    }
}

/** A pill in the top bar: dark when idle, gold when it is the current screen, white when focused. */
@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .onFocusChanged { focused = it.isFocused }
            .clip(shape)
            .background(
                when {
                    focused -> Brush.horizontalGradient(listOf(Color.White, Color.White))
                    selected -> Kairo.gradient
                    else -> Brush.horizontalGradient(listOf(Kairo.pill, Kairo.pill))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Text(text, color = if (focused) Kairo.onWhite else Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** The big buttons under the hero: gold for the main one, translucent for the other, white when focused. */
@Composable
fun ActionButton(text: String, primary: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, label = "action")
    Box(
        Modifier
            .onFocusChanged { focused = it.isFocused }
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(50))
            .background(
                when {
                    focused -> Brush.horizontalGradient(listOf(Color.White, Color.White))
                    primary -> Kairo.gradient
                    else -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.18f)))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 10.dp)
    ) {
        Text(text, color = if (focused) Kairo.onWhite else Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** A card with a white ring and a lift on focus. [onFocus] runs when it gets focus, so the hero can follow it. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FocusCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocus: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, label = "card")
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .border(if (focused) 3.dp else 0.dp, Color.White, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        content = content,
    )
}

/** A thin bar showing how far through something you are. */
@Composable
fun ProgressLine(value: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.25f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(value.coerceIn(0f, 1f)).background(Color.White))
    }
}

@Composable
fun LiveBadge(modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(50)).background(Kairo.live).padding(horizontal = 8.dp, vertical = 2.dp)) {
        Text("LIVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** A line you type into. Select it with the remote to open the keyboard. */
@Composable
fun TextBox(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    password: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    androidx.compose.foundation.layout.Column(modifier) {
        Text(label, color = Kairo.secondary, fontSize = 12.sp, modifier = Modifier.padding(bottom = 3.dp))
        androidx.compose.foundation.text.BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(Kairo.accent),
            visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation()
                else androidx.compose.ui.text.input.VisualTransformation.None,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .clip(shape)
                .background(Kairo.pill)
                .border(if (focused) 2.dp else 0.dp, Kairo.accent, shape)
                .padding(horizontal = 12.dp, vertical = 9.dp),
        )
    }
}

/** A title and a row of choices, one of them selected. */
@Composable
fun OptionRow(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    androidx.compose.foundation.layout.Column(Modifier.padding(bottom = 10.dp)) {
        Text(title, color = Kairo.secondary, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            items(options) { option ->
                Pill(option, selected = option == selected, onClick = { onSelect(option) })
            }
        }
    }
}

/** A screen title with an optional second line under it. */
@Composable
fun ScreenTitle(title: String, subtitle: String? = null) {
    androidx.compose.foundation.layout.Column(Modifier.padding(bottom = 8.dp)) {
        Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        if (subtitle != null) Text(subtitle, color = Kairo.secondary, fontSize = 13.sp)
    }
}

/** A gold-edged message under the top bar, such as "your subscription has ended". */
@Composable
fun Notice(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 4.dp)
            .clip(shape).background(Kairo.card).border(1.dp, Kairo.accent, shape).padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
