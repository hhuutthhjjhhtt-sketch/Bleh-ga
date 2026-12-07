package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CustomBadge
import com.example.model.DifficultyTier
import com.example.model.LeaderboardEntry
import com.example.model.MatchRoom
import com.example.model.PlayerRole
import com.example.model.UserPrivateProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeMyPrivateProfile(): Flow<UserPrivateProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(UserPrivateProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard_entries"
        emitAll(
            db.collection("leaderboard_entries")
                .whereEqualTo("isPublic", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomBadges(): Flow<List<CustomBadge>> = flow {
        val uid = requireUserId()
        val path = "custom_badges"
        emitAll(
            db.collection("custom_badges")
                .whereEqualTo("isActive", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomBadge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOpenMatchRooms(): Flow<List<MatchRoom>> = flow {
        val uid = requireUserId()
        val path = "match_rooms"
        emitAll(
            db.collection("match_rooms")
                .whereEqualTo("status", "WAITING")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatchRoom(roomId: String): Flow<MatchRoom?> = flow {
        val uid = requireUserId()
        val path = "match_rooms/$roomId"
        emitAll(
            db.collection("match_rooms").document(roomId)
                .snapshots()
                .map { snap -> snap.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getMyLeaderboardEntry(): Result<LeaderboardEntry?> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val path = "leaderboard_entries/$uid"
        return try {
            val snap = db.collection("leaderboard_entries").document(uid).get().await()
            val entry = snap.toObject(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val isOwnerEmail = user.isEmailVerified && user.email.equals("hhuutthhjjhhtt@gmail.com", ignoreCase = true)
            if (entry != null && isOwnerEmail && entry.playerRole != PlayerRole.OWNER) {
                adminGrantRole(uid, entry.usernameLower, PlayerRole.OWNER)
                Result.success(entry.copy(role = PlayerRole.OWNER.name))
            } else {
                Result.success(entry)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun isUsernameAvailable(username: String): Result<Boolean> {
        val lower = username.trim().lowercase()
        requireUserId()
        val path = "usernames/$lower"
        return try {
            val doc = db.collection("usernames").document(lower).get().await()
            Result.success(!doc.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun registerGooglePlayerProfile(
        username: String,
        countryCode: String,
        languageCode: String
    ): Result<LeaderboardEntry> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val clean = username.trim()
        val lower = clean.lowercase()
        val path = "leaderboard_entries/$uid"
        return try {
            val existingLock = db.collection("usernames").document(lower).get().await()
            if (existingLock.exists() && existingLock.getString("ownerUid") != uid) {
                return Result.failure(IllegalStateException("DUPLICATE_NAME"))
            }

            val isBootstrappedOwner = user.isEmailVerified && user.email.equals("hhuutthhjjhhtt@gmail.com", ignoreCase = true)
            val isOwnerHandle = lower == "bbuuiilol12"
            val assignedRole = if (isBootstrappedOwner || isOwnerHandle) PlayerRole.OWNER else PlayerRole.PLAYER

            val batch = db.batch()
            if (!existingLock.exists()) {
                batch.set(
                    db.collection("usernames").document(lower),
                    mapOf(
                        "ownerUid" to uid,
                        "username" to clean,
                        "accountType" to "google",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val userPayload = mapOf(
                "userId" to uid,
                "email" to user.email,
                "username" to clean,
                "usernameLower" to lower,
                "preferredLanguage" to languageCode,
                "countryCode" to countryCode,
                "soundEnabled" to true,
                "hapticsEnabled" to true,
                "lastDailyClaimDay" to 0L,
                "dailyStreak" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(db.collection("users").document(uid), userPayload)

            if (assignedRole != PlayerRole.PLAYER) {
                batch.set(
                    db.collection("staff_roles").document(uid),
                    mapOf(
                        "userId" to uid,
                        "usernameLower" to lower,
                        "role" to assignedRole.name,
                        "grantedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val lbPayload = mapOf(
                "userId" to uid,
                "username" to clean,
                "usernameLower" to lower,
                "accountType" to "google",
                "role" to assignedRole.name,
                "level" to 1L,
                "money" to 0L,
                "diamond" to 0L,
                "rainbow" to 0L,
                "voidCrystals" to 0L,
                "amethyst" to 0L,
                "celestial" to 0L,
                "highScore" to 0L,
                "bestCombo" to 0L,
                "matchWins" to 0L,
                "arrowsSwiped" to 0L,
                "countryCode" to countryCode,
                "equippedSkin" to "classic_neon",
                "unlockedSkins" to listOf("classic_neon"),
                "badges" to emptyList<String>(),
                "achievements" to emptyList<String>(),
                "isPublic" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(db.collection("leaderboard_entries").document(uid), lbPayload)
            batch.commit().await()

            Result.success(
                LeaderboardEntry(
                    id = uid,
                    userId = uid,
                    username = clean,
                    usernameLower = lower,
                    accountType = "google",
                    role = assignedRole.name,
                    countryCode = countryCode
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPlayerStats(entry: LeaderboardEntry): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val targetId = entry.id.ifBlank { uid }
        val path = "leaderboard_entries/$targetId"
        return try {
            db.collection("leaderboard_entries").document(targetId).update(
                mapOf(
                    "level" to entry.level.coerceIn(1L, 999999L),
                    "money" to entry.money.coerceAtLeast(0L),
                    "diamond" to entry.diamond.coerceAtLeast(0L),
                    "rainbow" to entry.rainbow.coerceAtLeast(0L),
                    "voidCrystals" to entry.voidCrystals.coerceAtLeast(0L),
                    "amethyst" to entry.amethyst.coerceAtLeast(0L),
                    "celestial" to entry.celestial.coerceAtLeast(0L),
                    "highScore" to entry.highScore.coerceAtLeast(0L),
                    "bestCombo" to entry.bestCombo.coerceAtLeast(0L),
                    "matchWins" to entry.matchWins.coerceAtLeast(0L),
                    "arrowsSwiped" to entry.arrowsSwiped.coerceAtLeast(0L),
                    "countryCode" to entry.countryCode,
                    "equippedSkin" to entry.equippedSkin,
                    "unlockedSkins" to entry.unlockedSkins.take(30),
                    "badges" to entry.badges.take(100),
                    "achievements" to entry.achievements.take(50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePrivateSettings(
        languageCode: String,
        countryCode: String,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        lastDailyClaimDay: Long? = null,
        dailyStreak: Long? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val payload = mutableMapOf<String, Any>(
                "preferredLanguage" to languageCode,
                "countryCode" to countryCode,
                "soundEnabled" to soundEnabled,
                "hapticsEnabled" to hapticsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (lastDailyClaimDay != null) payload["lastDailyClaimDay"] = lastDailyClaimDay
            if (dailyStreak != null) payload["dailyStreak"] = dailyStreak
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- STAFF / OWNER / CO-OWNER / ADMIN COMMANDS ---

    suspend fun adminUpdatePlayerStats(
        targetEntryId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        requireUserId()
        val path = "leaderboard_entries/$targetEntryId"
        return try {
            val fullPayload = updates.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            db.collection("leaderboard_entries").document(targetEntryId).update(fullPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminGrantRole(
        targetUserId: String,
        targetUsernameLower: String,
        newRole: PlayerRole
    ): Result<Unit> {
        val granterUid = requireUserId()
        val path = "staff_roles/$targetUserId"
        return try {
            val batch = db.batch()
            val roleDoc = db.collection("staff_roles").document(targetUserId)
            val existingRole = roleDoc.get().await()
            if (existingRole.exists()) {
                batch.update(
                    roleDoc,
                    mapOf(
                        "usernameLower" to targetUsernameLower,
                        "role" to newRole.name,
                        "grantedByUid" to granterUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    roleDoc,
                    mapOf(
                        "userId" to targetUserId,
                        "usernameLower" to targetUsernameLower,
                        "role" to newRole.name,
                        "grantedByUid" to granterUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                db.collection("leaderboard_entries").document(targetUserId),
                mapOf(
                    "role" to newRole.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCreateCustomBadge(badge: CustomBadge): Result<String> {
        val uid = requireUserId()
        val docRef = if (badge.id.isNotBlank()) {
            db.collection("custom_badges").document(badge.id)
        } else {
            db.collection("custom_badges").document()
        }
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                val payload = mapOf(
                    "name" to badge.name.take(40),
                    "description" to badge.description.take(200),
                    "iconKey" to badge.iconKey,
                    "imageData" to badge.imageData,
                    "autoTrigger" to badge.autoTrigger,
                    "isActive" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(payload).await()
            } else {
                val payload = mapOf(
                    "name" to badge.name.take(40),
                    "description" to badge.description.take(200),
                    "iconKey" to badge.iconKey,
                    "imageData" to badge.imageData,
                    "autoTrigger" to badge.autoTrigger,
                    "createdByUid" to uid,
                    "isActive" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteCustomBadge(badgeId: String): Result<Unit> {
        requireUserId()
        val path = "custom_badges/$badgeId"
        return try {
            db.collection("custom_badges").document(badgeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ONLINE MATCH ROOMS ---

    suspend fun createMatchRoom(
        hostProfile: LeaderboardEntry,
        difficulty: DifficultyTier,
        startLevel: Long,
        seed: Long
    ): Result<String> {
        val uid = requireUserId()
        val docRef = db.collection("match_rooms").document()
        return try {
            docRef.set(
                mapOf(
                    "hostUid" to uid,
                    "hostName" to hostProfile.username,
                    "hostLevel" to hostProfile.level.coerceIn(1L, 999_999L),
                    "hostRole" to hostProfile.playerRole.name,
                    "hostBadges" to hostProfile.badges.take(100),
                    "memberUids" to listOf(uid),
                    "difficulty" to difficulty.name,
                    "startLevel" to startLevel.coerceIn(1L, 500L),
                    "status" to "WAITING",
                    "hostScore" to 0L,
                    "guestScore" to 0L,
                    "hostRemovedIds" to emptyList<Long>(),
                    "guestRemovedIds" to emptyList<Long>(),
                    "seed" to seed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinMatchRoom(room: MatchRoom, guestProfile: LeaderboardEntry): Result<Unit> {
        val uid = requireUserId()
        val path = "match_rooms/${room.id}"
        return try {
            if (room.hostUid == uid) {
                return Result.failure(IllegalStateException("Wait for another real player to join your match!"))
            }
            db.collection("match_rooms").document(room.id).update(
                mapOf(
                    "guestUid" to uid,
                    "guestName" to guestProfile.username,
                    "guestLevel" to guestProfile.level.coerceIn(1L, 999_999L),
                    "guestRole" to guestProfile.playerRole.name,
                    "guestBadges" to guestProfile.badges.take(100),
                    "memberUids" to listOf(room.hostUid, uid),
                    "status" to "PLAYING",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMatchRoom(roomId: String): Result<Unit> {
        requireUserId()
        val path = "match_rooms/$roomId"
        return try {
            db.collection("match_rooms").document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMatchMove(
        room: MatchRoom,
        newScore: Long,
        removedArrowIds: List<Long>,
        lastArrowId: Long,
        finishMatch: Boolean = false
    ): Result<Unit> {
        val uid = requireUserId()
        val path = "match_rooms/${room.id}"
        return try {
            val isHost = room.hostUid == uid
            val payload = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isHost) {
                payload["hostScore"] = newScore.coerceAtLeast(0L)
                payload["hostRemovedIds"] = removedArrowIds.distinct().take(300)
                payload["hostLastArrowId"] = lastArrowId
            } else {
                payload["guestScore"] = newScore.coerceAtLeast(0L)
                payload["guestRemovedIds"] = removedArrowIds.distinct().take(300)
                payload["guestLastArrowId"] = lastArrowId
            }
            if (finishMatch) {
                val finalHostScore = if (isHost) newScore else room.hostScore
                val finalGuestScore = if (!isHost) newScore else room.guestScore
                payload["status"] = "FINISHED"
                val winner = when {
                    finalHostScore > finalGuestScore -> room.hostUid
                    finalGuestScore > finalHostScore -> room.guestUid
                    else -> uid
                }
                if (winner != null) payload["winnerUid"] = winner
            }
            db.collection("match_rooms").document(room.id).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
