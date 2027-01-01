package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.PasswordOptions
import com.example.domain.PasswordStrength
import com.example.ui.GeneratorUiState
import com.example.ui.ScratchUiState
import com.example.ui.StudioTab
import com.example.ui.components.ErrorShakeBox
import com.example.ui.components.RollingValueText
import com.example.ui.components.SpotlightBentoCard
import com.example.ui.components.StudioEyebrow
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.MotionTokens
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioTheme
import java.util.Locale

@Composable
fun StudioScreen(
    activeTab: StudioTab,
    scratchState: ScratchUiState,
    genState: GeneratorUiState,
    onSelectTab: (StudioTab) -> Unit,
    onScratchChange: (String) -> Unit,
    onScratchTransform: ((String) -> String) -> Unit,
    onUpdatePasswordOptions: ((PasswordOptions) -> PasswordOptions) -> Unit,
    onRegeneratePassword: () -> Unit,
    onRollDie: (Int) -> Unit,
    onFlipCoin: () -> Unit,
    onRangeMinChange: (String) -> Unit,
    onRangeMaxChange: (String) -> Unit,
    onDrawRange: () -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            StudioEyebrow(text = "UTILITIES")
            Text(
                text = stringResource(R.string.nav_studio),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))
            SegmentedModeToggle(
                options = listOf(
                    StudioTab.SCRATCHPAD to stringResource(R.string.studio_tab_scratch),
                    StudioTab.GENERATORS to stringResource(R.string.studio_tab_gen)
                ),
                selected = activeTab,
                onSelect = onSelectTab
            )
        }

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = { MotionTokens.softSwapTransform(reducedMotion) },
            label = "studio_tab_content",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { tab ->
            when (tab) {
                StudioTab.SCRATCHPAD -> ScratchpadContent(
                    state = scratchState,
                    onChange = onScratchChange,
                    onTransform = onScratchTransform,
                    onCopy = onCopy
                )
                StudioTab.GENERATORS -> GeneratorsContent(
                    state = genState,
                    onUpdatePasswordOptions = onUpdatePasswordOptions,
                    onRegeneratePassword = onRegeneratePassword,
                    onRollDie = onRollDie,
                    onFlipCoin = onFlipCoin,
                    onRangeMinChange = onRangeMinChange,
                    onRangeMaxChange = onRangeMaxChange,
                    onDrawRange = onDrawRange,
                    onCopy = onCopy
                )
            }
        }
    }
}

@Composable
private fun ScratchpadContent(
    state: ScratchUiState,
    onChange: (String) -> Unit,
    onTransform: ((String) -> String) -> Unit,
    onCopy: (String) -> Unit
) {
    val studioColors = StudioTheme.colors

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live stat pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatChip(stringResource(R.string.scratch_words), state.wordCount.toString(), Modifier.weight(1f))
            StatChip(stringResource(R.string.scratch_chars), state.charCount.toString(), Modifier.weight(1f))
            StatChip(stringResource(R.string.scratch_lines), state.lineCount.toString(), Modifier.weight(1f))
        }

        // Transform toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TransformPill(stringResource(R.string.scratch_upper), "scratch_upper") {
                onTransform { it.uppercase(Locale.getDefault()) }
            }
            TransformPill(stringResource(R.string.scratch_lower), "scratch_lower") {
                onTransform { it.lowercase(Locale.getDefault()) }
            }
            TransformPill(stringResource(R.string.scratch_title_case), "scratch_title") {
                onTransform { text ->
                    text.split(" ").joinToString(" ") { word ->
                        word.lowercase(Locale.getDefault())
                            .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString() }
                    }
                }
            }
            TransformPill(stringResource(R.string.scratch_trim), "scratch_trim") {
                onTransform { it.lines().joinToString("\n") { line -> line.trim() }.trim() }
            }
            TransformPill(stringResource(R.string.scratch_sort), "scratch_sort") {
                onTransform { it.lines().sorted().joinToString("\n") }
            }
            TransformPill(stringResource(R.string.scratch_dedupe), "scratch_dedupe") {
                onTransform { it.lines().distinct().joinToString("\n") }
            }
        }

        // Temporary buffer editor
        OutlinedTextField(
            value = state.text,
            onValueChange = onChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.scratch_placeholder),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = studioColors.glassBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("scratch_editor_input")
        )

        // Bottom actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .weight(1f)
                    .testTag("scratch_clear_button")
                    .border(1.dp, studioColors.glassBorder, RoundedCornerShape(14.dp))
                    .clickable { onChange("") }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.scratch_clear),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Button(
                onClick = { onCopy(state.text) },
                enabled = state.text.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1.3f)
                    .height(48.dp)
                    .testTag("scratch_copy_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(stringResource(R.string.scratch_copy))
            }
        }
    }
}

