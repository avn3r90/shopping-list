package pl.shoplist.core

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object InviteLinkParser {
    fun extractToken(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""
        if (!trimmed.startsWith("shoplist://", ignoreCase = true)) {
            return trimmed
        }
        return runCatching {
            val uri = URI(trimmed)
            val query = uri.rawQuery ?: return trimmed
            query.split("&")
                .mapNotNull { param ->
                    val idx = param.indexOf('=')
                    if (idx <= 0) null
                    else {
                        val key = URLDecoder.decode(param.substring(0, idx), StandardCharsets.UTF_8.name())
                        val value = URLDecoder.decode(param.substring(idx + 1), StandardCharsets.UTF_8.name())
                        key to value
                    }
                }
                .firstOrNull { it.first == "token" }
                ?.second
                ?.trim()
                .orEmpty()
        }.getOrDefault(trimmed)
    }
}
