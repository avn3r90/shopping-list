package pl.shoplist.data.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class WebSocketUrlTest {

    @Test
    fun `buildWsUrl converts https to wss`() {
        assertEquals(
            "wss://zakupy.domena.pl/api/v1/ws",
            WebSocketSyncManager.buildWsUrl("https://zakupy.domena.pl/")
        )
    }

    @Test
    fun `buildWsUrl converts http to ws`() {
        assertEquals(
            "ws://10.0.2.2:8080/api/v1/ws",
            WebSocketSyncManager.buildWsUrl("http://10.0.2.2:8080")
        )
    }

    @Test
    fun `buildWsUrl defaults bare host to wss`() {
        assertEquals(
            "wss://zakupy.domena.pl/api/v1/ws",
            WebSocketSyncManager.buildWsUrl("zakupy.domena.pl")
        )
    }
}
