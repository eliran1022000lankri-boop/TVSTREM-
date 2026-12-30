package com.tvstrem.tv

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.tvstrem.tv.epg.EpgProgram
import com.tvstrem.tv.epg.XmlTvParser
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

data class TvChannel(val id: String, val name: String, val url: String)

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private val channels = mutableListOf<TvChannel>()
    private val programs = mutableListOf<EpgProgram>()
    private var player: ExoPlayer? = null
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private lateinit var list: LinearLayout
    private lateinit var playerView: PlayerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 20, 28, 20); setBackgroundColor(0xFF07111F.toInt()) }
        root.addView(label("TVSTREM", 34f, 0xFF22D3EE.toInt()))
        root.addView(label("טלוויזיה בשידור חי  •  לוח שידורים", 18f))
        status = label("ייבא רשימת M3U וקובץ XMLTV כדי להתחיל", 14f, 0xFFB8C6D9.toInt())
        root.addView(status)
        val m3u = EditText(this).apply { hint = "כתובת M3U מורשית"; setSingleLine(true); setTextColor(-1); setHintTextColor(0xFF91A2B8.toInt()) }
        root.addView(m3u)
        root.addView(button("ייבוא ערוצים מ־M3U") { importM3u(m3u.text.toString().trim()) })
        val epg = EditText(this).apply { hint = "כתובת XMLTV ללוח שידורים"; setSingleLine(true); setTextColor(-1); setHintTextColor(0xFF91A2B8.toInt()) }
        root.addView(epg)
        root.addView(button("טעינת לוח שידורים") { importEpg(epg.text.toString().trim()) })
        playerView = PlayerView(this).apply { useController = true; visibility = View.GONE }
        root.addView(playerView, LinearLayout.LayoutParams(-1, 260))
        root.addView(label("ערוצים ולוח שידורים", 21f, 0xFF22D3EE.toInt()))
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        render()
    }

    private fun importM3u(address: String) {
        if (!address.startsWith("https://")) { status.text = "יש להזין כתובת HTTPS של רשימת M3U מורשית"; return }
        status.text = "טוען רשימת ערוצים..."
        executor.execute {
            try {
                val text = URL(address).readText()
                val parsed = parseM3u(text)
                runOnUiThread {
                    channels.clear(); channels.addAll(parsed); status.text = "נטענו ${parsed.size} ערוצים"; render()
                }
            } catch (e: Exception) { runOnUiThread { status.text = "שגיאה בטעינת M3U: ${e.message}" } }
        }
    }

    private fun parseM3u(text: String): List<TvChannel> {
        val out = mutableListOf<TvChannel>(); var name = ""; var id = ""
        text.lineSequence().forEach { line ->
            when {
                line.startsWith("#EXTINF", true) -> {
                    id = Regex("tvg-id=\"([^\"]*)\"").find(line)?.groupValues?.getOrNull(1).orEmpty()
                    name = line.substringAfterLast(",").trim().ifBlank { id }
                }
                line.trim().startsWith("https://") && name.isNotBlank() -> {
                    out.add(TvChannel(id.ifBlank { name }, name, line.trim())); name = ""; id = ""
                }
            }
        }
        return out
    }

    private fun importEpg(address: String) {
        if (!address.startsWith("https://")) { status.text = "יש להזין כתובת HTTPS של XMLTV מורשה"; return }
        status.text = "טוען לוח שידורים..."
        executor.execute {
            try {
                val connection = URL(address).openConnection() as HttpURLConnection
                connection.connectTimeout = 15000; connection.readTimeout = 30000
                val parsed = connection.inputStream.use { XmlTvParser.parse(it) }
                runOnUiThread {
                    programs.clear(); programs.addAll(parsed.second)
                    status.text = "נטענו ${parsed.first.size} ערוצים ו־${parsed.second.size} תוכניות בלוח"; render()
                }
            } catch (e: Exception) { runOnUiThread { status.text = "שגיאה בטעינת XMLTV: ${e.message}" } }
        }
    }

    private fun render() {
        list.removeAllViews()
        if (channels.isEmpty()) { list.addView(label("עדיין אין ערוצים. הזן כתובת M3U מורשית למעלה.", 16f)); return }
        val now = System.currentTimeMillis()
        channels.forEach { channel ->
            val current = programs.firstOrNull { it.channelId == channel.id && it.startUtcMillis <= now && it.stopUtcMillis > now }
            val next = programs.firstOrNull { it.channelId == channel.id && it.startUtcMillis > now }
            val time = SimpleDateFormat("HH:mm", Locale.getDefault())
            val guide = current?.let { "עכשיו: ${it.title}  (${time.format(Date(it.startUtcMillis))}–${time.format(Date(it.stopUtcMillis))})" }
                ?: "אין כרגע נתוני לוח שידורים"
            val upcoming = next?.let { "הבא: ${time.format(Date(it.startUtcMillis))}  ${it.title}" }.orEmpty()
            val item = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(14, 12, 14, 12); setBackgroundColor(0xFF132238.toInt()) }
            item.addView(label(channel.name, 18f, -1))
            item.addView(label(guide, 14f, 0xFF9FE5F2.toInt()))
            if (upcoming.isNotBlank()) item.addView(label(upcoming, 13f, 0xFFB8C6D9.toInt()))
            item.addView(button("צפה בערוץ") { play(channel) })
            list.addView(item, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
        }
    }

    private fun play(channel: TvChannel) {
        try {
            if (player == null) player = ExoPlayer.Builder(this).build()
            playerView.player = player; playerView.visibility = View.VISIBLE
            player?.setMediaItem(MediaItem.fromUri(channel.url)); player?.prepare(); player?.play()
            status.text = "מנגן: ${channel.name}"
        } catch (e: Exception) { status.text = "לא ניתן להפעיל את הערוץ: ${e.message}" }
    }

    private fun label(value: String, size: Float, color: Int = 0xFFF3F7FC.toInt()) =
        TextView(this).apply { text = value; textSize = size; setTextColor(color); gravity = Gravity.START; setPadding(4, 7, 4, 7) }
    private fun button(value: String, action: () -> Unit) = Button(this).apply { text = value; isFocusable = true; setOnClickListener { action() } }

    override fun onDestroy() { player?.release(); player = null; executor.shutdownNow(); super.onDestroy() }
}
