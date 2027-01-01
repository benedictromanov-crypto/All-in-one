package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AiMode
import com.example.data.TaskRecord
import com.example.domain.CalcFieldResult
import com.example.domain.CalculatorsEngine
import com.example.domain.PasswordOptions
import com.example.domain.UnitCategory
import com.example.domain.UnitDef
import com.example.security.VaultCrypto
import com.example.security.VaultEntry
import com.example.ui.AiUiState
import com.example.ui.CalcTapeEntry
import com.example.ui.CalcUiState
import com.example.ui.ConverterUiState
import com.example.ui.TimerMode
import com.example.ui.TimerUiState
import com.example.ui.VaultUiState
import com.example.ui.components.SpotlightBentoCard
import com.example.ui.components.StudioEyebrow
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

enum class ToolsTab(val label: String) {
    CALC("Calculadoras"),
    CONVERTER("Medidas"),
    TIMER("Relógio & Foco"),
    UTILITIES("Utilitários & QR"),
    VAULT("Cofre"),
    FILES("Arquivos & PDF"),
    AI("IA Central")
}

@Composable
fun ToolsHubScreen(
    initialTab: ToolsTab = ToolsTab.CALC,
    calcState: CalcUiState,
    converterState: ConverterUiState,
    timerState: TimerUiState,
    vaultState: VaultUiState,
    vaultCrypto: VaultCrypto,
    aiMode: AiMode,
    aiState: AiUiState,
    hapticsEnabled: Boolean,
    onToggleScientific: () -> Unit,
    onCalcToken: (String) -> Unit,
    onCalcParen: () -> Unit,
    onCalcBackspace: () -> Unit,
    onCalcClear: () -> Unit,
    onCalcEval: () -> Unit,
    onCalcClearTape: () -> Unit,
    onCalcReuseTape: (CalcTapeEntry) -> Unit,
    onConvCategory: (UnitCategory) -> Unit,
    onConvInput: (String) -> Unit,
    onConvFrom: (UnitDef) -> Unit,
    onConvTo: (UnitDef) -> Unit,
    onConvSwap: () -> Unit,
    onConvDecimals: (Int) -> Unit,
    onTimerMode: (TimerMode) -> Unit,
    onTimerPreset: (Long) -> Unit,
    onTimerToggleCountdown: () -> Unit,
    onTimerResetCountdown: () -> Unit,
    onTimerToggleStopwatch: () -> Unit,
    onTimerLap: () -> Unit,
    onTimerResetStopwatch: () -> Unit,
    onVaultSetupPin: (String) -> Unit,
    onVaultUnlockPin: (String) -> Unit,
    onVaultBiometricSuccess: () -> Unit,
    onVaultLock: () -> Unit,
    onVaultSaveEntry: (VaultEntry) -> Unit,
    onVaultDeleteEntry: (String) -> Unit,
    onVaultUpdateOpts: (PasswordOptions) -> Unit,
    onVaultRegeneratePwd: () -> Unit,
    onVaultExport: (String) -> Result<String>,
    onVaultImport: (String, String) -> Result<Int>,
    onAiSelectMode: (AiMode) -> Unit,
    onAiRunPrompt: (String, android.graphics.Bitmap?) -> Unit,
    onAiGenerateTasks: (String, (List<TaskRecord>) -> Unit) -> Unit,
    onInsertTasks: (List<TaskRecord>) -> Unit,
    onCopy: (String) -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = activeTab.ordinal,
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            edgePadding = 12.dp
        ) {
            ToolsTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1) }
                )
            }
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            when (activeTab) {
                ToolsTab.CALC -> CalculatorsSuiteView(
                    calcState = calcState,
                    hapticsEnabled = hapticsEnabled,
                    onToggleScientific = onToggleScientific,
                    onToken = onCalcToken,
                    onParen = onCalcParen,
                    onBackspace = onCalcBackspace,
                    onClear = onCalcClear,
                    onEvaluate = onCalcEval,
                    onClearTape = onCalcClearTape,
                    onReuseEntry = onCalcReuseTape,
                    onCopy = onCopy
                )
                ToolsTab.CONVERTER -> ConverterScreen(
                    state = converterState,
                    onSelectCategory = onConvCategory,
                    onInputChange = onConvInput,
                    onSelectFrom = onConvFrom,
                    onSelectTo = onConvTo,
                    onSwap = onConvSwap,
                    onChangeDecimals = onConvDecimals,
                    onCopy = onCopy
                )
                ToolsTab.TIMER -> TimerAndWorldClockView(
                    state = timerState,
                    onSelectMode = onTimerMode,
                    onSelectPreset = onTimerPreset,
                    onToggleCountdown = onTimerToggleCountdown,
                    onResetCountdown = onTimerResetCountdown,
                    onToggleStopwatch = onTimerToggleStopwatch,
                    onRecordLap = onTimerLap,
                    onResetStopwatch = onTimerResetStopwatch
                )
                ToolsTab.UTILITIES -> UtilitiesTabView(onCopy = onCopy)
                ToolsTab.VAULT -> VaultTabView(
                    state = vaultState,
                    vaultCrypto = vaultCrypto,
                    onSetupPin = onVaultSetupPin,
                    onUnlockPin = onVaultUnlockPin,
                    onBiometricSuccess = onVaultBiometricSuccess,
                    onLockVault = onVaultLock,
                    onSaveEntry = onVaultSaveEntry,
                    onDeleteEntry = onVaultDeleteEntry,
                    onUpdateOptions = onVaultUpdateOpts,
                    onRegeneratePwd = onVaultRegeneratePwd,
                    onExportBackup = onVaultExport,
                    onImportBackup = onVaultImport,
                    onCopy = onCopy
                )
                ToolsTab.FILES -> FilesAndPdfTabView(onCopy = onCopy)
                ToolsTab.AI -> AiTabView(
                    aiMode = aiMode,
                    aiState = aiState,
                    onSelectMode = onAiSelectMode,
                    onRunPrompt = onAiRunPrompt,
                    onGenerateTasks = onAiGenerateTasks,
                    onInsertTasks = onInsertTasks,
                    onCopy = onCopy
                )
            }
        }
    }
}

