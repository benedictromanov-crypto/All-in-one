package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.UnitCategory
import com.example.domain.UnitDef
import com.example.ui.ConverterUiState
import com.example.ui.components.RollingValueText
import com.example.ui.components.SmoothResizeCard
import com.example.ui.components.SpotlightBentoCard
import com.example.ui.components.StudioEyebrow
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.MotionTokens
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioTheme

@Composable
fun ConverterScreen(
    state: ConverterUiState,
    onSelectCategory: (UnitCategory) -> Unit,
    onInputChange: (String) -> Unit,
    onSelectFrom: (UnitDef) -> Unit,
    onSelectTo: (UnitDef) -> Unit,
    onSwap: () -> Unit,
    onChangeDecimals: (Int) -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = StudioTheme.colors
    val reducedMotion = LocalReducedMotion.current
    var swapSpins by remember { mutableIntStateOf(0) }
    val rotation by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else swapSpins * 180f,
        animationSpec = tween(durationMillis = MotionTokens.Medium, easing = MotionTokens.EaseOutQuint),
        label = "swap_rotation"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                StudioEyebrow(text = "DIMENSIONS")
                Text(
                    text = stringResource(R.string.tool_convert_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Category pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UnitCategory.entries.forEach { category ->
                    val selected = category == state.category
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .testTag("conv_cat_${category.name.lowercase()}")
                            .border(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else studioColors.glassBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectCategory(category) }
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }

        // From / To cards with overlapping Swap control
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SpotlightBentoCard(
                        cornerRadius = 22.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StudioEyebrow(text = stringResource(R.string.convert_from))
                                UnitDropdownSelector(
                                    selected = state.fromUnit,
                                    units = state.category.units,
                                    onSelect = onSelectFrom,
                                    testTag = "conv_from_selector"
                                )
                            }
                            OutlinedTextField(
                                value = state.inputText,
                                onValueChange = onInputChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoFontFamily),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (state.category == UnitCategory.TEMPERATURE) {
                                        KeyboardType.Number
                                    } else {
                                        KeyboardType.Decimal
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = studioColors.glassBorder
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("conv_input_field")
                            )
                        }
                    }

                    SpotlightBentoCard(
                        cornerRadius = 22.dp,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        borderBeamActive = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StudioEyebrow(
                                    text = stringResource(R.string.convert_to),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                UnitDropdownSelector(
                                    selected = state.toUnit,
                                    units = state.category.units,
                                    onSelect = onSelectTo,
                                    testTag = "conv_to_selector"
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RollingValueText(
                                    text = state.convertedValue,
                                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("conv_output_text")
                                )
                                IconButton(
                                    onClick = { onCopy("${state.convertedValue} ${state.toUnit.symbol}") },
                                    modifier = Modifier.testTag("conv_copy_button")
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
                    }
                }

                // Floating center Swap trigger
                IconButton(
                    onClick = {
                        swapSpins++
                        onSwap()
                    },
                    modifier = Modifier
                        .align(Alignment.Center)
                        .testTag("conv_swap_button")
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                        .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapVert,
                        contentDescription = stringResource(R.string.convert_swap),
                        tint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = rotation }
                    )
                }
            }
        }

        // Precision control
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, studioColors.glassBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.convert_precision),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onChangeDecimals(state.decimals - 1) },
                        modifier = Modifier.testTag("conv_dec_minus")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease decimals",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = state.decimals.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = { onChangeDecimals(state.decimals + 1) },
                        modifier = Modifier.testTag("conv_dec_plus")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase decimals",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // All equivalents reference table
        item {
            SmoothResizeCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    StudioEyebrow(text = stringResource(R.string.convert_reference))
                    Spacer(modifier = Modifier.height(10.dp))
                    state.allEquivalents.forEachIndexed { index, (unit, formatted) ->
                        if (index > 0) {
                            HorizontalDivider(color = studioColors.glassBorder, thickness = 1.dp)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCopy("$formatted ${unit.symbol}") }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = unit.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = unit.symbol,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formatted,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (unit.symbol == state.toUnit.symbol) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun UnitDropdownSelector(
    selected: UnitDef,
    units: List<UnitDef>,
    onSelect: (UnitDef) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }
    val studioColors = StudioTheme.colors
    Box {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .testTag(testTag)
                .border(1.dp, studioColors.glassBorder, RoundedCornerShape(12.dp))
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${selected.name} (${selected.symbol})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            units.forEach { unit ->
                DropdownMenuItem(
                    text = { Text("${unit.name} (${unit.symbol})") },
                    onClick = {
                        onSelect(unit)
                        expanded = false
                    }
                )
            }
        }
    }
}
