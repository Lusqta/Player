package com.lucas.player.designsystem

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroStaticCrystalSurface
import com.lucas.auro.designsystem.player.rememberSystemReduceMotion
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.theme.AuroDs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

// -----------------------------------------------------------------------------
// Exact physics formulas from apple-design (§6, §9) & gestures skill
// -----------------------------------------------------------------------------
private fun appleRubberBand(overshoot: Float, dimension: Float, constant: Float = 0.55f): Float {
    val safeDim = dimension.coerceAtLeast(1f)
    return (overshoot * safeDim * constant) / (safeDim + constant * abs(overshoot))
}

private fun appleProject(initialVelocityPxPerSec: Float, decelerationRate: Float = 0.998f): Float {
    return (initialVelocityPxPerSec / 1000f) * decelerationRate / (1f - decelerationRate)
}

internal enum class MotionPreviewMode(val shortLabel: String) {
    CURRENT("Atual"),
    OPTION_A("Opção A"),
    OPTION_B("Opção B")
}

internal enum class MotionDecision(val label: String, val exportToken: String) {
    A("Escolher A", "A"),
    B("Escolher B", "B"),
    KEEP("Manter", "Atual")
}

private data class MotionCardMeta(
    val id: String,
    val title: String,
    val summary: String,
    val skillSource: String,
    val currentDesc: String,
    val optionADesc: String,
    val optionBDesc: String
)

private val MOTION_CARDS = listOf(
    MotionCardMeta(
        id = "A1",
        title = "Abertura Mini Player ↔ Player",
        summary = "Quando o Player sobe, o Início fica parado e o toque usa a mesma mola de um arremesso.",
        skillSource = "Apple Design + Gestures",
        currentDesc = "Atual: fundo chapado e mesma reação no toque ou no empurrão.",
        optionADesc = "A: fundo recua/arredonda/escurece 1:1; toque sem quique e arremesso com impulso real.",
        optionBDesc = "B: fundo imóvel (mais leve), mas com toque sem quique e impulso real no arremesso."
    ),
    MotionCardMeta(
        id = "A2",
        title = "Gavetas de vidro (Menu, Fila, Info)",
        summary = "Hoje, soltar no meio trava em 1 quadro, ignora empurrão rápido e bate seco no topo.",
        skillSource = "Apple Design + Gestures",
        currentDesc = "Atual: volta dura em 1 quadro, ignora empurrão rápido e trava rígida no topo.",
        optionADesc = "A: acompanha o dedo 1:1, interrompe no ar, cancela se voltar, fecha no empurrão e estica no topo.",
        optionBDesc = "B: igual à A com mola e velocidade, mas com batente firme no topo (sem esticar)."
    ),
    MotionCardMeta(
        id = "A3",
        title = "Arrasto de faixa (G1) + aviso contínuo",
        summary = "Puxar a faixa bate seco no limite e o aviso de confirmação surge do nada.",
        skillSource = "Gestures + Emil Kowalski",
        currentDesc = "Atual: parede dura no limite e aviso aparece seco sem movimento.",
        optionADesc = "A: elástico Apple ao puxar, ícone + vibração no mesmo quadro e aviso subindo/descendo suave.",
        optionBDesc = "B: puxada firme controlada e aviso aparecendo com fusão discreta."
    ),
    MotionCardMeta(
        id = "A4",
        title = "Troca de faixa no dedo (capa e cor)",
        summary = "A capa não segue o dedo e trocar de música corta arte, nome e cor de uma vez só.",
        skillSource = "Apple Design + Choreograph + Jakub",
        currentDesc = "Atual: capa não arrasta e tudo troca bruscamente em 1 quadro.",
        optionADesc = "A: capa acompanha o dedo 1:1, entra na direção do toque e a cor dissolve líquida.",
        optionBDesc = "B: fusão com névoa suave (evita duas capas embaralhadas) + cor dissolvendo líquida."
    ),
    MotionCardMeta(
        id = "A5",
        title = "Barra de progresso (resposta imediata)",
        summary = "Reagir já no instante em que o dedo encosta dá muito mais controle ao buscar um trecho.",
        skillSource = "Apple Design + Gestures",
        currentDesc = "Atual: linha fina fixa com crescimento mínimo da bolinha.",
        optionADesc = "A: engrossa em cápsula sob o dedo, bolinha se funde na barra e o tempo destaca.",
        optionBDesc = "B: mantém linha fina com halo translúcido sob o dedo + vibração suave nas pontas."
    ),
    MotionCardMeta(
        id = "A6",
        title = "Navegação (Álbum, Artista, Letras)",
        summary = "Trocar rápido de tela hoje pisca seco, sem continuidade nem direção.",
        skillSource = "Emil Kowalski + Choreograph",
        currentDesc = "Atual: corte seco instantâneo entre telas.",
        optionADesc = "A: Álbum empurra lateral com leve profundidade (sem quique); Letras sobe e volta pelo mesmo lado.",
        optionBDesc = "B: fusão editorial ultra-rápida (180ms) com micro-escala e saída ainda mais curta."
    ),
    MotionCardMeta(
        id = "A7",
        title = "Estados da música (Play, Coração, Fila)",
        summary = "Ícone de Play muda duro, curtir não responde no dedo e a Fila pula de lugar.",
        skillSource = "Jakub Krehel + M3 Expressive",
        currentDesc = "Atual: Play/Pause e coração trocam secos; itens da fila pulam e ícone fica congelado.",
        optionADesc = "A: troca macia do ícone (triângulo centralizado), luz acalma pausado, batida única ao curtir e fila viva.",
        optionBDesc = "B: só troca macia do Play/Pause e deslize da fila; sem pulso no coração nem barrinhas."
    ),
    MotionCardMeta(
        id = "A8",
        title = "Equalizador + abas rápidas",
        summary = "Mudar preset salta seco e a física geral precisa ser uma só em todo o app.",
        skillSource = "Design Motion Principles + M3",
        currentDesc = "Atual: curva, barras e abas mudam instantaneamente.",
        optionADesc = "A: curva DSP flui firme (sem quique bobo) + abas em troca rápida de cor (150ms, sem deslizar).",
        optionBDesc = "B: curva instantânea e só abas/filtros com a troca rápida de cor unificada."
    )
)

