package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserPreferences
import com.example.domain.UnitCategory
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlin.math.roundToInt

private val WidgetOptions = listOf(
    "summary" to "Resumo & Hora",
    "calendar" to "Calendário & Agenda",
    "tasks" to "Tarefas Pendentes",
    "finance" to "Resumo Financeiro",
    "favorites" to "Ferramentas Favoritas",
    "alerts" to "Notificações & Alertas"
)

private val ToolFavoriteOptions = listOf(
    "calc" to "Calculadoras",
    "converter" to "Medidas",
    "timer" to "Temporizador",
    "vault" to "Cofre",
    "notes" to "Anotações",
    "finance" to "Finanças",
    "calendar" to "Calendário",
    "ai" to "IA Central"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PreferencesSheet(
    prefs: UserPreferences,
    userEmail: String,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAccent: (AccentPreset) -> Unit,
    onChangeScale: (Float) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectDefaultCategory: (UnitCategory) -> Unit,
    onToggleWidget: (String) -> Unit,
    onToggleFavoriteTool: (String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (userEmail.isNotBlank()) {
                Text(
                    text = "Conta conectada: $userEmail",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioEyebrow(stringResource(R.string.settings_appearance))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                        ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
                        ThemeMode.LIGHT to stringResource(R.string.settings_theme_light)
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onSelectTheme(mode) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioEyebrow("Cor de Destaque")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = prefs.accentPreset == preset,
                            onClick = { onSelectAccent(preset) },
                            label = { Text(preset.label) },
                            leadingIcon = if (prefs.accentPreset == preset) {
                                { Icon(Icons.Rounded.Check, contentDescription = null) }
                            } else null
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StudioEyebrow("Tamanho de Texto & Acessibilidade (${(prefs.uiScale * 100).roundToInt()}%)")
                Slider(
                    value = prefs.uiScale,
                    onValueChange = onChangeScale,
                    valueRange = 0.9f..1.2f,
                    steps = 5
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_haptics), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(R.string.settings_haptics_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = prefs.hapticsEnabled, onCheckedChange = onToggleHaptics)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioEyebrow("Blocos Visíveis no Painel Inicial")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    WidgetOptions.forEach { (id, label) ->
                        FilterChip(
                            selected = prefs.dashboardWidgets.contains(id),
                            onClick = { onToggleWidget(id) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioEyebrow("Ferramentas Favoritas")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ToolFavoriteOptions.forEach { (id, label) ->
                        FilterChip(
                            selected = prefs.favoriteTools.contains(id),
                            onClick = { onToggleFavoriteTool(id) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioEyebrow(stringResource(R.string.settings_default_category))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    UnitCategory.entries.take(6).forEach { cat ->
                        FilterChip(
                            selected = prefs.defaultCategory == cat,
                            onClick = { onSelectDefaultCategory(cat) },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(Modifier.padding(4.dp))
                    Text(stringResource(R.string.settings_sign_out))
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("close_settings_button")
                ) {
                    Text(stringResource(R.string.settings_close))
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
