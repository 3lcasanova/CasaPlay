// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// Streams for movies and episodes from your add-ons (Stremio protocol): each add-on is asked for
// /stream/<type>/<imdb id>.json, and the answers that are direct links are listed.

package com.casanova.casaplaytv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URI

data class StreamOption(val addon: String, val title: String, val url: String, val headers: Map<String, String>)

/** The add-on's manifest address from whatever was pasted: scheme optional, "stremio://" accepted. */
fun manifestUrl(link: String): String {
    var url = link.trim().replace("stremio://", "https://")
    if (!url.contains("://")) url = "https://$url"
    if (!url.substringBefore("?").endsWith("manifest.json")) url = url.trimEnd('/') + "/manifest.json"
    return url
}

private fun label(link: String): String {
    val host = try { URI(manifestUrl(link)).host ?: "" } catch (_: Exception) { "" }
    return when {
        "mediafusion" in host -> "MediaFusion"
        "comet" in host -> "Comet"
        "debrid.in" in host -> "Absolute Cinema"
        "torrentio" in host -> "Torrentio"
        else -> host.removePrefix("www.")
    }
}

object Streams {
    /** [type] is "movie" or "series"; [videoId] is the IMDb id, or "tt123:1:2" for season 1 episode 2. */
    suspend fun find(links: List<String>, type: String, videoId: String): List<StreamOption> = coroutineScope {
        links.filter { "opensubtitles" !in it && "kitsu" !in it }.map { link ->
            async(Dispatchers.IO) {
                try {
                    val base = manifestUrl(link).removeSuffix("/manifest.json")
                    parse(fetch("$base/stream/$type/$videoId.json"), label(link))
                } catch (_: Exception) {
                    emptyList()
                }
            }
        }.awaitAll().flatten()
    }

    private fun parse(body: String, addon: String): List<StreamOption> {
        val array = JSONObject(body).optJSONArray("streams") ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val item = array.getJSONObject(index)
            val url = item.optString("url").takeIf { it.startsWith("http") } ?: return@mapNotNull null
            val text = listOf(item.optString("name"), item.optString("title"), item.optString("description"))
                .filter { it.isNotBlank() }.joinToString(" · ").replace("\n", " ")
            // Notices that add-ons send in place of streams ("reconfigure", "add to liked") are not videos.
            val noise = listOf("RE-CONFIGURE", "OBSOLETE", "Add to Liked", "[❌]", "SETUP REQUIRED", "Donate to")
            if (noise.any { text.contains(it, ignoreCase = true) } || url.substringBefore("?").endsWith(".html")) return@mapNotNull null
            val headers = HashMap<String, String>()
            item.optJSONObject("behaviorHints")?.optJSONObject("proxyHeaders")?.optJSONObject("request")?.let { request ->
                request.keys().forEach { headers[it] = request.optString(it) }
            }
            StreamOption(addon, text.ifBlank { "Stream ${index + 1}" }, url, headers)
        }
    }

    suspend fun imdbId(model: AppModel, title: TmdbTitle): String? = withContext(Dispatchers.IO) {
        try { model.tmdb.imdbId(title.id, title.isShow) } catch (_: Exception) { null }
    }
}
