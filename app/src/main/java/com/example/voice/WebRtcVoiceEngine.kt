package com.example.voice

import android.content.Context
import android.media.AudioManager
import android.util.Log
import com.example.data.model.WebRtcSignal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.audio.JavaAudioDeviceModule
import java.util.concurrent.ConcurrentHashMap

class WebRtcVoiceEngine(
    private val context: Context,
    private val myUid: String,
    private val onSendSignal: suspend (toUid: String, type: String, payload: String, sdpMid: String?, sdpMLineIndex: Int?) -> Unit,
    private val onConsumeSignal: suspend (signalId: String) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var factory: PeerConnectionFactory? = null
    private var audioDeviceModule: JavaAudioDeviceModule? = null
    private var localAudioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null

    private val peerConnections = ConcurrentHashMap<String, PeerConnection>()
    private val processedSignalIds = ConcurrentHashMap.newKeySet<String>()

    private val _engineReady = MutableStateFlow(false)
    val engineReady: StateFlow<Boolean> = _engineReady.asStateFlow()

    private val _connectedPeerCount = MutableStateFlow(0)
    val connectedPeerCount: StateFlow<Int> = _connectedPeerCount.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private var currentMicEnabled = false

    fun initialize(speakerEnabled: Boolean): Boolean {
        if (_engineReady.value) {
            setSpeakerphoneEnabled(speakerEnabled)
            return true
        }
        return try {
            val initOptions = PeerConnectionFactory.InitializationOptions.builder(context.applicationContext)
                .setEnableInternalTracer(false)
                .createInitializationOptions()
            PeerConnectionFactory.initialize(initOptions)

            val adm = JavaAudioDeviceModule.builder(context.applicationContext)
                .setUseHardwareAcousticEchoCanceler(true)
                .setUseHardwareNoiseSuppressor(true)
                .createAudioDeviceModule()
            audioDeviceModule = adm

            val options = PeerConnectionFactory.Options()
            val pcf = PeerConnectionFactory.builder()
                .setOptions(options)
                .setAudioDeviceModule(adm)
                .createPeerConnectionFactory()
            factory = pcf

            val audioConstraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            }
            val source = pcf.createAudioSource(audioConstraints)
            localAudioSource = source

            val track = pcf.createAudioTrack("BLACK_VOICE_AUDIO_$myUid", source)
            track.setEnabled(false)
            localAudioTrack = track

            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            setSpeakerphoneEnabled(speakerEnabled)

            _engineReady.value = true
            _lastError.value = null
            true
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to initialize WebRTC engine", t)
            _lastError.value = t.localizedMessage ?: "Audio hardware init failed"
            _engineReady.value = false
            false
        }
    }

    fun setLocalMicrophoneActive(active: Boolean) {
        currentMicEnabled = active
        localAudioTrack?.setEnabled(active)
    }

    fun setSpeakerphoneEnabled(enabled: Boolean) {
        try {
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = enabled
        } catch (t: Throwable) {
            Log.w(TAG, "Speaker toggle warning: ${t.message}")
        }
    }

    fun syncPeers(activePeerUids: Set<String>) {
        if (!_engineReady.value) return
        val targets = activePeerUids.filter { it.isNotBlank() && it != myUid }.toSet()

        // Close disconnected peers
        val currentIds = peerConnections.keys.toList()
        for (peerId in currentIds) {
            if (peerId !in targets) {
                peerConnections.remove(peerId)?.close()
            }
        }

        // Create connections to new peers; deterministic offerer prevents glare
        for (peerId in targets) {
            if (!peerConnections.containsKey(peerId)) {
                val pc = createPeerConnection(peerId) ?: continue
                peerConnections[peerId] = pc
                if (myUid < peerId) {
                    createAndSendOffer(peerId, pc)
                }
            }
        }
        updateConnectedCount()
    }

    fun handleIncomingSignals(signals: List<WebRtcSignal>) {
        if (!_engineReady.value) return
        for (signal in signals) {
            if (signal.id.isBlank() || !processedSignalIds.add(signal.id)) continue
            val fromUid = signal.fromUid
            if (fromUid.isBlank() || fromUid == myUid) continue

            val pc = peerConnections[fromUid] ?: createPeerConnection(fromUid)?.also {
                peerConnections[fromUid] = it
            } ?: continue

            when (signal.signalType) {
                "offer" -> {
                    val remoteSdp = SessionDescription(SessionDescription.Type.OFFER, signal.payload)
                    pc.setRemoteDescription(SimpleSdpObserver("setRemoteOffer($fromUid)") {
                        createAndSendAnswer(fromUid, pc)
                    }, remoteSdp)
                }
                "answer" -> {
                    val remoteSdp = SessionDescription(SessionDescription.Type.ANSWER, signal.payload)
                    pc.setRemoteDescription(SimpleSdpObserver("setRemoteAnswer($fromUid)"), remoteSdp)
                }
                "ice" -> {
                    val candidate = IceCandidate(
                        signal.sdpMid ?: "0",
                        (signal.sdpMLineIndex ?: 0L).toInt(),
                        signal.payload
                    )
                    pc.addIceCandidate(candidate)
                }
            }

            scope.launch {
                onConsumeSignal(signal.id)
            }
        }
    }

    private fun createPeerConnection(remoteUid: String): PeerConnection? {
        val pcf = factory ?: return null
        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer()
        )
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }

        val pc = pcf.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onSignalingChange(newState: PeerConnection.SignalingState?) {}
            override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                updateConnectedCount()
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) {}
            override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) {}
            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate != null) {
                    scope.launch {
                        onSendSignal(remoteUid, "ice", candidate.sdp, candidate.sdpMid, candidate.sdpMLineIndex)
                    }
                }
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
            override fun onAddStream(stream: MediaStream?) {
                stream?.audioTracks?.forEach { it.setEnabled(true) }
            }
            override fun onRemoveStream(stream: MediaStream?) {}
            override fun onDataChannel(channel: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
            override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
                val track = receiver?.track()
                if (track is AudioTrack) {
                    track.setEnabled(true)
                }
            }
        }) ?: return null

        localAudioTrack?.let { track ->
            pc.addTrack(track, listOf("BLACK_VOICE_STREAM_$myUid"))
        }
        return pc
    }

    private fun createAndSendOffer(remoteUid: String, pc: PeerConnection) {
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
        }
        pc.createOffer(object : SdpObserver {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                if (sdp == null) return
                pc.setLocalDescription(SimpleSdpObserver("setLocalOffer($remoteUid)") {
                    scope.launch {
                        onSendSignal(remoteUid, "offer", sdp.description, null, null)
                    }
                }, sdp)
            }
            override fun onSetSuccess() {}
            override fun onCreateFailure(error: String?) {
                Log.w(TAG, "createOffer failure for $remoteUid: $error")
            }
            override fun onSetFailure(error: String?) {}
        }, constraints)
    }

    private fun createAndSendAnswer(remoteUid: String, pc: PeerConnection) {
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
        }
        pc.createAnswer(object : SdpObserver {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                if (sdp == null) return
                pc.setLocalDescription(SimpleSdpObserver("setLocalAnswer($remoteUid)") {
                    scope.launch {
                        onSendSignal(remoteUid, "answer", sdp.description, null, null)
                    }
                }, sdp)
            }
            override fun onSetSuccess() {}
            override fun onCreateFailure(error: String?) {
                Log.w(TAG, "createAnswer failure for $remoteUid: $error")
            }
            override fun onSetFailure(error: String?) {}
        }, constraints)
    }

    private fun updateConnectedCount() {
        val count = peerConnections.values.count { pc ->
            val state = pc.iceConnectionState()
            state == PeerConnection.IceConnectionState.CONNECTED ||
                state == PeerConnection.IceConnectionState.COMPLETED
        }
        _connectedPeerCount.value = count
    }

    fun release() {
        _engineReady.value = false
        currentMicEnabled = false
        peerConnections.values.forEach {
            try { it.close() } catch (_: Throwable) {}
        }
        peerConnections.clear()
        try { localAudioTrack?.setEnabled(false) } catch (_: Throwable) {}
        try { localAudioTrack?.dispose() } catch (_: Throwable) {}
        try { localAudioSource?.dispose() } catch (_: Throwable) {}
        try { audioDeviceModule?.release() } catch (_: Throwable) {}
        try { factory?.dispose() } catch (_: Throwable) {}
        localAudioTrack = null
        localAudioSource = null
        audioDeviceModule = null
        factory = null
        _connectedPeerCount.value = 0
        try {
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = false
            audioManager.mode = AudioManager.MODE_NORMAL
        } catch (_: Throwable) {}
        scope.cancel()
    }

    private class SimpleSdpObserver(
        private val label: String,
        private val onSuccess: () -> Unit = {}
    ) : SdpObserver {
        override fun onCreateSuccess(sdp: SessionDescription?) {}
        override fun onSetSuccess() {
            onSuccess()
        }
        override fun onCreateFailure(error: String?) {
            Log.w(TAG, "$label create failure: $error")
        }
        override fun onSetFailure(error: String?) {
            Log.w(TAG, "$label set failure: $error")
        }
    }

    companion object {
        private const val TAG = "WebRtcVoiceEngine"
    }
}
