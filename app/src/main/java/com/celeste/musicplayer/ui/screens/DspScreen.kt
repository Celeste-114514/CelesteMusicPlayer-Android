package com.celeste.musicplayer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celeste.musicplayer.audio.CelesteDspController
import com.celeste.musicplayer.audio.DspUiState
import com.celeste.musicplayer.audio.FluidEqPreset
import com.celeste.musicplayer.audio.OpraPresetCatalog
import com.celeste.musicplayer.ui.theme.LocalSymfoniumPalette
import java.util.Locale
import kotlin.math.abs

private data class RackItemUi(
    val id: String,
    val name: String,
    val desc: String,
    val backendPending: Boolean = false,
)

/**
 * Full desktop-ported FluidEQ + OPRA + 12-Module DSP Rack frontend workbench.
 * Wired to existing CelesteDspController with clean Phase-2 Android Bit-Perfect / native DSP backend note.
 */
@Composable
fun DspScreen(
    dspState: DspUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onPreampChange: (Float) -> Unit,
    onToggleLimiter: (Boolean) -> Unit,
    onBandGainChange: (Int, Float) -> Unit,
    onApplyPreset: (FluidEqPreset) -> Unit,
    contentBottomPadding: Dp,
) {
    val palette = LocalSymfoniumPalette.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var opraQuery by remember { mutableStateOf("") }
    var activeOpraId by remember { mutableStateOf<String?>(null) }

    val rackItems = remember {
        listOf(
            RackItemUi("rg", "01. 回放增益 ReplayGain", "按音轨或专辑响度自动对齐电平"),
            RackItemUi("preamp", "02. 输入余量 Headroom", "前置增益防削波保护"),
            RackItemUi("eq", "03. FluidEQ 10 段均衡器", "实时频响曲线与多预设切换"),
            RackItemUi("opra", "04. OPRA / AutoEQ 耳机校正", "哈曼 / 参考目标曲线补偿"),
            RackItemUi("crossfeed", "05. 耳机交叉馈送 Crossfeed", "近场音箱自然声像结像", backendPending = true),
            RackItemUi("convolver", "06. 卷积脉冲响应 Convolver", "房间 / 器材 WAV IR 卷积", backendPending = true),
            RackItemUi("src", "07. 高精度重采样 SRC", "线性相位升频与倍频", backendPending = true),
            RackItemUi("dither", "08. TPDF 抖动整形 Dither", "降位深量化噪声整形", backendPending = true),
            RackItemUi("balance", "09. 声道平衡与单声道", "左右声道偏移微调"),
            RackItemUi("night", "10. 夜间动态范围压缩", "低音量聆听保留弱音细节"),
            RackItemUi("tube", "11. 偶次谐波模拟润色", "温和电子管暖声染色", backendPending = true),
            RackItemUi("limiter", "12. 防削波安全限幅器 Limiter", "输出级 -0.3 dBFS 峰值保护"),
        )
    }
    var rackEnabled by remember {
        mutableStateOf(setOf("rg", "preamp", "eq", "balance", "limiter"))
    }

    val activePresetId = CelesteDspController.presets.firstOrNull { preset ->
        preset.gainsDb.indices.all { idx ->
            abs(preset.gainsDb[idx] - (dspState.gainsDb.getOrNull(idx) ?: 0f)) < 0.08f
        }
    }?.id

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = contentBottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FluidEQ 与 DSP 工作台",
                        color = palette.onBg,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${dspState.activeBackendLabel} · 后端 Bit-Perfect 与浮点管线下一阶段接入",
                        color = palette.muted,
                        fontSize = 11.sp,
                    )
                }
                Switch(
                    checked = dspState.enabled,
                    onCheckedChange = onToggleEnabled,
                )
            }
        }

        // Sub-tabs: FluidEQ / OPRA / 12-Module Rack
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("FluidEQ 曲线", "OPRA 耳机校正", "12 项 DSP 机架").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, fontSize = 12.sp) },
                    )
                }
            }
        }

        if (selectedTab == 0) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.rail,
                    border = BorderStroke(1.dp, palette.border),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "实时频响曲线 (±12 dB)",
                            color = palette.muted,
                            fontSize = 12.sp,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(128.dp),
                        ) {
                            val midY = size.height / 2f
                            drawLine(
                                color = palette.border,
                                start = Offset(0f, midY),
                                end = Offset(size.width, midY),
                                strokeWidth = 1.5f,
                            )

                            val gains = dspState.gainsDb
                            if (gains.size >= 2) {
                                val stepX = size.width / (gains.size - 1)
                                val path = Path()
                                gains.forEachIndexed { idx, gain ->
                                    val x = idx * stepX
                                    val y = midY - (gain / 12f) * (size.height * 0.42f)
                                    if (idx == 0) path.moveTo(x, y)
                                    else {
                                        val prevX = (idx - 1) * stepX
                                        val prevY = midY - (gains[idx - 1] / 12f) * (size.height * 0.42f)
                                        val ctrlX = (prevX + x) / 2f
                                        path.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = if (dspState.enabled) palette.accent else palette.muted,
                                    style = Stroke(width = 4f, cap = StrokeCap.Round),
                                )
                                gains.forEachIndexed { idx, gain ->
                                    val x = idx * stepX
                                    val y = midY - (gain / 12f) * (size.height * 0.42f)
                                    drawCircle(
                                        color = if (dspState.enabled) palette.accent else palette.muted,
                                        radius = 5f,
                                        center = Offset(x, y),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(CelesteDspController.presets, key = { it.id }) { preset ->
                        FilterChip(
                            selected = activePresetId == preset.id,
                            onClick = { onApplyPreset(preset) },
                            label = { Text(preset.name, fontSize = 12.sp) },
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.rail,
                    border = BorderStroke(1.dp, palette.border),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("输入余量 / 前置增益 (Headroom)", color = palette.onBg, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text(
                                text = String.format(Locale.US, "%+.1f dB", dspState.preampDb),
                                color = palette.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Slider(
                            value = dspState.preampDb,
                            onValueChange = onPreampChange,
                            valueRange = -12f..6f,
                            enabled = dspState.enabled,
                            colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("输出防削波限幅器 (Safety Limiter)", color = palette.onBg, fontSize = 14.sp)
                            Switch(checked = dspState.limiterEnabled, onCheckedChange = onToggleLimiter, enabled = dspState.enabled)
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.rail,
                    border = BorderStroke(1.dp, palette.border),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CelesteDspController.bandLabels.forEachIndexed { idx, label ->
                            val gain = dspState.gainsDb.getOrElse(idx) { 0f }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("$label Hz", color = palette.muted, fontSize = 12.sp, modifier = Modifier.width(54.dp))
                                Slider(
                                    value = gain,
                                    onValueChange = { onBandGainChange(idx, it) },
                                    valueRange = -12f..12f,
                                    enabled = dspState.enabled,
                                    modifier = Modifier.weight(1f),
                                    colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                                )
                                Text(
                                    text = String.format(Locale.US, "%+.1f", gain),
                                    color = palette.onBg,
                                    fontSize = 12.sp,
                                    modifier = Modifier.width(42.dp),
                                )
                            }
                        }
                    }
                }
            }
        } else if (selectedTab == 1) {
            item {
                OutlinedTextField(
                    value = opraQuery,
                    onValueChange = { opraQuery = it },
                    placeholder = { Text("搜索耳机型号（HD 650 / Blessing 3 / IE 600 / Arya）") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }
            val filtered = OpraPresetCatalog.presets.filter {
                opraQuery.isBlank() ||
                    it.brand.contains(opraQuery, ignoreCase = true) ||
                    it.model.contains(opraQuery, ignoreCase = true)
            }
            items(filtered, key = { it.id }) { preset ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.rail,
                    border = BorderStroke(1.dp, if (activeOpraId == preset.id) palette.accent else palette.border),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${preset.brand} · ${preset.source}", color = palette.accent, fontSize = 11.sp)
                            Text(preset.model, color = palette.onBg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("前置 ${preset.preampDb} dB · 10 段目标补偿", color = palette.muted, fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                activeOpraId = preset.id
                                onToggleEnabled(true)
                                onPreampChange(preset.preampDb)
                                onApplyPreset(
                                    FluidEqPreset(
                                        id = preset.id,
                                        name = preset.model,
                                        gainsDb = preset.tenBandGainsDb,
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        ) {
                            Text(if (activeOpraId == preset.id) "已应用" else "应用", fontSize = 12.sp)
                        }
                    }
                }
            }
        } else {
            items(rackItems, key = { it.id }) { item ->
                val enabled = item.id in rackEnabled
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.rail,
                    border = BorderStroke(1.dp, palette.border),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (item.backendPending) "${item.name} · 后端预留" else item.name,
                                color = palette.onBg,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(item.desc, color = palette.muted, fontSize = 11.sp)
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = { checked ->
                                rackEnabled = if (checked) rackEnabled + item.id else rackEnabled - item.id
                            },
                        )
                    }
                }
            }
        }
    }
}
