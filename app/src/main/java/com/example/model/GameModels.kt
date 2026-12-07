package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.CelestialStar
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.DiamondIce
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RainbowMagenta
import com.example.ui.theme.VoidViolet

enum class PlayerRole(
    val displayName: String,
    val rankOrder: Int,
    val roleBadgeName: String?
) {
    PLAYER("Player", 0, null),
    ADMIN("Admin", 1, "Yay admin"),
    CO_OWNER("Co-Owner", 2, "Um ok i guess"),
    OWNER("Owner", 3, "You are the choosen one");

    val isStaff: Boolean get() = this != PLAYER

    companion object {
        fun fromRaw(raw: String?): PlayerRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLAYER

        fun withRoleBadge(role: PlayerRole, existingBadges: List<String>): List<String> {
            val badge = role.roleBadgeName ?: return existingBadges
            return (existingBadges + badge).distinct().take(100)
        }
    }
}

enum class ArrowDirection {
    UP, DOWN, LEFT, RIGHT;

    fun opposite(): ArrowDirection = when (this) {
        UP -> DOWN
        DOWN -> UP
        LEFT -> RIGHT
        RIGHT -> LEFT
    }
}

enum class ArrowRarity(
    val displayName: String,
    val baseMoney: Long,
    val extremeMoney: Long,
    val scoreMultiplier: Int,
    val currencyAwardTier: CurrencyTier?,
    val currencyAwardAmount: Long,
    val primaryColor: Color,
    val secondaryColor: Color,
    val autoBadgeTriggerKey: String
) {
    STANDARD("Standard", 1L, 2L, 1, null, 0L, NeonCyan, ElectricBlue, "NONE"),
    GOLD("Gold", 5L, 10L, 2, null, 0L, MoltenGold, Color(0xFFFF9500), "GOLD_ARROW"),
    DIAMOND("Diamond", 10L, 20L, 3, CurrencyTier.DIAMOND, 1L, DiamondIce, ElectricBlue, "DIAMOND_ARROW"),
    RAINBOW("Rainbow", 100L, 200L, 5, CurrencyTier.RAINBOW, 1L, RainbowMagenta, NeonCyan, "RAINBOW_ARROW"),
    VOID("Void", 1_000L, 2_000L, 8, CurrencyTier.VOID, 1L, VoidViolet, Color(0xFF22004D), "VOID_ARROW"),
    AMETHYST("Amethyst", 2_500L, 5_000L, 15, CurrencyTier.AMETHYST, 1L, AmethystGlow, VoidViolet, "AMETHYST_ARROW"),
    CELESTIAL("Celestial", 10_000L, 20_000L, 30, CurrencyTier.CELESTIAL, 1L, CelestialStar, MoltenGold, "CELESTIAL_ARROW")
}

