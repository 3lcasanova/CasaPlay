// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// Data for the Android TV app: the IPTV (Xtream Codes) login, TMDB titles and the channels watched most recently.

package com.casanova.casaplaytv

import android.content.Context
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class Channel(val id: String, val name: String, val logo: String?)

data class Category(val id: String, val name: String)

data class AccountInfo(
    val active: Boolean,
    val status: String,
    val expires: Long?,
    val maxConnections: Int?,
    val activeConnections: Int?,
)

data class Program(val title: String, val start: Long, val end: Long, val detail: String) {
    fun progress(nowSeconds: Long): Float =
        if (end <= start) 0f else ((nowSeconds - start).toFloat() / (end - start)).coerceIn(0f, 1f)
}

data class NowNext(val now: Program?, val next: Program?)

data class TmdbTitle(
    val id: Int,
    val name: String,
    val overview: String,
    val poster: String?,
    val backdrop: String?,
    val isShow: Boolean,
    val rating: Double,
    val year: String?,
)

private val http: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(45, TimeUnit.SECONDS)
    .build()

/** The player name many IPTV providers expect; Apple-style or default names are often refused. */
const val PLAYER_AGENT = "VLC/3.0.20 LibVLC/3.0.20"

internal fun fetch(url: String, headers: Map<String, String> = emptyMap()): String {
    val request = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0 (Linux; Android 14) CasaPlay/0.1").apply {
        headers.forEach { (k, v) -> header(k, v) }
    }.build()
    http.newCall(request).execute().use { response ->
        if (!response.isSuccessful) throw IOException("Server answered ${response.code}")
        return response.body?.string() ?: throw IOException("Empty answer")
    }
}

private fun JSONObject.text(key: String): String? =
    if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotBlank() } else null

class XtreamClient(server: String, private val user: String, private val pass: String) {
    val base: String = server.trim().let { if (it.contains("://")) it else "https://$it" }.trimEnd('/')
    val isConfigured: Boolean = server.isNotBlank() && user.isNotBlank() && pass.isNotBlank()

    private val cache = HashMap<String, Pair<Long, String>>()

    private suspend fun api(action: String?, extra: Map<String, String> = emptyMap(), cacheSeconds: Int = 0): String =
        withContext(Dispatchers.IO) {
            val key = "$action|${extra.entries.sortedBy { it.key }}"
            synchronized(cache) {
                cache[key]?.let { (at, body) -> if (System.currentTimeMillis() - at < cacheSeconds * 1000L) return@withContext body }
            }
            val url = "$base/player_api.php".toHttpUrl().newBuilder()
                .addQueryParameter("username", user)
                .addQueryParameter("password", pass)
                .apply {
                    if (action != null) addQueryParameter("action", action)
                    extra.forEach { (k, v) -> addQueryParameter(k, v) }
                }
                .build()
            val body = fetch(url.toString(), mapOf("User-Agent" to PLAYER_AGENT))
            if (cacheSeconds > 0) synchronized(cache) { cache[key] = System.currentTimeMillis() to body }
            body
        }

    /** Whether the login works, when it ends and how many streams it allows at once. */
    suspend fun account(): AccountInfo {
        val root = JSONObject(api(null))
        val info = root.optJSONObject("user_info") ?: throw IOException("The server did not answer like an IPTV server.")
        val expires = info.text("exp_date")?.toLongOrNull()
        return AccountInfo(
            active = info.text("auth") == "1" && info.text("status").equals("Active", ignoreCase = true),
            status = info.text("status") ?: "Unknown",
            expires = expires,
            maxConnections = info.text("max_connections")?.toIntOrNull(),
            activeConnections = info.text("active_cons")?.toIntOrNull(),
        )
    }

    suspend fun categories(): List<Category> {
        val array = JSONArray(api("get_live_categories", cacheSeconds = 600))
        return (0 until array.length()).mapNotNull { index ->
            val item = array.getJSONObject(index)
            val id = item.text("category_id") ?: return@mapNotNull null
            val name = item.text("category_name") ?: return@mapNotNull null
            Category(id, name)
        }
    }

    suspend fun channels(categoryId: String): List<Channel> {
        val array = JSONArray(api("get_live_streams", mapOf("category_id" to categoryId), cacheSeconds = 600))
        return (0 until array.length()).mapNotNull { index ->
            val item = array.getJSONObject(index)
            val id = item.text("stream_id") ?: return@mapNotNull null
            val name = item.text("name") ?: return@mapNotNull null
            Channel(id, name, item.text("stream_icon"))
        }
    }

