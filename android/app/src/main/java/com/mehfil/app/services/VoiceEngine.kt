package com.mehfil.app.services

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SessionDescription
import org.webrtc.audio.JavaAudioDeviceModule
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VoiceEngine @Inject constructor(@ApplicationContext private val context: Context) {
    private val main = Handler(Looper.getMainLooper())
    private var factory: PeerConnectionFactory? = null
    private var audioSource: AudioSource? = null
    private var localTrack: AudioTrack? = null
    private var egl: EglBase? = null
    private val peers = LinkedHashMap<String, Peer>()
    private var signal: ((String, JSONObject) -> Unit)? = null
    private var myId: String? = null
    private var members = emptySet<String>()
    private var speakers = emptySet<String>()
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    var status: String = "Idle"
        private set
    var muted: Boolean = false
        private set
    var publishing: Boolean = false
        private set
    var onStatus: ((String) -> Unit)? = null
    var onLevels: ((Map<String, Float>) -> Unit)? = null
    private val levels = LinkedHashMap<String, Float>()
    private val energy = LinkedHashMap<String, Double>()
    private var polling = false
    private val levelTick = object : Runnable {
        override fun run() {
            if (!polling) return
            sampleLevels()
            main.postDelayed(this, 220)
        }
    }

    fun bind(userId: String, emitter: (String, JSONObject) -> Unit) {
        myId = userId
        signal = emitter
    }

    fun start(): Boolean {
        if (factory != null) {
            routeToSpeaker()
            startLevelPoll()
            setStatus(if (publishing) liveLabel() else "Listening")
            return true
        }
        return try {
            PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(context)
                    .setEnableInternalTracer(false)
                    .createInitializationOptions(),
            )
            egl = EglBase.create()
            val adm = JavaAudioDeviceModule.builder(context)
                .setUseHardwareAcousticEchoCanceler(true)
                .setUseHardwareNoiseSuppressor(true)
                .createAudioDeviceModule()
            factory = PeerConnectionFactory.builder()
                .setAudioDeviceModule(adm)
                .setVideoEncoderFactory(DefaultVideoEncoderFactory(egl!!.eglBaseContext, true, true))
                .setVideoDecoderFactory(DefaultVideoDecoderFactory(egl!!.eglBaseContext))
                .createPeerConnectionFactory()
            val constraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            }
            audioSource = factory?.createAudioSource(constraints)
            localTrack = factory?.createAudioTrack("mehfil-audio", audioSource)
            localTrack?.setEnabled(false)
            routeToSpeaker()
            setStatus("Listening")
            startLevelPoll()
            true
        } catch (error: Exception) {
            setStatus("Voice error: ${error.message ?: "microphone unavailable"}")
            false
        }
    }

    fun sync(memberIds: Collection<String>, speakerIds: Collection<String>, shouldPublish: Boolean) {
        if (factory == null && !start()) return
        val me = myId ?: return
        val nextSpeakers = speakerIds.filter { it.isNotBlank() }.toSet()
        val nextMembers = (memberIds.filter { it.isNotBlank() }.toSet() + nextSpeakers)
        val nextPublishing = shouldPublish && nextSpeakers.contains(me)
        val speakerChange = nextPublishing != publishing || nextSpeakers != speakers
        val memberChange = nextMembers != members
        if (speakerChange) closePeers()
        members = nextMembers
        speakers = nextSpeakers
        publishing = nextPublishing
        localTrack?.setEnabled(publishing && !muted)
        val wanted = if (publishing) members - me else speakers - me
        peers.keys.filter { it !in wanted }.toList().forEach { closePeer(it) }
        if (publishing) {
            wanted.filter { shouldOffer(it) && peers[it]?.offered != true }.forEach { offerTo(it) }
        }
        if (speakerChange || memberChange || status == "Idle" || status.startsWith("Voice error")) {
            setStatus(if (publishing) liveLabel() else "Listening")
        }
    }

    fun setMuted(value: Boolean) {
        muted = value
        localTrack?.setEnabled(publishing && !value)
        setStatus(if (!publishing) "Listening" else liveLabel())
    }

    fun onOffer(fromUserId: String, sdp: String) {
        if (fromUserId.isBlank() || sdp.isBlank() || fromUserId == myId) return
        val peer = ensurePeer(fromUserId) ?: return
        peer.pc.setRemoteDescription(
            observer(onSet = {
                peer.remoteSet = true
                flushIce(peer)
                peer.pc.createAnswer(
                    observer(onCreate = { answer ->
                        peer.pc.setLocalDescription(observer(), answer)
                        emit("webrtc_answer", fromUserId, answer.description, "answer")
                    }),
                    MediaConstraints(),
                )
            }),
            SessionDescription(SessionDescription.Type.OFFER, sdp),
        )
    }

    fun onAnswer(fromUserId: String, sdp: String) {
        val peer = peers[fromUserId] ?: return
        if (sdp.isBlank()) return
        peer.pc.setRemoteDescription(
            observer(onSet = {
                peer.remoteSet = true
                flushIce(peer)
            }),
            SessionDescription(SessionDescription.Type.ANSWER, sdp),
        )
    }

    fun onIce(fromUserId: String, candidate: String?, sdpMid: String?, line: Int) {
        if (candidate.isNullOrBlank()) return
        val peer = peers[fromUserId] ?: ensurePeer(fromUserId) ?: return
        val ice = IceCandidate(sdpMid ?: "", line, candidate)
        if (peer.remoteSet) peer.pc.addIceCandidate(ice) else peer.pendingIce.add(ice)
    }

    fun stop() {
        closePeers()
        runCatching { localTrack?.dispose() }
        runCatching { audioSource?.dispose() }
        runCatching { factory?.dispose() }
        runCatching { egl?.release() }
        localTrack = null
        audioSource = null
        factory = null
        egl = null
        publishing = false
        muted = false
        members = emptySet()
        speakers = emptySet()
        polling = false
        main.removeCallbacks(levelTick)
        levels.clear()
        onLevels = null
        runCatching {
            audio.mode = AudioManager.MODE_NORMAL
            audio.isSpeakerphoneOn = false
        }
        setStatus("Idle")
    }

    private fun liveLabel() = if (muted) "Muted" else "Live on mic"

    private fun startLevelPoll() {
        if (polling) return
        polling = true
        main.post(levelTick)
    }

    private fun sampleLevels() {
        val me = myId
        if (peers.isEmpty()) {
            if (me != null) levels[me] = 0f
            publishLevels()
            return
        }
        peers.values.forEach { peer ->
            peer.pc.getStats { report ->
                var remote = 0f
                var local = 0f
                report.statsMap.values.forEach { stat ->
                    val kind = stat.members["kind"]?.toString() ?: stat.members["mediaType"]?.toString()
                    if (kind != null && kind != "audio") return@forEach
                    val level = (stat.members["audioLevel"] as? Number)?.toFloat()
                    val total = (stat.members["totalAudioEnergy"] as? Number)?.toDouble()
                    val key = "${peer.id}:${stat.type}"
                    val rising = if (total != null) {
                        val previous = energy[key] ?: total
                        energy[key] = total
                        if (total - previous > 0.0008) 0.08f else 0f
                    } else 0f
                    val heard = maxOf(level ?: 0f, rising)
                    when (stat.type) {
                        "inbound-rtp" -> remote = maxOf(remote, heard)
                        "media-source", "track", "outbound-rtp" -> local = maxOf(local, heard)
                    }
                }
                main.post {
                    levels[peer.id] = remote
                    if (me != null) levels[me] = if (publishing && !muted) local else 0f
                    publishLevels()
                }
            }
        }
    }

    private fun publishLevels() {
        val callback = onLevels ?: return
        callback(levels.toMap())
    }

    private fun shouldOffer(otherId: String): Boolean {
        val me = myId ?: return false
        return if (speakers.contains(otherId)) me < otherId else true
    }

    private fun offerTo(otherId: String) {
        val peer = ensurePeer(otherId) ?: return
        if (peer.offered) return
        attachLocal(peer)
        peer.offered = true
        peer.pc.createOffer(
            observer(onCreate = { offer ->
                peer.pc.setLocalDescription(
                    observer(onSet = { emit("webrtc_offer", otherId, offer.description, "offer") }),
                    offer,
                )
            }, onFail = { peer.offered = false }),
            MediaConstraints(),
        )
    }

    private fun attachLocal(peer: Peer) {
        val track = localTrack ?: return
        if (peer.localAdded || !publishing) return
        peer.pc.addTrack(track, listOf("mehfil-voice"))
        peer.localAdded = true
    }

    private fun ensurePeer(otherId: String): Peer? {
        peers[otherId]?.let { return it }
        val current = factory ?: return null
        val config = PeerConnection.RTCConfiguration(
            listOf(
                PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
                PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
            ),
        ).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }
        val peer = Peer(otherId)
        val connection = current.createPeerConnection(config, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState?) = Unit
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                if (state == PeerConnection.IceConnectionState.FAILED) {
                    setStatus("Reconnecting voice")
                    main.post {
                        closePeer(otherId)
                        if (publishing && shouldOffer(otherId)) offerTo(otherId)
                    }
                }
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) = Unit
            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate == null) return
                emitIce(otherId, candidate)
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
            override fun onAddStream(stream: MediaStream?) {
                stream?.audioTracks?.forEach { it.setEnabled(true) }
            }
            override fun onRemoveStream(stream: MediaStream?) = Unit
            override fun onDataChannel(channel: org.webrtc.DataChannel?) = Unit
            override fun onRenegotiationNeeded() = Unit
            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                receiver?.track()?.setEnabled(true)
            }
            override fun onTrack(transceiver: RtpTransceiver?) {
                transceiver?.receiver?.track()?.setEnabled(true)
            }
        }) ?: return null
        peer.pc = connection
        peers[otherId] = peer
        attachLocal(peer)
        return peer
    }

    private fun flushIce(peer: Peer) {
        peer.pendingIce.forEach { peer.pc.addIceCandidate(it) }
        peer.pendingIce.clear()
    }

    private fun emit(event: String, target: String, sdp: String, type: String) {
        val payload = JSONObject().put("targetUserId", target).put("sdp", sdp).put("type", type)
        val send = signal ?: return
        main.post { send(event, payload) }
    }

    private fun emitIce(target: String, candidate: IceCandidate) {
        val payload = JSONObject()
            .put("targetUserId", target)
            .put("candidate", candidate.sdp)
            .put("sdpMid", candidate.sdpMid)
            .put("sdpMLineIndex", candidate.sdpMLineIndex)
        val send = signal ?: return
        main.post { send("webrtc_ice", payload) }
    }

    private fun closePeer(id: String) {
        peers.remove(id)?.let { runCatching { it.pc.close(); it.pc.dispose() } }
    }

    private fun closePeers() {
        peers.keys.toList().forEach { closePeer(it) }
    }

    private fun routeToSpeaker() {
        runCatching {
            audio.mode = AudioManager.MODE_IN_COMMUNICATION
            audio.isSpeakerphoneOn = true
        }
    }

    private fun setStatus(value: String) {
        status = value
        val callback = onStatus
        main.post { callback?.invoke(value) }
    }

    private fun observer(onCreate: (SessionDescription) -> Unit = {}, onSet: () -> Unit = {}, onFail: () -> Unit = {}): org.webrtc.SdpObserver {
        return object : org.webrtc.SdpObserver {
            override fun onCreateSuccess(description: SessionDescription) { onCreate(description) }
            override fun onSetSuccess() { onSet() }
            override fun onCreateFailure(error: String?) {
                onFail()
                setStatus("Voice error: ${error ?: "could not start audio"}")
            }
            override fun onSetFailure(error: String?) {
                onFail()
                setStatus("Voice error: ${error ?: "could not connect audio"}")
            }
        }
    }

    private class Peer(val id: String) {
        lateinit var pc: PeerConnection
        var offered = false
        var remoteSet = false
        var localAdded = false
        val pendingIce = mutableListOf<IceCandidate>()
    }
}
