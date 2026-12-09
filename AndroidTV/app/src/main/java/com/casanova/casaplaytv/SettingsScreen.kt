// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// Settings: a short list on the left (Servers, Extensions, Profile) and the chosen page on the right.

package com.casanova.casaplaytv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class SettingsPage(val title: String) { Servers("Servers"), Extensions("Extensions"), Profile("Profile") }

@Composable
fun SettingsScreen(model: AppModel) {
    var page by remember { mutableStateOf(SettingsPage.Servers) }
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(240.dp).padding(start = 40.dp, end = 10.dp)) {
            ScreenTitle("Settings")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsPage.values().forEach { item ->
                    FocusCard(onClick = { page = item }, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            Modifier.fillMaxWidth()
                                .background(if (item == page) Kairo.accentDeep else Kairo.pill)
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Text(item.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxSize()) {
            when (page) {
                SettingsPage.Servers -> ServersScreen(model)
                SettingsPage.Extensions -> ExtensionsScreen(model)
                SettingsPage.Profile -> ProfileScreen(model)
            }
        }
    }
}