@Composable
internal fun MotionAuditLabScreen(
    albums: List<SampleAlbum>,
    glassSpec: AuroDsOrganicGlassSpec,
    reducedTransparency: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewModes = remember {
        mutableStateMapOf<String, MotionPreviewMode>().apply {
            MOTION_CARDS.forEach { put(it.id, MotionPreviewMode.OPTION_A) }
        }
    }
    val decisions = remember { mutableStateMapOf<String, MotionDecision>() }
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    var copiedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(2600L)
            copiedFeedback = false
        }
    }

    val decidedCount = decisions.size
    val exportSummary = remember(decisions.toMap()) {
        MOTION_CARDS.joinToString(" • ") { meta ->
            val picked = decisions[meta.id]?.exportToken ?: "?"
            "${meta.id}: $picked"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AuroDs.colors.background)
    ) {
        // Top Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            val backInteraction = remember { MutableInteractionSource() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .auroPressScale(backInteraction, pressedScale = 0.92f)
                    .size(44.dp)
                    .auroStaticCrystalSurface(
                        CircleShape,
                        spec = glassSpec,
                        reducedTransparency = reducedTransparency
                    )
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Estúdio de Animações",
                    style = AuroDs.typography.headline,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = "8 testes físicos em 120Hz · com skills completas",
                    style = AuroDs.typography.caption,
                    color = AuroDs.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 40.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .navigationBarsPadding()
        ) {
            // Global preview bar + counter
            item(key = "motion_header_controls") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            item {
                                QuickPreviewChip(text = "Tudo A") {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    MOTION_CARDS.forEach { previewModes[it.id] = MotionPreviewMode.OPTION_A }
                                }
                            }
                            item {
                                QuickPreviewChip(text = "Tudo B") {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    MOTION_CARDS.forEach { previewModes[it.id] = MotionPreviewMode.OPTION_B }
                                }
                            }
                            item {
                                QuickPreviewChip(text = "Atual") {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    MOTION_CARDS.forEach { previewModes[it.id] = MotionPreviewMode.CURRENT }
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(AuroDs.shapes.pill)
                                .background(
                                    if (decidedCount == MOTION_CARDS.size) Color.White else AuroDs.colors.surfaceVariant
                                )
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "$decidedCount/${MOTION_CARDS.size}",
                                style = AuroDs.typography.numeric.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (decidedCount == MOTION_CARDS.size) Color.Black else Color.White
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Teste cada item no dedo (arraste, empurre rápido e interrompa no meio) e escolha A, B ou Manter.",
                        style = AuroDs.typography.caption,
                        color = AuroDs.colors.textTertiary
                    )
                }
            }

            items(items = MOTION_CARDS, key = { it.id }) { meta ->
                val mode = previewModes[meta.id] ?: MotionPreviewMode.OPTION_A
                val decision = decisions[meta.id]
                MotionAuditCard(
                    meta = meta,
                    mode = mode,
                    decision = decision,
                    onModeChange = { nextMode ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        previewModes[meta.id] = nextMode
                    },
                    onDecisionChange = { nextDecision ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        decisions[meta.id] = nextDecision
                        previewModes[meta.id] = when (nextDecision) {
                            MotionDecision.A -> MotionPreviewMode.OPTION_A
                            MotionDecision.B -> MotionPreviewMode.OPTION_B
                            MotionDecision.KEEP -> MotionPreviewMode.CURRENT
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    when (meta.id) {
                        "A1" -> PlaygroundA1PlayerDepth(mode = mode, album = albums[0])
                        "A2" -> PlaygroundA2GlassSheet(mode = mode)
                        "A3" -> PlaygroundA3SwipeAndToast(mode = mode, album = albums[0])
                        "A4" -> PlaygroundA4TrackSwipe(mode = mode, albums = albums)
                        "A5" -> PlaygroundA5Seekbar(mode = mode)
                        "A6" -> PlaygroundA6Navigation(mode = mode, albums = albums)
                        "A7" -> PlaygroundA7MusicStates(mode = mode, albums = albums)
                        "A8" -> PlaygroundA8EqAndTabs(mode = mode)
                    }
                }
            }

            // Deliberate Restraint Card (improve-animations/REMOVE.md + anti-checklist.md)
            item(key = "motion_restraint_card") {
                val cardShape = remember { ContinuousRoundedCornerShape(20.dp, 0.6f) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(cardShape)
                        .background(Color(0xFF101218))
                        .border(0.75.dp, Color.White.copy(alpha = 0.08f), cardShape)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "O que NÃO animamos (de propósito)",
                        style = AuroDs.typography.title.copy(fontSize = 16.sp),
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Cortes intencionais para o app continuar rápido e sem cara de genérico:",
                        style = AuroDs.typography.caption,
                        color = AuroDs.colors.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    val exclusions = listOf(
                        "Abas da barra inferior sem deslize (uso constante todo dia — só cor rápida de 150ms).",
                        "Listas de Biblioteca, Busca e Álbum sem entrada em cascata lenta.",
                        "Botões e ícones parados sem brilho pulsante infinito.",
                        "Menus e toques simples sem quique exagerado (mola elástica só quando o dedo arrasta/arremessa)."
                    )
                    exclusions.forEach { text ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(vertical = 3.dp)
                        ) {
                            Text(
                                text = "•",
                                style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF93C5FD),
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                text = text,
                                style = AuroDs.typography.caption.copy(fontSize = 12.sp, lineHeight = 17.sp),
                                color = Color.White.copy(alpha = 0.84f)
                            )
                        }
                    }
                }
            }

            // Bottom Export Card
            item(key = "motion_export_card") {
                val cardShape = remember { ContinuousRoundedCornerShape(22.dp, 0.6f) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(cardShape)
                        .background(AuroDs.colors.canvasElevated)
                        .border(1.dp, Color.White.copy(alpha = 0.08f), cardShape)
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Suas escolhas ($decidedCount de ${MOTION_CARDS.size})",
                            style = AuroDs.typography.title,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Quando terminar de testar no celular, copie o resumo abaixo e cole no chat.",
                        style = AuroDs.typography.caption,
                        color = AuroDs.colors.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    SelectionContainer {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(ContinuousRoundedCornerShape(14.dp, 0.6f))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = exportSummary,
                                style = AuroDs.typography.numeric.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 19.sp,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    val copyInteraction = remember { MutableInteractionSource() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .auroPressScale(copyInteraction, pressedScale = 0.96f)
                            .clip(AuroDs.shapes.pill)
                            .background(if (copiedFeedback) Color(0xFF34C759) else Color.White)
                            .clickable(
                                interactionSource = copyInteraction,
                                indication = null
                            ) {
                                clipboardManager.setText(AnnotatedString(exportSummary))
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                copiedFeedback = true
                            }
                    ) {
                        Icon(
                            imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (copiedFeedback) "Copiado! Pode colar direto no chat" else "Copiar minhas escolhas",
                            style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPreviewChip(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .auroPressScale(interaction, pressedScale = 0.94f)
            .clip(AuroDs.shapes.pill)
            .background(AuroDs.colors.surface)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
            color = Color.White
        )
    }
}

@Composable
private fun MotionAuditCard(
    meta: MotionCardMeta,
    mode: MotionPreviewMode,
    decision: MotionDecision?,
    onModeChange: (MotionPreviewMode) -> Unit,
    onDecisionChange: (MotionDecision) -> Unit,
    modifier: Modifier = Modifier,
    playground: @Composable () -> Unit
) {
    val cardShape = remember { ContinuousRoundedCornerShape(20.dp, 0.6f) }
    val innerShape = remember { ContinuousRoundedCornerShape(16.dp, 0.6f) }
    val segShape = remember { ContinuousRoundedCornerShape(12.dp, 0.6f) }
    val modeDesc = when (mode) {
        MotionPreviewMode.CURRENT -> meta.currentDesc
        MotionPreviewMode.OPTION_A -> meta.optionADesc
        MotionPreviewMode.OPTION_B -> meta.optionBDesc
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(AuroDs.colors.canvasElevated)
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(AuroDs.shapes.pill)
                    .background(Color.White)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = meta.id,
                    style = AuroDs.typography.numeric.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.Black
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = meta.skillSource,
                style = AuroDs.typography.caption.copy(fontSize = 11.sp),
                color = AuroDs.colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (decision != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(AuroDs.shapes.pill)
                        .background(Color(0xFF34C759).copy(alpha = 0.20f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = when (decision) {
                            MotionDecision.A -> "✓ A"
                            MotionDecision.B -> "✓ B"
                            MotionDecision.KEEP -> "✓ Atual"
                        },
                        style = AuroDs.typography.caption.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color(0xFF34C759)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = meta.title,
            style = AuroDs.typography.title.copy(fontSize = 17.sp, lineHeight = 22.sp),
            color = Color.White
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = meta.summary,
            style = AuroDs.typography.caption.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
            color = AuroDs.colors.textSecondary
        )
        Spacer(Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(segShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(3.dp)
        ) {
            MotionPreviewMode.entries.forEach { option ->
                val selected = option == mode
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 32.dp)
                        .clip(ContinuousRoundedCornerShape(9.dp, 0.6f))
                        .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onModeChange(option) }
                        .padding(vertical = 5.dp)
                ) {
                    Text(
                        text = option.shortLabel,
                        style = AuroDs.typography.caption.copy(
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (selected) Color.White else AuroDs.colors.textTertiary
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = modeDesc,
            style = AuroDs.typography.caption.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
            color = when (mode) {
                MotionPreviewMode.CURRENT -> AuroDs.colors.textTertiary
                MotionPreviewMode.OPTION_A -> Color(0xFF93C5FD)
                MotionPreviewMode.OPTION_B -> Color(0xFFC4B5FD)
            }
        )
        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(innerShape)
                .background(Color(0xFF0A0B0F))
                .border(0.5.dp, Color.White.copy(alpha = 0.08f), innerShape)
        ) {
            playground()
        }

        Spacer(Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MotionDecision.entries.forEach { opt ->
                val isPicked = decision == opt
                val interaction = remember(opt) { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 36.dp)
                        .auroPressScale(interaction, pressedScale = 0.94f)
                        .clip(AuroDs.shapes.pill)
                        .background(if (isPicked) Color.White else AuroDs.colors.surfaceVariant)
                        .clickable(interactionSource = interaction, indication = null) {
                            onDecisionChange(opt)
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = opt.label,
                        style = AuroDs.typography.caption.copy(
                            fontSize = 11.5.sp,
                            fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isPicked) Color.Black else Color.White.copy(alpha = 0.86f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SampleCoverThumb(album: SampleAlbum, modifier: Modifier = Modifier) {
    if (album.drawableRes != null) {
        Image(
            painter = painterResource(album.drawableRes),
            contentDescription = album.title,
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(album.gradTop, album.gradBottom)))
        ) {
            Text(
                text = album.code,
                style = AuroDs.typography.label.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
private fun MiniStageButton(
    text: String,
    active: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .auroPressScale(interaction, pressedScale = 0.94f)
            .clip(AuroDs.shapes.pill)
            .background(if (active) Color.White else Color.White.copy(alpha = 0.12f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = AuroDs.typography.caption.copy(fontWeight = FontWeight.SemiBold),
            color = if (active) Color.Black else Color.White,
            maxLines = 1
        )
    }
}

// -----------------------------------------------------------------------------
// A1 — Abertura Mini Player ↔ Player (profundidade + tap vs flick + projection)
// -----------------------------------------------------------------------------
@Composable
private fun PlaygroundA1PlayerDepth(mode: MotionPreviewMode, album: SampleAlbum) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberSystemReduceMotion()
    val progressAnim = remember { Animatable(0f) }

    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(ContinuousRoundedCornerShape(14.dp, 0.6f))
                .background(Color.Black)
                .clipToBounds()
        ) {
            val travelPx = with(density) { (maxHeight - 68.dp).toPx() }.coerceAtLeast(1f)
            val p = progressAnim.value
            val bgScale = if (mode == MotionPreviewMode.OPTION_A && !reduceMotion) 1f - 0.07f * p else 1f
            val bgRadius = if (mode == MotionPreviewMode.OPTION_A && !reduceMotion) (18f * p).dp else 0.dp
            val bgDim = if (mode == MotionPreviewMode.OPTION_A) 0.38f * p else 0f

            // Background Home card
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = bgScale
                        scaleY = bgScale
                        shape = ContinuousRoundedCornerShape(bgRadius, 0.6f)
                        clip = bgRadius > 0.dp
                    }
                    .background(Color(0xFF14161D))
                    .padding(14.dp)
            ) {
                Text("Início", style = AuroDs.typography.title.copy(fontSize = 14.sp), color = Color.White)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(AuroDs.shapes.artwork)
                                .background(Color.White.copy(alpha = 0.12f))
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Arraste o Mini Player acima ↑", style = AuroDs.typography.caption, color = AuroDs.colors.textSecondary)
            }

            if (bgDim > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = bgDim }
                        .background(Color.Black)
                )
            }

            // Directly draggable rising Player sheet
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = (1f - p) * travelPx
                        val r = (1f - p) * 18f
                        shape = ContinuousRoundedCornerShape(topStart = r.dp, topEnd = r.dp, bottomStart = 0.dp, bottomEnd = 0.dp, cornerSmoothing = 0.6f)
                        clip = true
                    }
                    .background(Brush.verticalGradient(listOf(album.accent.dominant, album.accent.deepBackdrop)))
                    .pointerInput(mode, reduceMotion, travelPx) {
                        val tracker = VelocityTracker()
                        detectVerticalDragGestures(
                            onDragStart = { tracker.resetTracking() },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                val next = (progressAnim.value - dragAmount / travelPx).coerceIn(0f, 1f)
                                scope.launch { progressAnim.snapTo(next) }
                            },
                            onDragCancel = {
                                val target = if (progressAnim.value > 0.5f) 1f else 0f
                                scope.launch {
                                    if (reduceMotion) progressAnim.animateTo(target, tween(150))
                                    else progressAnim.animateTo(target, spring(dampingRatio = 1.0f, stiffness = 380f))
                                }
                            },
                            onDragEnd = {
                                val vy = tracker.calculateVelocity().y
                                val posVelocity = -vy // up = positive toward expanded
                                val target = if (mode == MotionPreviewMode.CURRENT) {
                                    if (progressAnim.value > 0.5f) 1f else 0f
                                } else {
                                    // Apple momentum projection (§6)
                                    val projected = progressAnim.value + appleProject(posVelocity, 0.998f) / travelPx
                                    if (projected > 0.5f) 1f else 0f
                                }
                                val normVel = (posVelocity / travelPx).coerceIn(-6f, 6f)
                                scope.launch {
                                    when {
                                        reduceMotion -> progressAnim.animateTo(target, tween(150))
                                        mode == MotionPreviewMode.CURRENT -> progressAnim.animateTo(target, spring(dampingRatio = 0.88f, stiffness = 380f))
                                        else -> progressAnim.animateTo(
                                            targetValue = target,
                                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
                                            initialVelocity = normVel
                                        )
                                    }
                                }
                            }
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 7.dp)
                            .size(width = 32.dp, height = 3.5.dp)
                            .clip(AuroDs.shapes.pill)
                            .background(Color.White.copy(alpha = 0.35f))
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size((36f + 26f * p).dp).clip(AuroDs.shapes.artwork)) {
                            SampleCoverThumb(album)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(album.title, style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 1)
                            Text(album.artist, style = AuroDs.typography.caption, color = Color.White.copy(alpha = 0.72f), maxLines = 1)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStageButton(
                text = if (progressAnim.value > 0.5f) "Fechar" else "Abrir",
                active = true,
                onClick = {
                    val target = if (progressAnim.value > 0.5f) 0f else 1f
                    // Tap = zero bounce critically damped (1.0f) in A/B (apple-design §4)
                    val tapSpec = when {
                        reduceMotion -> tween<Float>(150)
                        mode == MotionPreviewMode.CURRENT -> spring(dampingRatio = 0.88f, stiffness = 380f)
                        else -> spring(dampingRatio = 1.0f, stiffness = 360f)
                    }
                    scope.launch { progressAnim.animateTo(target, tapSpec) }
                }
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (size.width > 0) {
                                val next = (down.position.x / size.width).coerceIn(0f, 1f)
                                scope.launch { progressAnim.snapTo(next) }
                            }
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                change.consume()
                                if (size.width > 0) {
                                    val next = (change.position.x / size.width).coerceIn(0f, 1f)
                                    scope.launch { progressAnim.snapTo(next) }
                                }
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val trackH = 3.dp.toPx()
                    val cy = size.height * 0.5f
                    val thumbR = 6.dp.toPx()
                    val usable = (size.width - thumbR * 2f).coerceAtLeast(1f)
                    val cx = thumbR + progressAnim.value * usable
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.22f),
                        topLeft = Offset(thumbR, cy - trackH / 2f),
                        size = Size(usable, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                    )
                    if (cx > thumbR) {
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(thumbR, cy - trackH / 2f),
                            size = Size(cx - thumbR, trackH),
                            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                        )
                    }
                    drawCircle(
                        color = Color.White,
                        radius = thumbR,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// A2 — Gavetas de vidro (interrupção + velocidade + flick-back cancel + elástico)
// -----------------------------------------------------------------------------
@Composable
private fun PlaygroundA2GlassSheet(mode: MotionPreviewMode) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberSystemReduceMotion()
    val maxSlidePx = with(density) { 154.dp.toPx() }
    val dismissThresholdPx = with(density) { 66.dp.toPx() }
    val sheetOffset = remember { Animatable(0f) }
    var dismissed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(184.dp)
            .clipToBounds()
            .background(Color(0xFF07080C))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF285272).copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.3f),
                            radius = size.maxDimension * 0.6f
                        )
                    )
                }
        )

        if (dismissed) {
            MiniStageButton(
                text = "Reabrir gaveta",
                active = true,
                onClick = {
                    dismissed = false
                    scope.launch {
                        if (mode == MotionPreviewMode.CURRENT || reduceMotion) {
                            sheetOffset.snapTo(0f)
                        } else {
                            sheetOffset.snapTo(maxSlidePx)
                            sheetOffset.animateTo(0f, spring(dampingRatio = 1.0f, stiffness = 360f))
                        }
                    }
                },
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            val shape = remember { ContinuousRoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 0.dp, bottomEnd = 0.dp, cornerSmoothing = 0.6f) }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(142.dp)
                    .graphicsLayer { translationY = sheetOffset.value }
                    .clip(shape)
                    .background(Color(0xE0181A22))
                    .border(0.75.dp, Color.White.copy(alpha = 0.16f), shape)
                    .pointerInput(mode, reduceMotion) {
                        val tracker = VelocityTracker()
                        var lastEventTime = 0L
                        detectVerticalDragGestures(
                            onDragStart = {
                                tracker.resetTracking()
                                lastEventTime = 0L
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                lastEventTime = change.uptimeMillis
                                val raw = sheetOffset.value + dragAmount
                                val next = when {
                                    raw < 0f && mode == MotionPreviewMode.OPTION_A && !reduceMotion -> {
                                        -appleRubberBand(-raw, with(density) { 120.dp.toPx() }, 0.55f)
                                    }
                                    raw < 0f -> 0f
                                    else -> raw.coerceAtMost(maxSlidePx * 1.15f)
                                }
                                scope.launch { sheetOffset.snapTo(next) }
                            },
                            onDragCancel = {
                                scope.launch {
                                    if (mode == MotionPreviewMode.CURRENT || reduceMotion) sheetOffset.snapTo(0f)
                                    else sheetOffset.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 380f))
                                }
                            },
                            onDragEnd = {
                                val vy = tracker.calculateVelocity().y
                                val rested = lastEventTime > 0L && (android.os.SystemClock.uptimeMillis() - lastEventTime > 70L)
                                val effVy = if (rested) 0f else vy
                                val shouldDismiss = when (mode) {
                                    MotionPreviewMode.CURRENT -> sheetOffset.value > dismissThresholdPx
                                    else -> {
                                        // gestures skill: flick-back cancels even past threshold!
                                        val flickedBack = effVy < -240f
                                        !flickedBack && (sheetOffset.value > dismissThresholdPx || effVy > 650f)
                                    }
                                }
                                scope.launch {
                                    if (shouldDismiss) {
                                        if (mode == MotionPreviewMode.CURRENT || reduceMotion) {
                                            sheetOffset.snapTo(maxSlidePx)
                                        } else {
                                            sheetOffset.animateTo(
                                                targetValue = maxSlidePx,
                                                animationSpec = spring(dampingRatio = 0.90f, stiffness = 420f),
                                                initialVelocity = effVy.coerceIn(0f, 1800f)
                                            )
                                        }
                                        dismissed = true
                                    } else {
                                        if (mode == MotionPreviewMode.CURRENT || reduceMotion) {
                                            sheetOffset.snapTo(0f)
                                        } else {
                                            sheetOffset.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
                                                initialVelocity = effVy
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                    .padding(top = 10.dp, start = 16.dp, end = 16.dp, bottom = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 4.dp)
                        .clip(AuroDs.shapes.pill)
                        .background(Color.White.copy(alpha = 0.34f))
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    "Arraste, dê empurrão rápido ou segure no meio",
                    style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Em A, tente puxar um pouco para cima (elástico)",
                    style = AuroDs.typography.caption,
                    color = AuroDs.colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    repeat(2) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                                .clip(ContinuousRoundedCornerShape(8.dp, 0.6f))
                                .background(Color.White.copy(alpha = 0.08f))
                        )
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// A3 — Arrasto de faixa (G1) + aviso contínuo (interruptível)
// -----------------------------------------------------------------------------
@Composable
private fun PlaygroundA3SwipeAndToast(mode: MotionPreviewMode, album: SampleAlbum) {
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberSystemReduceMotion()
    val offsetX = remember { Animatable(0f) }
    val thresholdPx = with(density) { 64.dp.toPx() }
    val maxPullPx = with(density) { 98.dp.toPx() }
    var notice by remember { mutableStateOf<String?>(null) }
    var noticeSeq by remember { mutableIntStateOf(0) }

    LaunchedEffect(noticeSeq) {
        if (noticeSeq > 0) {
            delay(1800L)
            notice = null
        }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(ContinuousRoundedCornerShape(12.dp, 0.6f))
                .background(Color(0xFF14161D))
                .clipToBounds()
                .pointerInput(mode, reduceMotion) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var totalDx = 0f
                        var totalDy = 0f
                        var rawPull = offsetX.value
                        var locked = false
                        var crossed = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val delta = change.positionChange()
                            if (!locked) {
                                totalDx += delta.x
                                totalDy += delta.y
                                if (abs(totalDy) > viewConfig.touchSlop && abs(totalDy) >= abs(totalDx)) {
                                    return@awaitEachGesture
                                }
                                if (abs(totalDx) > viewConfig.touchSlop && abs(totalDx) > abs(totalDy) * 1.3f) {
                                    locked = true
                                    rawPull = offsetX.value + totalDx
                                }
                            } else {
                                change.consume()
                                rawPull += delta.x
                                val next = when (mode) {
                                    MotionPreviewMode.OPTION_A -> {
                                        val sign = if (rawPull >= 0f) 1f else -1f
                                        sign * appleRubberBand(abs(rawPull), maxPullPx * 1.55f, 0.58f)
                                    }
                                    else -> rawPull.coerceIn(-maxPullPx, maxPullPx)
                                }
                                val over = abs(next) >= thresholdPx
                                if (over && !crossed) {
                                    crossed = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else if (!over && crossed) {
                                    crossed = false
                                }
                                scope.launch { offsetX.snapTo(next) }
                            }
                        }
                        if (locked) {
                            val finalX = offsetX.value
                            if (finalX >= thresholdPx) {
                                notice = "Adicionada à fila"
                                noticeSeq++
                            } else if (finalX <= -thresholdPx) {
                                notice = "Adicionada aos favoritos"
                                noticeSeq++
                            }
                            scope.launch {
                                if (mode == MotionPreviewMode.CURRENT || reduceMotion) {
                                    offsetX.snapTo(0f)
                                } else {
                                    offsetX.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 420f))
                                }
                            }
                        }
                    }
                }
        ) {
            val cur = offsetX.value
            if (abs(cur) > 1f) {
                val right = cur > 0f
                val frac = (abs(cur) / thresholdPx).coerceIn(0f, 1f)
                val pop = if (mode == MotionPreviewMode.OPTION_A && frac >= 1f) 1.18f else 0.86f + 0.14f * frac
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (right) Arrangement.Start else Arrangement.End,
                    modifier = Modifier
                        .matchParentSize()
                        .background((if (right) Color(0xFF1F4E75) else Color(0xFF8C2D4D)).copy(alpha = 0.35f + 0.55f * frac))
                        .padding(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = if (right) Icons.AutoMirrored.Rounded.QueueMusic else Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(19.dp)
                            .graphicsLayer {
                                scaleX = pop
                                scaleY = pop
                            }
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (right) "Fila" else "Favoritar",
                        style = AuroDs.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = offsetX.value }
                    .background(Color(0xFF181A22))
                    .padding(horizontal = 12.dp)
            ) {
                Box(modifier = Modifier.size(38.dp).clip(AuroDs.shapes.artwork)) {
                    SampleCoverThumb(album)
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Arraste ← ou →", style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                    Text("→ Fila  ·  ← Favoritar", style = AuroDs.typography.caption, color = AuroDs.colors.textSecondary)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().height(34.dp)
        ) {
            if (mode == MotionPreviewMode.CURRENT || reduceMotion) {
                notice?.let { msg ->
                    Box(
                        modifier = Modifier
                            .clip(AuroDs.shapes.pill)
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(msg, style = AuroDs.typography.caption, color = Color.White)
                    }
                }
            } else {
                androidx.compose.animation.AnimatedVisibility(
                    visible = notice != null,
                    enter = if (mode == MotionPreviewMode.OPTION_A) {
                        slideInVertically(spring(dampingRatio = 0.88f, stiffness = 420f)) { it } + fadeIn(tween(180))
                    } else {
                        fadeIn(tween(160))
                    },
                    // Subtler, faster exit along the same bottom edge (emil-design-eng §6 + Jakub)
                    exit = if (mode == MotionPreviewMode.OPTION_A) {
                        slideOutVertically(tween(140)) { it / 2 } + fadeOut(tween(140))
                    } else {
                        fadeOut(tween(130))
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .clip(AuroDs.shapes.pill)
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(notice.orEmpty(), style = AuroDs.typography.caption, color = Color.White)
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// A4 — Troca de faixa no dedo (1:1 drag + direção + blur-masked crossfade + cor)
// -----------------------------------------------------------------------------
@Composable
private fun PlaygroundA4TrackSwipe(mode: MotionPreviewMode, albums: List<SampleAlbum>) {
    var index by remember { mutableIntStateOf(0) }
    var direction by remember { mutableIntStateOf(1) }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val reduceMotion = rememberSystemReduceMotion()
    val dragX = remember { Animatable(0f) }
    val commitPx = with(density) { 48.dp.toPx() }
    val album = albums[index]

    val bgTop by animateColorAsState(
        targetValue = album.accent.dominant,
        animationSpec = if (mode == MotionPreviewMode.CURRENT || reduceMotion) snap() else tween(380),
        label = "a4_bg_top"
    )
    val bgBot by animateColorAsState(
        targetValue = album.accent.deepBackdrop,
        animationSpec = if (mode == MotionPreviewMode.CURRENT || reduceMotion) snap() else tween(420),
        label = "a4_bg_bot"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(Brush.horizontalGradient(listOf(bgBot, bgTop.copy(alpha = 0.85f), bgBot)))
            }
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(AuroDs.shapes.artwork)
                .clipToBounds()
                .pointerInput(mode, reduceMotion) {
                    if (mode == MotionPreviewMode.CURRENT) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val d = dragX.value
                            if (abs(d) >= commitPx) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (d < 0f) {
                                    direction = 1
                                    index = (index + 1) % albums.size
                                } else {
                                    direction = -1
                                    index = (index - 1 + albums.size) % albums.size
                                }
                            }
                            scope.launch { dragX.animateTo(0f, spring(dampingRatio = 0.88f, stiffness = 420f)) }
                        },
                        onDragCancel = {
                            scope.launch { dragX.animateTo(0f, spring(dampingRatio = 0.88f, stiffness = 420f)) }
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        val raw = dragX.value + dragAmount
                        val damped = if (mode == MotionPreviewMode.OPTION_A) {
                            (if (raw >= 0f) 1f else -1f) * appleRubberBand(abs(raw), commitPx * 1.9f, 0.65f)
                        } else {
                            raw * 0.3f
                        }
                        scope.launch { dragX.snapTo(damped) }
                    }
                }
                .graphicsLayer {
                    translationX = if (mode == MotionPreviewMode.OPTION_A && !reduceMotion) dragX.value else 0f
                }
        ) {
            when {
                mode == MotionPreviewMode.CURRENT || reduceMotion -> SampleCoverThumb(album)
                mode == MotionPreviewMode.OPTION_A -> AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        (slideInHorizontally(spring(dampingRatio = 1.0f, stiffness = 360f)) { direction * it } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(180)) { -direction * it } + fadeOut(tween(140)))
                    },
                    label = "a4_cover_slide"
                ) { idx ->
                    SampleCoverThumb(albums[idx])
                }
                else -> {
                    // Jakub Krehel blur-masked crossfade (API 31+ / crisp fallback)
                    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(if (abs(dragX.value) > 4f) 3.dp else 0.dp, BlurredEdgeTreatment.Rectangle)
                    } else Modifier
                    Box(modifier = Modifier.fillMaxSize().then(blurMod)) {
                        Crossfade(targetState = index, animationSpec = tween(220), label = "a4_cover_blur_fade") { idx ->
                            SampleCoverThumb(albums[idx])
                        }
                    }
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Box(modifier = Modifier.weight(1f).clipToBounds()) {
            when {
                mode == MotionPreviewMode.CURRENT || reduceMotion -> Column {
                    Text(album.title, style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(album.artist, style = AuroDs.typography.caption, color = Color.White.copy(alpha = 0.72f), maxLines = 1)
                }
                mode == MotionPreviewMode.OPTION_A -> AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        (slideInHorizontally(tween(220)) { direction * (it / 4) } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(140)) { -direction * (it / 5) } + fadeOut(tween(120)))
                    },
                    label = "a4_text_slide"
                ) { idx ->
                    Column {
                        Text(albums[idx].title, style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(albums[idx].artist, style = AuroDs.typography.caption, color = Color.White.copy(alpha = 0.72f), maxLines = 1)
                    }
                }
                else -> Crossfade(targetState = index, animationSpec = tween(200), label = "a4_text_fade") { idx ->
                    Column {
                        Text(albums[idx].title, style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(albums[idx].artist, style = AuroDs.typography.caption, color = Color.White.copy(alpha = 0.72f), maxLines = 1)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable {
                        direction = -1
                        index = (index - 1 + albums.size) % albums.size
                    }
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable {
                        direction = 1
                        index = (index + 1) % albums.size
                    }
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Próxima", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

// -----------------------------------------------------------------------------
// A5 — Barra de progresso (resposta imediata no pointer-down)
// -----------------------------------------------------------------------------
@Composable
private fun PlaygroundA5Seekbar(mode: MotionPreviewMode) {
    var progress by remember { mutableFloatStateOf(0.38f) }
    var scrubbing by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val reduceMotion = rememberSystemReduceMotion()
    var hitEdge by remember { mutableStateOf(false) }

    val trackDp by animateFloatAsState(
        targetValue = if (mode == MotionPreviewMode.OPTION_A && scrubbing) 7f else 3f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 1.0f, stiffness = 480f),
        label = "a5_track"
    )
    val thumbDp by animateFloatAsState(
        targetValue = when {
            mode == MotionPreviewMode.OPTION_A && scrubbing -> 0f
            scrubbing -> 7.5f
            else -> 5.5f
        },
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 1.0f, stiffness = 480f),
        label = "a5_thumb"
    )
    val haloAlpha by animateFloatAsState(
        targetValue = if (mode == MotionPreviewMode.OPTION_B && scrubbing) 0.28f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(140),
        label = "a5_halo"
    )
    val timeScale by animateFloatAsState(
        targetValue = if (mode == MotionPreviewMode.OPTION_A && scrubbing) 1.10f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 1.0f, stiffness = 440f),
        label = "a5_time_scale"
    )

    val totalSec = 225
    val currentSec = (progress * totalSec).toInt()

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .pointerInput(mode) {
                    // Instant pointer-down response (apple-design §1)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        scrubbing = true
                        hitEdge = false
                        if (size.width > 0) {
                            progress = (down.position.x / size.width).coerceIn(0f, 1f)
                        }
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            if (size.width > 0) {
                                val next = (change.position.x / size.width).coerceIn(0f, 1f)
                                if (mode == MotionPreviewMode.OPTION_B && (next == 0f || next == 1f) && !hitEdge) {
                                    hitEdge = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else if (next in 0.02f..0.98f) {
                                    hitEdge = false
                                }
                                progress = next
                            }
                        }
                        scrubbing = false
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackH = trackDp.dp.toPx()
                val cy = size.height * 0.5f
                val activeX = size.width * progress
                val radius = CornerRadius(trackH / 2f, trackH / 2f)

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.24f),
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = radius
                )
                if (activeX > 0f) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = if (scrubbing && mode == MotionPreviewMode.OPTION_A) 1f else 0.92f),
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(activeX, trackH),
                        cornerRadius = radius
                    )
                }
                if (haloAlpha > 0.01f) {
                    drawCircle(
                        color = Color.White.copy(alpha = haloAlpha),
                        radius = 15.dp.toPx(),
                        center = Offset(activeX, cy)
                    )
                }
                if (thumbDp > 0.2f) {
                    drawCircle(
                        color = Color.White,
                        radius = thumbDp.dp.toPx(),
                        center = Offset(activeX, cy)
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = formatMotionTime(currentSec),
                style = AuroDs.typography.numeric.copy(
                    fontWeight = if (scrubbing && mode == MotionPreviewMode.OPTION_A) FontWeight.Bold else FontWeight.Medium
                ),
                color = Color.White.copy(alpha = if (scrubbing) 1f else 0.70f),
                modifier = Modifier.graphicsLayer {
                    scaleX = timeScale
                    scaleY = timeScale
                }
            )
            Text(
                text = "Encoste e arraste a barra",
                style = AuroDs.typography.caption.copy(fontSize = 11.sp),
                color = AuroDs.colors.textTertiary
            )
            Text(
                text = formatMotionTime(totalSec),
                style = AuroDs.typography.numeric,
                color = Color.White.copy(alpha = 0.70f)
            )
        }
    }
}

// -----------------------------------------------------------------------------
// A6 — Navegação (Álbum, Artista, Letras) — rápida e interrompível
// -----------------------------------------------------------------------------
@Composable
private fun PlaygroundA6Navigation(mode: MotionPreviewMode, albums: List<SampleAlbum>) {
    var page by remember { mutableIntStateOf(0) } // 0 = Início, 1 = Álbum, 2 = Letras
    val reduceMotion = rememberSystemReduceMotion()

    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(ContinuousRoundedCornerShape(12.dp, 0.6f))
                .background(Color(0xFF101218))
                .clipToBounds()
        ) {
            val contentBlock: @Composable (Int) -> Unit = { target ->
                when (target) {
                    0 -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0A0B0F))
                            .padding(horizontal = 14.dp)
                    ) {
                        Box(modifier = Modifier.size(56.dp).clip(AuroDs.shapes.artwork)) {
                            SampleCoverThumb(albums[0])
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Início", style = AuroDs.typography.title.copy(fontSize = 15.sp), color = Color.White)
                            Text("Toque rápido para testar interrupção", style = AuroDs.typography.caption, color = AuroDs.colors.textSecondary)
                        }
                    }
                    1 -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(albums[0].accent.deepBackdrop, Color(0xFF0D1B2A))))
                            .padding(horizontal = 14.dp)
                    ) {
                        Box(modifier = Modifier.size(56.dp).clip(AuroDs.shapes.artwork)) {
                            SampleCoverThumb(albums[0])
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("SOS · Álbum", style = AuroDs.typography.title.copy(fontSize = 15.sp), color = Color.White)
                            Text("SZA · 2022 · 8 faixas", style = AuroDs.typography.caption, color = Color.White.copy(alpha = 0.72f))
                        }
                    }
                    else -> Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(albums[1].accent.dominant, albums[1].accent.deepBackdrop)))
                            .padding(horizontal = 14.dp)
                    ) {
                        Text(
                            "“As cores mudam quando a sala escurece”",
                            style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Text("Tela de Letras", style = AuroDs.typography.caption, color = Color.White.copy(alpha = 0.72f))
                    }
                }
            }

            if (mode == MotionPreviewMode.CURRENT || reduceMotion) {
                contentBlock(page)
            } else {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        if (mode == MotionPreviewMode.OPTION_A) {
                            when {
                                targetState == 2 -> {
                                    (slideInVertically(spring(dampingRatio = 1.0f, stiffness = 360f)) { it } + fadeIn(tween(180))) togetherWith
                                        (scaleOut(targetScale = 0.95f, animationSpec = tween(150)) + fadeOut(tween(140)))
                                }
                                initialState == 2 -> {
                                    (scaleIn(initialScale = 0.95f, animationSpec = tween(180)) + fadeIn(tween(180))) togetherWith
                                        (slideOutVertically(tween(160)) { it } + fadeOut(tween(140)))
                                }
                                targetState > initialState -> {
                                    slideInHorizontally(spring(dampingRatio = 1.0f, stiffness = 380f)) { it } togetherWith
                                        (slideOutHorizontally(tween(180)) { -it / 5 } + fadeOut(tween(150)))
                                }
                                else -> {
                                    (slideInHorizontally(spring(dampingRatio = 1.0f, stiffness = 380f)) { -it / 5 } + fadeIn(tween(180))) togetherWith
                                        slideOutHorizontally(tween(170)) { it }
                                }
                            }
                        } else {
                            // Emil Kowalski fast editorial crossfade (never scale(0))
                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.985f, animationSpec = tween(180))) togetherWith
                                fadeOut(tween(130))
                        }
                    },
                    label = "a6_page_swap"
                ) { target ->
                    contentBlock(target)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniStageButton(text = "Início", active = page == 0, onClick = { page = 0 }, modifier = Modifier.weight(1f))
            MiniStageButton(text = "Álbum", active = page == 1, onClick = { page = 1 }, modifier = Modifier.weight(1f))
            MiniStageButton(text = "Letras", active = page == 2, onClick = { page = 2 }, modifier = Modifier.weight(1f))
        }
    }
}

