// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// News from public RSS feeds, grouped so one story shows once with every outlet that covered it, and
// scores and schedules from ESPN's public scoreboards.

package com.casanova.casaplaytv

import android.text.Html
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

// MARK: News

data class NewsItem(val title: String, val source: String, val link: String, val published: Long, val summary: String, val image: String?)

data class NewsStory(val items: List<NewsItem>) {
    val headline: NewsItem get() = items.first()
    val sources: List<String> get() = items.map { it.source }.distinct()
}

object NewsFeeds {
    private val feeds = listOf(
        "BBC" to "https://feeds.bbci.co.uk/news/rss.xml",
        "NPR" to "https://feeds.npr.org/1001/rss.xml",
        "The Guardian" to "https://www.theguardian.com/world/rss",
        "Al Jazeera" to "https://www.aljazeera.com/xml/rss/all.xml",
    )

    suspend fun load(): List<NewsStory> = coroutineScope {
        val items = feeds.map { (name, url) ->
            async(Dispatchers.IO) { try { parse(fetch(url), name) } catch (_: Exception) { emptyList() } }
        }.awaitAll().flatten()
        group(items)
    }

    private fun clean(text: String): String =
        Html.fromHtml(text, Html.FROM_HTML_MODE_COMPACT).toString().replace('￼', ' ').trim()

    private fun parseDate(text: String): Long {
        for (pattern in listOf("EEE, dd MMM yyyy HH:mm:ss Z", "EEE, dd MMM yyyy HH:mm:ss zzz", "dd MMM yyyy HH:mm:ss Z")) {
            try { return SimpleDateFormat(pattern, Locale.US).parse(text.trim())!!.time / 1000 } catch (_: Exception) {}
        }
        return System.currentTimeMillis() / 1000
    }

    private fun parse(xml: String, source: String): List<NewsItem> {
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))
        val items = ArrayList<NewsItem>()
        var inItem = false
        var title = ""; var link = ""; var summary = ""; var date = 0L; var image: String? = null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                val name = parser.name
                if (name == "item") {
                    inItem = true; title = ""; link = ""; summary = ""; date = 0L; image = null
                } else if (inItem) {
                    when (name) {
                        "title" -> title = parser.nextText()
                        "link" -> link = parser.nextText()
                        "description" -> summary = parser.nextText()
                        "pubDate" -> date = parseDate(parser.nextText())
                        "media:thumbnail", "media:content", "enclosure" ->
                            if (image == null) image = parser.getAttributeValue(null, "url")
                    }
                }
            } else if (event == XmlPullParser.END_TAG && parser.name == "item" && inItem) {
                inItem = false
                if (title.isNotBlank()) items.add(NewsItem(clean(title), source, link.trim(), date, clean(summary), image))
            }
            event = parser.next()
        }
        return items
    }

    private val stop = setOf("the", "and", "for", "with", "from", "that", "this", "after", "over", "into", "about", "says", "will", "have", "what", "when", "more", "than", "their")

    private fun tokens(title: String): Set<String> =
        title.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length > 3 && it !in stop }.toSet()

    /** Items about the same event are put together: their headlines share enough words and are close in time. */
    private fun group(items: List<NewsItem>): List<NewsStory> {
        val sorted = items.filter { it.title.isNotBlank() }.sortedByDescending { it.published }
        val clusters = ArrayList<Pair<Set<String>, MutableList<NewsItem>>>()
        for (item in sorted) {
            val words = tokens(item.title)
            val match = clusters.firstOrNull { (leader, members) ->
                val union = (leader + words).size
                union > 0 && (leader intersect words).size.toDouble() / union >= 0.34 &&
                    kotlin.math.abs(members.first().published - item.published) < 48 * 3600
            }
            if (match != null) match.second.add(item) else clusters.add(words to mutableListOf(item))
        }
        return clusters.map { NewsStory(it.second) }
            .sortedWith(compareByDescending<NewsStory> { it.sources.size }.thenByDescending { it.headline.published })
            .take(40)
    }
}

// MARK: Sports

data class League(val name: String, val sport: String, val code: String)

data class Side(val name: String, val abbr: String, val logo: String?, val score: String?)

data class Game(
    val id: String, val league: String, val start: Long, val state: String, val detail: String,
    val home: Side, val away: Side, val watch: String?,
) {
    val isLive get() = state == "in"
    val isFinal get() = state == "post"
}

object Sports {
    val leagues = listOf(
        League("NFL", "football", "nfl"),
        League("NBA", "basketball", "nba"),
        League("NHL", "hockey", "nhl"),
        League("MLB", "baseball", "mlb"),
        League("Premier League", "soccer", "eng.1"),
        League("MLS", "soccer", "usa.1"),
        League("Champions League", "soccer", "uefa.champions"),
    )

    suspend fun games(league: League): List<Game> = withContext(Dispatchers.IO) {
        val body = fetch("https://site.api.espn.com/apis/site/v2/sports/${league.sport}/${league.code}/scoreboard")
        val events = JSONObject(body).optJSONArray("events") ?: return@withContext emptyList()
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        (0 until events.length()).mapNotNull { index ->
            try {
                val event = events.getJSONObject(index)
                val competition = event.getJSONArray("competitions").getJSONObject(0)
                val competitors = competition.getJSONArray("competitors")
                fun side(kind: String): Side? {
                    for (i in 0 until competitors.length()) {
                        val c = competitors.getJSONObject(i)
                        if (c.optString("homeAway") == kind) {
                            val team = c.getJSONObject("team")
                            return Side(
                                team.optString("shortDisplayName", team.optString("displayName")),
                                team.optString("abbreviation"),
                                team.optString("logo").takeIf { it.isNotBlank() },
                                c.optString("score").takeIf { it.isNotBlank() },
                            )
                        }
                    }
                    return null
                }
                val status = event.getJSONObject("status").getJSONObject("type")
                val names = ArrayList<String>()
                competition.optJSONArray("broadcasts")?.let { broadcasts ->
                    for (i in 0 until broadcasts.length()) {
                        broadcasts.getJSONObject(i).optJSONArray("names")?.let { n ->
                            for (j in 0 until n.length()) names.add(n.getString(j))
                        }
                    }
                }
                Game(
                    id = event.getString("id"),
                    league = league.name,
                    start = format.parse(event.getString("date"))!!.time / 1000,
                    state = status.optString("state"),
                    detail = status.optString("shortDetail"),
                    home = side("home") ?: return@mapNotNull null,
                    away = side("away") ?: return@mapNotNull null,
                    watch = names.distinct().takeIf { it.isNotEmpty() }?.joinToString(", "),
                )
            } catch (_: Exception) {
                null
            }
        }.sortedBy { it.start }
    }

    /** Live games and the ones starting later today, across the main leagues. */
    suspend fun tonight(): List<Game> = coroutineScope {
        val all = leagues.take(6).map { league -> async { try { games(league) } catch (_: Exception) { emptyList() } } }.awaitAll().flatten()
        val endOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59)
        }.timeInMillis / 1000
        all.filter { it.isLive || (!it.isFinal && it.start <= endOfDay) }
            .sortedWith(compareByDescending<Game> { it.isLive }.thenBy { it.start })
            .take(10)
    }
}
