package pl.shoplist.core

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Base64

data class ParsedInvite(
    val token: String,
    val serverUrl: String? = null
)

object InviteLinkParser {
    private const val EMBEDDED_TOKEN_PREFIX = "shoplist-token:"

    fun parse(rawInput: String): ParsedInvite {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ParsedInvite(token = "")

        if (trimmed.startsWith(EMBEDDED_TOKEN_PREFIX, ignoreCase = true)) {
            val encoded = trimmed.substring(EMBEDDED_TOKEN_PREFIX.length).trim()
            val decoded = runCatching {
                String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8)
            }.getOrNull()
            if (decoded != null) {
                val sepIdx = decoded.indexOf('|')
                if (sepIdx > 0) {
                    val server = normalizeServer(decoded.substring(0, sepIdx))
                    val token = decoded.substring(sepIdx + 1).trim()
                    if (token.isNotEmpty()) {
                        return ParsedInvite(token = token, serverUrl = server)
                    }
                }
            }
            return ParsedInvite(token = trimmed)
        }

        val lower = trimmed.lowercase()
        if (lower.startsWith("shoplist://") || lower.startsWith("http://") || lower.startsWith("https://")) {
            return runCatching {
                val uri = URI(trimmed)
                val params = parseQueryParams(uri.rawQuery)
                val token = params["token"]?.trim().orEmpty()
                val explicitServer = params["server"]?.let(::normalizeServer)
                val derivedServer = if (lower.startsWith("http://") || lower.startsWith("https://")) {
                    val scheme = uri.scheme?.lowercase()
                    val authority = uri.rawAuthority?.takeIf { it.isNotBlank() }
                    if (scheme != null && authority != null) "$scheme://$authority" else null
                } else {
                    null
                }
                if (token.isNotEmpty()) {
                    ParsedInvite(token = token, serverUrl = explicitServer ?: derivedServer)
                } else {
                    ParsedInvite(token = trimmed)
                }
            }.getOrDefault(ParsedInvite(token = trimmed))
        }

        return ParsedInvite(token = trimmed)
    }

    fun extractToken(rawInput: String): String = parse(rawInput).token

    fun encodeTokenWithServer(token: String, serverUrl: String): String {
        val cleanToken = token.trim()
        val cleanServer = normalizeServer(serverUrl) ?: return cleanToken
        val payload = "$cleanServer|$cleanToken".toByteArray(StandardCharsets.UTF_8)
        return EMBEDDED_TOKEN_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(payload)
    }

    fun buildInviteUri(token: String, serverUrl: String?): String {
        val encodedToken = URLEncoder.encode(token.trim(), StandardCharsets.UTF_8.name())
        val cleanServer = serverUrl?.let(::normalizeServer)
        return if (cleanServer != null) {
            val encodedServer = URLEncoder.encode(cleanServer, StandardCharsets.UTF_8.name())
            "shoplist://invite?token=$encodedToken&server=$encodedServer"
        } else {
            "shoplist://invite?token=$encodedToken"
        }
    }

    fun buildClickableInviteUrl(token: String, serverUrl: String): String? {
        val cleanServer = normalizeServer(serverUrl) ?: return null
        val encodedToken = URLEncoder.encode(token.trim(), StandardCharsets.UTF_8.name())
        return "$cleanServer/invite?token=$encodedToken"
    }

    private fun normalizeServer(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val map = LinkedHashMap<String, String>()
        for (param in rawQuery.split("&")) {
            val idx = param.indexOf('=')
            if (idx <= 0) continue
            val key = URLDecoder.decode(param.substring(0, idx), StandardCharsets.UTF_8.name())
            val value = URLDecoder.decode(param.substring(idx + 1), StandardCharsets.UTF_8.name())
            map[key] = value
        }
        return map
    }
}
