package com.lucas.auro.designsystem.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.components.AuroDsSwitch
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroStaticCrystalSurface
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.theme.AuroDs

@Immutable
data class AuroDsSettingsFolder(
    val id: String,
    val name: String,
    val pathLabel: String,
    val trackCountLabel: String
)

enum class AuroDsBackupState {
    IDLE,
    EXPORTING,
    RESTORING
}

/**
 * Etapa 5 — Configurações agrupadas em painéis elevados sem bordas externas sobre OLED `#000000`.
 * Mantém todos os controles reais do app: Pastas SAF, Reprodução/Exibição e Backup `.zip`.
 */
@Composable
fun AuroDsSettingsScreen(
    folders: List<AuroDsSettingsFolder>,
    onAddFolder: () -> Unit,
    onRemoveFolder: (AuroDsSettingsFolder) -> Unit,
    onRescanLibrary: () -> Unit,
    gaplessEnabled: Boolean,
    onGaplessChange: (Boolean) -> Unit,
    pauseOnDisconnect: Boolean,
    onPauseOnDisconnectChange: (Boolean) -> Unit,
    resumeOnConnect: Boolean,
    onResumeOnConnectChange: (Boolean) -> Unit,
    showFileFormat: Boolean,
    onShowFileFormatChange: (Boolean) -> Unit,
    pauseGifs: Boolean,
    onPauseGifsChange: (Boolean) -> Unit,
    backupState: AuroDsBackupState,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    glassSpec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Buttons,
    reducedTransparency: Boolean = false,
    listState: LazyListState = rememberLazyListState()
) {
    val cardShape = ContinuousRoundedCornerShape(18.dp, 0.6f)
    val buttonShape = ContinuousRoundedCornerShape(14.dp, 0.6f)
    var pendingDeleteFolder by remember { mutableStateOf<AuroDsSettingsFolder?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AuroDs.colors.background)
    ) {
        // Top bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 12.dp)
        ) {
            val backInteraction = remember { MutableInteractionSource() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .auroPressScale(backInteraction, pressedScale = 0.92f)
                    .auroStaticCrystalSurface(CircleShape, spec = glassSpec, reducedTransparency = reducedTransparency)
                    .clickable(
                        interactionSource = backInteraction,
                        indication = null,
                        onClick = onBack
                    )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Configurações",
                style = AuroDs.typography.headline,
                color = AuroDs.colors.textPrimary,
                maxLines = 1
            )
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .navigationBarsPadding()
        ) {
            // 1. Library & Folders
            item(key = "settings_library", contentType = "settings_group") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionHeader("Biblioteca e pastas")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(AuroDs.colors.canvasElevated)
                    ) {
                        folders.forEachIndexed { idx, folder ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 60.dp)
                                    .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Folder,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.86f),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.name,
                                        style = AuroDs.typography.body.copy(fontWeight = FontWeight.Medium),
                                        color = AuroDs.colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${folder.pathLabel} · ${folder.trackCountLabel}",
                                        style = AuroDs.typography.numeric.copy(
                                            fontSize = 12.sp,
                                            color = AuroDs.colors.textSecondary
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val deleteInteraction = remember(folder.id) { MutableInteractionSource() }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .auroPressScale(deleteInteraction, pressedScale = 0.90f)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = deleteInteraction,
                                            indication = null,
                                            onClick = { pendingDeleteFolder = folder }
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remover ${folder.name}",
                                        tint = AuroDs.colors.danger,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (idx < folders.lastIndex) {
                                SettingsInnerDivider(startInset = 48.dp)
                            }
                        }

                        if (folders.isNotEmpty()) {
                            SettingsInnerDivider(startInset = 16.dp)
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            SettingsActionButton(
                                text = "Adicionar pasta",
                                primary = true,
                                enabled = true,
                                shape = buttonShape,
                                onClick = onAddFolder,
                                modifier = Modifier.weight(1f)
                            )
                            SettingsActionButton(
                                text = "Re-escanear",
                                primary = false,
                                enabled = true,
                                shape = buttonShape,
                                onClick = onRescanLibrary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Playback & Display
            item(key = "settings_playback", contentType = "settings_group") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionHeader("Reprodução e exibição")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(AuroDs.colors.canvasElevated)
                    ) {
                        SettingsSwitchRow(
                            title = "Reprodução sem pausas (Gapless)",
                            subtitle = "Transição contínua entre faixas do álbum",
                            checked = gaplessEnabled,
                            onCheckedChange = onGaplessChange
                        )
                        SettingsInnerDivider(startInset = 16.dp)
                        SettingsSwitchRow(
                            title = "Pausar ao desconectar fone",
                            subtitle = "Interrompe ao remover fones com fio ou Bluetooth",
                            checked = pauseOnDisconnect,
                            onCheckedChange = onPauseOnDisconnectChange
                        )
                        SettingsInnerDivider(startInset = 16.dp)
                        SettingsSwitchRow(
                            title = "Retomar ao conectar",
                            subtitle = "Continua automaticamente ao reconectar áudio",
                            checked = resumeOnConnect,
                            onCheckedChange = onResumeOnConnectChange
                        )
                        SettingsInnerDivider(startInset = 16.dp)
                        SettingsSwitchRow(
                            title = "Exibir formato do arquivo",
                            subtitle = "Mostra FLAC, OPUS ou MP3 nas listas",
                            checked = showFileFormat,
                            onCheckedChange = onShowFileFormatChange
                        )
                        SettingsInnerDivider(startInset = 16.dp)
                        SettingsSwitchRow(
                            title = "Pausar GIFs animados",
                            subtitle = "Mantém capas animadas estáticas para economizar bateria",
                            checked = pauseGifs,
                            onCheckedChange = onPauseGifsChange
                        )
                    }
                }
            }

            // 3. Backup & Restore (grouped rows instead of competing primary button)
            item(key = "settings_backup", contentType = "settings_group") {
                val isIdle = backupState == AuroDsBackupState.IDLE
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionHeader("Backup e restauração")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(AuroDs.colors.canvasElevated)
                    ) {
                        SettingsListActionRow(
                            icon = Icons.Rounded.Upload,
                            title = if (backupState == AuroDsBackupState.EXPORTING) {
                                "Exportando backup..."
                            } else {
                                "Exportar backup (.zip)"
                            },
                            enabled = isIdle,
                            onClick = onExportBackup
                        )
                        SettingsInnerDivider(startInset = 48.dp)
                        SettingsListActionRow(
                            icon = Icons.Rounded.Download,
                            title = if (backupState == AuroDsBackupState.RESTORING) {
                                "Restaurando backup..."
                            } else {
                                "Restaurar backup"
                            },
                            enabled = isIdle,
                            onClick = onRestoreBackup
                        )
                    }
                    Text(
                        text = "Inclui playlists, favoritos, capas personalizadas e equalizador.",
                        style = AuroDs.typography.caption.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        ),
                        color = AuroDs.colors.textTertiary,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }

            // Footer
            item(key = "settings_footer", contentType = "footer") {
                Text(
                    text = "Aurō Player · Motor C++ Oboe/FFmpeg · 32-bit float",
                    style = AuroDs.typography.numeric.copy(
                        fontSize = 12.sp,
                        color = AuroDs.colors.textTertiary
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 18.dp)
                )
            }
        }
    }

    pendingDeleteFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { pendingDeleteFolder = null },
            containerColor = AuroDs.colors.surface,
            titleContentColor = AuroDs.colors.textPrimary,
            textContentColor = AuroDs.colors.textSecondary,
            title = {
                Text(
                    text = "Remover pasta?",
                    style = AuroDs.typography.title
                )
            },
            text = {
                Text(
                    text = "As músicas de \"${folder.name}\" deixarão de aparecer na biblioteca. Os arquivos no aparelho não serão apagados.",
                    style = AuroDs.typography.body.copy(fontSize = 14.sp, lineHeight = 20.sp)
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteFolder = null }) {
                    Text(
                        text = "Cancelar",
                        style = AuroDs.typography.label,
                        color = AuroDs.colors.textPrimary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveFolder(folder)
                        pendingDeleteFolder = null
                    }
                ) {
                    Text(
                        text = "Remover",
                        style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                        color = AuroDs.colors.danger
                    )
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = AuroDs.typography.caption.copy(
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.sp
        ),
        color = AuroDs.colors.textSecondary,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 58.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(start = 16.dp, end = 14.dp, top = 10.dp, bottom = 10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = AuroDs.typography.body.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = AuroDs.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = AuroDs.typography.caption.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                ),
                color = AuroDs.colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(12.dp))
        AuroDsSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsListActionRow(
    icon: ImageVector,
    title: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.86f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = AuroDs.typography.body.copy(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = AuroDs.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = AuroDs.colors.textTertiary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsActionButton(
    text: String,
    primary: Boolean,
    enabled: Boolean,
    shape: ContinuousRoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .auroPressScale(interactionSource, enabled = enabled, pressedScale = 0.95f)
            .clip(shape)
            .background(if (primary) Color.White else Color.White.copy(alpha = 0.09f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 12.dp)
    ) {
        Text(
            text = text,
            style = AuroDs.typography.label.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = if (primary) Color.Black else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsInnerDivider(startInset: Dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startInset, end = 16.dp)
            .height(0.5.dp)
            .background(AuroDs.colors.border.copy(alpha = 0.65f))
    )
}
