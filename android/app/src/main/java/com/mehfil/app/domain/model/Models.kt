package com.mehfil.app.domain.model

data class SessionUser(
    val id: String = "",
    val mehfilId: String = "",
    val email: String = "",
    val displayName: String = "",
    val username: String = "",
    val photoUrl: String? = null,
    val country: String = "India",
    val bio: String = "",
    val level: Int = 1,
    val xp: Int = 0,
    val vipLevel: Int = 0,
    val equippedEntryEffectId: String? = null,
    val equippedChatEffectId: String? = null,
    val equippedUsernameEffectId: String? = null,
    val equippedBubbleEffectId: String? = null,
    val wallet: Wallet = Wallet(),
)

data class Wallet(val coins: Int = 0, val diamonds: Int = 0)

data class AuthResponse(val token: String, val created: Boolean, val user: SessionUser)

data class AddaCard(
    val id: String = "",
    val addaId: String = "",
    val name: String = "",
    val logoUrl: String? = null,
    val posterUrl: String? = null,
    val ownerName: String = "",
    val memberCount: Int = 0,
    val capacity: Int = 50,
    val topics: List<String> = emptyList(),
    val level: Int = 1,
    val trending: Boolean = false,
    val featured: Boolean = false,
    val isPrivate: Boolean = false,
    val category: String = "",
    val country: String = "",
    val language: String = "",
    val pinned: Boolean = false,
)

data class AddaDetail(
    val id: String = "",
    val addaId: String = "",
    val name: String = "",
    val logoUrl: String? = null,
    val posterUrl: String? = null,
    val ownerName: String = "",
    val memberCount: Int = 0,
    val capacity: Int = 50,
    val topics: List<String> = emptyList(),
    val level: Int = 1,
    val trending: Boolean = false,
    val featured: Boolean = false,
    val isPrivate: Boolean = false,
    val category: String = "",
    val country: String = "",
    val language: String = "",
    val description: String = "",
    val announcement: String = "",
    val micCapacity: Int = 15,
    val unlockedMicSlots: Int = 5,
    val hasPassword: Boolean = false,
    val role: String = "visitor",
    val members: List<Member> = emptyList(),
)

data class Member(
    val userId: String = "",
    val username: String = "",
    val photoUrl: String? = null,
    val level: Int = 1,
    val vipLevel: Int = 0,
    val role: String = "member",
    val online: Boolean = true,
)

data class HomeFeed(
    val featured: List<AddaCard> = emptyList(),
    val trending: List<AddaCard> = emptyList(),
    val popular: List<AddaCard> = emptyList(),
    val recommended: List<AddaCard> = emptyList(),
    val recent: List<AddaCard> = emptyList(),
)

data class Gift(
    val id: String = "",
    val name: String = "",
    val imageKey: String = "",
    val animationKey: String = "",
    val price: Int = 0,
    val category: String = "",
    val rarity: String = "",
    val vipRequired: Int = 0,
)

data class EffectItem(
    val id: String = "",
    val name: String = "",
    val category: String? = null,
    val kind: String? = null,
    val rarity: String = "",
    val unlockRequirement: String = "",
    val price: Int = 0,
    val animationKey: String? = null,
    val previewKey: String = "",
)

data class ShopProduct(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val price: Int = 0,
    val category: String = "",
    val imageKey: String = "",
)

data class Friend(
    val id: String = "",
    val username: String = "",
    val photoUrl: String? = null,
    val mehfilId: String = "",
    val level: Int = 1,
    val online: Boolean = false,
)

data class ChatMessage(
    val id: String = "",
    val userId: String? = null,
    val kind: String = "text",
    val body: String = "",
    val createdAt: String = "",
    val metadata: Map<String, Any?> = emptyMap(),
)

data class LeaderboardRow(
    val rank: Int = 0,
    val userId: String = "",
    val username: String = "",
    val photoUrl: String? = null,
    val role: String = "",
    val giftEarnings: Int = 0,
    val level: Int = 1,
    val badge: String? = null,
    val highlight: Boolean = false,
)

data class VipPlan(
    val level: Int = 1,
    val name: String = "",
    val priceDiamonds: Int = 0,
    val benefits: Map<String, Any?> = emptyMap(),
)

data class InboxPayload(
    val friendRequests: FriendRequests = FriendRequests(),
    val invitations: List<Map<String, Any?>> = emptyList(),
    val notifications: List<Map<String, Any?>> = emptyList(),
    val reports: List<Map<String, Any?>> = emptyList(),
)

data class FriendRequests(
    val incoming: List<FriendRequestItem> = emptyList(),
    val outgoing: List<FriendRequestItem> = emptyList(),
)

data class FriendRequestItem(
    val id: String = "",
    val status: String = "",
    val user: Friend? = null,
)
