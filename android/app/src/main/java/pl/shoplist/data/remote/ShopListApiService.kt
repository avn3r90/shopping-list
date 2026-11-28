package pl.shoplist.data.remote

import pl.shoplist.data.remote.dto.ChangesRequest
import pl.shoplist.data.remote.dto.ChangesResponse
import pl.shoplist.data.remote.dto.CreateInviteRequest
import pl.shoplist.data.remote.dto.CreateInviteResponse
import pl.shoplist.data.remote.dto.HealthResponse
import pl.shoplist.data.remote.dto.MeResponse
import pl.shoplist.data.remote.dto.PutFcmTokenRequest
import pl.shoplist.data.remote.dto.PutFcmTokenResponse
import pl.shoplist.data.remote.dto.RecipeImportRequest
import pl.shoplist.data.remote.dto.RecipeImportResponse
import pl.shoplist.data.remote.dto.RedeemInviteRequest
import pl.shoplist.data.remote.dto.RedeemInviteResponse
import pl.shoplist.data.remote.dto.SyncResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

interface ShopListApiService {
    @GET("api/v1/health")
    suspend fun getHealth(): Response<HealthResponse>

    @POST("api/v1/auth/redeem")
    suspend fun redeemInvite(@Body body: RedeemInviteRequest): Response<RedeemInviteResponse>

    @POST("api/v1/invites")
    suspend fun createInvite(@Body body: CreateInviteRequest): Response<CreateInviteResponse>

    @GET("api/v1/me")
    suspend fun getMe(): Response<MeResponse>

    @GET("api/v1/sync")
    suspend fun getSync(
        @Query("since") since: Long,
        @Query("limit") limit: Int = 500
    ): Response<SyncResponse>

    @POST("api/v1/changes")
    suspend fun postChanges(@Body body: ChangesRequest): Response<ChangesResponse>

    @PUT("api/v1/devices/current/fcm-token")
    suspend fun putFcmToken(@Body body: PutFcmTokenRequest): Response<PutFcmTokenResponse>

    @DELETE("api/v1/devices/current/fcm-token")
    suspend fun deleteFcmToken(): Response<Unit>

    @POST("api/v1/recipes/import")
    suspend fun importRecipe(@Body body: RecipeImportRequest): Response<RecipeImportResponse>
}
