package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.example.model.EqualizerPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqBandInfo(
    val index: Int,
    val centerFreqHz: Int,
    val levelMb: Int
)

data class AudioFxState(
    val enabled: Boolean = true,
    val preset: EqualizerPreset = EqualizerPreset.APPLE_LOUNGE,
    val bands: List<EqBandInfo> = listOf(
        EqBandInfo(0, 60, 350),
        EqBandInfo(1, 230, 250),
        EqBandInfo(2, 910, -100),
        EqBandInfo(3, 3600, 250),
        EqBandInfo(4, 14000, 450)
    ),
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val bassBoostStrength: Int = 350,
    val virtualizerStrength: Int = 280,
    val isHardwareAttached: Boolean = false
)

/**
 * Manages real Android AudioFX DSP (5-band Equalizer, BassBoost, Virtualizer)
 * bound directly to ExoPlayer's active audio session ID.
 */
object AudioFxManager {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var currentSessionId: Int = 0

    private val _state = MutableStateFlow(AudioFxState())
    val state: StateFlow<AudioFxState> = _state.asStateFlow()

    @Synchronized
    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (audioSessionId == currentSessionId && equalizer != null) {
            applyCurrentStateToHardware()
            return
        }
        releaseEffects()
        currentSessionId = audioSessionId

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            val numBands = eq.numberOfBands.toInt().coerceAtMost(5)
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()

            val currentState = _state.value
            val updatedBands = (0 until numBands).map { idx ->
                val freqHz = eq.getCenterFreq(idx.toShort()) / 1000
                val desiredMb = currentState.bands.getOrNull(idx)?.levelMb ?: 0
                EqBandInfo(idx, freqHz, desiredMb.coerceIn(minMb, maxMb))
            }

            equalizer = eq
            bassBoost = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
            virtualizer = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()

            _state.value = currentState.copy(
                bands = updatedBands,
                minLevelMb = minMb,
                maxLevelMb = maxMb,
                isHardwareAttached = true
            )
            applyCurrentStateToHardware()
        }.onFailure {
            _state.value = _state.value.copy(isHardwareAttached = false)
        }
    }

    @Synchronized
    fun setEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(enabled = enabled)
        applyCurrentStateToHardware()
    }

    @Synchronized
    fun applyPreset(preset: EqualizerPreset, customBandsMb: List<Int>? = null) {
        val current = _state.value
        val targetLevels = if (preset == EqualizerPreset.CUSTOM && customBandsMb != null) {
            customBandsMb
        } else {
            preset.bandsMb
        }
        val newBands = current.bands.mapIndexed { idx, band ->
            val level = (targetLevels.getOrNull(idx) ?: 0).coerceIn(current.minLevelMb, current.maxLevelMb)
            band.copy(levelMb = level)
        }
        _state.value = current.copy(preset = preset, bands = newBands)
        applyCurrentStateToHardware()
    }

    @Synchronized
    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val current = _state.value
        val clamped = levelMb.coerceIn(current.minLevelMb, current.maxLevelMb)
        val newBands = current.bands.map {
            if (it.index == bandIndex) it.copy(levelMb = clamped) else it
        }
        _state.value = current.copy(preset = EqualizerPreset.CUSTOM, bands = newBands)
        applyCurrentStateToHardware()
    }

    @Synchronized
    fun setBassBoost(strength: Int) {
        _state.value = _state.value.copy(bassBoostStrength = strength.coerceIn(0, 1000))
        applyCurrentStateToHardware()
    }

    @Synchronized
    fun setVirtualizer(strength: Int) {
        _state.value = _state.value.copy(virtualizerStrength = strength.coerceIn(0, 1000))
        applyCurrentStateToHardware()
    }

    @Synchronized
    fun loadSavedSettings(
        enabled: Boolean,
        preset: EqualizerPreset,
        customBandsMb: List<Int>,
        bassBoostStrength: Int,
        virtualizerStrength: Int
    ) {
        val current = _state.value
        val sourceLevels = if (preset == EqualizerPreset.CUSTOM) customBandsMb else preset.bandsMb
        val newBands = current.bands.mapIndexed { idx, band ->
            band.copy(levelMb = (sourceLevels.getOrNull(idx) ?: 0).coerceIn(current.minLevelMb, current.maxLevelMb))
        }
        _state.value = current.copy(
            enabled = enabled,
            preset = preset,
            bands = newBands,
            bassBoostStrength = bassBoostStrength.coerceIn(0, 1000),
            virtualizerStrength = virtualizerStrength.coerceIn(0, 1000)
        )
        applyCurrentStateToHardware()
    }

    private fun applyCurrentStateToHardware() {
        val s = _state.value
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = s.enabled
                if (s.enabled) {
                    s.bands.forEach { band ->
                        if (band.index < eq.numberOfBands) {
                            eq.setBandLevel(band.index.toShort(), band.levelMb.toShort())
                        }
                    }
                }
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = s.enabled && s.bassBoostStrength > 0
                if (bb.strengthSupported && s.enabled) {
                    bb.setStrength(s.bassBoostStrength.toShort())
                }
            }
        }
        runCatching {
            virtualizer?.let { virt ->
                virt.enabled = s.enabled && s.virtualizerStrength > 0
                if (virt.strengthSupported && s.enabled) {
                    virt.setStrength(s.virtualizerStrength.toShort())
                }
            }
        }
    }

    @Synchronized
    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        currentSessionId = 0
    }
}