// -----------------------------------------------------------------------------
// A7 — Estados da Música (Play/Pause óptico, Favoritar tátil, Fila viva)
// -----------------------------------------------------------------------------
private data class DemoQueueRow(val id: String, val title: String, val albumIndex: Int)

@Composable
private fun PlaygroundA7MusicStates(mode: MotionPreviewMode, albums: List<SampleAlbum>) {
    var playing by remember { mutableStateOf(true) }
    var fav by remember { mutableStateOf(false) }
    var rows by remember {
        mutableStateOf(
            listOf(
                DemoQueueRow("d0", albums[0].title, 0),
                DemoQueueRow("d1", albums[1].title, 1),
                DemoQueueRow("d2", albums[2].title, 2)
            )
        )
    }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberSystemReduceMotion()
    val beatScale = remember { Animatable(1f) }
    val glowAlpha by animateFloatAsState(
        targetValue = if (mode == MotionPreviewMode.OPTION_A && !playing) 0.14f else 0.52f,
        animationSpec = if (mode == MotionPreviewMode.CURRENT || reduceMotion) snap() else tween(420),
        label = "a7_glow"
    )
    val favTint by animateColorAsState(
        targetValue = if (fav) albums[1].accent.vibrant else Color.White.copy(alpha = 0.85f),
        animationSpec = if (mode == MotionPreviewMode.CURRENT || reduceMotion) snap() else tween(180),
        label = "a7_fav_tint"
    )
    val eqTransition = rememberInfiniteTransition(label = "a7_eq")
    val b1 by eqTransition.animateFloat(0.28f, 0.96f, infiniteRepeatable(tween(460), RepeatMode.Reverse), label = "b1")
    val b2 by eqTransition.animateFloat(0.92f, 0.24f, infiniteRepeatable(tween(380), RepeatMode.Reverse), label = "b2")
    val b3 by eqTransition.animateFloat(0.42f, 0.88f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "b3")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(albums[1].accent.deepBackdrop.copy(alpha = 0.55f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(albums[1].accent.vibrant.copy(alpha = glowAlpha), Color.Transparent),
                        center = Offset(size.width * 0.25f, 44.dp.toPx()),
                        radius = size.width * 0.45f
                    )
                )
            }
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val playInteraction = remember { MutableInteractionSource() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .auroPressScale(playInteraction, pressedScale = 0.90f)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                    .clickable(interactionSource = playInteraction, indication = null) { playing = !playing }
            ) {
                if (mode == MotionPreviewMode.CURRENT || reduceMotion) {
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "Pausar" else "Tocar",
                        tint = Color.White,
                        modifier = Modifier
                            .size(26.dp)
                            .offset(x = if (!playing) 1.5.dp else 0.dp)
                    )
                } else {
                    // Jakub Krehel optical icon swap (scale 0.82 -> 1.0 + opacity, zero cheesy spin)
                    AnimatedContent(
                        targetState = playing,
                        transitionSpec = {
                            (scaleIn(initialScale = 0.82f, animationSpec = spring(dampingRatio = 1.0f, stiffness = 460f)) + fadeIn(tween(140))) togetherWith
                                (scaleOut(targetScale = 0.82f, animationSpec = tween(100)) + fadeOut(tween(100)))
                        },
                        label = "a7_play_swap"
                    ) { nowPlaying ->
                        Icon(
                            imageVector = if (nowPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (nowPlaying) "Pausar" else "Tocar",
                            tint = Color.White,
                            modifier = Modifier
                                .size(26.dp)
                                .offset(x = if (!nowPlaying) 1.5.dp else 0.dp) // optical center
                        )
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val next = !fav
                        fav = next
                        if (next) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (mode == MotionPreviewMode.OPTION_A && !reduceMotion && next) {
                            scope.launch {
                                beatScale.snapTo(1f)
                                beatScale.animateTo(1.24f, spring(dampingRatio = 0.58f, stiffness = 780f))
                                beatScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 420f))
                            }
                        }
                    }
            ) {
                Icon(
                    imageVector = if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favoritar",
                    tint = favTint,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            scaleX = beatScale.value
                            scaleY = beatScale.value
                        }
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (playing) "Tocando" else "Pausado",
                    style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
                Text(
                    text = if (fav) "Curtida • toque na fila abaixo" else "Teste Play, Coração e Fila",
                    style = AuroDs.typography.caption,
                    color = Color.White.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // 3-row mini Queue
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            rows.forEachIndexed { idx, row ->
                val isFirst = idx == 0
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(ContinuousRoundedCornerShape(10.dp, 0.6f))
                        .background(if (isFirst) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.05f))
                        .padding(horizontal = 10.dp)
                ) {
                    Box(modifier = Modifier.size(24.dp).clip(AuroDs.shapes.artwork)) {
                        SampleCoverThumb(albums[row.albumIndex])
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = row.title,
                        style = AuroDs.typography.caption.copy(
                            fontSize = 12.sp,
                            fontWeight = if (isFirst) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isFirst) {
                        if (mode == MotionPreviewMode.OPTION_A && !reduceMotion) {
                            Canvas(modifier = Modifier.size(width = 14.dp, height = 12.dp)) {
                                val barW = 2.6.dp.toPx()
                                val gap = (size.width - barW * 3f) / 2f
                                val heights = if (playing) listOf(b1, b2, b3) else listOf(0.24f, 0.24f, 0.24f)
                                heights.forEachIndexed { i, hFrac ->
                                    val bh = size.height * hFrac
                                    drawRoundRect(
                                        color = albums[row.albumIndex].accent.vibrant,
                                        topLeft = Offset(i * (barW + gap), size.height - bh),
                                        size = Size(barW, bh),
                                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = albums[row.albumIndex].accent.vibrant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniStageButton(
                text = "Mover 1ª p/ fim",
                onClick = { if (rows.size >= 2) rows = rows.drop(1) + rows.first() },
                modifier = Modifier.weight(1f)
            )
            MiniStageButton(
                text = if (rows.size > 2) "Remover 2ª" else "Restaurar",
                onClick = {
                    rows = if (rows.size > 2) {
                        rows.filterIndexed { i, _ -> i != 1 }
                    } else {
                        listOf(
                            DemoQueueRow("d0", albums[0].title, 0),
                            DemoQueueRow("d1", albums[1].title, 1),
                            DemoQueueRow("d2", albums[2].title, 2)
                        )
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// -----------------------------------------------------------------------------
// A8 — Equalizador (curva DSP firme) + abas rápidas (150ms, sem deslizar)
// -----------------------------------------------------------------------------
@Composable
private fun PlaygroundA8EqAndTabs(mode: MotionPreviewMode) {
    val presets = remember {
        listOf(
            "Flat" to List(10) { 0f },
            "Graves+" to listOf(0.8f, 0.7f, 0.5f, 0.2f, 0f, -0.1f, 0f, 0.1f, 0.2f, 0.1f),
            "Vocal" to listOf(-0.3f, -0.2f, 0f, 0.35f, 0.6f, 0.7f, 0.5f, 0.2f, 0f, -0.2f),
            "Estúdio" to listOf(0.5f, 0.35f, 0.1f, -0.1f, 0.1f, 0.25f, 0.45f, 0.55f, 0.35f, 0.15f)
        )
    }
    var selectedPreset by remember { mutableIntStateOf(3) }
    var selectedMiniTab by remember { mutableIntStateOf(0) }
    val reduceMotion = rememberSystemReduceMotion()
    val targetBands = presets[selectedPreset].second

    val animatedBands = List(10) { i ->
        animateFloatAsState(
            targetValue = targetBands[i],
            animationSpec = if (mode == MotionPreviewMode.OPTION_A && !reduceMotion) {
                spring(dampingRatio = 0.94f, stiffness = 340f)
            } else {
                snap()
            },
            label = "a8_band_$i"
        ).value
    }

    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            presets.forEachIndexed { idx, (label, _) ->
                MiniStageButton(
                    text = label,
                    active = idx == selectedPreset,
                    onClick = { selectedPreset = idx },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(ContinuousRoundedCornerShape(10.dp, 0.6f))
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            val midY = size.height * 0.55f
            val step = size.width / (animatedBands.size - 1).coerceAtLeast(1)
            val path = Path()
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 1.dp.toPx()
            )
            animatedBands.forEachIndexed { i, v ->
                val x = i * step
                val y = midY - v * (size.height * 0.42f)
                drawLine(
                    color = Color.White.copy(alpha = 0.24f),
                    start = Offset(x, midY),
                    end = Offset(x, y),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = Color.White,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Spacer(Modifier.height(10.dp))
        val miniTabs = listOf(
            "Início" to Icons.Rounded.Home,
            "Buscar" to Icons.Rounded.Search,
            "Biblioteca" to Icons.Rounded.LibraryMusic
        )
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxWidth()
                .clip(ContinuousRoundedCornerShape(10.dp, 0.6f))
                .background(Color.Black.copy(alpha = 0.4f))
                .padding(vertical = 6.dp)
        ) {
            miniTabs.forEachIndexed { idx, (label, icon) ->
                val active = idx == selectedMiniTab
                // Fast 150ms tint change only (no sluggish tab slide — Emil Kowalski)
                val tint by animateColorAsState(
                    targetValue = if (active) Color.White else Color.White.copy(alpha = 0.42f),
                    animationSpec = if (mode == MotionPreviewMode.CURRENT || reduceMotion) snap() else tween(150),
                    label = "a8_tab_tint_$idx"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(AuroDs.shapes.small)
                        .clickable { selectedMiniTab = idx }
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
                    Text(label, style = AuroDs.typography.caption.copy(fontSize = 10.5.sp), color = tint)
                }
            }
        }
    }
}

private fun formatMotionTime(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    return "%d:%02d".format(safe / 60, safe % 60)
}
