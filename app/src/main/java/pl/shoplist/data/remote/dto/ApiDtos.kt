package pl.shoplist.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class HealthResponse(
    val status: String,
    @SerializedName("api_version")
    val apiVersion: String,
    @SerializedName("server_time")
    val serverTime: String
)

data class RedeemInviteRequest(
    @SerializedName("invite_token")
    val inviteToken: String,
    @SerializedName("display_name")
    val displayName: String,
    @SerializedName("device_name")
    val deviceName: String,
    val platform: String = "android",
    @SerializedName("fcm_token")
    val fcmToken: String? = null
)

data class UserDto(
    val id: String,
    @SerializedName("display_name")
    val displayName: String,
    val role: String
)

data class DeviceDto(
    val id: String,
    val name: String,
    val platform: String,
    @SerializedName("has_fcm_token")
    val hasFcmToken: Boolean? = null
)

data class RedeemInviteResponse(
    val user: UserDto,
    val device: DeviceDto,
    @SerializedName("device_token")
    val deviceToken: String
)

data class CreateInviteRequest(
    @SerializedName("invite_type")
    val inviteType: String = "new_user",
    val role: String = "member",
    @SerializedName("ttl_seconds")
    val ttlSeconds: Long = 86400
)

data class CreateInviteResponse(
    @SerializedName("invite_token")
    val inviteToken: String,
    @SerializedName("invite_uri")
    val inviteUri: String
)

data class MemberDto(
    val id: String,
    @SerializedName("display_name")
    val displayName: String,
    val role: String? = null
)

data class MeResponse(
    val user: UserDto,
    val device: DeviceDto,
    val members: List<MemberDto>
)

data class ShoppingListDto(
    val id: String,
    val name: String,
    @SerializedName("sort_order")
    val sortOrder: Int,
    @SerializedName("is_private")
    val isPrivate: Boolean = false,
    @SerializedName("is_pinned")
    val isPinned: Boolean = false,
    val deleted: Boolean,
    @SerializedName("updated_at")
    val updatedAt: String,
    @SerializedName("updated_by_user_id")
    val updatedByUserId: String,
    @SerializedName("updated_by_device_id")
    val updatedByDeviceId: String,
    val version: Long
)

data class ShoppingItemDto(
    val id: String,
    @SerializedName("list_id")
    val listId: String,
    val name: String,
    val quantity: String?,
    val checked: Boolean,
    val deleted: Boolean,
    @SerializedName("updated_at")
    val updatedAt: String,
    @SerializedName("updated_by_user_id")
    val updatedByUserId: String,
    @SerializedName("updated_by_device_id")
    val updatedByDeviceId: String,
    val version: Long
)

data class SyncResponse(
    val since: Long,
    @SerializedName("next_since")
    val nextSince: Long,
    @SerializedName("current_version")
    val currentVersion: Long,
    @SerializedName("has_more")
    val hasMore: Boolean,
    @SerializedName("server_time")
    val serverTime: String,
    val members: List<MemberDto> = emptyList(),
    val lists: List<ShoppingListDto> = emptyList(),
    val items: List<ShoppingItemDto> = emptyList(),
    @SerializedName("online_user_ids")
    val onlineUserIds: List<String>? = null
)

data class MutationDto(
    @SerializedName("mutation_id")
    val mutationId: String,
    val type: String,
    @SerializedName("entity_id")
    val entityId: String,
    @SerializedName("updated_at")
    val updatedAt: String,
    val payload: JsonElement
)

data class ChangesRequest(
    val mutations: List<MutationDto>
)

data class MutationErrorDto(
    val code: String,
    val message: String
)

data class MutationResultDto(
    @SerializedName("mutation_id")
    val mutationId: String,
    @SerializedName("entity_id")
    val entityId: String,
    val status: String,
    val version: Long? = null,
    val record: JsonElement? = null,
    val error: MutationErrorDto? = null
)

data class ChangesResponse(
    @SerializedName("current_version")
    val currentVersion: Long,
    @SerializedName("server_time")
    val serverTime: String,
    val results: List<MutationResultDto>
)

data class ApiErrorBody(
    val code: String,
    val message: String
)

data class ApiErrorEnvelope(
    val error: ApiErrorBody? = null
)

data class WsSyncAvailableMessage(
    val type: String,
    val version: Long = 0L,
    @SerializedName("origin_device_ids")
    val originDeviceIds: List<String> = emptyList(),
    @SerializedName("online_user_ids")
    val onlineUserIds: List<String>? = null,
    @SerializedName("server_time")
    val serverTime: String? = null
)

data class PutFcmTokenRequest(
    @SerializedName("fcm_token")
    val fcmToken: String
)

data class PutFcmTokenResponse(
    @SerializedName("device_id")
    val deviceId: String,
    @SerializedName("fcm_registered")
    val fcmRegistered: Boolean,
    @SerializedName("updated_at")
    val updatedAt: String
)

data class RecipeImportRequest(
    val url: String
)

data class RecipeIngredientDto(
    val qty: Double? = null,
    val unit: String? = null,
    val name: String,
    val note: String? = null,
    val optional: Boolean = false,
    val group: String? = null
)

data class RecipeImportResponse(
    @SerializedName("source_url")
    val sourceUrl: String,
    @SerializedName("source_site")
    val sourceSite: String,
    val title: String,
    val servings: Double? = null,
    val ingredients: List<RecipeIngredientDto> = emptyList()
)
