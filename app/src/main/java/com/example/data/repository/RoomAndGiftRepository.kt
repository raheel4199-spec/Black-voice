package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AppCatalogDefaults
import com.example.data.model.GiftItem
import com.example.data.model.MicSeat
import com.example.data.model.RoomMember
import com.example.data.model.RoomMessage
import com.example.data.model.VoiceRoom
import com.example.data.model.WebRtcSignal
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

class RoomAndGiftRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing rooms.")

    fun observeLiveRooms(): Flow<List<VoiceRoom>> =
        db.collection("rooms")
            .whereEqualTo("status", "live")
            .snapshots()
            .map { snap ->
                snap.toObjects(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.onlineCount }
            }

    fun observeRoom(roomId: String): Flow<VoiceRoom?> =
        db.collection("rooms").document(roomId)
            .snapshots()
            .map { it.toObject(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeSeats(roomId: String): Flow<List<MicSeat>> =
        db.collection("rooms").document(roomId).collection("seats")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                snap.toObjects(MicSeat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.seatNumber }
            }

    fun observeMembers(roomId: String): Flow<List<RoomMember>> =
        db.collection("rooms").document(roomId).collection("members")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { !it.blacklisted }
            }

    fun observeMessages(roomId: String): Flow<List<RoomMessage>> =
        db.collection("rooms").document(roomId).collection("messages")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }

    fun observeActiveGifts(): Flow<List<GiftItem>> =
        db.collection("gifts")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(GiftItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.coinCost }
            }

    fun observeIncomingSignals(roomId: String, myUid: String): Flow<List<WebRtcSignal>> =
        db.collection("rooms").document(roomId).collection("signals")
            .whereEqualTo("roomId", roomId)
            .whereEqualTo("toUid", myUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(WebRtcSignal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun createRoom(
        title: String,
        topic: String,
        category: String,
        countryFlag: String,
        seatCapacity: Int,
        locked: Boolean,
        passwordCode: String,
        ownerName: String,
        ownerAvatar: String
    ): Result<String> {
        val roomRef = db.collection("rooms").document()
        return try {
            val uid = requireUserId()
            val validCap = if (seatCapacity in AppCatalogDefaults.ALLOWED_SEAT_CAPACITIES) seatCapacity else 15
            val numericId = (4100000 + (roomRef.id.hashCode() and 0x0FFFFF)).toString()
            val roomPayload = mapOf(
                "numericId" to numericId,
                "title" to title.trim().take(60).ifBlank { "BLACK VIP Room" },
                "topic" to topic.trim().take(200),
                "category" to category.take(30),
                "countryFlag" to countryFlag.take(16),
                "ownerUid" to uid,
                "ownerName" to ownerName.take(40).ifBlank { "Host" },
                "ownerAvatar" to ownerAvatar.take(500),
                "backgroundKey" to "black_gold_castle",
                "seatCapacity" to validCap.toLong(),
                "locked" to locked,
                "passwordCode" to passwordCode.take(12),
                "managerUids" to emptyList<String>(),
                "onlineCount" to 1L,
                "speakerCount" to 0L,
                "trophyCount" to 0L,
                "pkPercent" to 0L,
                "status" to "live",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef.set(roomPayload).await()

            // Seed seats 1..validCap in batch
            val batch = db.batch()
            for (i in 1..validCap) {
                val seatRef = roomRef.collection("seats").document("seat_$i")
                batch.set(
                    seatRef,
                    mapOf(
                        "roomId" to roomRef.id,
                        "seatNumber" to i.toLong(),
                        "occupantUid" to "",
                        "occupantName" to "",
                        "occupantAvatar" to "",
                        "locked" to false,
                        "mutedByAdmin" to false,
                        "selfMuted" to false,
                        "speaking" to false,
                        "giftHeat" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            // Welcome system message
            val msgRef = roomRef.collection("messages").document()
            batch.set(
                msgRef,
                mapOf(
                    "roomId" to roomRef.id,
                    "senderUid" to uid,
                    "senderName" to "BLACK VOICE CHAT",
                    "senderLevel" to 99L,
                    "messageType" to "system",
                    "content" to "Welcome to BLACK VOICE CHAT, please adhere to the room guidelines.",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(roomRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomPresence(roomId: String, displayName: String, avatarUrl: String, isOwner: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val memberRef = db.collection("rooms").document(roomId).collection("members").document(uid)
        return try {
            memberRef.set(
                mapOf(
                    "roomId" to roomId,
                    "userId" to uid,
                    "displayName" to displayName.take(40).ifBlank { "Member" },
                    "avatarUrl" to avatarUrl.take(500),
                    "role" to if (isOwner) "owner" else "member",
                    "blacklisted" to false,
                    "micRequested" to false,
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, memberRef.path)
            Result.failure(e)
        }
    }

    suspend fun requestMic(roomId: String, requested: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "rooms/$roomId/members/$uid"
        return try {
            db.document(path).update("micRequested", requested).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun takeSeat(roomId: String, seatNumber: Int, userName: String, avatarUrl: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val seatRef = db.collection("rooms").document(roomId).collection("seats").document("seat_$seatNumber")
        return try {
            seatRef.update(
                mapOf(
                    "occupantUid" to uid,
                    "occupantName" to userName.take(40),
                    "occupantAvatar" to avatarUrl.take(500),
                    "selfMuted" to false,
                    "speaking" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, seatRef.path)
            Result.failure(e)
        }
    }

    suspend fun leaveSeat(roomId: String, seatNumber: Int): Result<Unit> {
        val seatRef = db.collection("rooms").document(roomId).collection("seats").document("seat_$seatNumber")
        return try {
            requireUserId()
            seatRef.update(
                mapOf(
                    "occupantUid" to "",
                    "occupantName" to "",
                    "occupantAvatar" to "",
                    "selfMuted" to false,
                    "speaking" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, seatRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateMyMicMute(roomId: String, seatNumber: Int, muted: Boolean, speaking: Boolean): Result<Unit> {
        val seatRef = db.collection("rooms").document(roomId).collection("seats").document("seat_$seatNumber")
        return try {
            requireUserId()
            seatRef.update(
                mapOf(
                    "selfMuted" to muted,
                    "speaking" to speaking,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, seatRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleSeatLock(roomId: String, seatNumber: Int, locked: Boolean): Result<Unit> {
        val seatRef = db.collection("rooms").document(roomId).collection("seats").document("seat_$seatNumber")
        return try {
            requireUserId()
            seatRef.update(
                mapOf(
                    "locked" to locked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, seatRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminMuteSeat(roomId: String, seatNumber: Int, mutedByAdmin: Boolean): Result<Unit> {
        val seatRef = db.collection("rooms").document(roomId).collection("seats").document("seat_$seatNumber")
        return try {
            requireUserId()
            seatRef.update(
                mapOf(
                    "mutedByAdmin" to mutedByAdmin,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, seatRef.path)
            Result.failure(e)
        }
    }

    suspend fun assignUserToSeat(roomId: String, seatNumber: Int, targetUid: String, targetName: String, targetAvatar: String): Result<Unit> {
        val seatRef = db.collection("rooms").document(roomId).collection("seats").document("seat_$seatNumber")
        return try {
            requireUserId()
            seatRef.update(
                mapOf(
                    "occupantUid" to targetUid,
                    "occupantName" to targetName.take(40),
                    "occupantAvatar" to targetAvatar.take(500),
                    "locked" to false,
                    "selfMuted" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("rooms").document(roomId).collection("members").document(targetUid)
                .update("micRequested", false).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, seatRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomSettings(
        roomId: String,
        title: String,
        topic: String,
        backgroundKey: String,
        locked: Boolean,
        passwordCode: String,
        newSeatCapacity: Int,
        currentSeatCount: Int
    ): Result<Unit> {
        val roomRef = db.collection("rooms").document(roomId)
        return try {
            requireUserId()
            val validCap = if (newSeatCapacity in AppCatalogDefaults.ALLOWED_SEAT_CAPACITIES) newSeatCapacity else 15
            roomRef.update(
                mapOf(
                    "title" to title.trim().take(60),
                    "topic" to topic.trim().take(200),
                    "backgroundKey" to backgroundKey.take(80),
                    "locked" to locked,
                    "passwordCode" to passwordCode.take(12),
                    "seatCapacity" to validCap.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (validCap > currentSeatCount) {
                val batch = db.batch()
                for (i in (currentSeatCount + 1)..validCap) {
                    val seatRef = roomRef.collection("seats").document("seat_$i")
                    batch.set(
                        seatRef,
                        mapOf(
                            "roomId" to roomId,
                            "seatNumber" to i.toLong(),
                            "occupantUid" to "",
                            "occupantName" to "",
                            "occupantAvatar" to "",
                            "locked" to false,
                            "mutedByAdmin" to false,
                            "selfMuted" to false,
                            "speaking" to false,
                            "giftHeat" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendRoomMessage(
        roomId: String,
        senderName: String,
        senderLevel: Long,
        messageType: String,
        content: String,
        emojiKey: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("rooms").document(roomId).collection("messages").document()
        return try {
            val payload = mapOf(
                "roomId" to roomId,
                "senderUid" to uid,
                "senderName" to senderName.take(40),
                "senderLevel" to senderLevel,
                "messageType" to messageType,
                "content" to content.trim().take(400),
                "emojiKey" to emojiKey,
                "comboCount" to 1L,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun sendGift(
        roomId: String,
        senderName: String,
        senderLevel: Long,
        gift: GiftItem,
        quantity: Int,
        targetUid: String,
        targetName: String,
        targetSeatNumber: Int?
    ): Result<Unit> {
        val senderUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val totalCost = gift.coinCost * quantity.toLong()
        val totalDiamonds = gift.diamondValue * quantity.toLong()
        val senderRef = db.collection("users").document(senderUid)
        return try {
            val senderSnap = senderRef.get().await()
            val currentCoins = senderSnap.getLong("coins") ?: 0L
            require(currentCoins >= totalCost) { "Insufficient coins ($currentCoins < $totalCost)" }

            senderRef.update(
                mapOf(
                    "coins" to (currentCoins - totalCost),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (targetUid.isNotBlank() && targetUid != senderUid && totalDiamonds > 0L) {
                db.collection("users").document(targetUid).update(
                    mapOf(
                        "diamonds" to FieldValue.increment(totalDiamonds),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (targetSeatNumber != null) {
                db.collection("rooms").document(roomId).collection("seats")
                    .document("seat_$targetSeatNumber")
                    .update(
                        mapOf(
                            "giftHeat" to FieldValue.increment(totalCost),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            db.collection("rooms").document(roomId).update(
                mapOf(
                    "trophyCount" to FieldValue.increment(totalCost),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("rooms").document(roomId).collection("messages").document().set(
                mapOf(
                    "roomId" to roomId,
                    "senderUid" to senderUid,
                    "senderName" to senderName.take(40),
                    "senderLevel" to senderLevel,
                    "messageType" to "gift",
                    "content" to "$senderName sent ${gift.name} x$quantity to $targetName",
                    "giftId" to gift.id,
                    "comboCount" to quantity.toLong(),
                    "targetName" to targetName.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("wallet_transactions").document().set(
                mapOf(
                    "userId" to senderUid,
                    "counterpartyUid" to targetUid.ifBlank { null },
                    "txType" to "gift_sent",
                    "amount" to totalCost,
                    "note" to "${gift.name} x$quantity to $targetName",
                    "status" to "completed",
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "rooms/$roomId/gifts")
            Result.failure(e)
        }
    }

    suspend fun sendWebRtcSignal(
        roomId: String,
        toUid: String,
        signalType: String,
        payload: String,
        sdpMid: String? = null,
        sdpMLineIndex: Int? = null
    ): Result<Unit> {
        val fromUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("rooms").document(roomId).collection("signals").document()
        return try {
            val map = mapOf(
                "roomId" to roomId,
                "fromUid" to fromUid,
                "toUid" to toUid,
                "signalType" to signalType,
                "payload" to payload.take(19500),
                "sdpMid" to sdpMid,
                "sdpMLineIndex" to sdpMLineIndex?.toLong(),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(map).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteWebRtcSignal(roomId: String, signalId: String): Result<Unit> {
        val path = "rooms/$roomId/signals/$signalId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
