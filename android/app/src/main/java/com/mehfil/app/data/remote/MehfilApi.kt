package com.mehfil.app.data.remote

import com.mehfil.app.domain.model.*
import retrofit2.http.*

interface MehfilApi {
    @POST("auth/google")
    suspend fun google(@Body body: Map<String, String>): AuthResponse

    @POST("auth/dev-google")
    suspend fun devGoogle(@Body body: Map<String, String>): AuthResponse

    @GET("me")
    suspend fun me(): SessionUser

    @PATCH("me")
    suspend fun updateMe(@Body body: Map<String, String>): SessionUser

    @GET("home")
    suspend fun home(): HomeFeed

    @GET("addas")
    suspend fun addas(
        @Query("q") q: String? = null,
        @Query("category") category: String? = null,
        @Query("country") country: String? = null,
        @Query("language") language: String? = null,
        @Query("visibility") visibility: String? = null,
        @Query("sort") sort: String? = null,
        @Query("page") page: Int = 1,
    ): AddaPage

    @POST("addas")
    suspend fun createAdda(@Body body: Map<String, @JvmSuppressWildcards Any?>): AddaDetail

    @GET("addas/{id}")
    suspend fun adda(@Path("id") id: String): AddaDetail

    @PATCH("addas/{id}")
    suspend fun updateAdda(@Path("id") id: String, @Body body: Map<String, @JvmSuppressWildcards Any?>): AddaDetail

    @POST("addas/{id}/join")
    suspend fun join(@Path("id") id: String, @Body body: Map<String, String> = emptyMap()): AddaDetail

    @POST("addas/{id}/request")
    suspend fun requestAccess(@Path("id") id: String): Map<String, String>

    @POST("addas/{id}/roles")
    suspend fun setRole(@Path("id") id: String, @Body body: Map<String, String>): List<Member>

    @POST("addas/{id}/ban")
    suspend fun ban(@Path("id") id: String, @Body body: Map<String, String>): Map<String, Boolean>

    @GET("addas/{id}/banned")
    suspend fun banned(@Path("id") id: String): List<Map<String, Any?>>

    @GET("addas/{id}/leaderboard")
    suspend fun leaderboard(@Path("id") id: String, @Query("period") period: String): LeaderboardResponse

    @GET("gifts")
    suspend fun gifts(): List<Gift>

    @POST("gifts/send")
    suspend fun sendGift(@Body body: Map<String, @JvmSuppressWildcards Any?>): Map<String, Any?>

    @GET("effects/entry")
    suspend fun entryEffects(): List<EffectItem>

    @GET("effects/chat")
    suspend fun chatEffects(): List<EffectItem>

    @GET("effects/inventory")
    suspend fun inventory(): Map<String, Any?>

    @POST("effects/purchase")
    suspend fun purchaseEffect(@Body body: Map<String, String>): Map<String, Any?>

    @POST("effects/equip")
    suspend fun equip(@Body body: Map<String, String?>): Map<String, Any?>

    @GET("shop")
    suspend fun shop(): List<ShopProduct>

    @POST("shop/purchase")
    suspend fun purchaseShop(@Body body: Map<String, String>): AddaDetail

    @GET("friends")
    suspend fun friends(): List<Friend>

    @GET("friends/requests")
    suspend fun friendRequests(): FriendRequests

    @POST("friends/request")
    suspend fun sendFriend(@Body body: Map<String, String>): Map<String, Any?>

    @POST("friends/requests/{id}/accept")
    suspend fun acceptFriend(@Path("id") id: String): FriendRequests

    @POST("friends/requests/{id}/reject")
    suspend fun rejectFriend(@Path("id") id: String): FriendRequests

    @DELETE("friends/{id}")
    suspend fun removeFriend(@Path("id") id: String): List<Friend>

    @POST("friends/{id}/block")
    suspend fun block(@Path("id") id: String): Map<String, Boolean>

    @GET("users/search")
    suspend fun searchUsers(@Query("q") q: String): List<SessionUser>

    @POST("invites")
    suspend fun invite(@Body body: Map<String, String>): Map<String, Any?>

    @GET("inbox")
    suspend fun inbox(): InboxPayload

    @POST("reports")
    suspend fun report(@Body body: Map<String, String>): Map<String, Any?>

    @GET("notifications")
    suspend fun notifications(): List<Map<String, Any?>>

    @POST("notifications/read")
    suspend fun readNotifications(): List<Map<String, Any?>>

    @PATCH("notifications/prefs")
    suspend fun prefs(@Body body: Map<String, Boolean>): Map<String, Boolean>

    @GET("vip")
    suspend fun vip(): List<VipPlan>

    @POST("vip/purchase")
    suspend fun buyVip(@Body body: Map<String, @JvmSuppressWildcards Any>): List<VipPlan>

    @GET("rewards")
    suspend fun rewards(): Map<String, Any?>

    @POST("rewards/daily")
    suspend fun claimDaily(): Map<String, Any?>

    @GET("rewards/history")
    suspend fun rewardHistory(): List<Map<String, Any?>>

    @GET("achievements")
    suspend fun achievements(): List<Map<String, Any?>>

    @GET("wallet")
    suspend fun wallet(): Wallet
}

data class AddaPage(val items: List<AddaCard> = emptyList(), val page: Int = 1, val total: Int = 0)
data class LeaderboardResponse(
    val period: String = "daily",
    val items: List<LeaderboardRow> = emptyList(),
    val topThree: List<LeaderboardRow> = emptyList(),
)
