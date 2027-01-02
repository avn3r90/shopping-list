package pl.shoplist.core

import org.junit.Assert.assertEquals
import org.junit.Test

class InviteLinkParserTest {

    @Test
    fun `extractToken parses shoplist invite uri`() {
        val token = InviteLinkParser.extractToken("shoplist://invite?token=inv_live_9f4c2a8b")
        assertEquals("inv_live_9f4c2a8b", token)
    }

    @Test
    fun `extractToken handles raw token with whitespace`() {
        val token = InviteLinkParser.extractToken("  inv_live_abc123  ")
        assertEquals("inv_live_abc123", token)
    }

    @Test
    fun `extractToken parses uri with extra query params`() {
        val token = InviteLinkParser.extractToken("shoplist://invite?foo=1&token=inv_live_xyz&bar=2")
        assertEquals("inv_live_xyz", token)
    }

    @Test
    fun `parse extracts token and embedded server from shoplist uri`() {
        val uri = InviteLinkParser.buildInviteUri("inv_live_123", "https://zakupy.domena.pl/")
        val parsed = InviteLinkParser.parse(uri)
        assertEquals("inv_live_123", parsed.token)
        assertEquals("https://zakupy.domena.pl", parsed.serverUrl)
    }

    @Test
    fun `parse extracts token and server from clickable https invite link`() {
        val url = InviteLinkParser.buildClickableInviteUrl("inv_live_456", "http://100.64.0.10:11987/")
        assertEquals("http://100.64.0.10:11987/invite?token=inv_live_456", url)
        val parsed = InviteLinkParser.parse(url!!)
        assertEquals("inv_live_456", parsed.token)
        assertEquals("http://100.64.0.10:11987", parsed.serverUrl)
    }

    @Test
    fun `parse extracts token and server from encoded token`() {
        val encoded = InviteLinkParser.encodeTokenWithServer("inv_live_789", "https://zakupy.example.com")
        val parsed = InviteLinkParser.parse(encoded)
        assertEquals("inv_live_789", parsed.token)
        assertEquals("https://zakupy.example.com", parsed.serverUrl)
    }
}
