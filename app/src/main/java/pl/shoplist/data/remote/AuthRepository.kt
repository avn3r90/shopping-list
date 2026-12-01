package pl.shoplist.data.remote

import pl.shoplist.core.InviteLinkParser
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.remote.dto.CreateInviteRequest
import pl.shoplist.data.remote.dto.CreateInviteResponse
import pl.shoplist.data.remote.dto.HealthResponse
import pl.shoplist.data.remote.dto.RedeemInviteRequest
import pl.shoplist.data.remote.dto.RedeemInviteResponse

class AuthRepository(
    private val apiClientFactory: ApiClientFactory,
    private val sessionPreferences: SessionPreferences,
    private val fcmTokenProvider: suspend () -> String? = { null }
) {
    suspend fun checkHealth(serverUrl: String): HealthResponse {
        val service = apiClientFactory.serviceFor(serverUrl)
        return apiClientFactory.unwrap(service.getHealth())
    }

    suspend fun redeemInvite(
        serverUrl: String,
        rawInviteOrUri: String,
        displayName: String,
        deviceName: String
    ): RedeemInviteResponse {
        val token = InviteLinkParser.extractToken(rawInviteOrUri)
        require(token.isNotBlank()) { "Podaj token zaproszenia" }
        val cleanDeviceName = deviceName.trim().take(64).ifEmpty { "Android" }
        val cleanDisplayName = displayName.trim().take(40)
        val fcmToken = runCatching { fcmTokenProvider() }.getOrNull()

        val service = apiClientFactory.serviceFor(serverUrl)
        val response = apiClientFactory.unwrap(
            service.redeemInvite(
                RedeemInviteRequest(
                    inviteToken = token,
                    displayName = cleanDisplayName,
                    deviceName = cleanDeviceName,
                    platform = "android",
                    fcmToken = fcmToken
                )
            )
        )

        sessionPreferences.saveAuthSession(
            serverUrl = serverUrl,
            deviceToken = response.deviceToken,
            userId = response.user.id,
            deviceId = response.device.id,
            displayName = response.user.displayName,
            role = response.user.role
        )
        if (!fcmToken.isNullOrBlank()) {
            sessionPreferences.saveFcmTokenState(fcmToken, synced = true)
        }
        return response
    }

    suspend fun createInvite(
        inviteType: String = "new_user",
        role: String = "member"
    ): CreateInviteResponse {
        val service = apiClientFactory.serviceFor()
        return apiClientFactory.unwrap(
            service.createInvite(
                CreateInviteRequest(
                    inviteType = inviteType,
                    role = role,
                    ttlSeconds = 86400
                )
            )
        )
    }
}
