package com.tvstrem.tv.epg

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object XmlTvParser {
    fun parse(input: InputStream): Pair<List<EpgChannel>, List<EpgProgram>> {
        val p = Xml.newPullParser()
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        p.setInput(input, "UTF-8")
        val channels = mutableListOf<EpgChannel>()
        val programs = mutableListOf<EpgProgram>()
        var id: String? = null; var name: String? = null
        var channel: String? = null; var start: Long? = null; var stop: Long? = null
        var title: String? = null; var desc: String? = null; var tag = ""
        var event = p.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (p.name) {
                    "channel" -> { id = p.getAttributeValue(null, "id"); name = null }
                    "programme" -> {
                        channel = p.getAttributeValue(null, "channel")
                        start = date(p.getAttributeValue(null, "start")); stop = date(p.getAttributeValue(null, "stop"))
                        title = null; desc = null
                    }
                    "display-name", "title", "desc" -> tag = p.name
                }
                XmlPullParser.TEXT -> {
                    val s = p.text?.trim().orEmpty()
                    when (tag) { "display-name" -> if (s.isNotEmpty()) name = s; "title" -> if (s.isNotEmpty()) title = s; "desc" -> if (s.isNotEmpty()) desc = s }
                }
                XmlPullParser.END_TAG -> when (p.name) {
                    "display-name", "title", "desc" -> tag = ""
                    "channel" -> if (!id.isNullOrBlank()) channels.add(EpgChannel(id!!, name ?: id!!))
                    "programme" -> if (!channel.isNullOrBlank() && start != null && stop != null && !title.isNullOrBlank())
                        programs.add(EpgProgram(channel!!, title!!, desc, start!!, stop!!))
                }
            }
            event = p.next()
        }
        return channels to programs.sortedBy { it.startUtcMillis }
    }

    private fun date(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        for (pattern in listOf("yyyyMMddHHmmss Z", "yyyyMMddHHmmss")) try {
            val f = SimpleDateFormat(pattern, Locale.US)
            f.timeZone = if (pattern.endsWith("Z")) TimeZone.getTimeZone("UTC") else TimeZone.getDefault()
            return f.parse(value.trim())?.time
        } catch (_: Exception) { }
        return null
    }
}
