package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.localization.CountryRegistry
import com.example.model.CustomBadge
import com.example.model.LeaderboardEntry
import com.example.model.PlayerRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.swipeArrowDataStore by preferencesDataStore(name = "swipe_arrow_prefs")

data class LocalSettings(
    val languageCode: String = "en",
    val countryCode: String = "US",
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val darkTheme: Boolean = false,
    val swipeSensitivity: Float = 1.0f
)

class LocalGuestStore(private val context: Context) {

    private object Keys {
        val LANG = stringPreferencesKey("lang_code")
        val COUNTRY = stringPreferencesKey("country_code")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SENSITIVITY = stringPreferencesKey("swipe_sensitivity")
        val ACTIVE_GUEST_NAME = stringPreferencesKey("active_guest_name")
        val GUEST_PROFILES_JSON = stringPreferencesKey("guest_profiles_json")
        val CUSTOM_BADGES_JSON = stringPreferencesKey("custom_badges_json")
        val LAST_DAILY_DAY = longPreferencesKey("guest_last_daily_day")
        val DAILY_STREAK = longPreferencesKey("guest_daily_streak")
        val PENDING_EMAIL_LINK = stringPreferencesKey("pending_email_link")
    }

    val settingsFlow: Flow<LocalSettings> = context.swipeArrowDataStore.data.map { prefs ->
        val defaultCountry = CountryRegistry.detectDeviceCountryCode(context)
        LocalSettings(
            languageCode = prefs[Keys.LANG] ?: "en",
            countryCode = prefs[Keys.COUNTRY] ?: defaultCountry,
            soundEnabled = prefs[Keys.SOUND] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            swipeSensitivity = prefs[Keys.SENSITIVITY]?.toFloatOrNull() ?: 1.0f
        )
    }