@Composable
private fun GeneratorsContent(
    state: GeneratorUiState,
    onUpdatePasswordOptions: ((PasswordOptions) -> PasswordOptions) -> Unit,
    onRegeneratePassword: () -> Unit,
    onRollDie: (Int) -> Unit,
    onFlipCoin: () -> Unit,
    onRangeMinChange: (String) -> Unit,
    onRangeMaxChange: (String) -> Unit,
    onDrawRange: () -> Unit,
    onCopy: (String) -> Unit
) {
    val studioColors = StudioTheme.colors
    val strengthColor = when (state.strength) {
        PasswordStrength.FAIR -> studioColors.rose
        PasswordStrength.GOOD -> studioColors.brass
        PasswordStrength.STRONG -> MaterialTheme.colorScheme.primary
        PasswordStrength.FORTRESS -> studioColors.sage
    }
    val strengthProgress by animateFloatAsState(
        targetValue = state.strength.score,
        animationSpec = MotionTokens.SnappySpring,
        label = "strength_meter"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Secure Password Generator Card
        item {
            SpotlightBentoCard(
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioEyebrow(text = stringResource(R.string.gen_password_title))
                        Text(
                            text = state.strength.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = strengthColor
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, studioColors.glassBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        RollingValueText(
                            text = state.password,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            modifier = Modifier.testTag("gen_password_output")
                        )
                    }

                    LinearProgressIndicator(
                        progress = { strengthProgress },
                        color = strengthColor,
                        trackColor = studioColors.glassBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(99.dp))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.gen_length),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "${state.options.length}",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Slider(
                        value = state.options.length.toFloat(),
                        onValueChange = { len ->
                            onUpdatePasswordOptions { it.copy(length = len.toInt()) }
                        },
                        valueRange = 8f..32f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.secondary,
                            activeTrackColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier.testTag("gen_length_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CharsetToggleChip(
                            label = stringResource(R.string.gen_upper),
                            active = state.options.includeUpper,
                            testTag = "gen_toggle_upper",
                            modifier = Modifier.weight(1f)
                        ) { onUpdatePasswordOptions { it.copy(includeUpper = !it.includeUpper) } }
                        CharsetToggleChip(
                            label = stringResource(R.string.gen_lower),
                            active = state.options.includeLower,
                            testTag = "gen_toggle_lower",
                            modifier = Modifier.weight(1f)
                        ) { onUpdatePasswordOptions { it.copy(includeLower = !it.includeLower) } }
                        CharsetToggleChip(
                            label = stringResource(R.string.gen_digits),
                            active = state.options.includeDigits,
                            testTag = "gen_toggle_digits",
                            modifier = Modifier.weight(1f)
                        ) { onUpdatePasswordOptions { it.copy(includeDigits = !it.includeDigits) } }
                        CharsetToggleChip(
                            label = stringResource(R.string.gen_symbols),
                            active = state.options.includeSymbols,
                            testTag = "gen_toggle_symbols",
                            modifier = Modifier.weight(1f)
                        ) { onUpdatePasswordOptions { it.copy(includeSymbols = !it.includeSymbols) } }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gen_regenerate_button")
                                .border(1.dp, studioColors.glassBorder, RoundedCornerShape(14.dp))
                                .clickable(onClick = onRegeneratePassword)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 13.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(stringResource(R.string.gen_regenerate), style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Button(
                            onClick = { onCopy(state.password) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("gen_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(stringResource(R.string.gen_copy))
                        }
                    }
                }
            }
        }

        // Dice & Coin card
        item {
            SpotlightBentoCard(
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            StudioEyebrow(text = stringResource(R.string.gen_dice_title))
                            Text(
                                text = state.diceLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        RollingValueText(
                            text = state.diceResult,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("gen_dice_output")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionPillButton(
                            icon = Icons.Rounded.Casino,
                            label = stringResource(R.string.gen_roll_die),
                            testTag = "gen_roll_d6",
                            modifier = Modifier.weight(1f)
                        ) { onRollDie(6) }
                        ActionPillButton(
                            icon = Icons.Rounded.Casino,
                            label = stringResource(R.string.gen_roll_d20),
                            testTag = "gen_roll_d20",
                            modifier = Modifier.weight(1f)
                        ) { onRollDie(20) }
                        ActionPillButton(
                            icon = Icons.Rounded.MonetizationOn,
                            label = stringResource(R.string.gen_flip_coin),
                            testTag = "gen_flip_coin",
                            modifier = Modifier.weight(1f)
                        ) { onFlipCoin() }
                    }
                }
            }
        }

        // Random Range Drawer card
        item {
            ErrorShakeBox(triggerCount = state.rangeErrorCount) {
                SpotlightBentoCard(
                    cornerRadius = 22.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudioEyebrow(text = stringResource(R.string.gen_range_title))
                            RollingValueText(
                                text = state.rangeResult,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("gen_range_output")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = state.rangeMin,
                                onValueChange = onRangeMinChange,
                                label = { Text(stringResource(R.string.gen_min)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("gen_range_min")
                            )
                            OutlinedTextField(
                                value = state.rangeMax,
                                onValueChange = onRangeMaxChange,
                                label = { Text(stringResource(R.string.gen_max)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("gen_range_max")
                            )
                            Button(
                                onClick = onDrawRange,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                modifier = Modifier
                                    .height(56.dp)
                                    .testTag("gen_range_draw")
                            ) {
                                Text(stringResource(R.string.gen_pick))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    val studioColors = StudioTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, studioColors.glassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TransformPill(label: String, testTag: String, onClick: () -> Unit) {
    val studioColors = StudioTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .testTag(testTag)
            .border(1.dp, studioColors.glassBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
        )
    }
}

@Composable
private fun CharsetToggleChip(
    label: String,
    active: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val studioColors = StudioTheme.colors
    Box(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .border(
                1.dp,
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else studioColors.glassBorder,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActionPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val studioColors = StudioTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .testTag(testTag)
            .border(1.dp, studioColors.glassBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
