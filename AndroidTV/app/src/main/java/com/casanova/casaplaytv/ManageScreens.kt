// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// Extensions (add-on links), Servers (the IPTV login) and Profile.

package com.casanova.casaplaytv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URI
import java.text.DateFormat
import java.util.Date

// MARK: Servers

@Composable
fun ServersScreen(model: AppModel) {
    var server by remember { mutableStateOf(model.loginServer) }
    var user by remember { mutableStateOf(model.loginUser) }
    var pass by remember { mutableStateOf(model.loginPass) }
    var status by remember { mutableStateOf("Checking…") }
    var ok by remember { mutableStateOf<Boolean?>(null) }
    var check by remember { mutableIntStateOf(0) }

    LaunchedEffect(check) {
        status = "Checking…"
        ok = null
        if (!model.xtream.isConfigured) {
            status = "No IPTV login yet. Fill in the three lines below."
            ok = false
            return@LaunchedEffect
        }
        try {
            val account = model.xtream.account()
            val ends = account.expires?.let { " · ends " + DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it * 1000)) } ?: ""
            val streams = account.maxConnections?.let { " · ${account.activeConnections ?: 0} of $it streams in use" } ?: ""
            status = (if (account.active) "Connected" else "Login works but is ${account.status}") + ends + streams
            ok = account.active
        } catch (e: Exception) {
            status = "Not connected: ${e.message ?: "no answer"}"
            ok = false
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 40.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ScreenTitle("Servers", "Your IPTV (Xtream Codes) login")
        Column(Modifier.fillMaxWidth().background(Kairo.card).padding(12.dp)) {
            Text("IPTV", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(model.xtream.base.removePrefix("https://").removePrefix("http://"), color = Kairo.secondary, fontSize = 12.sp)
            Text(status, color = if (ok == true) Kairo.accent else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        TextBox("Server address", server, { server = it })
        TextBox("Username", user, { user = it })
        TextBox("Password", pass, { pass = it }, password = true)
        Row(Modifier.padding(top = 4.dp)) {
            ActionButton("Save and check", primary = true) {
                model.saveLogin(server.trim(), user.trim(), pass.trim())
                check++
            }
        }
    }
}

// MARK: Extensions

private data class AddonInfo(val name: String?, val version: String?, val description: String?, val catalogs: Int, val error: String?)

private fun manifestUrl(link: String): String {
    var url = link.trim().replace("stremio://", "https://")
    if (!url.contains("://")) url = "https://$url"
    if (!url.substringBefore("?").endsWith("manifest.json")) url = url.trimEnd('/') + "/manifest.json"
    return url
}

private suspend fun loadAddon(link: String): AddonInfo = withContext(Dispatchers.IO) {
    try {
        val json = JSONObject(fetch(manifestUrl(link)))
        AddonInfo(
            name = json.optString("name").takeIf { it.isNotBlank() },
            version = json.optString("version").takeIf { it.isNotBlank() },
            description = json.optString("description").takeIf { it.isNotBlank() },
            catalogs = json.optJSONArray("catalogs")?.length() ?: 0,
            error = null,
        )
    } catch (e: Exception) {
        AddonInfo(null, null, null, 0, e.message ?: "no answer")
    }
}

/** Only the host is shown: add-on links often carry a personal token. */
private fun hostOf(link: String): String = try {
    URI(manifestUrl(link)).host ?: "add-on"
} catch (_: Exception) {
    "add-on"
}

@Composable
fun ExtensionsScreen(model: AppModel) {
    var links by remember { mutableStateOf(model.addonLinks()) }
    var infos by remember { mutableStateOf<Map<String, AddonInfo>>(emptyMap()) }
    var newLink by remember { mutableStateOf("") }

    LaunchedEffect(links) {
        links.forEach { link -> if (link !in infos) infos = infos + (link to loadAddon(link)) }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 40.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ScreenTitle("Extensions", "Add-ons that bring catalogs and streams")
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (links.isEmpty()) item { Text("No add-ons yet. Paste an add-on link below.", color = Kairo.secondary, fontSize = 14.sp) }
            items(links, key = { it }) { link ->
                val info = infos[link]
                Row(Modifier.fillMaxWidth().background(Kairo.card).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(info?.name ?: hostOf(link), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            when {
                                info == null -> "Checking…"
                                info.error != null -> "Not answering: ${info.error}"
                                else -> listOfNotNull(info.version?.let { "v$it" }, "${info.catalogs} catalogs", hostOf(link)).joinToString(" · ")
                            },
                            color = Kairo.secondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        info?.description?.let { Text(it, color = Kairo.secondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    }
                    ActionButton("Remove", primary = false) {
                        links = links - link
                        model.saveAddonLinks(links)
                    }
                }
            }
        }
        TextBox("Add-on link", newLink, { newLink = it })
        Row(Modifier.padding(bottom = 16.dp)) {
            ActionButton("Install", primary = true) {
                val link = newLink.trim()
                if (link.isNotEmpty() && link !in links) {
                    links = links + link
                    model.saveAddonLinks(links)
                }
                newLink = ""
            }
        }
    }
}

// MARK: Profile

@Composable
fun ProfileScreen(model: AppModel) {
    var name by remember { mutableStateOf(model.profileName) }
    var size by remember { mutableStateOf(model.setting("subSize", "Large")) }
    var color by remember { mutableStateOf(model.setting("subColor", "White")) }
    var background by remember { mutableStateOf(model.setting("subBackground", "Soft shadow")) }
    var position by remember { mutableStateOf(model.setting("subPosition", "Bottom")) }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 40.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item { ScreenTitle("Profile", "CasaPlay ${BuildConfig.VERSION_NAME} · Designed by 𝐂𝓪sΔηⓞשα") }
        item {
            TextBox("Name", name, { name = it; model.saveProfileName(it) })
            Text("Subtitles & playback", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
        }
        item { OptionRow("Size", listOf("Small", "Medium", "Large", "Extra Large"), size) { size = it; model.saveSetting("subSize", it) } }
        item { OptionRow("Text colour", listOf("White", "Yellow", "Cyan"), color) { color = it; model.saveSetting("subColor", it) } }
        item { OptionRow("Background", listOf("None", "Soft shadow", "Box"), background) { background = it; model.saveSetting("subBackground", it) } }
        item { OptionRow("Position", listOf("Bottom", "Top"), position) { position = it; model.saveSetting("subPosition", it) } }
        item { Text("These apply to movies and shows once streams from add-ons play on this app.", color = Kairo.secondary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 60.dp)) }
    }
}
