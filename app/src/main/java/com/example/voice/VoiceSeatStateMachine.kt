package com.example.voice

import com.example.data.model.AppCatalogDefaults
import com.example.data.model.MicSeat

data class VoiceAudioState(
    val hasRecordAudioPermission: Boolean = false,
    val permissionPermanentlyDenied: Boolean = false,
    val rtcEngineInitialized: Boolean = false,
    val connectedPeerCount: Int = 0,
    val speakerEnabled: Boolean = true,
    val mySeatNumber: Int? = null,
    val mySeatSelfMuted: Boolean = false,
    val mySeatAdminMuted: Boolean = false,
    val engineError: String? = null
) {
    val isSeated: Boolean get() = mySeatNumber != null

    /**
     * Strict truth-in-audio rule: Microphone capture is active ONLY when OS RECORD_AUDIO
     * permission is granted, WebRTC PeerConnectionFactory audio track is initialized,
     * the user occupies an unlocked seat, and neither user nor admin muted the mic.
     */
    val isLocalMicLive: Boolean
        get() = hasRecordAudioPermission &&
            rtcEngineInitialized &&
            isSeated &&
            !mySeatSelfMuted &&
            !mySeatAdminMuted

    val audioStatusLabel: String
        get() = when {
            engineError != null -> "RTC Error: $engineError"
            !hasRecordAudioPermission -> "Mic permission required"
            !rtcEngineInitialized -> "Audio idle"
            isLocalMicLive -> "RTC Live (${connectedPeerCount} peers)"
            isSeated && mySeatAdminMuted -> "Muted by Host"
            isSeated && mySeatSelfMuted -> "Mic Muted (${connectedPeerCount} peers)"
            else -> "Listener (${connectedPeerCount} peers)"
        }
}

object VoiceSeatStateMachine {
    fun evaluateUserSeat(seats: List<MicSeat>, currentUid: String): MicSeat? =
        seats.firstOrNull { it.occupantUid == currentUid }

    fun canTakeSeat(seat: MicSeat, currentUid: String, isRoomManager: Boolean): Boolean {
        if (seat.occupantUid == currentUid) return false
        if (seat.occupantUid.isNotBlank()) return false
        return !seat.locked || isRoomManager
    }

    fun isValidSeatCapacity(capacity: Int): Boolean =
        capacity in AppCatalogDefaults.ALLOWED_SEAT_CAPACITIES

    fun computeAudioState(
        previous: VoiceAudioState,
        seats: List<MicSeat>,
        currentUid: String
    ): VoiceAudioState {
        val mySeat = evaluateUserSeat(seats, currentUid)
        return previous.copy(
            mySeatNumber = mySeat?.seatNumber?.toInt(),
            mySeatSelfMuted = mySeat?.selfMuted ?: false,
            mySeatAdminMuted = mySeat?.mutedByAdmin ?: false
        )
    }
}
