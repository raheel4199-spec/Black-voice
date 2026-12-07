package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val frameId: String = "gold_classic",
    val bio: String = "",
    val numericId: String = "",
    val level: Long = 1L,
    val xp: Long = 0L,
    val vipLevel: Long = 0L,
    val nobleTier: String = "None",
    val coins: Long = 0L,
    val diamonds: Long = 0L,
    val agencyId: String = "",
    val role: String = "member",
    val banned: Boolean = false,
    val searchable: Boolean = true,
    val adultConfirmed: Boolean = false,
    val hideVisitors: Boolean = false,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isOwnerOrAdmin: Boolean
        get() = role == "owner" || role == "super_admin" || role == "admin"
}

@Keep
@IgnoreExtraProperties
data class Agency(
    @DocumentId val id: String = "",
    val agencyId: String = "",
    val name: String = "",
    val description: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val commissionRate: Long = 10L,
    val memberCount: Long = 1L,
    val totalDiamonds: Long = 0L,
    val verified: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GiftItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "General",
    val coinCost: Long = 100L,
    val diamondValue: Long = 100L,
    val iconKey: String = "crown",
    val animationKey: String = "gold_burst",
    val tagLabel: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoiceRoom(
    @DocumentId val id: String = "",
    val numericId: String = "",
    val title: String = "",
    val topic: String = "",
    val category: String = "Popular",
    val countryFlag: String = "PK",
    val ownerUid: String = "",
    val ownerName: String = "",
    val ownerAvatar: String = "",
    val backgroundKey: String = "black_gold_castle",
    val seatCapacity: Long = 15L,
    val locked: Boolean = false,
    val passwordCode: String = "",
    val managerUids: List<String> = emptyList(),
    val onlineCount: Long = 1L,
    val speakerCount: Long = 0L,
    val trophyCount: Long = 0L,
    val pkPercent: Long = 0L,
    val status: String = "live",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MicSeat(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val seatNumber: Long = 1L,
    val occupantUid: String = "",
    val occupantName: String = "",
    val occupantAvatar: String = "",
    val locked: Boolean = false,
    val mutedByAdmin: Boolean = false,
    val selfMuted: Boolean = false,
    val speaking: Boolean = false,
    val giftHeat: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomMember(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val role: String = "member",
    val blacklisted: Boolean = false,
    val micRequested: Boolean = false,
    @ServerTimestamp val joinedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderLevel: Long = 1L,
    val messageType: String = "text",
    val content: String = "",
    val giftId: String? = null,
    val emojiKey: String? = null,
    val comboCount: Long = 1L,
    val targetName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WebRtcSignal(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val signalType: String = "offer",
    val payload: String = "",
    val sdpMid: String? = null,
    val sdpMLineIndex: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val counterpartyUid: String? = null,
    val txType: String = "gift_sent",
    val amount: Long = 0L,
    val paymentMethod: String? = null,
    val note: String? = null,
    val status: String = "completed",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val text: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val fromName: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupMessage(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val targetUid: String = "",
    val reason: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProfileVisitor(
    @DocumentId val id: String = "",
    val visitorUid: String = "",
    val visitorName: String = "",
    @ServerTimestamp val visitedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val action: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class EmojiReaction(
    val key: String,
    val label: String,
    val glyph: String,
    val category: String
)

data class RechargePackage(
    val id: String,
    val coins: Long,
    val baseCoins: Long,
    val priceUsd: String
)

object AppCatalogDefaults {
    const val OWNER_DISPLAY_NAME = "BLACK"
    const val SUPER_ADMIN_EMAIL = "raheel42441@gmail.com"
    val ALLOWED_SEAT_CAPACITIES = listOf(4, 6, 8, 9, 12, 15, 16, 20, 25, 30, 40, 50)
    val GIFT_CATEGORIES = listOf(
        "Package", "General", "Celebrity", "Lucky", "CP", "Honor", "Country", "Agency", "Aristocracy", "Friend"
    )
    val GIFT_QUANTITIES = listOf(1, 7, 17, 77, 177, 777)

    val EMOJIS = listOf(
        // General (matching Analysis_output_7 screenshot)
        EmojiReaction("laughing", "Laughing", "😂", "General"),
        EmojiReaction("bye", "Bye", "👋", "General"),
        EmojiReaction("kiss", "Kiss", "😘", "General"),
        EmojiReaction("clap", "Clap", "👏", "General"),
        EmojiReaction("blush", "Blush", "😊", "General"),
        EmojiReaction("perverted", "Heart Eyes", "😍", "General"),
        EmojiReaction("angry", "Angry", "😡", "General"),
        EmojiReaction("ignore", "Ignore", "🐶", "General"),
        EmojiReaction("snicker", "Snicker", "🤭", "General"),
        EmojiReaction("wait", "Wait", "😒", "General"),
        EmojiReaction("raise", "Raise", "🙋", "General"),
        EmojiReaction("lights_up", "Lights up", "🚨", "General"),
        EmojiReaction("draw", "Draw", "🎰", "General"),
        EmojiReaction("guess", "Guess", "✌️", "General"),
        EmojiReaction("dice", "Dice", "🎲", "General"),
        // Aristocracy (matching screenshot contact sheet 170s-175s)
        EmojiReaction("vip_hi", "Hi", "👑", "Aristocracy"),
        EmojiReaction("vip_ahh", "Ahh", "😱", "Aristocracy"),
        EmojiReaction("vip_emmm", "Emmm", "🤔", "Aristocracy"),
        EmojiReaction("vip_laugh", "Laugh", "🤣", "Aristocracy"),
        EmojiReaction("vip_simper", "Simper", "😏", "Aristocracy"),
        EmojiReaction("vip_joyful", "Joyful", "🥳", "Aristocracy"),
        EmojiReaction("vip_angry", "Angry", "🤬", "Aristocracy"),
        EmojiReaction("vip_cry", "Cry", "😭", "Aristocracy"),
        EmojiReaction("vip_come_on", "Come on", "🔥", "Aristocracy"),
        EmojiReaction("vip_happy", "Happy", "✨", "Aristocracy")
    )

    val RECHARGE_PACKAGES = listOf(
        RechargePackage("pack_1", 26_250, 25_000, "$0.99"),
        RechargePackage("pack_2", 131_250, 125_000, "$4.99"),
        RechargePackage("pack_3", 262_500, 250_000, "$9.99"),
        RechargePackage("pack_4", 656_250, 625_000, "$24.99"),
        RechargePackage("pack_5", 2_625_000, 2_500_000, "$99.99")
    )
}