    val activeGuestNameFlow: Flow<String?> = context.swipeArrowDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_GUEST_NAME]
    }

    suspend fun saveSettings(settings: LocalSettings) {
        context.swipeArrowDataStore.edit { prefs ->
            prefs[Keys.LANG] = settings.languageCode
            prefs[Keys.COUNTRY] = settings.countryCode
            prefs[Keys.SOUND] = settings.soundEnabled
            prefs[Keys.HAPTICS] = settings.hapticsEnabled
            prefs[Keys.DARK_THEME] = settings.darkTheme
            prefs[Keys.SENSITIVITY] = settings.swipeSensitivity.toString()
        }
    }

    suspend fun getAllGuestProfiles(): List<LeaderboardEntry> {
        val prefs = context.swipeArrowDataStore.data.first()
        val raw = prefs[Keys.GUEST_PROFILES_JSON] ?: return emptyList()
        return parseGuestProfiles(raw)
    }

    fun observeGuestProfiles(): Flow<List<LeaderboardEntry>> =
        context.swipeArrowDataStore.data.map { prefs ->
            parseGuestProfiles(prefs[Keys.GUEST_PROFILES_JSON] ?: "[]")
        }

    suspend fun registerGuest(username: String, countryCode: String): Result<LeaderboardEntry> {
        val clean = username.trim()
        val lower = clean.lowercase()
        val existing = getAllGuestProfiles()
        val existingMatch = existing.firstOrNull { it.usernameLower == lower }
        if (existingMatch != null) {
            if (!existingMatch.countryCode.equals(countryCode, ignoreCase = true)) {
                return Result.failure(IllegalStateException("DIFFERENT_COUNTRY"))
            }
            if (lower == "bbuuiilol12") {
                val targetBadges = PlayerRole.withRoleBadge(PlayerRole.OWNER, existingMatch.badges)
                val ensuredOwner = if (existingMatch.playerRole != PlayerRole.OWNER || targetBadges != existingMatch.badges) {
                    existingMatch.copy(role = PlayerRole.OWNER.name, badges = targetBadges).also { upsertGuestProfile(it) }
                } else existingMatch
                setActiveGuestName(lower)
                return Result.success(ensuredOwner)
            }
            return Result.failure(IllegalStateException("DUPLICATE_NAME"))
        }
        val role = if (lower == "bbuuiilol12") PlayerRole.OWNER else PlayerRole.PLAYER
        val starterBadges = PlayerRole.withRoleBadge(role, emptyList())
        val entry = LeaderboardEntry(
            id = "guest_$lower",
            userId = "guest_$lower",
            username = clean,
            usernameLower = lower,
            accountType = "guest",
            role = role.name,
            level = 1L,
            money = 0L,
            countryCode = countryCode,
            equippedSkin = "classic_neon",
            unlockedSkins = listOf("classic_neon"),
            badges = starterBadges,
            achievements = emptyList(),
            isPublic = true
        )
        val updated = existing + entry
        saveGuestProfiles(updated)
        setActiveGuestName(lower)
        return Result.success(entry)
    }

    suspend fun loginExistingGuest(usernameLower: String): LeaderboardEntry? {
        val existing = getAllGuestProfiles().firstOrNull { it.usernameLower == usernameLower } ?: return null
        val ensuredBadges = PlayerRole.withRoleBadge(existing.playerRole, existing.badges)
        val synced = if (ensuredBadges != existing.badges) {
            existing.copy(badges = ensuredBadges).also { upsertGuestProfile(it) }
        } else existing
        setActiveGuestName(usernameLower)
        return synced
    }

    suspend fun switchGuestWithCountryCheck(usernameLower: String, currentCountryCode: String): Result<LeaderboardEntry> {
        val existing = getAllGuestProfiles().firstOrNull { it.usernameLower == usernameLower }
            ?: return Result.failure(IllegalStateException("NOT_FOUND"))
        if (!existing.countryCode.equals(currentCountryCode, ignoreCase = true)) {
            return Result.failure(IllegalStateException("DIFFERENT_COUNTRY"))
        }
        setActiveGuestName(usernameLower)
        return Result.success(existing)
    }

    suspend fun setActiveGuestName(usernameLower: String?) {
        context.swipeArrowDataStore.edit { prefs ->
            if (usernameLower == null) prefs.remove(Keys.ACTIVE_GUEST_NAME)
            else prefs[Keys.ACTIVE_GUEST_NAME] = usernameLower
        }
    }

    suspend fun upsertGuestProfile(entry: LeaderboardEntry) {
        val list = getAllGuestProfiles().toMutableList()
        val idx = list.indexOfFirst { it.usernameLower == entry.usernameLower }
        if (idx >= 0) list[idx] = entry else list.add(entry)
        saveGuestProfiles(list)
    }

    suspend fun getGuestDailyInfo(): Pair<Long, Long> {
        val prefs = context.swipeArrowDataStore.data.first()
        return (prefs[Keys.LAST_DAILY_DAY] ?: 0L) to (prefs[Keys.DAILY_STREAK] ?: 0L)
    }

    suspend fun saveGuestDailyInfo(lastDay: Long, streak: Long) {
        context.swipeArrowDataStore.edit { prefs ->
            prefs[Keys.LAST_DAILY_DAY] = lastDay
            prefs[Keys.DAILY_STREAK] = streak
        }
    }

    suspend fun getPendingEmailForLink(): String? {
        val prefs = context.swipeArrowDataStore.data.first()
        return prefs[Keys.PENDING_EMAIL_LINK]
    }

    suspend fun savePendingEmailForLink(email: String?) {
        context.swipeArrowDataStore.edit { prefs ->
            if (email.isNullOrBlank()) prefs.remove(Keys.PENDING_EMAIL_LINK)
            else prefs[Keys.PENDING_EMAIL_LINK] = email.trim()
        }
    }

    fun observeLocalCustomBadges(): Flow<List<CustomBadge>> =
        context.swipeArrowDataStore.data.map { prefs ->
            val list = parseBadges(prefs[Keys.CUSTOM_BADGES_JSON] ?: "")
            if (list.isEmpty()) defaultStarterBadges() else list
        }

    suspend fun getLocalCustomBadges(): List<CustomBadge> {
        val prefs = context.swipeArrowDataStore.data.first()
        val list = parseBadges(prefs[Keys.CUSTOM_BADGES_JSON] ?: "")
        return if (list.isEmpty()) defaultStarterBadges() else list
    }

    suspend fun saveLocalCustomBadge(badge: CustomBadge) {
        val current = getLocalCustomBadges().toMutableList()
        val idx = current.indexOfFirst { it.id == badge.id }
        if (idx >= 0) current[idx] = badge else current.add(badge)
        persistBadges(current)
    }

    suspend fun deleteLocalCustomBadge(badgeId: String) {
        val current = getLocalCustomBadges().filterNot { it.id == badgeId }
        persistBadges(current)
    }

    private fun defaultStarterBadges(): List<CustomBadge> = listOf(
        CustomBadge(
            id = "badge_gold",
            name = "Gold",
            description = "Auto-awarded when spotting a Golden Arrow",
            iconKey = "gold",
            autoTrigger = "GOLD_ARROW",
            createdByUid = "bbuuiilol12",
            isActive = true
        ),
        CustomBadge(
            id = "badge_celestial",
            name = "Celestial Seeker",
            description = "Witnessed a Celestial Arrow in flight",
            iconKey = "celestial",
            autoTrigger = "CELESTIAL_ARROW",
            createdByUid = "bbuuiilol12",
            isActive = true
        ),
        CustomBadge(
            id = "badge_role_admin",
            name = "Yay admin",
            description = "Granted upon becoming an Admin",
            iconKey = "admin",
            autoTrigger = "ROLE_ADMIN",
            createdByUid = "bbuuiilol12",
            isActive = true
        ),
        CustomBadge(
            id = "badge_role_co_owner",
            name = "Um ok i guess",
            description = "Granted upon becoming a Co-Owner",
            iconKey = "co_owner",
            autoTrigger = "ROLE_CO_OWNER",
            createdByUid = "bbuuiilol12",
            isActive = true
        ),
        CustomBadge(
            id = "badge_role_owner",
            name = "You are the choosen one",
            description = "Granted upon becoming the Owner",
            iconKey = "owner",
            autoTrigger = "ROLE_OWNER",
            createdByUid = "bbuuiilol12",
            isActive = true
        )
    )

    private suspend fun saveGuestProfiles(list: List<LeaderboardEntry>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("userId", e.userId)
                put("username", e.username)
                put("usernameLower", e.usernameLower)
                put("accountType", e.accountType)
                put("role", e.role)
                put("level", e.level)
                put("money", e.money)
                put("diamond", e.diamond)
                put("rainbow", e.rainbow)
                put("voidCrystals", e.voidCrystals)
                put("amethyst", e.amethyst)
                put("celestial", e.celestial)
                put("highScore", e.highScore)
                put("bestCombo", e.bestCombo)
                put("matchWins", e.matchWins)
                put("arrowsSwiped", e.arrowsSwiped)
                put("countryCode", e.countryCode)
                put("equippedSkin", e.equippedSkin)
                put("unlockedSkins", JSONArray(e.unlockedSkins))
                put("badges", JSONArray(e.badges))
                put("achievements", JSONArray(e.achievements))
            })
        }
        context.swipeArrowDataStore.edit { it[Keys.GUEST_PROFILES_JSON] = arr.toString() }
    }

    private fun parseGuestProfiles(raw: String): List<LeaderboardEntry> {
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                LeaderboardEntry(
                    id = o.optString("id"),
                    userId = o.optString("userId"),
                    username = o.optString("username"),
                    usernameLower = o.optString("usernameLower"),
                    accountType = o.optString("accountType", "guest"),
                    role = o.optString("role", PlayerRole.PLAYER.name),
                    level = o.optLong("level", 1L),
                    money = o.optLong("money", 0L),
                    diamond = o.optLong("diamond", 0L),
                    rainbow = o.optLong("rainbow", 0L),
                    voidCrystals = o.optLong("voidCrystals", 0L),
                    amethyst = o.optLong("amethyst", 0L),
                    celestial = o.optLong("celestial", 0L),
                    highScore = o.optLong("highScore", 0L),
                    bestCombo = o.optLong("bestCombo", 0L),
                    matchWins = o.optLong("matchWins", 0L),
                    arrowsSwiped = o.optLong("arrowsSwiped", 0L),
                    countryCode = o.optString("countryCode", "US"),
                    equippedSkin = o.optString("equippedSkin", "classic_neon"),
                    unlockedSkins = jsonArrayToList(o.optJSONArray("unlockedSkins"), listOf("classic_neon")),
                    badges = jsonArrayToList(o.optJSONArray("badges"), emptyList()),
                    achievements = jsonArrayToList(o.optJSONArray("achievements"), emptyList()),
                    isPublic = true
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun persistBadges(list: List<CustomBadge>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(JSONObject().apply {
                put("id", b.id)
                put("name", b.name)
                put("description", b.description)
                put("iconKey", b.iconKey)
                if (b.imageData != null) put("imageData", b.imageData)
                put("autoTrigger", b.autoTrigger)
                put("createdByUid", b.createdByUid)
            })
        }
        context.swipeArrowDataStore.edit { it[Keys.CUSTOM_BADGES_JSON] = arr.toString() }
    }

    private fun parseBadges(raw: String): List<CustomBadge> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                CustomBadge(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    description = o.optString("description"),
                    iconKey = o.optString("iconKey", "gold"),
                    imageData = o.optString("imageData").takeIf { it.isNotBlank() },
                    autoTrigger = o.optString("autoTrigger", "NONE"),
                    createdByUid = o.optString("createdByUid", "bbuuiilol12"),
                    isActive = true
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun jsonArrayToList(arr: JSONArray?, fallback: List<String>): List<String> {
        if (arr == null) return fallback
        return (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
    }
}
