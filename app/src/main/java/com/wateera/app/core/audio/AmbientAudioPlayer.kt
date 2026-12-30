package com.wateera.app.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientTrack(
    val labelArEg: String,
    val labelEn: String,
    @androidx.annotation.StringRes val labelRes: Int
) {
    NONE("بدون صوت", "Off", com.wateera.app.R.string.ambient_none),
    RAIN("مطر هادي", "Soft Rain", com.wateera.app.R.string.ambient_rain),
    BROWN_NOISE("ضوضاء بنية", "Brown Noise", com.wateera.app.R.string.ambient_brown_noise),
    CAFE("كافيه رايق", "Quiet Cafe", com.wateera.app.R.string.ambient_cafe),
    FOREST("رياح الغابة", "Forest Wind", com.wateera.app.R.string.ambient_forest)
}

/**
 * 100% offline procedural ambient audio engine using AudioTrack.
 * Uses a managed SupervisorJob scope, STATE_INITIALIZED guard, and AudioFocusRequest.
 */
@Singleton
class AmbientAudioPlayer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val sampleRate = 22050
    private val playerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var audioJob: Job? = null
    private var currentTrack: AmbientTrack = AmbientTrack.NONE
    @Volatile
    private var volume: Float = 0.45f
    @Volatile
    private var duckMultiplier: Float = 1.0f

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> stop()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> stop()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> duckMultiplier = 0.25f
            AudioManager.AUDIOFOCUS_GAIN -> duckMultiplier = 1.0f
        }
    }

    private val focusRequest: AudioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        .setOnAudioFocusChangeListener(focusChangeListener)
        .build()

    fun setVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
    }

    fun play(track: AmbientTrack) {
        if (track == currentTrack && audioJob?.isActive == true) return
        stop()
        currentTrack = track
        if (track == AmbientTrack.NONE) return

        val granted = runCatching {
            audioManager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }.getOrDefault(false)
        if (!granted) {
            currentTrack = AmbientTrack.NONE
            return
        }
        duckMultiplier = 1.0f

        audioJob = playerScope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (audioTrack.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { audioTrack.release() }
                runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
                currentTrack = AmbientTrack.NONE
                return@launch
            }

            val buffer = ShortArray(1024)
            var lastOut = 0.0
            var phase = 0.0
            audioTrack.play()
            try {
                while (isActive) {
                    val v = volume * duckMultiplier
                    for (i in buffer.indices) {
                        val white = Random.nextDouble(-1.0, 1.0)
                        val sample = when (track) {
                            AmbientTrack.BROWN_NOISE -> {
                                lastOut = (lastOut + 0.02 * white) / 1.02
                                lastOut * 2.8
                            }
                            AmbientTrack.RAIN -> {
                                lastOut = lastOut * 0.72 + white * 0.28
                                lastOut * 0.9
                            }
                            AmbientTrack.FOREST -> {
                                phase += 0.00018
                                val swell = 0.55 + 0.45 * sin(phase)
                                lastOut = lastOut * 0.88 + white * 0.12
                                lastOut * swell * 1.4
                            }
                            AmbientTrack.CAFE -> {
                                phase += 0.0003
                                val murmur = 0.7 + 0.3 * sin(phase * 1.7)
                                lastOut = lastOut * 0.82 + white * 0.18
                                lastOut * murmur * 1.1
                            }
                            AmbientTrack.NONE -> 0.0
                        }
                        buffer[i] = (sample * v * Short.MAX_VALUE * 0.65).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                    }
                    audioTrack.write(buffer, 0, buffer.size)
                }
            } finally {
                runCatching { audioTrack.stop() }
                runCatching { audioTrack.release() }
            }
        }
    }

    fun playCompletionChime() {
        playerScope.launch {
            val durationSamples = sampleRate / 2
            val pcm = ShortArray(durationSamples) { i ->
                val t = i.toDouble() / sampleRate
                val env = (1.0 - i.toDouble() / durationSamples).coerceAtLeast(0.0)
                val tone = sin(2.0 * PI * 523.25 * t) * 0.6 + sin(2.0 * PI * 659.25 * t) * 0.4
                (tone * env * 0.5 * Short.MAX_VALUE).toInt().toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { track.release() }
                return@launch
            }
            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                kotlinx.coroutines.delay(550)
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }

    fun pause() = stop()

    fun stop() {
        audioJob?.cancel()
        audioJob = null
        currentTrack = AmbientTrack.NONE
        duckMultiplier = 1.0f
        runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
    }
}
