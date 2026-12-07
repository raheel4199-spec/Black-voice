package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.AppCatalogDefaults
import com.example.data.model.GiftItem
import com.example.data.model.MicSeat
import com.example.data.model.RoomMember
import com.example.data.model.RoomMessage
import com.example.data.model.VoiceRoom
import com.example.data.repository.RoomAndGiftRepository
import com.example.voice.VoiceAudioState
import com.example.voice.VoiceForegroundService
import com.example.voice.VoiceSeatStateMachine
import com.example.voice.WebRtcVoiceEngine
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class GiftStageBurst(
    val id: String,
    val giftName: String,
    val senderName: String,
    val targetName: String,
    val quantity: Int,
    val coinCost: Long
)

class RoomViewModel(
    private val appContext: Context,
    val roomId: String,
    val currentUserId: String,
    private val roomRepo: RoomAndGiftRepository
) : ViewModel() {

    val roomState: StateFlow<UiState<VoiceRoom?>> =
        roomRepo.observeRoom(roomId)
            .toUiStateFlow(viewModelScope, "Failed to observe room")

    val seatsState: StateFlow<UiState<List<MicSeat>>> =
        roomRepo.observeSeats(roomId)
            .toUiStateFlow(viewModelScope, "Failed to observe mic seats")

    val membersState: StateFlow<UiState<List<RoomMember>>> =
        roomRepo.observeMembers(roomId)
            .toUiStateFlow(viewModelScope, "Failed to observe members")

    val messagesState: StateFlow<UiState<List<RoomMessage>>> =
        roomRepo.observeMessages(roomId)
            .toUiStateFlow(viewModelScope, "Failed to observe room chat")

    val giftsState: StateFlow<UiState<List<GiftItem>>> =
        roomRepo.observeActiveGifts()
            .toUiStateFlow(viewModelScope, "Failed to observe gift catalog")

    private val _audioState = MutableStateFlow(VoiceAudioState())
    val audioState: StateFlow<VoiceAudioState> = _audioState.asStateFlow()

    private val _activeGiftBurst = MutableStateFlow<GiftStageBurst?>(null)
    val activeGiftBurst: StateFlow<GiftStageBurst?> = _activeGiftBurst.asStateFlow()

    private val _roomNotice = MutableStateFlow<String?>(null)
    val roomNotice: StateFlow<String?> = _roomNotice.asStateFlow()

    private val webRtcEngine = WebRtcVoiceEngine(
        context = appContext,
        myUid = currentUserId,
        onSendSignal = { toUid, type, payload, sdpMid, sdpMLineIndex ->
            roomRepo.sendWebRtcSignal(roomId, toUid, type, payload, sdpMid, sdpMLineIndex)
        },
        onConsumeSignal = { signalId ->
            roomRepo.deleteWebRtcSignal(roomId, signalId)
        }
    )

    private var lastObservedRoomTitle: String = "BLACK VOICE CHAT"
    private var lastSeenGiftMsgId: String? = null

    init {
        // Observe WebRTC peer count & errors from engine
        viewModelScope.launch {
            webRtcEngine.engineReady.collectLatest { ready ->
                _audioState.value = _audioState.value.copy(rtcEngineInitialized = ready)
                syncHardwareAudioAndNotification()
            }
        }
        viewModelScope.launch {
            webRtcEngine.connectedPeerCount.collectLatest { count ->
                _audioState.value = _audioState.value.copy(connectedPeerCount = count)
            }
        }
        viewModelScope.launch {
            webRtcEngine.lastError.collectLatest { err ->
                _audioState.value = _audioState.value.copy(engineError = err)
            }
        }
        // Observe seats to reconcile local user seat & active WebRTC peer mesh
        viewModelScope.launch {
            seatsState.collectLatest { state ->
                if (state is UiState.Success) {
                    val seats = state.data
                    _audioState.value = VoiceSeatStateMachine.computeAudioState(
                        previous = _audioState.value,
                        seats = seats,
                        currentUid = currentUserId
                    )
                    val seatedPeerUids = seats.mapNotNull { seat ->
                        seat.occupantUid.takeIf { it.isNotBlank() && it != currentUserId }
                    }.toSet()
                    webRtcEngine.syncPeers(seatedPeerUids)
                    syncHardwareAudioAndNotification()
                }
            }
        }
        // Observe room title for foreground notification
        viewModelScope.launch {
            roomState.collectLatest { state ->
                if (state is UiState.Success && state.data != null) {
                    lastObservedRoomTitle = state.data.title
                }
            }
        }
        // Observe incoming WebRTC signals
        viewModelScope.launch {
            roomRepo.observeIncomingSignals(roomId, currentUserId).collectLatest { signals ->
                webRtcEngine.handleIncomingSignals(signals)
            }
        }
        // Trigger gift animation stage when a new gift message arrives
        viewModelScope.launch {
            messagesState.collectLatest { state ->
                if (state is UiState.Success) {
                    val newestGift = state.data.lastOrNull { it.messageType == "gift" }
                    if (newestGift != null && newestGift.id != lastSeenGiftMsgId) {
                        if (lastSeenGiftMsgId != null) {
                            _activeGiftBurst.value = GiftStageBurst(
                                id = newestGift.id,
                                giftName = newestGift.content,
                                senderName = newestGift.senderName,
                                targetName = newestGift.targetName ?: "All",
                                quantity = newestGift.comboCount.toInt(),
                                coinCost = 0L
                            )
                        }
                        lastSeenGiftMsgId = newestGift.id
                    }
                }
            }
        }
    }

    fun joinRoomPresence(displayName: String, avatarUrl: String, isOwner: Boolean) {
        viewModelScope.launch {
            roomRepo.joinRoomPresence(roomId, displayName, avatarUrl, isOwner)
        }
    }

    fun onRecordAudioPermissionChanged(granted: Boolean, permanentlyDenied: Boolean = false) {
        _audioState.value = _audioState.value.copy(
            hasRecordAudioPermission = granted,
            permissionPermanentlyDenied = permanentlyDenied
        )
        if (granted) {
            webRtcEngine.initialize(_audioState.value.speakerEnabled)
        }
        syncHardwareAudioAndNotification()
    }

    fun toggleSpeaker() {
        val next = !_audioState.value.speakerEnabled
        _audioState.value = _audioState.value.copy(speakerEnabled = next)
        webRtcEngine.setSpeakerphoneEnabled(next)
        syncHardwareAudioAndNotification()
    }

    fun toggleMyMicMute() {
        val state = _audioState.value
        val seatNum = state.mySeatNumber
        if (seatNum == null) {
            _roomNotice.value = "Tap an empty seat to step onto the mic first"
            return
        }
        if (!state.hasRecordAudioPermission) {
            _roomNotice.value = "Grant Microphone permission to enable voice transmission"
            return
        }
        if (state.mySeatAdminMuted) {
            _roomNotice.value = "Muted by room host or admin"
            return
        }
        val nextMuted = !state.mySeatSelfMuted
        viewModelScope.launch {
            roomRepo.updateMyMicMute(roomId, seatNum, muted = nextMuted, speaking = !nextMuted)
                .onFailure { _roomNotice.value = it.localizedMessage ?: "Failed to update mic" }
        }
    }

    fun takeOrManageSeat(
        seat: MicSeat,
        userName: String,
        avatarUrl: String,
        isRoomManager: Boolean
    ) {
        viewModelScope.launch {
            when {
                seat.occupantUid == currentUserId -> {
                    roomRepo.leaveSeat(roomId, seat.seatNumber.toInt())
                }
                seat.occupantUid.isBlank() && (!seat.locked || isRoomManager) -> {
                    if (!_audioState.value.hasRecordAudioPermission) {
                        _roomNotice.value = "Grant Microphone permission to speak on mic seat #${seat.seatNumber}"
                    }
                    // Leave previous seat if already seated elsewhere
                    _audioState.value.mySeatNumber?.let { oldSeat ->
                        if (oldSeat != seat.seatNumber.toInt()) {
                            roomRepo.leaveSeat(roomId, oldSeat)
                        }
                    }
                    roomRepo.takeSeat(roomId, seat.seatNumber.toInt(), userName, avatarUrl)
                        .onFailure { _roomNotice.value = it.localizedMessage ?: "Could not take seat" }
                }
                seat.locked && !isRoomManager -> {
                    roomRepo.requestMic(roomId, true)
                    _roomNotice.value = "Seat #${seat.seatNumber} is locked. Mic request sent to Host."
                }
            }
        }
    }

    fun leaveCurrentSeat() {
        val seatNum = _audioState.value.mySeatNumber ?: return
        viewModelScope.launch {
            roomRepo.leaveSeat(roomId, seatNum)
        }
    }

    fun toggleSeatLock(seat: MicSeat) {
        viewModelScope.launch {
            roomRepo.toggleSeatLock(roomId, seat.seatNumber.toInt(), !seat.locked)
                .onFailure { _roomNotice.value = it.localizedMessage ?: "Permission denied" }
        }
    }

    fun adminMuteSeat(seat: MicSeat) {
        viewModelScope.launch {
            roomRepo.adminMuteSeat(roomId, seat.seatNumber.toInt(), !seat.mutedByAdmin)
                .onFailure { _roomNotice.value = it.localizedMessage ?: "Permission denied" }
        }
    }

    fun kickFromSeat(seat: MicSeat) {
        viewModelScope.launch {
            roomRepo.leaveSeat(roomId, seat.seatNumber.toInt())
                .onFailure { _roomNotice.value = it.localizedMessage ?: "Permission denied" }
        }
    }

    fun approveMicRequest(member: RoomMember, seatNumber: Int) {
        viewModelScope.launch {
            roomRepo.assignUserToSeat(
                roomId = roomId,
                seatNumber = seatNumber,
                targetUid = member.userId,
                targetName = member.displayName,
                targetAvatar = member.avatarUrl
            ).onSuccess {
                _roomNotice.value = "Assigned ${member.displayName} to Seat #$seatNumber"
            }.onFailure {
                _roomNotice.value = it.localizedMessage ?: "Failed to assign seat"
            }
        }
    }

    fun updateRoomSettings(
        title: String,
        topic: String,
        backgroundKey: String,
        locked: Boolean,
        passwordCode: String,
        newSeatCapacity: Int,
        currentSeatCount: Int
    ) {
        viewModelScope.launch {
            roomRepo.updateRoomSettings(
                roomId = roomId,
                title = title,
                topic = topic,
                backgroundKey = backgroundKey,
                locked = locked,
                passwordCode = passwordCode,
                newSeatCapacity = newSeatCapacity,
                currentSeatCount = currentSeatCount
            ).onSuccess {
                _roomNotice.value = "Room settings updated ($newSeatCapacity seats)"
            }.onFailure {
                _roomNotice.value = it.localizedMessage ?: "Failed to update room settings"
            }
        }
    }

    fun sendTextChat(senderName: String, senderLevel: Long, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            roomRepo.sendRoomMessage(
                roomId = roomId,
                senderName = senderName,
                senderLevel = senderLevel,
                messageType = "text",
                content = text
            ).onFailure { _roomNotice.value = it.localizedMessage ?: "Chat send failed" }
        }
    }

    fun sendEmojiReaction(senderName: String, senderLevel: Long, emojiKey: String) {
        val emoji = AppCatalogDefaults.EMOJIS.firstOrNull { it.key == emojiKey } ?: return
        viewModelScope.launch {
            roomRepo.sendRoomMessage(
                roomId = roomId,
                senderName = senderName,
                senderLevel = senderLevel,
                messageType = "emoji",
                content = "${emoji.glyph} ${emoji.label}",
                emojiKey = emoji.key
            )
        }
    }

    fun sendGift(
        senderName: String,
        senderLevel: Long,
        gift: GiftItem,
        quantity: Int,
        targetUid: String,
        targetName: String,
        targetSeatNumber: Int?
    ) {
        viewModelScope.launch {
            roomRepo.sendGift(
                roomId = roomId,
                senderName = senderName,
                senderLevel = senderLevel,
                gift = gift,
                quantity = quantity,
                targetUid = targetUid,
                targetName = targetName,
                targetSeatNumber = targetSeatNumber
            ).onSuccess {
                _activeGiftBurst.value = GiftStageBurst(
                    id = "${System.currentTimeMillis()}",
                    giftName = gift.name,
                    senderName = senderName,
                    targetName = targetName,
                    quantity = quantity,
                    coinCost = gift.coinCost * quantity
                )
            }.onFailure {
                _roomNotice.value = it.localizedMessage ?: "Could not send gift"
            }
        }
    }

    fun dismissGiftBurst() {
        _activeGiftBurst.value = null
    }

    fun clearNotice() {
        _roomNotice.value = null
    }

    private fun syncHardwareAudioAndNotification() {
        val state = _audioState.value
        val micLive = state.isLocalMicLive
        webRtcEngine.setLocalMicrophoneActive(micLive)
        if (state.rtcEngineInitialized || micLive) {
            try {
                VoiceForegroundService.startOrUpdate(appContext, lastObservedRoomTitle, micLive)
            } catch (_: Throwable) {}
        }
    }

    fun shutdownAudio() {
        webRtcEngine.release()
        try {
            VoiceForegroundService.stop(appContext)
        } catch (_: Throwable) {}
    }

    override fun onCleared() {
        shutdownAudio()
        super.onCleared()
    }

    companion object {
        fun factory(
            context: Context,
            roomId: String,
            currentUserId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
                RoomViewModel(
                    appContext = appCtx,
                    roomId = roomId,
                    currentUserId = currentUserId,
                    roomRepo = RoomAndGiftRepository(db)
                )
            }
        }
    }
}
