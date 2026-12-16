package com.celeste.musicplayer.audio

import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class FluidEqPreset(
    val id: String,
    val name: String,
    val gainsDb: List<Float>,
)

data class DspUiState(
    val enabled: Boolean = true,
    val preampDb: Float = 0f,
    val limiterEnabled: Boolean = true,
    val gainsDb: List<Float> = List(10) { 0f },
    val activeBackendLabel: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        "Android DynamicsProcessing 10-Band"
    } else {
        "Android Hardware Equalizer"
    },
)

/**
 * Native Android DSP engine corresponding to CelesteMusicPlayer Windows' FluidEQ + Input Headroom + Safety Limiter.
 * Uses DynamicsProcessing (API 28+) for true 10-band EQ + preamp + output limiter, with Equalizer fallback on API 26-27.
 */
object CelesteDspController {

    val bandFrequenciesHz = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    val bandLabels = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

    val presets = listOf(
        FluidEqPreset("flat", "原声平直", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
        FluidEqPreset("harman", "Harman 2019", listOf(3.5f, 3.0f, 1.5f, 0f, -0.5f, 0.5f, 2.0f, 2.5f, 1.5f, 0.5f)),
        FluidEqPreset("bass", "低频浑厚", listOf(5.5f, 4.5f, 3.0f, 1.0f, 0f, 0f, 0.5f, 1.0f, 1.0f, 0.5f)),
        FluidEqPreset("vocal", "人声清澈", listOf(-1.5f, -1.0f, 0f, 1.5f, 3.0f, 3.5f, 2.5f, 1.5f, 0.5f, 0f)),
        FluidEqPreset("classical", "古典声场", listOf(2.0f, 1.5f, 0.5f, 0f, 0f, 0.5f, 1.5f, 2.5f, 3.0f, 2.5f)),
        FluidEqPreset("night", "深夜监听", listOf(-2.5f, -1.0f, 0.5f, 1.5f, 1.5f, 1.0f, 0f, -1.0f, -2.0f, -3.0f)),
    )

    private val _state = MutableStateFlow(DspUiState())
    val state: StateFlow<DspUiState> = _state.asStateFlow()

    private var audioSessionId: Int = 0
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var legacyEqualizer: Equalizer? = null

    fun attachToAudioSession(sessionId: Int) {
        if (sessionId <= 0 || sessionId == audioSessionId) return
        release()
        audioSessionId = sessionId

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,
                    true,
                    bandFrequenciesHz.size,
                    false,
                    0,
                    false,
                    0,
                    true,
                ).build()

                val dp = DynamicsProcessing(0, sessionId, config)
                bandFrequenciesHz.forEachIndexed { index, freq ->
                    val cutoff = if (index < bandFrequenciesHz.lastIndex) {
                        (freq + bandFrequenciesHz[index + 1]) / 2f
                    } else {
                        20_000f
                    }
                    dp.setPreEqBandAllChannelsTo(
                        index,
                        DynamicsProcessing.EqBand(true, cutoff, _state.value.gainsDb[index])
                    )
                }
                dynamicsProcessing = dp
                applyToHardware()
            }
        } else {
            runCatching {
                legacyEqualizer = Equalizer(0, sessionId)
                applyToHardware()
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        _state.update { it.copy(enabled = enabled) }
        applyToHardware()
    }

    fun setPreampDb(preampDb: Float) {
        val clamped = preampDb.coerceIn(-12f, 6f)
        _state.update { it.copy(preampDb = clamped) }
        applyToHardware()
    }

    fun setLimiterEnabled(enabled: Boolean) {
        _state.update { it.copy(limiterEnabled = enabled) }
        applyToHardware()
    }

    fun setBandGain(bandIndex: Int, gainDb: Float) {
        if (bandIndex !in 0 until bandFrequenciesHz.size) return
        val clamped = gainDb.coerceIn(-12f, 12f)
        _state.update { current ->
            val updated = current.gainsDb.toMutableList()
            updated[bandIndex] = clamped
            current.copy(gainsDb = updated)
        }
        applyToHardware()
    }

    fun applyGains(gainsDb: List<Float>) {
        if (gainsDb.size != bandFrequenciesHz.size) return
        _state.update { it.copy(gainsDb = gainsDb.map { g -> g.coerceIn(-12f, 12f) }) }
        applyToHardware()
    }

    fun applyPreset(preset: FluidEqPreset) {
        applyGains(preset.gainsDb)
    }

    fun release() {
        runCatching { dynamicsProcessing?.release() }
        runCatching { legacyEqualizer?.release() }
        dynamicsProcessing = null
        legacyEqualizer = null
        audioSessionId = 0
    }

    private fun applyToHardware() {
        val snapshot = _state.value
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val dp = dynamicsProcessing ?: return
            runCatching {
                dp.enabled = snapshot.enabled
                dp.setInputGainAllChannelsTo(snapshot.preampDb)
                snapshot.gainsDb.forEachIndexed { index, gain ->
                    val cutoff = if (index < bandFrequenciesHz.lastIndex) {
                        (bandFrequenciesHz[index] + bandFrequenciesHz[index + 1]) / 2f
                    } else {
                        20_000f
                    }
                    dp.setPreEqBandAllChannelsTo(
                        index,
                        DynamicsProcessing.EqBand(true, cutoff, gain)
                    )
                }
                val limiter = DynamicsProcessing.Limiter(
                    true,
                    snapshot.limiterEnabled,
                    0,
                    2f,
                    60f,
                    10f,
                    -0.5f,
                    0f,
                )
                dp.setLimiterAllChannelsTo(limiter)
            }
        } else {
            val eq = legacyEqualizer ?: return
            runCatching {
                eq.enabled = snapshot.enabled
                val hwBands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                for (b in 0 until hwBands) {
                    val mappedIdx = ((b.toFloat() / hwBands.coerceAtLeast(1)) * snapshot.gainsDb.size)
                        .toInt()
                        .coerceIn(0, snapshot.gainsDb.lastIndex)
                    val mB = ((snapshot.gainsDb[mappedIdx] + snapshot.preampDb) * 100f)
                        .toInt()
                        .coerceIn(minLevel, maxLevel)
                    eq.setBandLevel(b.toShort(), mB.toShort())
                }
            }
        }
    }
}
