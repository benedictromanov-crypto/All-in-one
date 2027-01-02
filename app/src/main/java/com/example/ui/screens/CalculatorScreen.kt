package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.CalcTapeEntry
import com.example.ui.CalcUiState
import com.example.ui.components.ErrorShakeBox
import com.example.ui.components.RollingValueText
import com.example.ui.components.SmoothResizeCard
import com.example.ui.components.StudioEyebrow
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.MotionTokens
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioTheme

private enum class CalcKeyStyle {
    DIGIT,
    UTILITY,
    OPERATOR,
    EQUALS
}

private data class CalcKey(
    val label: String,
    val style: CalcKeyStyle,
    val tag: String,
    val onTap: () -> Unit
)

@Composable
fun CalculatorScreen(
    state: CalcUiState,
    hapticsEnabled: Boolean,
    onToken: (String) -> Unit,
    onParen: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEvaluate: () -> Unit,
    onClearTape: () -> Unit,
    onReuseEntry: (CalcTapeEntry) -> Unit,
    onCopyResult: (String) -> Unit,
    onToggleScientific: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = StudioTheme.colors
    val haptics = LocalHapticFeedback.current
    var showTape by remember { mutableStateOf(false) }

    fun tapWithHaptic(action: () -> Unit) {
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        action()
    }

    val rows = listOf(
        listOf(
            CalcKey("AC", CalcKeyStyle.UTILITY, "calc_ac") { tapWithHaptic(onClear) },
            CalcKey("( )", CalcKeyStyle.UTILITY, "calc_paren") { tapWithHaptic(onParen) },
            CalcKey("%", CalcKeyStyle.UTILITY, "calc_percent") { tapWithHaptic { onToken("%") } },
            CalcKey("÷", CalcKeyStyle.OPERATOR, "calc_div") { tapWithHaptic { onToken("÷") } }
        ),
        listOf(
            CalcKey("7", CalcKeyStyle.DIGIT, "calc_7") { tapWithHaptic { onToken("7") } },
            CalcKey("8", CalcKeyStyle.DIGIT, "calc_8") { tapWithHaptic { onToken("8") } },
            CalcKey("9", CalcKeyStyle.DIGIT, "calc_9") { tapWithHaptic { onToken("9") } },
            CalcKey("×", CalcKeyStyle.OPERATOR, "calc_mul") { tapWithHaptic { onToken("×") } }
        ),
        listOf(
            CalcKey("4", CalcKeyStyle.DIGIT, "calc_4") { tapWithHaptic { onToken("4") } },
            CalcKey("5", CalcKeyStyle.DIGIT, "calc_5") { tapWithHaptic { onToken("5") } },
            CalcKey("6", CalcKeyStyle.DIGIT, "calc_6") { tapWithHaptic { onToken("6") } },
            CalcKey("−", CalcKeyStyle.OPERATOR, "calc_sub") { tapWithHaptic { onToken("−") } }
        ),
        listOf(
            CalcKey("1", CalcKeyStyle.DIGIT, "calc_1") { tapWithHaptic { onToken("1") } },
            CalcKey("2", CalcKeyStyle.DIGIT, "calc_2") { tapWithHaptic { onToken("2") } },
            CalcKey("3", CalcKeyStyle.DIGIT, "calc_3") { tapWithHaptic { onToken("3") } },
            CalcKey("+", CalcKeyStyle.OPERATOR, "calc_add") { tapWithHaptic { onToken("+") } }
        ),
        listOf(
            CalcKey("0", CalcKeyStyle.DIGIT, "calc_0") { tapWithHaptic { onToken("0") } },
            CalcKey(".", CalcKeyStyle.DIGIT, "calc_dot") { tapWithHaptic { onToken(".") } },
            CalcKey("⌫", CalcKeyStyle.UTILITY, "calc_backspace") { tapWithHaptic(onBackspace) },
            CalcKey("=", CalcKeyStyle.EQUALS, "calc_equals") { tapWithHaptic(onEvaluate) }
        )
    )

    // As teclas encolhem em telas baixas para o visor continuar visível
    val keyHeight = (LocalConfiguration.current.screenHeightDp * 0.07f).coerceIn(44f, 64f).dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 560.dp)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = state.scientificMode,
                onClick = onToggleScientific,
                label = { Text("Científica") }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = { showTape = !showTape },
                    modifier = Modifier.testTag("calc_toggle_tape")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = stringResource(R.string.calc_history),
                        tint = if (showTape) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { onCopyResult(state.previewResult) },
                    modifier = Modifier.testTag("calc_copy_result")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_result),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = state.scientificMode) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("sin(", "cos(", "tan(", "sqrt(", "log(", "ln(", "^", "π").forEach { fn ->
                    OutlinedButton(onClick = { tapWithHaptic { onToken(fn) } }) { Text(fn) }
                }
            }
        }

        // Expandable Session Tape (transitions.dev card-resize pattern)
        AnimatedVisibility(
            visible = showTape,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            SmoothResizeCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 170.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioEyebrow(text = stringResource(R.string.calc_history))
                        if (state.tape.isNotEmpty()) {
                            TextButton(
                                onClick = onClearTape,
                                modifier = Modifier.testTag("calc_clear_tape")
                            ) {
                                Text(stringResource(R.string.calc_clear_history))
                            }
                        }
                    }
                    if (state.tape.isEmpty()) {
                        Text(
                            text = stringResource(R.string.calc_empty_history),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(state.tape, key = { it.id }) { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onReuseEntry(entry) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.expression,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "= ${entry.result}",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tactile readout glass card with horizontal error shake
        ErrorShakeBox(
            triggerCount = state.errorCount,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 1.dp,
                        color = if (state.hasError) MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else studioColors.glassBorder,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = state.expression.ifEmpty { "0" },
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Normal,
                            textAlign = TextAlign.End
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_expression_text")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.hasError) {
                        Text(
                            text = stringResource(R.string.calc_error),
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        RollingValueText(
                            text = state.previewResult,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = if (state.previewResult.length > 10) 30.sp else 42.sp,
                                lineHeight = 46.sp,
                                textAlign = TextAlign.End
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("calc_result_text")
                        )
                    }
                }
            }
        }

        // Tactile keypad with calibrated spring compression
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { key ->
                        CalcKeyButton(
                            key = key,
                            modifier = Modifier
                                .weight(1f)
                                .height(keyHeight)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun CalcKeyButton(
    key: CalcKey,
    modifier: Modifier = Modifier
) {
    val studioColors = StudioTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.92f else 1f,
        animationSpec = MotionTokens.PressSpring,
        label = "calc_key_scale"
    )

    val (bg, fg, borderColor) = when (key.style) {
        CalcKeyStyle.DIGIT -> Triple(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.onSurface,
            studioColors.glassBorder
        )
        CalcKeyStyle.UTILITY -> Triple(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            studioColors.glassBorder
        )
        CalcKeyStyle.OPERATOR -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        )
        CalcKeyStyle.EQUALS -> Triple(
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.onSecondary,
            Color.Transparent
        )
    }

    Box(
        modifier = modifier
            .testTag(key.tag)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = fg.copy(alpha = 0.16f)),
                onClick = key.onTap
            ),
        contentAlignment = Alignment.Center
    ) {
        if (key.label == "⌫") {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = stringResource(R.string.cd_backspace),
                tint = fg,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text = key.label,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = if (key.style == CalcKeyStyle.DIGIT) FontWeight.Medium else FontWeight.SemiBold
                ),
                color = fg
            )
        }
    }
}
