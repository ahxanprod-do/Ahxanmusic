package com.example.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.util.Log
import com.example.data.model.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Native Android AudioFX engine supporting:
 * - 10-band visual EQ mapped cleanly to the device's hardware EQ bands + Preamp
 * - BassBoost & PresetReverb
 * - LoudnessEnhancer (Normalize Volume)
 * - Software 8D Audio stereo rotation (Left -> Right / Right -> Left, 3s–30s)
 * - Subtle Delay/Echo modulation
 */
class AudioEffectsEngine(
    private val scope: CoroutineScope,
    private val onStereoVolumeUpdate: (left: Float, right: Float) -> Unit
) {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var reverb: PresetReverb? = null
    private var loudness: LoudnessEnhancer? = null
    private var attachedSessionId: Int = 0
    private var spatialJob: Job? = null
    private var baseVolume: Float = 1f
    private var lastSettings: UserSettings = UserSettings()

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == attachedSessionId) return
        releaseEffects()
        attachedSessionId = audioSessionId
        runCatching { equalizer = Equalizer(0, audioSessionId) }
            .onFailure { Log.w(TAG, "Equalizer unavailable: ${it.message}") }
        runCatching { bassBoost = BassBoost(0, audioSessionId) }
            .onFailure { Log.w(TAG, "BassBoost unavailable: ${it.message}") }
        runCatching { reverb = PresetReverb(0, audioSessionId) }
            .onFailure { Log.w(TAG, "PresetReverb unavailable: ${it.message}") }
        runCatching { loudness = LoudnessEnhancer(audioSessionId) }
            .onFailure { Log.w(TAG, "LoudnessEnhancer unavailable: ${it.message}") }
        applySettings(lastSettings)
    }

    fun setBaseVolume(volume: Float) {
        baseVolume = volume.coerceIn(0f, 1f)
        if (!lastSettings.audio8dEnabled && !lastSettings.delayEnabled) {
            onStereoVolumeUpdate(baseVolume, baseVolume)
        }
    }

    fun applySettings(settings: UserSettings) {
        lastSettings = settings
        val bands10 = settings.eqBandsFloat()
        val preamp = settings.preampDb.toFloat().coerceIn(-12f, 12f)

        // 1. Hardware Equalizer mapping (10 virtual bands -> device N bands)
        equalizer?.let { eq ->
            runCatching {
                eq.enabled = settings.eqEnabled
                val range = eq.bandLevelRange // [minMb, maxMb]
                val minMb = range[0].toFloat()
                val maxMb = range[1].toFloat()
                val numBands = eq.numberOfBands.toInt()
                for (i in 0 until numBands) {
                    val mappedIdx = ((i.toFloat() / (numBands - 1).coerceAtLeast(1)) * 9f).toInt().coerceIn(0, 9)
                    val gainDb = (bands10[mappedIdx] + preamp).coerceIn(-12f, 12f)
                    val mb = (gainDb * 100f).coerceIn(minMb, maxMb).toInt().toShort()
                    eq.setBandLevel(i.toShort(), mb)
                }
            }
        }

        // 2. BassBoost driven by low-end EQ bands
        bassBoost?.let { bb ->
            runCatching {
                val bassAvg = (bands10[0] + bands10[1] + bands10[2]) / 3f
                bb.enabled = settings.eqEnabled && bassAvg > 0.5f
                if (bb.enabled) {
                    bb.setStrength(((bassAvg / 12f) * 1000f).toInt().coerceIn(0, 1000).toShort())
                }
            }
        }

        // 3. Reverb
        reverb?.let { rv ->
            runCatching {
                rv.enabled = settings.reverbEnabled
                rv.preset = if (settings.reverbEnabled) PresetReverb.PRESET_MEDIUMHALL else PresetReverb.PRESET_NONE
            }
        }

        // 4. Normalize Volume
        loudness?.let { le ->
            runCatching {
                le.enabled = settings.normalizeVolume || (settings.eqEnabled && preamp > 1f)
                val targetGainMb = when {
                    settings.normalizeVolume -> 450
                    settings.eqEnabled -> (preamp * 100f).toInt().coerceIn(0, 900)
                    else -> 0
                }
                le.setTargetGain(targetGainMb)
            }
        }

        // 5. 8D Audio / Delay spatial modulation
        updateSpatialLoop(settings)
    }

    private fun updateSpatialLoop(settings: UserSettings) {
        spatialJob?.cancel()
        if (!settings.audio8dEnabled && !settings.delayEnabled) {
            onStereoVolumeUpdate(baseVolume, baseVolume)
            return
        }
        spatialJob = scope.launch(Dispatchers.Main.immediate) {
            var elapsedMs = 0L
            val stepMs = 60L
            val periodMs = (settings.rotationSpeedSec.coerceIn(3L, 30L) * 1000L).toFloat()
            val dir = if (settings.rotationDirection == "LEFT_TO_RIGHT") 1f else -1f
            while (isActive) {
                var left = baseVolume
                var right = baseVolume
                if (settings.audio8dEnabled) {
                    val phase = (elapsedMs % periodMs.toLong()) / periodMs
                    val pan = sin(phase * 2.0 * PI).toFloat() * dir // -1..1
                    left *= (0.62f - 0.38f * pan).coerceIn(0.2f, 1f)
                    right *= (0.62f + 0.38f * pan).coerceIn(0.2f, 1f)
                }
                if (settings.delayEnabled) {
                    val pulse = 0.88f + 0.12f * sin(elapsedMs * 0.014f)
                    left *= pulse
                    right *= (0.88f + 0.12f * sin(elapsedMs * 0.014f + 1.1f))
                }
                onStereoVolumeUpdate(left.coerceIn(0f, 1f), right.coerceIn(0f, 1f))
                delay(stepMs)
                elapsedMs += stepMs
            }
        }
    }

    fun releaseEffects() {
        spatialJob?.cancel()
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { reverb?.release() }
        runCatching { loudness?.release() }
        equalizer = null
        bassBoost = null
        reverb = null
        loudness = null
        attachedSessionId = 0
    }

    private companion object {
        const val TAG = "AudioEffectsEngine"
    }
}
