package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Announcement
import com.example.data.model.AppCatalogDefaults
import com.example.data.model.FriendRequest
import com.example.data.model.GroupMessage
import com.example.data.model.PrivateGroup
import com.example.data.model.ProfileVisitor
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AuthAndProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    suspend fun ensureProfileInitialized(user: FirebaseUser): Result<UserProfile> {
        val docPath = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val isBlackOwner = user.isEmailVerified && user.email == AppCatalogDefaults.SUPER_ADMIN_EMAIL
            if (!snap.exists()) {
                val numericId = (4000000 + (uid.hashCode() and 0x0FFFFF)).toString()
                val initialName = if (isBlackOwner) AppCatalogDefaults.OWNER_DISPLAY_NAME else (user.displayName?.take(36)?.ifBlank { "Member" } ?: "Member")
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to initialName,
                    "avatarUrl" to (user.photoUrl?.toString()?.take(500) ?: ""),
                    "frameId" to if (isBlackOwner) "owner_crown" else "gold_classic",
                    "bio" to if (isBlackOwner) "Founder & Owner of BLACK VOICE CHAT" else "Welcome to BLACK VOICE CHAT",
                    "numericId" to numericId,
                    "level" to if (isBlackOwner) 99L else 1L,
                    "xp" to 0L,
                    "vipLevel" to if (isBlackOwner) 10L else 0L,
                    "nobleTier" to if (isBlackOwner) "Owner" else "None",
                    "coins" to if (isBlackOwner) 1_000_000L else 1_000L,
                    "diamonds" to 0L,
                    "agencyId" to "",
                    "role" to if (isBlackOwner) "owner" else "member",
                    "banned" to false,
                    "searchable" to true,
                    "adultConfirmed" to false,
                    "hideVisitors" to false,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
            }
            // Write isolated PII record
            val email = user.email ?: ""
            db.collection("users").document(uid).collection("private").document("account")
                .set(
                    mapOf(
                        "userId" to uid,
                        "email" to email,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            val loaded = userRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(id = uid, userId = uid, displayName = if (isBlackOwner) "BLACK" else "Member")
            Result.success(loaded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeDiscoverableUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .whereEqualTo("searchable", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.level }
            }

    fun observeAnnouncements(): Flow<List<Announcement>> =
        db.collection("announcements")
            .whereEqualTo("active", true)
            .snapshots()
            .map { it.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMyWalletTransactions(uid: String): Flow<List<WalletTransaction>> =
        db.collection("wallet_transactions")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeVisitors(uid: String): Flow<List<ProfileVisitor>> =
        db.collection("users").document(uid).collection("visitors")
            .snapshots()
            .map { snap ->
                snap.toObjects(ProfileVisitor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.visitedAt?.seconds ?: 0L }
            }

    suspend fun recordProfileVisit(targetUid: String, visitorName: String): Result<Unit> {
        val myUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (myUid == targetUid) return Result.success(Unit)
        val path = "users/$targetUid/visitors/$myUid"
        return try {
            db.document(path).set(
                mapOf(
                    "visitorUid" to myUid,
                    "visitorName" to visitorName.take(40).ifBlank { "Member" },
                    "visitedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        bio: String,
        avatarUrl: String,
        frameId: String,
        hideVisitors: Boolean,
        adultConfirmed: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            require(displayName.trim().length in 1..40) { "Display name must be 1-40 characters" }
            require(bio.length <= 250) { "Bio must be <= 250 characters" }
            db.document(path).update(
                mapOf(
                    "displayName" to displayName.trim(),
                    "bio" to bio.trim(),
                    "avatarUrl" to avatarUrl.take(500),
                    "frameId" to frameId.take(64),
                    "hideVisitors" to hideVisitors,
                    "adultConfirmed" to adultConfirmed,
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

    suspend fun submitWalletOrPointRequest(
        txType: String,
        amount: Long,
        paymentMethod: String,
        note: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("wallet_transactions").document()
        return try {
            require(txType in listOf("topup_request", "withdraw_request", "point_request")) { "Invalid request type" }
            require(amount in 1L..100_000_000L) { "Amount out of bounds" }
            val payload = mapOf(
                "userId" to uid,
                "txType" to txType,
                "amount" to amount,
                "paymentMethod" to paymentMethod.take(60),
                "note" to note.take(200),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun playVirtualGame(gameName: String, entryPoints: Long, wonPoints: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userRef = db.collection("users").document(uid)
        val txRef = db.collection("wallet_transactions").document()
        return try {
            val snap = userRef.get().await()
            val currentCoins = snap.getLong("coins") ?: 0L
            require(currentCoins >= entryPoints) { "Insufficient virtual coins" }
            // Client cannot increase own coins directly under zero-trust rules; deduct entry cost and log reward claim if won
            val newCoins = (currentCoins - entryPoints).coerceAtLeast(0L)
            userRef.update(
                mapOf(
                    "coins" to newCoins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            txRef.set(
                mapOf(
                    "userId" to uid,
                    "txType" to "game_entry",
                    "amount" to entryPoints,
                    "note" to "$gameName virtual round (result: $wonPoints pts)",
                    "status" to "completed",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    fun observeIncomingFriendRequests(uid: String): Flow<List<FriendRequest>> =
        db.collection("friend_requests")
            .whereEqualTo("toUid", uid)
            .snapshots()
            .map { it.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    suspend fun sendFriendRequest(toUid: String, fromName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("friend_requests").document()
        return try {
            ref.set(
                mapOf(
                    "fromUid" to uid,
                    "toUid" to toUid,
                    "fromName" to fromName.take(40).ifBlank { "Member" },
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun respondFriendRequest(requestId: String, accept: Boolean): Result<Unit> {
        val path = "friend_requests/$requestId"
        return try {
            requireUserId()
            db.document(path).update("status", if (accept) "accepted" else "declined").await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyGroups(uid: String): Flow<List<PrivateGroup>> =
        db.collection("private_groups")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { it.toObjects(PrivateGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    suspend fun createPrivateGroup(name: String, memberUids: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("private_groups").document()
        return try {
            val allMembers = (listOf(uid) + memberUids).distinct().take(50)
            ref.set(
                mapOf(
                    "name" to name.trim().take(60),
                    "ownerUid" to uid,
                    "memberUids" to allMembers,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeGroupMessages(groupId: String): Flow<List<GroupMessage>> =
        db.collection("private_groups").document(groupId).collection("messages")
            .snapshots()
            .map { snap ->
                snap.toObjects(GroupMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }

    suspend fun sendGroupMessage(groupId: String, senderName: String, content: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("private_groups").document(groupId).collection("messages").document()
        return try {
            ref.set(
                mapOf(
                    "groupId" to groupId,
                    "senderUid" to uid,
                    "senderName" to senderName.take(40),
                    "content" to content.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(targetUid: String, reason: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("reports").document()
        return try {
            ref.set(
                mapOf(
                    "reporterUid" to uid,
                    "targetUid" to targetUid,
                    "reason" to reason.trim().take(300),
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }
}
