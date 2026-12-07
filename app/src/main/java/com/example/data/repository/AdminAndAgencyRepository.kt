package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Agency
import com.example.data.model.Announcement
import com.example.data.model.AuditLog
import com.example.data.model.GiftItem
import com.example.data.model.ReportItem
import com.example.data.model.UserProfile
import com.example.data.model.VoiceRoom
import com.example.data.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminAndAgencyRepository(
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
            ?: throw IllegalStateException("User must be signed in.")

    fun observeAgencies(): Flow<List<Agency>> =
        db.collection("agencies")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Agency::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.totalDiamonds }
            }

    suspend fun registerAgency(name: String, description: String, ownerName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("agencies").document()
        return try {
            require(name.trim().length in 2..60) { "Agency name must be 2-60 chars" }
            ref.set(
                mapOf(
                    "agencyId" to ref.id,
                    "name" to name.trim(),
                    "description" to description.trim().take(300),
                    "ownerUid" to uid,
                    "ownerName" to ownerName.take(40),
                    "commissionRate" to 10L,
                    "memberCount" to 1L,
                    "totalDiamonds" to 0L,
                    "verified" to false,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    // --- BLACK Super Admin Portal Streams & Mutations ---

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> =
        db.collection("users").snapshots()
            .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllWalletRequestsForAdmin(): Flow<List<WalletTransaction>> =
        db.collection("wallet_transactions").snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeAllReportsForAdmin(): Flow<List<ReportItem>> =
        db.collection("reports").snapshots()
            .map { it.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        db.collection("audit_logs").snapshots()
            .map { snap ->
                snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    private suspend fun writeAuditLog(action: String, details: String) {
        val uid = auth.currentUser?.uid ?: return
        db.collection("audit_logs").document().set(
            mapOf(
                "actorUid" to uid,
                "action" to action.take(100),
                "details" to details.take(400),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminSeedCatalogIfEmpty(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val existingGifts = db.collection("gifts").whereEqualTo("active", true).limit(1).get().await()
            if (existingGifts.isEmpty) {
                val starterGifts = listOf(
                    Triple("Snake Necklace", "Lucky", 180L),
                    Triple("Rose Bouquet", "Lucky", 400L),
                    Triple("Dazzling Ring", "Lucky", 777L),
                    Triple("Gilded Glitter", "Lucky", 1000L),
                    Triple("Gem Bow", "Lucky", 1000L),
                    Triple("Stardust Butterfly", "Lucky", 1200L),
                    Triple("Golden Heart", "Lucky", 1500L),
                    Triple("Pakistan Flag", "Country", 60000L),
                    Triple("Saudi Arabia Flag", "Country", 60000L),
                    Triple("Turkiye Flag", "Country", 60000L),
                    Triple("Egypt Flag", "Country", 60000L),
                    Triple("Black Crown", "Aristocracy", 60000L),
                    Triple("Middle East", "General", 1250000L),
                    Triple("Bay City", "General", 1600000L),
                    Triple("God of War", "General", 2000000L)
                )
                val batch = db.batch()
                starterGifts.forEachIndexed { idx, (name, cat, cost) ->
                    val ref = db.collection("gifts").document("gift_$idx")
                    batch.set(
                        ref,
                        mapOf(
                            "name" to name,
                            "category" to cat,
                            "coinCost" to cost,
                            "diamondValue" to cost,
                            "iconKey" to name.lowercase().replace(" ", "_"),
                            "animationKey" to "gold_burst",
                            "tagLabel" to if (cost >= 60000L) "VIP" else "HOT",
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val annRef = db.collection("announcements").document("welcome_black")
                batch.set(
                    annRef,
                    mapOf(
                        "text" to "BLACK VOICE CHAT — Hosted by BLACK. Welcome to the VIP Gold Lounge!",
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                writeAuditLog("SEED_CATALOG", "BLACK owner seeded initial gift catalog and announcement by $uid")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "gifts")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserRoleAndBan(targetUid: String, role: String, banned: Boolean): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "role" to role,
                    "banned" to banned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (role in listOf("super_admin", "admin", "owner")) {
                db.collection("admins").document(targetUid).set(
                    mapOf(
                        "userId" to targetUid,
                        "label" to role,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog("USER_ROLE_BAN", "Set $targetUid role=$role banned=$banned")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAdjustUserCoins(targetUid: String, deltaCoins: Long, reason: String): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "coins" to FieldValue.increment(deltaCoins),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("wallet_transactions").document().set(
                mapOf(
                    "userId" to targetUid,
                    "txType" to "admin_credit",
                    "amount" to kotlin.math.abs(deltaCoins).coerceAtLeast(1L),
                    "note" to "BLACK Admin adjustment ($deltaCoins): ${reason.take(120)}",
                    "status" to "completed",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("COIN_ADJUST", "Adjusted $targetUid coins by $deltaCoins: $reason")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewWalletRequest(tx: WalletTransaction, approve: Boolean): Result<Unit> {
        val path = "wallet_transactions/${tx.id}"
        return try {
            requireUserId()
            db.document(path).update("status", if (approve) "completed" else "rejected").await()
            if (approve) {
                val userRef = db.collection("users").document(tx.userId)
                when (tx.txType) {
                    "topup_request", "point_request" -> {
                        userRef.update(
                            mapOf(
                                "coins" to FieldValue.increment(tx.amount),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    "withdraw_request" -> {
                        val snap = userRef.get().await()
                        val diamonds = snap.getLong("diamonds") ?: 0L
                        val updated = (diamonds - tx.amount).coerceAtLeast(0L)
                        userRef.update(
                            mapOf(
                                "diamonds" to updated,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            writeAuditLog("REVIEW_TX", "${if (approve) "Approved" else "Rejected"} ${tx.txType} (${tx.amount}) for ${tx.userId}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCreateGift(name: String, category: String, coinCost: Long): Result<Unit> {
        val ref = db.collection("gifts").document()
        return try {
            requireUserId()
            ref.set(
                mapOf(
                    "name" to name.trim().take(50),
                    "category" to category.take(40),
                    "coinCost" to coinCost,
                    "diamondValue" to coinCost,
                    "iconKey" to name.trim().lowercase().replace(" ", "_").take(80),
                    "animationKey" to "gold_burst",
                    "tagLabel" to "NEW",
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("CREATE_GIFT", "Added gift $name ($coinCost coins)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun adminVerifyAgency(agencyId: String, verified: Boolean, commissionRate: Long): Result<Unit> {
        val path = "agencies/$agencyId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "verified" to verified,
                    "commissionRate" to commissionRate.coerceIn(0L, 80L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("VERIFY_AGENCY", "Updated agency $agencyId verified=$verified commission=$commissionRate%")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCloseRoom(roomId: String): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "status" to "closed",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("CLOSE_ROOM", "Force closed room $roomId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminPublishAnnouncement(text: String): Result<Unit> {
        val ref = db.collection("announcements").document()
        return try {
            requireUserId()
            ref.set(
                mapOf(
                    "text" to text.trim().take(240),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("PUBLISH_BANNER", "Published announcement: ${text.take(100)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(reportId: String, status: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.document(path).update("status", status).await()
            writeAuditLog("RESOLVE_REPORT", "Set report $reportId -> $status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
