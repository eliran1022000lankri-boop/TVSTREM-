package com.tvstrem.tv.epg

data class EpgProgram(
    val channelId: String,
    val title: String,
    val description: String?,
    val startUtcMillis: Long,
    val stopUtcMillis: Long
)
data class EpgChannel(val id: String, val name: String)
