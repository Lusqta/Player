package com.lucas.player.designsystem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.components.AuroDsButton
import com.lucas.auro.designsystem.components.AuroDsSectionCard
import com.lucas.auro.designsystem.components.AuroDsSlider
import com.lucas.auro.designsystem.surface.AuroDsSurface
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.auro.designsystem.theme.AuroDsTheme

class DesignSystemCatalogActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AuroDsTheme {
                CatalogHome()
            }
        }
    }
}

private enum class CatalogTab(val label: String) {
    TOKENS("Tokens"),
    SURFACES("Superfícies"),
    COMPONENTS("Componentes"),
    PLAYER_LAB("Player Lab")
}

@Composable
private fun CatalogHome() {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = CatalogTab.entries

    Scaffold(
        containerColor = AuroDs.colors.background,
        bottomBar = {
            NavigationBar(containerColor = AuroDs.colors.surface) {
                tabs.forEachIndexed { index, tab ->
                    val icon = when (tab) {
                        CatalogTab.TOKENS -> Icons.Rounded.Palette
                        CatalogTab.SURFACES -> Icons.Rounded.Layers
                        CatalogTab.COMPONENTS -> Icons.Rounded.Widgets
                        CatalogTab.PLAYER_LAB -> Icons.Rounded.PlayCircle
                    }
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = AuroDs.spacing.md)
        ) {
            Spacer(Modifier.height(AuroDs.spacing.md))
            Text("Aurō DS", style = AuroDs.typography.display, color = AuroDs.colors.textPrimary)
            Text(
                "Sandbox independente para construir e testar o Design System",
                style = AuroDs.typography.caption,
                color = AuroDs.colors.textSecondary
            )
            Spacer(Modifier.height(AuroDs.spacing.md))

            when (tabs[selectedTab]) {
                CatalogTab.TOKENS -> TokensTab()
                CatalogTab.SURFACES -> SurfacesTab()
                CatalogTab.COMPONENTS -> ComponentsTab()
                CatalogTab.PLAYER_LAB -> PlayerLabTab()
            }
        }
    }
}

@Composable
private fun TokensTab() {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(AuroDs.spacing.md),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            AuroDsSectionCard("Cores") {
                val swatches = listOf(
                    "background" to AuroDs.colors.background,
                    "surface" to AuroDs.colors.surface,
                    "surfaceVariant" to AuroDs.colors.surfaceVariant,
                    "border" to AuroDs.colors.border,
                    "primary" to AuroDs.colors.primary,
                    "textPrimary" to AuroDs.colors.textPrimary,
                    "textSecondary" to AuroDs.colors.textSecondary,
                    "danger" to AuroDs.colors.danger,
                    "success" to AuroDs.colors.success
                )
                Column(verticalArrangement = Arrangement.spacedBy(AuroDs.spacing.xs)) {
                    swatches.forEach { (name, color) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(AuroDs.shapes.small)
                                    .background(color)
                                    .border(1.dp, AuroDs.colors.border, AuroDs.shapes.small)
                            )
                            Spacer(Modifier.width(AuroDs.spacing.sm))
                            Text(name, style = AuroDs.typography.body, color = AuroDs.colors.textPrimary)
                        }
                    }
                }
            }
        }
        item {
            AuroDsSectionCard("Tipografia") {
                Column(verticalArrangement = Arrangement.spacedBy(AuroDs.spacing.xs)) {
                    Text("Display — Aurō Player", style = AuroDs.typography.display)
                    Text("Title — Tocando agora", style = AuroDs.typography.title)
                    Text("Body — Midnight Signals · M83", style = AuroDs.typography.body)
                    Text("Label — Botões e abas", style = AuroDs.typography.label)
                    Text("Caption — 01:38 / 04:03 · 16-bit FLAC", style = AuroDs.typography.caption, color = AuroDs.colors.textSecondary)
                }
            }
        }
        item {
            AuroDsSectionCard("Espaçamentos") {
                Column(verticalArrangement = Arrangement.spacedBy(AuroDs.spacing.xs)) {
                    SpacingRow("xxs (4dp)", AuroDs.spacing.xxs)
                    SpacingRow("xs (8dp)", AuroDs.spacing.xs)
                    SpacingRow("sm (12dp)", AuroDs.spacing.sm)
                    SpacingRow("md (16dp)", AuroDs.spacing.md)
                    SpacingRow("lg (24dp)", AuroDs.spacing.lg)
                    SpacingRow("xl (32dp)", AuroDs.spacing.xl)
                }
            }
        }
        item {
            AuroDsSectionCard("Formas (Shapes)") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AuroDs.spacing.sm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        "small" to AuroDs.shapes.small,
                        "med" to AuroDs.shapes.medium,
                        "large" to AuroDs.shapes.large,
                        "pill" to AuroDs.shapes.pill
                    ).forEach { (label, shape) ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(shape)
                                .background(AuroDs.colors.surfaceVariant)
                                .border(1.dp, AuroDs.colors.border, shape)
                        ) {
                            Text(label, style = AuroDs.typography.caption)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(AuroDs.spacing.lg)) }
    }
}

