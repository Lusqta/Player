package com.lucas.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lucas.player.data.MusicDatabase
import com.lucas.player.ui.components.AuroSlider
import com.lucas.player.ui.components.AuroSwitch
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.EditorialSectionHeader
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType
import com.lucas.player.ui.theme.LocalAuroBottomInset
import java.util.Locale

private val EQ_FREQS = listOf("31 Hz", "62 Hz", "125 Hz", "250 Hz", "500 Hz", "1 kHz", "2 kHz", "4 kHz", "8 kHz", "16 kHz")

@Composable
fun AuroEqualizerScreen(
    eqEnabled: Boolean,
    onToggleEq: (Boolean) -> Unit,
    toneEnabled: Boolean,
    onToggleTone: (Boolean) -> Unit,
    preampDb: Float,
    onPreampChange: (Float) -> Unit,
    bassDb: Float,
    onBassChange: (Float) -> Unit,
    trebleDb: Float,
    onTrebleChange: (Float) -> Unit,
    balance: Float,
    onBalanceChange: (Float) -> Unit,
    isMono: Boolean,
    onToggleMono: (Boolean) -> Unit,
    bandGains: List<Float>,
    onBandGainChange: (Int, Float) -> Unit,
    activePresetName: String,
    presets: List<MusicDatabase.EqPreset>,
    onSelectPreset: (MusicDatabase.EqPreset) -> Unit,
    onResetEq: () -> Unit = {},
    onSavePreset: () -> Unit = {},
    onDeletePreset: (MusicDatabase.EqPreset) -> Unit = {},
    onClose: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val bottomInset = LocalAuroBottomInset.current
    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AuroTopBar(
            title = "Equalizer",
            canGoBack = true,
            onBackClick = onClose,
            rightActions = {
                IconButton(onClick = onSavePreset) {
                    Icon(Icons.Rounded.Save, contentDescription = null, tint = Color.White)
                }
                IconButton(onClick = onResetEq) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
                }
            }
        )
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = bottomInset + 24.dp)) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("EQ Enabled", style = AuroType.Body)
                    AuroSwitch(checked = eqEnabled, onCheckedChange = onToggleEq)
                }
                HorizontalDivider(color = AuroColor.Separator)
            }
            if (presets.isNotEmpty()) {
                item {
                    EditorialSectionHeader("Presets")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(presets, key = { it.id }) { preset ->
                            FilterChip(
                                selected = preset.name == activePresetName,
                                onClick = { onSelectPreset(preset) },
                                label = { Text(preset.name) }
                            )
                        }
                    }
                }
            }
            item {
                EditorialSectionHeader("Preamp & Bands")
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    WireLabeledSlider("Preamp", preampDb, -12f..12f, onPreampChange, enabled = eqEnabled)
                    bandGains.forEachIndexed { idx, gain ->
                        val label = EQ_FREQS.getOrElse(idx) { "Band ${idx + 1}" }
                        WireLabeledSlider(label, gain, -12f..12f, { onBandGainChange(idx, it) }, enabled = eqEnabled)
                    }
                }
                HorizontalDivider(color = AuroColor.Separator, modifier = Modifier.padding(top = 8.dp))
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tone", style = AuroType.Body)
                    AuroSwitch(checked = toneEnabled, onCheckedChange = onToggleTone)
                }
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    WireLabeledSlider("Bass", bassDb, -12f..12f, onBassChange, enabled = toneEnabled)
                    WireLabeledSlider("Treble", trebleDb, -12f..12f, onTrebleChange, enabled = toneEnabled)
                    WireLabeledSlider("Balance", balance, -1f..1f, onBalanceChange)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mono", style = AuroType.Body)
                    AuroSwitch(checked = isMono, onCheckedChange = onToggleMono)
                }
            }
        }
    }
}

@Composable
private fun WireLabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    enabled: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = AuroType.Subtitle)
            Text(String.format(Locale.US, "%+.1f", value), style = AuroType.MicroLabel)
        }
        AuroSlider(value = value, onValueChange = onChange, valueRange = range, enabled = enabled)
    }
}
