package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ArrowMazeGenerator
import com.example.model.CustomBadge
import com.example.model.DifficultyTier
import com.example.model.GameEvent
import com.example.model.LeaderboardEntry
import com.example.model.MatchParticipant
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

    fun observeMatchParticipants(roomId: String): Flow<List<MatchParticipant>> = flow {
        val uid = requireUserId()
        val path = "match_rooms/$roomId/participants"
        emitAll(
            db.collection("match_rooms").document(roomId)
                .collection("participants")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.joinedAt?.toDate()?.time ?: 0L }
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

    suspend fun getMyLeaderboardEntry(): Result<LeaderboardEntry?> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val path = "leaderboard_entries/$uid"
        return try {
            val snap = db.collection("leaderboard_entries").document(uid).get().await()
            val entry = snap.toObject(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val isOwnerEmail = user.isEmailVerified && user.email.equals("hhuutthhjjhhtt@gmail.com", ignoreCase = true)
            if (entry != null) {
                val effectiveRole = if (isOwnerEmail) PlayerRole.OWNER else entry.playerRole
                val ensuredBadges = PlayerRole.withRoleBadge(effectiveRole, entry.badges)
                val updated = entry.copy(role = effectiveRole.name, badges = ensuredBadges)
                if (effectiveRole != entry.playerRole) {
                    adminGrantRole(uid, entry.usernameLower, effectiveRole, ensuredBadges)
                } else if (ensuredBadges != entry.badges) {
                    syncPlayerStats(updated)
                }
                Result.success(updated)
            } else {
                Result.success(null)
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
            val assignedBadges = PlayerRole.withRoleBadge(assignedRole, emptyList())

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
                "badges" to assignedBadges,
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
                    badges = assignedBadges,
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
        newRole: PlayerRole,
        updatedBadges: List<String>? = null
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
            val lbPatch = mutableMapOf<String, Any>(
                "role" to newRole.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (updatedBadges != null) {
                lbPatch["badges"] = updatedBadges.take(100)
            }
            batch.update(
                db.collection("leaderboard_entries").document(targetUserId),
                lbPatch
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
        seed: Long,
        maxPlayers: Int = 2,
        activeEvent: GameEvent = GameEvent.NONE
    ): Result<String> {
        val uid = requireUserId()
        val docRef = db.collection("match_rooms").document()
        val partRef = docRef.collection("participants").document(uid)
        val safeMaxPlayers = maxPlayers.toLong().coerceIn(2L, 6L)
        val safeStartLvl = startLevel.coerceIn(1L, 9999L)
        val baseDuration = ArrowMazeGenerator.computeMatchDurationSeconds(safeStartLvl, difficulty).toLong()
        return try {
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "hostUid" to uid,
                    "hostName" to hostProfile.username,
                    "hostLevel" to hostProfile.level.coerceIn(1L, 999_999L),
                    "hostRole" to hostProfile.playerRole.name,
                    "hostBadges" to hostProfile.badges.take(100),
                    "memberUids" to listOf(uid),
                    "maxPlayers" to safeMaxPlayers,
                    "difficulty" to difficulty.name,
                    "startLevel" to safeStartLvl,
                    "currentLevel" to safeStartLvl,
                    "durationSec" to baseDuration,
                    "bonusSecondsTotal" to 0L,
                    "startedAtMillis" to 0L,
                    "activeEvent" to activeEvent.name,
                    "status" to "WAITING",
                    "hostScore" to 0L,
                    "guestScore" to 0L,
                    "hostRemovedIds" to emptyList<Long>(),
                    "guestRemovedIds" to emptyList<Long>(),
                    "seed" to seed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                partRef,
                mapOf(
                    "userId" to uid,
                    "username" to hostProfile.username,
                    "level" to hostProfile.level.coerceIn(1L, 999_999L),
                    "role" to hostProfile.playerRole.name,
                    "badges" to hostProfile.badges.take(100),
                    "score" to 0L,
                    "removedIds" to emptyList<Long>(),
                    "clearedBoard" to false,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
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
            if (room.hostUid == uid || room.memberUids.contains(uid)) {
                return Result.success(Unit)
            }
            val roomRef = db.collection("match_rooms").document(room.id)
            val partRef = roomRef.collection("participants").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                val currentStatus = snap.getString("status") ?: "WAITING"
                if (currentStatus != "WAITING") {
                    throw IllegalStateException("Match already started!")
                }
                @Suppress("UNCHECKED_CAST")
                val existingMembers = (snap.get("memberUids") as? List<String>).orEmpty()
                val maxP = (snap.getLong("maxPlayers") ?: 2L).toInt().coerceIn(2, 6)
                if (existingMembers.contains(uid)) {
                    return@runTransaction null
                }
                if (existingMembers.size >= maxP) {
                    throw IllegalStateException("Room is full ($maxP/$maxP players)")
                }
                val newMembers = existingMembers + uid
                val nextStatus = if (newMembers.size >= maxP) "PLAYING" else "WAITING"
                val roomUpdates = mutableMapOf<String, Any>(
                    "memberUids" to newMembers,
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (nextStatus == "PLAYING") {
                    roomUpdates["startedAtMillis"] = System.currentTimeMillis()
                }
                if (snap.getString("guestUid").isNullOrBlank()) {
                    roomUpdates["guestUid"] = uid
                    roomUpdates["guestName"] = guestProfile.username
                    roomUpdates["guestLevel"] = guestProfile.level.coerceIn(1L, 999_999L)
                    roomUpdates["guestRole"] = guestProfile.playerRole.name
                    roomUpdates["guestBadges"] = guestProfile.badges.take(100)
                }
                tx.update(roomRef, roomUpdates)
                tx.set(
                    partRef,
                    mapOf(
                        "userId" to uid,
                        "username" to guestProfile.username,
                        "level" to guestProfile.level.coerceIn(1L, 999_999L),
                        "role" to guestProfile.playerRole.name,
                        "badges" to guestProfile.badges.take(100),
                        "score" to 0L,
                        "removedIds" to emptyList<Long>(),
                        "clearedBoard" to false,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startOnlineMatchNow(room: MatchRoom): Result<Unit> {
        val uid = requireUserId()
        val path = "match_rooms/${room.id}"
        return try {
            if (room.hostUid != uid) {
                return Result.failure(IllegalStateException("Only the host can start the match early."))
            }
            if (room.memberUids.size < 2) {
                return Result.failure(IllegalStateException("Wait for at least 1 real player to join first!"))
            }
            db.collection("match_rooms").document(room.id).update(
                mapOf(
                    "status" to "PLAYING",
                    "startedAtMillis" to System.currentTimeMillis(),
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

    suspend fun updateMatchRoomEvent(roomId: String, event: GameEvent): Result<Unit> {
        requireUserId()
        val path = "match_rooms/$roomId"
        return try {
            db.collection("match_rooms").document(roomId).update(
                mapOf(
                    "activeEvent" to event.name,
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
        levelClearedThisMove: Boolean = false
    ): Result<Boolean> {
        val uid = requireUserId()
        val path = "match_rooms/${room.id}/participants/$uid"
        return try {
            val safeScore = newScore.coerceAtLeast(0L)
            val safeRemoved = removedArrowIds.distinct().take(300)
            val roomRef = db.collection("match_rooms").document(room.id)
            val partRef = roomRef.collection("participants").document(uid)

            var allScreensCompleted = false
            val batch = db.batch()
            if (levelClearedThisMove) {
                val partSnaps = roomRef.collection("participants").get().await()
                val allParts = partSnaps.toObjects(MatchParticipant::class.java)
                val memberIds = room.memberUids.ifEmpty { allParts.map { it.userId } }
                allScreensCompleted = memberIds.isNotEmpty() && memberIds.all { memberId ->
                    if (memberId == uid) true else allParts.firstOrNull { it.userId == memberId }?.clearedBoard == true
                }
            }

            if (allScreensCompleted) {
                val curLevel = room.currentLevel.coerceAtLeast(room.startLevel)
                val nextLevel = (curLevel + 1L).coerceAtMost(9999L)
                val bonusSec = DifficultyTier.fromRaw(room.difficulty).levelClearBonusSec.toLong()
                val nextSeed = room.seed + 7919L
                batch.update(
                    partRef,
                    mapOf(
                        "score" to safeScore,
                        "removedIds" to emptyList<Long>(),
                        "lastArrowId" to null,
                        "clearedBoard" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                room.memberUids.filter { it != uid }.forEach { otherUid ->
                    batch.update(
                        roomRef.collection("participants").document(otherUid),
                        mapOf(
                            "removedIds" to emptyList<Long>(),
                            "lastArrowId" to null,
                            "clearedBoard" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val roomAdvancePatch = mutableMapOf<String, Any?>(
                    "currentLevel" to nextLevel,
                    "bonusSecondsTotal" to (room.bonusSecondsTotal + bonusSec),
                    "seed" to nextSeed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (room.hostUid == uid) {
                    roomAdvancePatch["hostScore"] = safeScore
                    roomAdvancePatch["hostRemovedIds"] = emptyList<Long>()
                    roomAdvancePatch["hostLastArrowId"] = null
                } else if (room.guestUid == uid) {
                    roomAdvancePatch["guestScore"] = safeScore
                    roomAdvancePatch["guestRemovedIds"] = emptyList<Long>()
                    roomAdvancePatch["guestLastArrowId"] = null
                }
                batch.update(roomRef, roomAdvancePatch)
            } else {
                batch.update(
                    partRef,
                    mapOf(
                        "score" to safeScore,
                        "removedIds" to safeRemoved,
                        "lastArrowId" to lastArrowId,
                        "clearedBoard" to levelClearedThisMove,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val roomPatch = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                var shouldPatchRoom = false
                if (room.hostUid == uid) {
                    roomPatch["hostScore"] = safeScore
                    roomPatch["hostRemovedIds"] = safeRemoved
                    roomPatch["hostLastArrowId"] = lastArrowId
                    shouldPatchRoom = true
                } else if (room.guestUid == uid) {
                    roomPatch["guestScore"] = safeScore
                    roomPatch["guestRemovedIds"] = safeRemoved
                    roomPatch["guestLastArrowId"] = lastArrowId
                    shouldPatchRoom = true
                }
                if (shouldPatchRoom) {
                    batch.update(roomRef, roomPatch)
                }
            }
            batch.commit().await()
            Result.success(allScreensCompleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun finishOnlineMatchByTimeout(room: MatchRoom, participants: List<MatchParticipant>): Result<Unit> {
        requireUserId()
        val path = "match_rooms/${room.id}"
        return try {
            if (room.status != "PLAYING") return Result.success(Unit)
            val topPlayer = participants.maxByOrNull { it.score }
            val winnerUid = topPlayer?.userId ?: room.hostUid
            db.collection("match_rooms").document(room.id).update(
                mapOf(
                    "status" to "FINISHED",
                    "winnerUid" to winnerUid,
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
}