@Composable
private fun SpacingRow(label: String, size: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = AuroDs.typography.caption, modifier = Modifier.width(84.dp), color = AuroDs.colors.textSecondary)
        Box(
            modifier = Modifier
                .width(size * 3)
                .height(10.dp)
                .background(AuroDs.colors.primary, RoundedCornerShape(3.dp))
        )
    }
}

@Composable
private fun SurfacesTab() {
    var useColorBackdrop by remember { mutableStateOf(true) }

    Column(
        verticalArrangement = Arrangement.spacedBy(AuroDs.spacing.md),
        modifier = Modifier.fillMaxSize()
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(AuroDs.spacing.xs)) {
            FilterChip(
                selected = useColorBackdrop,
                onClick = { useColorBackdrop = true },
                label = { Text("Fundo colorido") }
            )
            FilterChip(
                selected = !useColorBackdrop,
                onClick = { useColorBackdrop = false },
                label = { Text("Fundo escuro") }
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(AuroDs.shapes.large)
                .background(
                    if (useColorBackdrop) {
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF4F2D7F),
                                Color(0xFFD14B8F),
                                Color(0xFFE6834D),
                                Color(0xFF1F4E79)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0A0A0C), Color(0xFF15151A))
                        )
                    }
                )
        ) {
            AuroDsSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AuroDs.spacing.lg)
                    .height(120.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize().padding(AuroDs.spacing.md)
                ) {
                    Text("AuroDsSurface", style = AuroDs.typography.title)
                    Text(
                        "Pronta para receber os shaders de vidro que escolhermos",
                        style = AuroDs.typography.caption,
                        color = AuroDs.colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ComponentsTab() {
    var sliderValue by remember { mutableFloatStateOf(0.42f) }
    var toggled by remember { mutableStateOf(true) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(AuroDs.spacing.md),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            AuroDsSectionCard("Botões") {
                Row(horizontalArrangement = Arrangement.spacedBy(AuroDs.spacing.sm)) {
                    AuroDsButton(text = "Primário", onClick = {})
                    AuroDsButton(text = "Contorno", onClick = {}, outlined = true)
                    AuroDsButton(text = "Inativo", onClick = {}, enabled = false)
                }
            }
        }
        item {
            AuroDsSectionCard("Slider") {
                Text("Valor: ${(sliderValue * 100).toInt()}%", style = AuroDs.typography.caption, color = AuroDs.colors.textSecondary)
                AuroDsSlider(value = sliderValue, onValueChange = { sliderValue = it })
            }
        }
        item {
            AuroDsSectionCard("Alternância") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Opção de exemplo", style = AuroDs.typography.body)
                    Switch(checked = toggled, onCheckedChange = { toggled = it })
                }
            }
        }
    }
}

@Composable
private fun PlayerLabTab() {
    AuroDsSectionCard("Sandbox do Player") {
        Column(verticalArrangement = Arrangement.spacedBy(AuroDs.spacing.xs)) {
            Text(
                "Aqui vamos prototipar e validar Mini Player, Barra de Navegação e tela Now Playing antes de aplicar no Auro Player.",
                style = AuroDs.typography.body,
                color = AuroDs.colors.textSecondary
            )
            Text(
                "Status: aguardando escolha das skills e primeiras perguntas do Design System.",
                style = AuroDs.typography.caption,
                color = AuroDs.colors.textTertiary
            )
        }
    }
}