    suspend fun nowNext(streamId: String): NowNext {
        val root = JSONObject(api("get_short_epg", mapOf("stream_id" to streamId, "limit" to "3")))
        val array = root.optJSONArray("epg_listings") ?: return NowNext(null, null)
        val programs = (0 until array.length()).mapNotNull { index ->
            val item = array.getJSONObject(index)
            val start = item.text("start_timestamp")?.toLongOrNull() ?: return@mapNotNull null
            val end = item.text("stop_timestamp")?.toLongOrNull() ?: return@mapNotNull null
            Program(decode(item.text("title")), start, end, decode(item.text("description")))
        }.sortedBy { it.start }
        val now = System.currentTimeMillis() / 1000
        val current = programs.firstOrNull { it.start <= now && now < it.end }
        val upcoming = programs.firstOrNull { it.start >= (current?.end ?: now) }
        return NowNext(current, upcoming)
    }

    private fun decode(value: String?): String =
        if (value == null) "" else try {
            String(Base64.decode(value, Base64.DEFAULT), Charsets.UTF_8)
        } catch (_: IllegalArgumentException) {
            value
        }

    private fun escape(value: String) = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    fun liveUrl(id: String, extension: String = "m3u8") = "$base/live/${escape(user)}/${escape(pass)}/$id.$extension"
}

class TmdbClient(private val key: String) {
    val isConfigured: Boolean = key.isNotBlank()

    suspend fun trending(type: String): List<TmdbTitle> = list("trending/$type/week", type == "tv")

    /** Any TMDB answer as JSON, such as "tv/123" or "movie/55/external_ids". */
    suspend fun json(path: String, extra: Map<String, String> = emptyMap()): JSONObject = withContext(Dispatchers.IO) {
        val bearer = key.length > 40
        val url = "https://api.themoviedb.org/3/$path".toHttpUrl().newBuilder()
            .apply {
                if (!bearer) addQueryParameter("api_key", key)
                extra.forEach { (k, v) -> addQueryParameter(k, v) }
            }
            .build().toString()
        JSONObject(fetch(url, if (bearer) mapOf("Authorization" to "Bearer $key") else emptyMap()))
    }

    /** The IMDb id add-ons are asked by. */
    suspend fun imdbId(id: Int, isShow: Boolean): String? =
        json("${if (isShow) "tv" else "movie"}/$id/external_ids").text("imdb_id")

    /** One TMDB list, such as "movie/popular" or "discover/tv". */
    suspend fun list(path: String, isShow: Boolean, extra: Map<String, String> = emptyMap()): List<TmdbTitle> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext emptyList()
            // A long key is the "read access token" and goes in a header; a short one is the classic API key.
            val bearer = key.length > 40
            val url = "https://api.themoviedb.org/3/$path".toHttpUrl().newBuilder()
                .apply {
                    if (!bearer) addQueryParameter("api_key", key)
                    extra.forEach { (k, v) -> addQueryParameter(k, v) }
                }
                .build().toString()
            val body = fetch(url, if (bearer) mapOf("Authorization" to "Bearer $key") else emptyMap())
            val results = JSONObject(body).optJSONArray("results") ?: return@withContext emptyList()
            (0 until results.length()).mapNotNull { index ->
                val item = results.getJSONObject(index)
                val id = item.optInt("id", -1).takeIf { it > 0 } ?: return@mapNotNull null
                val name = item.text("title") ?: item.text("name") ?: return@mapNotNull null
                TmdbTitle(
                    id = id,
                    name = name,
                    overview = item.text("overview") ?: "",
                    poster = item.text("poster_path")?.let { "https://image.tmdb.org/t/p/w342$it" },
                    backdrop = item.text("backdrop_path")?.let { "https://image.tmdb.org/t/p/w1280$it" },
                    isShow = isShow,
                    rating = item.optDouble("vote_average", 0.0),
                    year = (item.text("release_date") ?: item.text("first_air_date"))?.take(4),
                )
            }
        }
}

/** Everything the screens share. */
class AppModel(context: Context) {
    private val prefs = context.getSharedPreferences("casaplay", Context.MODE_PRIVATE)

    /** The IPTV login typed on the Servers screen wins over the one built into the app. */
    var xtream by mutableStateOf(
        XtreamClient(
            prefs.getString("xtream.server", null) ?: BuildConfig.XTREAM_SERVER,
            prefs.getString("xtream.user", null) ?: BuildConfig.XTREAM_USERNAME,
            prefs.getString("xtream.pass", null) ?: BuildConfig.XTREAM_PASSWORD,
        )
    )
        private set
    val tmdb = TmdbClient(BuildConfig.TMDB_API_KEY)

    val loginServer: String get() = prefs.getString("xtream.server", null) ?: BuildConfig.XTREAM_SERVER
    val loginUser: String get() = prefs.getString("xtream.user", null) ?: BuildConfig.XTREAM_USERNAME
    val loginPass: String get() = prefs.getString("xtream.pass", null) ?: BuildConfig.XTREAM_PASSWORD

    fun saveLogin(server: String, user: String, pass: String) {
        prefs.edit().putString("xtream.server", server).putString("xtream.user", user).putString("xtream.pass", pass).apply()
        xtream = XtreamClient(server, user, pass)
        guide.clear()
        synchronized(asked) { asked.clear() }
    }

