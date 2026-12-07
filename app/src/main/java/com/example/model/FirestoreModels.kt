package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserPrivateProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String? = null,
    val username: String = "",
    val usernameLower: String = "",
    val preferredLanguage: String = "en",
    val countryCode: String = "US",
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val lastDailyClaimDay: Long = 0L,
    val dailyStreak: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val accountType: String = "google",
    val role: String = PlayerRole.PLAYER.name,
    val level: Long = 1L,
    val money: Long = 0L,
    val diamond: Long = 0L,
    val rainbow: Long = 0L,
    val voidCrystals: Long = 0L,
    val amethyst: Long = 0L,
    val celestial: Long = 0L,
    val highScore: Long = 0L,
    val bestCombo: Long = 0L,
    val matchWins: Long = 0L,
    val arrowsSwiped: Long = 0L,
    val countryCode: String = "US",
    val equippedSkin: String = "classic_neon",
    val unlockedSkins: List<String> = listOf("classic_neon"),
    val badges: List<String> = emptyList(),
    val achievements: List<String> = emptyList(),
    @get:PropertyName("isPublic") @PropertyName("isPublic") val isPublic: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val playerRole: PlayerRole get() = PlayerRole.fromRaw(role)

    fun toStats(): PlayerWalletAndStats = PlayerWalletAndStats(
        level = level,
        money = money,
        diamond = diamond,
        rainbow = rainbow,
        voidCrystals = voidCrystals,
        amethyst = amethyst,
        celestial = celestial,
        highScore = highScore,
        bestCombo = bestCombo,
        matchWins = matchWins,
        arrowsSwiped = arrowsSwiped
    )
}

@Keep
@IgnoreExtraProperties
data class CustomBadge(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val iconKey: String = "gold",
    val imageData: String? = null,
    val autoTrigger: String = "NONE",
    val createdByUid: String = "",
    @get:PropertyName("isActive") @PropertyName("isActive") val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val hostLevel: Long = 1L,
    val hostRole: String = PlayerRole.PLAYER.name,
    val hostBadges: List<String> = emptyList(),
    val guestUid: String? = null,
    val guestName: String? = null,
    val guestLevel: Long? = null,
    val guestRole: String? = null,
    val guestBadges: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val maxPlayers: Long = 2L,
    val difficulty: String = DifficultyTier.EASY.name,
    val startLevel: Long = 1L,
    val currentLevel: Long = 1L,
    val durationSec: Long = 60L,
    val bonusSecondsTotal: Long = 0L,
    val startedAtMillis: Long = 0L,
    val activeEvent: String = GameEvent.NONE.name,
    val status: String = "WAITING",
    val hostScore: Long = 0L,
    val guestScore: Long = 0L,
    val hostRemovedIds: List<Long> = emptyList(),
    val guestRemovedIds: List<Long> = emptyList(),
    val hostLastArrowId: Long? = null,
    val guestLastArrowId: Long? = null,
    val winnerUid: String? = null,
    val seed: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchParticipant(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val level: Long = 1L,
    val role: String = PlayerRole.PLAYER.name,
    val badges: List<String> = emptyList(),
    val score: Long = 0L,
    val removedIds: List<Long> = emptyList(),
    val lastArrowId: Long? = null,
    val clearedBoard: Boolean = false,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
