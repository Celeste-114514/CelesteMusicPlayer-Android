package com.celeste.musicplayer.audio

import com.celeste.musicplayer.model.TrackItem

/**
 * Decoupled Android Audio Backend Adapter contract.
 * Keeps all frontend screens (Audio Output Settings, Signal Chain Inspector, FluidEQ / OPRA Rack)
 * completely decoupled from the upcoming Phase 2 Android native Bit-Perfect USB DAC / AAudio /
 * FFmpeg DSD+APE+WV multi-format decoding engine.
 */
enum class AndroidOutputMode(val label: String, val backendReady: Boolean) {
    SYSTEM_MEDIA3("系统标准输出 (Media3)", true),
    ANDROID_BIT_PERFECT("Android 14+ Bit-Perfect 直出（下一阶段适配）", false),
    USB_DAC_EXCLUSIVE("USB DAC 独占直通（下一阶段适配）", false),
}

enum class DsdOutputStrategy(val label: String) {
    PCM("DSD 转 PCM"),
    DOP("DoP 封装"),
    NATIVE("Native DSD（待后端适配）"),
}

data class AudioSignalChainSnapshot(
    val sourceSpec: String,
    val qualityTier: String,
    val dspSummary: String,
    val outputMode: AndroidOutputMode,
    val dsdStrategy: DsdOutputStrategy,
)

data class OpraHeadphonePreset(
    val id: String,
    val brand: String,
    val model: String,
    val source: String,
    val preampDb: Float,
    val tenBandGainsDb: List<Float>,
)

object OpraPresetCatalog {
    val presets: List<OpraHeadphonePreset> = listOf(
        OpraHeadphonePreset(
            id = "hd650",
            brand = "Sennheiser",
            model = "HD 650 (Harman 2018)",
            source = "OPRA",
            preampDb = -4.5f,
            tenBandGainsDb = listOf(4.2f, 3.0f, 0.4f, -1.8f, -0.5f, 0.2f, -1.0f, 1.5f, 1.8f, 1.4f),
        ),
        OpraHeadphonePreset(
            id = "blessing3",
            brand = "Moondrop",
            model = "Blessing 3 (Harman IEM)",
            source = "AutoEQ",
            preampDb = -3.2f,
            tenBandGainsDb = listOf(2.8f, 2.2f, 0.6f, -1.0f, 0.0f, 0.4f, -1.5f, -0.8f, -1.2f, 1.4f),
        ),
        OpraHeadphonePreset(
            id = "ie600",
            brand = "Sennheiser",
            model = "IE 600 (Reference)",
            source = "OPRA",
            preampDb = -2.5f,
            tenBandGainsDb = listOf(1.2f, 0.8f, -1.0f, -0.4f, 0.0f, 0.6f, 1.4f, 0.5f, -2.6f, 0.8f),
        ),
        OpraHeadphonePreset(
            id = "arya",
            brand = "HIFIMAN",
            model = "Arya Stealth Magnet",
            source = "OPRA",
            preampDb = -3.8f,
            tenBandGainsDb = listOf(3.2f, 2.6f, 0.8f, 0.0f, 0.4f, 1.6f, 1.0f, -1.8f, -2.2f, -0.8f),
        ),
        OpraHeadphonePreset(
            id = "dt1990",
            brand = "Beyerdynamic",
            model = "DT 1990 Pro",
            source = "OPRA",
            preampDb = -4.0f,
            tenBandGainsDb = listOf(3.0f, 2.4f, -0.4f, -1.5f, 0.0f, 0.6f, 1.2f, 1.0f, -4.6f, -1.0f),
        ),
    )

    fun buildSignalChain(
        track: TrackItem?,
        dspEnabled: Boolean,
        preampDb: Float,
        outputMode: AndroidOutputMode,
        dsdStrategy: DsdOutputStrategy,
    ): AudioSignalChainSnapshot {
        return AudioSignalChainSnapshot(
            sourceSpec = track?.audioSpecLine?.ifBlank { "等待播放曲目" } ?: "等待播放曲目",
            qualityTier = track?.qualityTier ?: "—",
            dspSummary = if (dspEnabled) "FluidEQ 已开启 (${String.format("%.1f", preampDb)} dB)" else "直通旁路",
            outputMode = outputMode,
            dsdStrategy = dsdStrategy,
        )
    }
}
