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
}
