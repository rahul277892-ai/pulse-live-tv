package com.pulselivetv.app

object M3uParser {
    fun parse(content: String): List<Channel> {
        val channels = mutableListOf<Channel>()
        var name: String? = null
        var logoUrl: String? = null
        var group: String? = null

        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                name = extractAttribute(line, "tvg-name")
                    ?: extractAttribute(line, "title")
                    ?: line.substringAfterLast(",", "").trim().takeIf { it.isNotBlank() }
                logoUrl = extractAttribute(line, "tvg-logo")
                group = extractAttribute(line, "group-title")?.trim()?.takeIf { it.isNotBlank() } ?: "All Channels"
            } else if (line.isNotEmpty() && !line.startsWith("#")) {
                val channelName = name?.trim()?.takeIf { it.isNotBlank() }
                    ?: line.substringAfterLast("/").substringBefore("?")
                channels.add(Channel(channelName, line, logoUrl, group ?: "All Channels"))
                name = null
                logoUrl = null
                group = null
            }
        }
        return channels.distinctBy { it.url }
    }

    private fun extractAttribute(line: String, attribute: String): String? {
        val regex = Regex("""(?i)(?:^|[,\s])${Regex.escape(attribute)}=["']([^"']*)["']""")
        return regex.find(line)?.groupValues?.getOrNull(1)
            ?: Regex("""(?i)${Regex.escape(attribute)}=(["'])(.*?)\1""").find(line)?.groupValues?.getOrNull(2)
    }
}
