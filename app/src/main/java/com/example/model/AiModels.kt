package com.example.model

data class WebSource(
    val title: String,
    val url: String,
    val domain: String = ""
)

data class ChatCapabilitiesConfig(
    val liveWeb: Boolean = true,
    val codeMath: Boolean = false,
    val deepThink: Boolean = false
)

data class AiChatResult(
    val text: String,
    val sources: List<WebSource> = emptyList(),
    val thinkingSummary: String? = null,
    val codeOutput: String? = null
)

data class PendingDocumentAttachment(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray
) {
    val sizeKb: Int get() = (bytes.size / 1024).coerceAtLeast(1)
}

object WebSourceSerializer {
    private fun escapeField(value: String): String =
        value.replace("\\", "\\\\")
            .replace("\t", "\\t")
            .replace("\n", "\\n")

    private fun unescapeField(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    '\\' -> sb.append('\\')
                    't' -> sb.append('\t')
                    'n' -> sb.append('\n')
                    else -> sb.append(value[i + 1])
                }
                i += 2
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    fun encode(sources: List<WebSource>): String? {
        if (sources.isEmpty()) return null
        return sources.joinToString("\n") { src ->
            listOf(escapeField(src.title), escapeField(src.url), escapeField(src.domain))
                .joinToString("\t")
        }
    }

    fun decode(raw: String?): List<WebSource> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("\t")
                val url = parts.getOrNull(1)?.let(::unescapeField).orEmpty()
                if (url.isBlank()) {
                    null
                } else {
                    val title = parts.getOrNull(0)?.let(::unescapeField).orEmpty().ifBlank { url }
                    val domain = parts.getOrNull(2)?.let(::unescapeField).orEmpty()
                    WebSource(title = title, url = url, domain = domain)
                }
            }
            .toList()
    }
}