    /** What the IPTV provider says about the login, so every screen can warn when it has ended. */
    var account by mutableStateOf<AccountInfo?>(null)
        private set

    suspend fun refreshAccount() {
        account = if (xtream.isConfigured) try { xtream.account() } catch (_: Exception) { null } else null
    }

    var tonight by mutableStateOf<List<Game>>(emptyList())
        private set
    var news by mutableStateOf<List<NewsStory>>(emptyList())
        private set

    suspend fun refreshTonight() {
        try { tonight = Sports.tonight() } catch (_: Exception) {}
    }

    suspend fun refreshNews() {
        try {
            val stories = NewsFeeds.load()
            if (stories.isNotEmpty()) news = stories
        } catch (_: Exception) {}
    }

    var profileName by mutableStateOf(prefs.getString("profile", "El Casanova") ?: "El Casanova")
        private set

    fun saveProfileName(name: String) {
        profileName = name
        prefs.edit().putString("profile", name).apply()
    }

    /** Small saved choices such as the subtitle size. */
    fun setting(key: String, default: String): String = prefs.getString("setting.$key", default) ?: default
    fun saveSetting(key: String, value: String) { prefs.edit().putString("setting.$key", value).apply() }

    /** The saved add-on links. The first time, your own links from the keys file and the starter add-ons are added. */
    fun addonLinks(): List<String> {
        // Comet's saved setup is obsolete (it asks to be reconfigured), so it is left out.
        fun usable(link: String) = "comet.elfhosted.com" !in link
        val saved = (prefs.getString("addons", "") ?: "").split(Regex("\\s+")).filter { it.isNotBlank() && usable(it) }
        if (prefs.getInt("addonsSeed", 0) < 3) {
            val own = BuildConfig.PERSONAL_ADDON_URL.split(Regex("\\s+")).filter { it.isNotBlank() && usable(it) }
            val merged = (saved + own + STARTER_ADDONS).distinct()
            saveAddonLinks(merged)
            prefs.edit().putInt("addonsSeed", 3).apply()
            return merged
        }
        return saved
    }
    fun saveAddonLinks(links: List<String>) { prefs.edit().putString("addons", links.joinToString(" ")).apply() }
    val recent = mutableStateListOf<Channel>().also { it.addAll(loadRecent()) }
    val guide = mutableStateMapOf<String, NowNext>()

    private val asked = HashMap<String, Long>()
    private val gate = Semaphore(4)

    private fun loadRecent(): List<Channel> = try {
        val array = JSONArray(prefs.getString("recent", "[]"))
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            Channel(item.getString("id"), item.getString("name"), item.text("logo"))
        }
    } catch (_: Exception) {
        emptyList()
    }

    val favorites = mutableStateListOf<Channel>().also { list ->
        try {
            val array = JSONArray(prefs.getString("favorites", "[]"))
            (0 until array.length()).forEach { index ->
                val item = array.getJSONObject(index)
                list.add(Channel(item.getString("id"), item.getString("name"), item.text("logo")))
            }
        } catch (_: Exception) {}
    }

    fun isFavorite(channel: Channel) = favorites.any { it.id == channel.id }

    fun toggleFavorite(channel: Channel) {
        if (isFavorite(channel)) favorites.removeAll { it.id == channel.id } else favorites.add(channel)
        val array = JSONArray()
        favorites.forEach { c -> array.put(JSONObject().put("id", c.id).put("name", c.name).put("logo", c.logo ?: JSONObject.NULL)) }
        prefs.edit().putString("favorites", array.toString()).apply()
    }

    fun record(channel: Channel) {
        recent.removeAll { it.id == channel.id }
        recent.add(0, channel)
        while (recent.size > 12) recent.removeAt(recent.lastIndex)
        val array = JSONArray()
        recent.forEach { c ->
            array.put(JSONObject().put("id", c.id).put("name", c.name).put("logo", c.logo ?: JSONObject.NULL))
        }
        prefs.edit().putString("recent", array.toString()).apply()
    }

    /** What is on a channel now and next. At most four lookups run together, and a channel is asked again after five minutes. */
    suspend fun loadGuide(channel: Channel) {
        val now = System.currentTimeMillis()
        synchronized(asked) {
            val last = asked[channel.id]
            if (last != null && now - last < 300_000) return
            asked[channel.id] = now
        }
        gate.withPermit {
            try {
                guide[channel.id] = xtream.nowNext(channel.id)
            } catch (_: Exception) {
                synchronized(asked) { asked.remove(channel.id) }
            }
        }
    }
}

private val STARTER_ADDONS = listOf(
    "https://opensubtitles-v3.strem.io/manifest.json",
    "https://anime-kitsu.strem.fun/manifest.json",
)
