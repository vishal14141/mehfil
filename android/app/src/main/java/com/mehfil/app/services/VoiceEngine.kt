package com.mehfil.app.services

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.PeerConnectionFactory
import org.webrtc.audio.JavaAudioDeviceModule
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VoiceEngine @Inject constructor(@ApplicationContext private val context: Context) {
    private var factory: PeerConnectionFactory? = null
    private var audioSource: AudioSource? = null
    var localTrack: AudioTrack? = null
        private set
    var status: String = "Idle"
        private set
    var muted: Boolean = false
        private set

    fun start(): Boolean {
        return try {
            PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(context).createInitializationOptions(),
            )
            val egl = EglBase.create()
            factory = PeerConnectionFactory.builder()
                .setAudioDeviceModule(JavaAudioDeviceModule.builder(context).createAudioDeviceModule())
                .setVideoEncoderFactory(DefaultVideoEncoderFactory(egl.eglBaseContext, true, true))
                .setVideoDecoderFactory(DefaultVideoDecoderFactory(egl.eglBaseContext))
                .createPeerConnectionFactory()
            audioSource = factory?.createAudioSource(org.webrtc.MediaConstraints())
            localTrack = factory?.createAudioTrack("mehfil-audio", audioSource)
            status = "Connected"
            true
        } catch (error: Exception) {
            status = "Voice error: ${error.message}"
            false
        }
    }

    fun setMuted(value: Boolean) {
        muted = value
        localTrack?.setEnabled(!value)
        status = if (value) "Muted" else "Connected"
    }

    fun stop() {
        localTrack?.dispose()
        audioSource?.dispose()
        factory?.dispose()
        localTrack = null
        status = "Idle"
    }
}
