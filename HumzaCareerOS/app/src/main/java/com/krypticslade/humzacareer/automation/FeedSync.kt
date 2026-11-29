package com.krypticslade.humzacareer.automation

import android.content.Context
import android.util.Xml
import com.krypticslade.humzacareer.data.CareerDatabase
import com.krypticslade.humzacareer.data.Opportunity
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL

object FeedSync {
    fun sync(context: Context, workspaceId: String = "owner"): Int {
        val workspaces = com.krypticslade.humzacareer.data.WorkspaceManager(context)
        val prefs = context.getSharedPreferences(workspaces.preferencesName(workspaceId), Context.MODE_PRIVATE)
        val feeds = prefs.getString("rss_feeds", "").orEmpty()
            .lines().map { it.trim() }.filter { it.startsWith("https://") }
        if (feeds.isEmpty()) return 0
        val db = CareerDatabase(context, workspaceId)
        var imported = 0
        feeds.forEach { feedUrl ->
            runCatching {
                val connection = (URL(feedUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 15000
                    setRequestProperty("User-Agent", "HumzaCareerOS/1.0 (personal RSS reader)")
                }
                try {
                    if (connection.responseCode !in 200..299) return@runCatching
                    val parser = Xml.newPullParser().apply {
                        setInput(connection.inputStream, "UTF-8")
                    }
                    var event = parser.eventType
                    var inItem = false
                    var currentTag = ""
                    var title = ""
                    var link = ""
                    var description = ""
                    while (event != XmlPullParser.END_DOCUMENT) {
                        when (event) {
                            XmlPullParser.START_TAG -> {
                                currentTag = parser.name.lowercase()
                                if (currentTag == "item" || currentTag == "entry") {
                                    inItem = true
                                    title = ""
                                    link = ""
                                    description = ""
                                }
                                if (inItem && currentTag == "link") {
                                    val href = parser.getAttributeValue(null, "href")
                                    if (!href.isNullOrBlank()) link = href
                                }
                            }
                            XmlPullParser.TEXT -> if (inItem) {
                                when (currentTag) {
                                    "title" -> title += parser.text
                                    "link" -> if (link.isBlank()) link += parser.text
                                    "description", "summary", "content" -> description += parser.text
                                }
                            }
                            XmlPullParser.END_TAG -> {
                                val end = parser.name.lowercase()
                                if (inItem && (end == "item" || end == "entry")) {
                                    val cleanTitle = title.trim().take(240)
                                    val cleanLink = link.trim()
                                    if (cleanTitle.isNotBlank() && cleanLink.startsWith("https://") && !db.existsUrl(cleanLink)) {
                                        val id = db.insert(
                                            Opportunity(
                                                company = "RSS source — verify employer",
                                                role = cleanTitle,
                                                source = "RSS import",
                                                url = cleanLink,
                                                description = description.trim().take(5000),
                                                riskLevel = "Not verified",
                                                riskNotes = "Imported from a user-configured RSS feed. Verify the original employer and listing before applying.",
                                                matchScore = 0
                                            )
                                        )
                                        if (id > 0) imported++
                                    }
                                    inItem = false
                                }
                                currentTag = ""
                            }
                        }
                        event = parser.next()
                    }
                } finally {
                    connection.disconnect()
                }
            }
        }
        return imported
    }
}
