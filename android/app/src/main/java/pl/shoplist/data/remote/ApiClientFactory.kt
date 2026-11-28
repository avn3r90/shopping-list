package pl.shoplist.data.remote

import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import pl.shoplist.BuildConfig
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.remote.dto.ApiErrorEnvelope
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class ApiException(
    val httpCode: Int,
    val errorCode: String,
    override val message: String
) : Exception(message)

class ApiClientFactory(
    private val sessionPreferences: SessionPreferences
) {
    val gson: Gson = Gson()

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val path = original.url.encodedPath
        val requiresAuth = !path.endsWith("/api/v1/health") && !path.endsWith("/api/v1/auth/redeem")
        val token = sessionPreferences.state.value.deviceToken

        val builder = original.newBuilder()
            .header("Accept", "application/json")
        if (requiresAuth && !token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
        }
        chain.proceed(builder.build())
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                })
            }
        }
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .pingInterval(30, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var cachedBaseUrl: String? = null

    @Volatile
    private var cachedService: ShopListApiService? = null

    fun serviceFor(rawServerUrl: String = sessionPreferences.state.value.serverUrl): ShopListApiService {
        val normalized = SessionPreferences.normalizeServerUrl(rawServerUrl)
        require(normalized.isNotBlank()) { "Adres serwera jest pusty" }
        val baseUrlWithSlash = "$normalized/"

        val current = cachedService
        if (current != null && cachedBaseUrl == baseUrlWithSlash) {
            return current
        }

        synchronized(this) {
            val again = cachedService
            if (again != null && cachedBaseUrl == baseUrlWithSlash) {
                return again
            }
            val retrofit = Retrofit.Builder()
                .baseUrl(baseUrlWithSlash)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
            val created = retrofit.create(ShopListApiService::class.java)
            cachedBaseUrl = baseUrlWithSlash
            cachedService = created
            return created
        }
    }

    fun <T> unwrap(response: Response<T>): T {
        if (response.isSuccessful) {
            return response.body()
                ?: throw ApiException(response.code(), "EMPTY_BODY", "Pusta odpowiedź z serwera")
        }
        val rawErr = response.errorBody()?.string().orEmpty()
        val parsed = runCatching { gson.fromJson(rawErr, ApiErrorEnvelope::class.java) }.getOrNull()
        val code = parsed?.error?.code ?: "HTTP_${response.code()}"
        val msg = parsed?.error?.message ?: mapDefaultErrorMessage(response.code())
        if (response.code() == 401 && code == "TOKEN_REVOKED") {
            sessionPreferences.markTokenRevoked()
        }
        throw ApiException(response.code(), code, msg)
    }

    private fun mapDefaultErrorMessage(httpCode: Int): String = when (httpCode) {
        401 -> "Brak autoryzacji lub token unieważniony"
        403 -> "Brak uprawnień"
        404 -> "Nie znaleziono zasobu na serwerze"
        410 -> "Wymagana pełna synchronizacja"
        429 -> "Zbyt wiele żądań, spróbuj ponownie za chwilę"
        in 500..599 -> "Błąd serwera ($httpCode)"
        else -> "Błąd połączenia HTTP $httpCode"
    }
}