enum class GameEvent(
    val title: String,
    val bannerText: String,
    val boostedRarity: ArrowRarity?,
    val accentColor: Color
) {
    NONE("", "", null, NeonCyan),
    CELESTIAL(
        title = "CELESTIAL EVENT",
        bannerText = "CELESTIAL EVENT • CHANCE FOR THE ARROWS TO BE CELESTIALIFIED!",
        boostedRarity = ArrowRarity.CELESTIAL,
        accentColor = Color(0xFFD8B4FE)
    ),
    GOLDEN_RUSH(
        title = "GOLDEN RUSH",
        bannerText = "GOLDEN RUSH EVENT • HUGE CHANCE FOR GOLD & DIAMOND ARROWS!",
        boostedRarity = ArrowRarity.GOLD,
        accentColor = MoltenGold
    ),
    RAINBOW_STORM(
        title = "RAINBOW STORM",
        bannerText = "RAINBOW STORM EVENT • ARROWS MAY TRANSFORM INTO RAINBOW!",
        boostedRarity = ArrowRarity.RAINBOW,
        accentColor = RainbowMagenta
    ),
    VOID_ECLIPSE(
        title = "VOID ECLIPSE",
        bannerText = "VOID ECLIPSE EVENT • VOID & AMETHYST ARROWS AWAKENED!",
        boostedRarity = ArrowRarity.VOID,
        accentColor = VoidViolet
    );

    companion object {
        fun fromRaw(raw: String?): GameEvent =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class DifficultyTier(
    val displayName: String,
    val baseTimeLimitMs: Long,
    val minTimeLimitMs: Long,
    val isExtremeReward: Boolean,
    val reverseArrowChance: Float,
    val accentColor: Color,
    val levelClearBonusSec: Int
) {
    EASY("Easy", 2800L, 1400L, false, 0f, EmeraldVictory, 20),
    MEDIUM("Medium", 2200L, 1050L, false, 0.08f, NeonCyan, 20),
    HARD("Hard", 1750L, 820L, false, 0.16f, MoltenGold, 15),
    EXTREME("Extreme", 1400L, 620L, true, 0.22f, RainbowMagenta, 15),
    DEMON("Demon", 1120L, 480L, true, 0.30f, DemonCrimson, 10),
    CELESTIAL("Celestial", 950L, 400L, true, 0.35f, CelestialStar, 10);

    companion object {
        fun fromRaw(raw: String?): DifficultyTier =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EASY
    }
}

enum class CurrencyTier(
    val displayName: String,
    val moneyValue: Long,
    val accentColor: Color
) {
    MONEY("Money", 1L, EmeraldVictory),
    DIAMOND("Diamond", 10L, DiamondIce),
    RAINBOW("Rainbow", 100L, RainbowMagenta),
    VOID("Void", 1_000L, VoidViolet),
    AMETHYST("Amethyst", 5_000L, AmethystGlow),
    CELESTIAL("Celestial", 25_000L, CelestialStar)
}

data class ArrowSkin(
    val id: String,
    val name: String,
    val description: String,
    val costTier: CurrencyTier,
    val costAmount: Long,
    val primaryColor: Color,
    val glowColor: Color,
    val trailStyle: String
)

object SkinCatalog {
    val allSkins: List<ArrowSkin> = listOf(
        ArrowSkin("classic_neon", "Neon Pulse", "Starter cyan & sapphire arcade vector", CurrencyTier.MONEY, 0L, NeonCyan, ElectricBlue, "pulse"),
        ArrowSkin("solar_gold", "Molten Gold", "Gilded kinetic blade with amber trail", CurrencyTier.MONEY, 250L, MoltenGold, Color(0xFFFF8800), "spark"),
        ArrowSkin("frost_diamond", "Diamond Prism", "Crystalline razor arrow with ice refraction", CurrencyTier.DIAMOND, 25L, DiamondIce, NeonCyan, "shard"),
        ArrowSkin("chroma_rainbow", "Chroma Overdrive", "Full-spectrum shifting arcade glow", CurrencyTier.RAINBOW, 15L, RainbowMagenta, MoltenGold, "prism"),
        ArrowSkin("abyss_void", "Abyssal Void", "Dark matter chevron with eclipse aura", CurrencyTier.VOID, 10L, VoidViolet, Color(0xFFAE7BFF), "vortex"),
        ArrowSkin("royal_amethyst", "Royal Amethyst", "High-multiplier gem-forged arrowhead", CurrencyTier.AMETHYST, 8L, AmethystGlow, RainbowMagenta, "crystal"),
        ArrowSkin("astral_celestial", "Astral Celestial", "Starlight cosmic relic from beyond", CurrencyTier.CELESTIAL, 5L, CelestialStar, MoltenGold, "nova"),
        ArrowSkin("inferno_demon", "Crimson Demon", "Fierce hellfire edge for Demon runners", CurrencyTier.MONEY, 5000L, DemonCrimson, Color(0xFFFF7A00), "flame")
    )

    fun findById(id: String): ArrowSkin =
        allSkins.firstOrNull { it.id == id } ?: allSkins.first()
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val targetValue: Long,
    val rewardTier: CurrencyTier,
    val rewardAmount: Long,
    val metricSelector: (PlayerWalletAndStats) -> Long
)

data class PlayerWalletAndStats(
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
    val arrowsSwiped: Long = 0L
)

object AchievementCatalog {
    val allAchievements: List<AchievementDef> = listOf(
        AchievementDef("first_100_arrows", "Reflex Rookie", "Swipe 100 arrows total", 100L, CurrencyTier.MONEY, 250L) { it.arrowsSwiped },
        AchievementDef("combo_25", "Flow State", "Reach a 25x combo streak", 25L, CurrencyTier.DIAMOND, 15L) { it.bestCombo },
        AchievementDef("level_10", "Speed Demon", "Reach Level 10", 10L, CurrencyTier.RAINBOW, 5L) { it.level },
        AchievementDef("level_25", "Warp Navigator", "Reach Level 25", 25L, CurrencyTier.VOID, 3L) { it.level },
        AchievementDef("match_5", "Duel Champion", "Win 5 Match battles", 5L, CurrencyTier.AMETHYST, 2L) { it.matchWins },
        AchievementDef("score_50k", "Cosmic Legend", "Score 50,000+ points in a run", 50_000L, CurrencyTier.CELESTIAL, 1L) { it.highScore }
    )
}

data class DailyRewardDef(
    val day: Int,
    val title: String,
    val tier: CurrencyTier,
    val amount: Long
)

object DailyRewardCatalog {
    val sevenDayRewards: List<DailyRewardDef> = listOf(
        DailyRewardDef(1, "Day 1 Boost", CurrencyTier.MONEY, 100L),
        DailyRewardDef(2, "Day 2 Diamonds", CurrencyTier.DIAMOND, 15L),
        DailyRewardDef(3, "Day 3 Rainbow", CurrencyTier.RAINBOW, 5L),
        DailyRewardDef(4, "Day 4 Cash Surge", CurrencyTier.MONEY, 1_500L),
        DailyRewardDef(5, "Day 5 Void Cache", CurrencyTier.VOID, 2L),
        DailyRewardDef(6, "Day 6 Amethyst", CurrencyTier.AMETHYST, 2L),
        DailyRewardDef(7, "Day 7 Celestial", CurrencyTier.CELESTIAL, 1L)
    )
}
