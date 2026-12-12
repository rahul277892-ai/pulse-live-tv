package com.pulselivetv.app

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object PlaylistRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun fetch(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Pulse-Live-TV/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Playlist request failed (${response.code})")
            }
            return response.body?.string() ?: throw IllegalStateException("Playlist is empty")
        }
    }
}
