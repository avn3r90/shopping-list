package pl.shoplist.data.remote

import com.google.gson.Gson
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import pl.shoplist.data.remote.dto.RedeemInviteRequest
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ShopListApiMockWebServerTest {

    private lateinit var server: MockWebServer
    private lateinit var api: ShopListApiService

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(GsonConverterFactory.create(Gson()))
            .build()
            .create(ShopListApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `getHealth parses ok response`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"status":"ok","api_version":"v1","server_time":"2026-11-28T15:30:00.123Z"}""")
        )

        val response = api.getHealth()
        assertEquals(200, response.code())
        assertEquals("ok", response.body()?.status)
        assertEquals("v1", response.body()?.apiVersion)
    }

    @Test
    fun `redeemInvite posts expected payload and parses response`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "user":{"id":"u1","display_name":"Ania","role":"member"},
                      "device":{"id":"d1","name":"Pixel 8","platform":"android"},
                      "device_token":"dev_live_secret"
                    }
                    """.trimIndent()
                )
        )

        val response = api.redeemInvite(
            RedeemInviteRequest(
                inviteToken = "inv_live_123",
                displayName = "Ania",
                deviceName = "Pixel 8"
            )
        )

        val recorded = server.takeRequest()
        assertEquals("/api/v1/auth/redeem", recorded.path)
        assertEquals("POST", recorded.method)
        assertEquals(201, response.code())
        assertEquals("dev_live_secret", response.body()?.deviceToken)
        assertEquals("Ania", response.body()?.user?.displayName)
    }
}