private enum class CalcSuiteMode(val label: String) {
    BASIC_SCI("Básica & Científica"),
    MATH("Matemática"),
    FINANCE("Financeira"),
    TIME("Tempo & Datas"),
    SPECIAL("Especiais")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalculatorsSuiteView(
    calcState: CalcUiState,
    hapticsEnabled: Boolean,
    onToggleScientific: () -> Unit,
    onToken: (String) -> Unit,
    onParen: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEvaluate: () -> Unit,
    onClearTape: () -> Unit,
    onReuseEntry: (CalcTapeEntry) -> Unit,
    onCopy: (String) -> Unit
) {
    var mode by remember { mutableStateOf(CalcSuiteMode.BASIC_SCI) }

    Column(modifier = Modifier.fillMaxSize()) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CalcSuiteMode.entries.forEach { m ->
                FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
            }
        }

        if (mode == CalcSuiteMode.BASIC_SCI) {
            Column(modifier = Modifier.fillMaxSize()) {
                FlowRow(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = calcState.scientificMode,
                        onClick = onToggleScientific,
                        label = { Text("Modo Científico") }
                    )
                    if (calcState.scientificMode) {
                        listOf("sin(", "cos(", "tan(", "sqrt(", "log(", "ln(", "^", "π").forEach { fn ->
                            OutlinedButton(onClick = { onToken(fn) }) { Text(fn) }
                        }
                    }
                }
                CalculatorScreen(
                    state = calcState,
                    hapticsEnabled = hapticsEnabled,
                    onToken = onToken,
                    onParen = onParen,
                    onBackspace = onBackspace,
                    onClear = onClear,
                    onEvaluate = onEvaluate,
                    onClearTape = onClearTape,
                    onReuseEntry = onReuseEntry,
                    onCopyResult = onCopy
                )
            }
        } else {
            SpecializedCalculatorPanel(mode = mode, onCopy = onCopy)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpecializedCalculatorPanel(
    mode: CalcSuiteMode,
    onCopy: (String) -> Unit
) {
    var subCalc by remember(mode) { mutableStateOf(0) }
    var a by remember(mode, subCalc) { mutableStateOf("1000") }
    var b by remember(mode, subCalc) { mutableStateOf("10") }
    var c by remember(mode, subCalc) { mutableStateOf("12") }
    var d by remember(mode, subCalc) { mutableStateOf("200") }
    var result by remember(mode, subCalc) { mutableStateOf<CalcFieldResult?>(null) }

    val options = when (mode) {
        CalcSuiteMode.MATH -> listOf("Porcentagem", "Regra de 3", "Equação 2º Grau", "Frações (+)", "Média/Mediana")
        CalcSuiteMode.FINANCE -> listOf("Juros Compostos", "Juros Simples", "Parcelamento", "Margem de Lucro", "Comparar Preços")
        CalcSuiteMode.TIME -> listOf("Diferença Datas", "Diferença Horários", "Idade Exata")
        CalcSuiteMode.SPECIAL -> listOf("Energia (kWh)", "Combustível", "Tinta/Obra", "Escala Receita")
        else -> emptyList()
    }

    LaunchedEffect(mode, subCalc) {
        when (mode) {
            CalcSuiteMode.TIME -> {
                a = if (subCalc == 1) "08:30" else "2000-01-15"
                b = if (subCalc == 1) "17:45" else "2027-01-01"
            }
            CalcSuiteMode.MATH -> if (subCalc == 4) a = "10, 20, 35, 40"
            else -> Unit
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEachIndexed { idx, lbl ->
                    FilterChip(selected = subCalc == idx, onClick = { subCalc = idx }, label = { Text(lbl) })
                }
            }
        }
        item {
            SpotlightBentoCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioEyebrow(options.getOrElse(subCalc) { "" })
                    OutlinedTextField(
                        value = a,
                        onValueChange = { a = it },
                        label = { Text(if (mode == CalcSuiteMode.TIME) "Início / Nascimento" else if (mode == CalcSuiteMode.MATH && subCalc == 4) "Valores (vírgula)" else "Valor A / Principal / Base") },
                        keyboardOptions = KeyboardOptions(keyboardType = if (mode == CalcSuiteMode.TIME) KeyboardType.Text else KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!(mode == CalcSuiteMode.MATH && subCalc == 4) && !(mode == CalcSuiteMode.TIME && subCalc == 2)) {
                        OutlinedTextField(
                            value = b,
                            onValueChange = { b = it },
                            label = { Text(if (mode == CalcSuiteMode.TIME) "Fim" else "Valor B / Taxa % / Preço") },
                            keyboardOptions = KeyboardOptions(keyboardType = if (mode == CalcSuiteMode.TIME) KeyboardType.Text else KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if ((mode == CalcSuiteMode.MATH && subCalc in setOf(1, 2, 3)) ||
                        (mode == CalcSuiteMode.FINANCE && subCalc in setOf(0, 1, 2, 4)) ||
                        mode == CalcSuiteMode.SPECIAL
                    ) {
                        OutlinedTextField(
                            value = c,
                            onValueChange = { c = it },
                            label = { Text("Valor C / Meses / Rendimento") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if ((mode == CalcSuiteMode.MATH && subCalc == 3) ||
                        (mode == CalcSuiteMode.FINANCE && subCalc in setOf(0, 4)) ||
                        (mode == CalcSuiteMode.SPECIAL && subCalc == 0)
                    ) {
                        OutlinedTextField(
                            value = d,
                            onValueChange = { d = it },
                            label = { Text("Valor D / Aporte / Tarifa kWh") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Button(
                        onClick = {
                            val va = a.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val vb = b.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val vc = c.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val vd = d.replace(",", ".").toDoubleOrNull() ?: 0.0
                            result = when (mode) {
                                CalcSuiteMode.MATH -> when (subCalc) {
                                    0 -> CalculatorsEngine.percentage(va, vb)
                                    1 -> CalculatorsEngine.ruleOfThree(va, vb, vc)
                                    2 -> CalculatorsEngine.quadraticEquation(va, vb, vc)
                                    3 -> CalculatorsEngine.fractionOp(va.toLong(), vb.toLong(), vc.toLong(), vd.toLong(), "+")
                                    else -> CalculatorsEngine.average(a)
                                }
                                CalcSuiteMode.FINANCE -> when (subCalc) {
                                    0 -> CalculatorsEngine.compoundInterest(va, vb, vc.toInt(), vd)
                                    1 -> CalculatorsEngine.simpleInterest(va, vb, vc.toInt())
                                    2 -> CalculatorsEngine.installment(va, vb, vc.toInt())
                                    3 -> CalculatorsEngine.profitMargin(va, vb)
                                    else -> CalculatorsEngine.priceComparison(va, vb, vc, vd)
                                }
                                CalcSuiteMode.TIME -> when (subCalc) {
                                    0 -> CalculatorsEngine.dateDifference(a, b)
                                    1 -> CalculatorsEngine.timeDifference(a, b)
                                    else -> CalculatorsEngine.ageCalculator(a)
                                }
                                CalcSuiteMode.SPECIAL -> when (subCalc) {
                                    0 -> CalculatorsEngine.energyConsumption(va, vb, vc.toInt().coerceAtLeast(1), vd.takeIf { it > 0 } ?: 0.85)
                                    1 -> CalculatorsEngine.fuelCalculator(va, vb, vc)
                                    2 -> CalculatorsEngine.constructionPaint(va, vb.toInt().coerceAtLeast(1), vc.takeIf { it > 0 } ?: 10.0)
                                    else -> CalculatorsEngine.recipeScaler(va, vb, vc)
                                }
                                else -> null
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Calcular") }
                }
            }
        }
        if (result != null) {
            item {
                SpotlightBentoCard(borderBeamActive = true, cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(result!!.headline, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onCopy(result!!.headline) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar resultado")
                            }
                        }
                        result!!.details.forEach { (k, v) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(v, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun TimerAndWorldClockView(
    state: TimerUiState,
    onSelectMode: (TimerMode) -> Unit,
    onSelectPreset: (Long) -> Unit,
    onToggleCountdown: () -> Unit,
    onResetCountdown: () -> Unit,
    onToggleStopwatch: () -> Unit,
    onRecordLap: () -> Unit,
    onResetStopwatch: () -> Unit
) {
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            tick++
        }
    }
    val zones = remember(tick) {
        val fmt = DateTimeFormatter.ofPattern("HH:mm (dd/MM)")
        listOf(
            "São Paulo" to ZonedDateTime.now(ZoneId.of("America/Sao_Paulo")).format(fmt),
            "Lisboa" to ZonedDateTime.now(ZoneId.of("Europe/Lisbon")).format(fmt),
            "Nova York" to ZonedDateTime.now(ZoneId.of("America/New_York")).format(fmt),
            "Tóquio" to ZonedDateTime.now(ZoneId.of("Asia/Tokyo")).format(fmt)
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SpotlightBentoCard(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            cornerRadius = 16.dp
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StudioEyebrow("Relógio Mundial")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    zones.forEach { (city, hour) ->
                        Column {
                            Text(city, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            Text(hour, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            TimerScreen(
                state = state,
                onSelectMode = onSelectMode,
                onSelectPreset = onSelectPreset,
                onToggleCountdown = onToggleCountdown,
                onResetCountdown = onResetCountdown,
                onToggleStopwatch = onToggleStopwatch,
                onRecordLap = onRecordLap,
                onResetStopwatch = onResetStopwatch
            )
        }
    }
}
