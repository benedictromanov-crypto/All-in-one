package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.TaskRecord
import com.example.domain.CalculatorSpecs
import com.example.domain.UnitCategory
import com.example.security.VaultCrypto
import com.example.ui.ToolsAndAiViewModel
import com.example.ui.components.SpotlightBentoCard
import com.example.ui.components.StudioEyebrow
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.MotionTokens
import kotlinx.coroutines.delay
import java.text.Normalizer
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Destinos que outras telas podem pedir para abrir direto. */
enum class ToolsTab(val toolId: String?) {
    CALC("calc"),
    CONVERTER("converter"),
    TIMER("timer"),
    UTILITIES(null),
    VAULT("vault"),
    FILES("files"),
    AI("ai")
}

private fun String.searchKey() =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

@Composable
fun ToolsHubScreen(
    toolsVm: ToolsAndAiViewModel,
    vaultCrypto: VaultCrypto,
    initialTab: ToolsTab?,
    hapticsEnabled: Boolean,
    defaultCategory: UnitCategory,
    aiAvailable: Boolean,
    onInsertTasks: (List<TaskRecord>) -> Unit,
    onCopy: (String) -> Unit,
    notice: String? = null
) {
    var openId by rememberSaveable { mutableStateOf(initialTab?.toolId.orEmpty()) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    val specs = remember { CalculatorSpecs.all() }
    val catalog = remember(specs, aiAvailable) { toolCatalog(specs).filter { aiAvailable || it.id != "ai" } }
    val reducedMotion = LocalReducedMotion.current

    BackHandler(enabled = openId.isNotEmpty()) { openId = "" }

    AnimatedContent(
        targetState = openId,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn() togetherWith fadeOut()
            } else {
                // Páginas lado a lado (transitions.dev): entra pela direita, volta pela esquerda
                val dir = if (targetState.isEmpty()) -1 else 1
                (slideInHorizontally(MotionTokens.offsetSpring()) { dir * it / 6 } + fadeIn()) togetherWith
                    (slideOutHorizontally(MotionTokens.offsetSpring()) { -dir * it / 6 } + fadeOut())
            }
        },
        label = "tool_page",
        modifier = Modifier.fillMaxSize()
    ) { id ->
        val tool = catalog.firstOrNull { it.id == id }
        if (tool == null) {
            ToolCatalogGrid(
                catalog = catalog,
                query = query,
                onQuery = { query = it },
                category = category,
                onCategory = { category = it },
                onOpen = { openId = it },
                notice = notice
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { openId = "" }, modifier = Modifier.testTag("tool_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar às ferramentas")
                    }
                    Text(tool.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    val spec = specs.firstOrNull { it.id == tool.id }
                    if (spec != null) {
                        SpecCalculatorView(spec, onCopy)
                    } else {
                        ToolContent(
                            id = tool.id,
                            toolsVm = toolsVm,
                            vaultCrypto = vaultCrypto,
                            hapticsEnabled = hapticsEnabled,
                            defaultCategory = defaultCategory,
                            onInsertTasks = onInsertTasks,
                            onCopy = onCopy
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolContent(
    id: String,
    toolsVm: ToolsAndAiViewModel,
    vaultCrypto: VaultCrypto,
    hapticsEnabled: Boolean,
    defaultCategory: UnitCategory,
    onInsertTasks: (List<TaskRecord>) -> Unit,
    onCopy: (String) -> Unit
) {
    when (id) {
        "calc" -> {
            val state by toolsVm.calcState.collectAsStateWithLifecycle()
            CalculatorScreen(
                state = state,
                hapticsEnabled = hapticsEnabled,
                onToken = toolsVm::appendCalcToken,
                onParen = toolsVm::appendParenthesis,
                onBackspace = toolsVm::backspaceCalc,
                onClear = toolsVm::clearCalc,
                onEvaluate = toolsVm::evaluateCalc,
                onClearTape = toolsVm::clearCalcTape,
                onReuseEntry = toolsVm::reuseTapeEntry,
                onCopyResult = onCopy,
                onToggleScientific = toolsVm::toggleScientificMode
            )
        }
        "converter" -> {
            val state by toolsVm.converterState.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { toolsVm.applyDefaultCategory(defaultCategory) }
            ConverterScreen(
                state = state,
                onSelectCategory = toolsVm::selectConverterCategory,
                onInputChange = toolsVm::updateConverterInput,
                onSelectFrom = toolsVm::setFromUnit,
                onSelectTo = toolsVm::setToUnit,
                onSwap = toolsVm::swapConverterUnits,
                onChangeDecimals = toolsVm::setConverterDecimals,
                onCopy = onCopy
            )
        }
        "timer" -> {
            val state by toolsVm.timerState.collectAsStateWithLifecycle()
            TimerScreen(
                state = state,
                onSelectMode = toolsVm::setTimerMode,
                onSelectPreset = toolsVm::setTimerPreset,
                onToggleCountdown = toolsVm::toggleCountdown,
                onResetCountdown = toolsVm::resetCountdown,
                onToggleStopwatch = toolsVm::toggleStopwatch,
                onRecordLap = toolsVm::recordLap,
                onResetStopwatch = toolsVm::resetStopwatch
            )
        }
        "vault" -> {
            val state by toolsVm.vaultState.collectAsStateWithLifecycle()
            VaultTabView(
                state = state,
                vaultCrypto = vaultCrypto,
                onSetupPin = toolsVm::setupMasterPin,
                onUnlockPin = toolsVm::unlockWithPin,
                onBiometricSuccess = toolsVm::unlockWithBiometricSuccess,
                onLockVault = toolsVm::lockVault,
                onSaveEntry = toolsVm::saveVaultEntry,
                onDeleteEntry = toolsVm::deleteVaultEntry,
                onUpdateOptions = toolsVm::updatePasswordOptions,
                onRegeneratePwd = toolsVm::regeneratePassword,
                onExportBackup = toolsVm::exportEncryptedVaultBackup,
                onImportBackup = toolsVm::importEncryptedVaultBackup,
                onCopy = onCopy
            )
        }
        "ai" -> {
            val mode by toolsVm.aiMode.collectAsStateWithLifecycle()
            val state by toolsVm.aiState.collectAsStateWithLifecycle()
            AiTabView(
                aiMode = mode,
                aiState = state,
                onSelectMode = toolsVm::setAiMode,
                onRunPrompt = toolsVm::runAiPrompt,
                onGenerateTasks = toolsVm::generateTasksWithAi,
                onInsertTasks = onInsertTasks,
                onCopy = onCopy
            )
        }
        "files" -> FilesAndPdfTabView(onCopy = onCopy)
        "worldclock" -> WorldClockView()
        "qr" -> UtilitiesTabView(UtilitySection.QR, onCopy)
        "text" -> UtilitiesTabView(UtilitySection.TEXT, onCopy)
        "color" -> UtilitiesTabView(UtilitySection.COLOR, onCopy)
        "draw" -> UtilitiesTabView(UtilitySection.DRAW, onCopy)
        "bases" -> BaseConverterView(onCopy)
        "roman" -> RomanView(onCopy)
        "hash" -> HashView(onCopy)
        "counter" -> CounterView()
        "torch" -> FlashlightView()
        "level" -> LevelView()
    }
}

@Composable
private fun ToolCatalogGrid(
    catalog: List<ToolItem>,
    query: String,
    onQuery: (String) -> Unit,
    category: String,
    onCategory: (String) -> Unit,
    onOpen: (String) -> Unit,
    notice: String?
) {
    val filtered = catalog.filter { tool ->
        (category.isEmpty() || tool.category == category) &&
            (query.isBlank() || "${tool.name} ${tool.description} ${tool.category}".searchKey()
                .contains(query.trim().searchKey()))
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ferramentas", style = MaterialTheme.typography.headlineLarge)
                if (notice != null) {
                    Text(
                        notice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = onQuery,
                    placeholder = { Text("Buscar entre ${catalog.size} ferramentas") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQuery("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpar busca")
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().testTag("tools_search")
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = category.isEmpty(), onClick = { onCategory("") }, label = { Text("Todas") })
                    catalog.map { it.category }.distinct().forEach { name ->
                        FilterChip(selected = category == name, onClick = { onCategory(name) }, label = { Text(name) })
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text("Nenhuma ferramenta encontrada.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        filtered.groupBy { it.category }.forEach { (name, tools) ->
            item(key = "header_$name", span = { GridItemSpan(maxLineSpan) }) {
                StudioEyebrow(name, modifier = Modifier.padding(top = 8.dp))
            }
            items(tools, key = { it.id }) { tool ->
                SpotlightBentoCard(
                    onClick = { onOpen(tool.id) },
                    cornerRadius = 18.dp,
                    testTag = "tool_${tool.id}"
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().height(124.dp).padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            tool.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                tool.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                tool.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldClockView() {
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            tick++
        }
    }
    val zones = remember(tick) {
        val format = DateTimeFormatter.ofPattern("HH:mm (dd/MM)")
        listOf(
            "São Paulo" to "America/Sao_Paulo",
            "Manaus" to "America/Manaus",
            "Lisboa" to "Europe/Lisbon",
            "Londres" to "Europe/London",
            "Nova York" to "America/New_York",
            "Los Angeles" to "America/Los_Angeles",
            "Dubai" to "Asia/Dubai",
            "Tóquio" to "Asia/Tokyo",
            "Sydney" to "Australia/Sydney"
        ).map { (city, zone) -> city to ZonedDateTime.now(ZoneId.of(zone)).format(format) }
    }
    ToolColumn {
        zones.forEach { (city, time) -> ResultRow(city, time) }
    }
}
