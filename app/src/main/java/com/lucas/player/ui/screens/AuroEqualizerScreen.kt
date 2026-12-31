package com.lucas.player.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.lucas.auro.designsystem.screens.AuroDsEqPreset
import com.lucas.auro.designsystem.screens.AuroDsEqualizerScreen
import com.lucas.player.data.MusicDatabase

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
    val dsPresets = remember(presets) {
        presets.map { preset ->
            AuroDsEqPreset(
                id = preset.name,
                name = preset.name,
                gains = preset.bandGains
            )
        }
    }

    AuroDsEqualizerScreen(
        eqEnabled = eqEnabled,
        onToggleEq = onToggleEq,
        bandGains = bandGains,
        onBandGainChange = onBandGainChange,
        presets = dsPresets,
        activePresetId = activePresetName,
        onSelectPreset = { selected ->
            presets.firstOrNull { it.name == selected.id }?.let(onSelectPreset)
        },
        preampDb = preampDb,
        onPreampChange = onPreampChange,
        toneEnabled = toneEnabled,
        onToggleTone = onToggleTone,
        bassDb = bassDb,
        onBassChange = onBassChange,
        trebleDb = trebleDb,
        onTrebleChange = onTrebleChange,
        balance = balance,
        onBalanceChange = onBalanceChange,
        isMono = isMono,
        onToggleMono = onToggleMono,
        onSavePreset = onSavePreset,
        onResetEq = onResetEq,
        onBack = onClose,
        listState = listState,
        modifier = modifier.fillMaxSize()
    )
}
