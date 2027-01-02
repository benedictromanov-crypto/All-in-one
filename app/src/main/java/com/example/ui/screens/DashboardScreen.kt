package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import com.example.ui.motion.MotionTokens
import com.example.domain.ptLabel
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DocumentRecord
import com.example.data.EventRecord
import com.example.data.FinanceRecord
import com.example.data.HomeItemRecord
import com.example.data.NoteRecord
import com.example.data.SharedSpace
import com.example.data.TaskRecord
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.ui.SearchHit
import com.example.ui.components.LivePulseDot
import com.example.ui.components.ShinyText
import com.example.ui.components.SpotlightBentoCard
import com.example.ui.components.StudioEyebrow
import com.example.ui.theme.StudioTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private data class ModuleShortcut(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val route: String,
    val subTab: String
)

private val AllModuleShortcuts = listOf(
    ModuleShortcut("calc", "Calculadoras", Icons.Rounded.Calculate, "tools", "CALC"),
    ModuleShortcut("converter", "Medidas", Icons.Rounded.SwapHoriz, "tools", "CONVERTER"),
    ModuleShortcut("timer", "Relógio & Foco", Icons.Rounded.Timer, "tools", "TIMER"),
    ModuleShortcut("vault", "Cofre", Icons.Rounded.Key, "tools", "VAULT"),
    ModuleShortcut("files", "Arquivos & PDF", Icons.Rounded.Folder, "tools", "FILES"),
    ModuleShortcut("ai", "IA Central", Icons.Rounded.AutoAwesome, "tools", "AI"),
    ModuleShortcut("calendar", "Calendário", Icons.Rounded.CalendarMonth, "org", "CALENDAR"),
    ModuleShortcut("tasks", "Tarefas", Icons.Rounded.TaskAlt, "org", "TASKS"),
    ModuleShortcut("finance", "Finanças", Icons.Rounded.AccountBalanceWallet, "finance", ""),
    ModuleShortcut("notes", "Anotações", Icons.Rounded.Book, "central", "NOTES"),
    ModuleShortcut("shared", "Espaço 2P", Icons.Rounded.Group, "central", "SHARED"),
    ModuleShortcut("admin", "Docs & Contatos", Icons.Rounded.Description, "central", "ADMIN"),
    ModuleShortcut("home", "Casa", Icons.Rounded.Home, "central", "HOME"),
    ModuleShortcut("media", "Entretenimento", Icons.Rounded.Movie, "central", "MEDIA"),
    ModuleShortcut("study", "Estudos", Icons.Rounded.School, "central", "STUDY"),
    ModuleShortcut("health", "Saúde", Icons.Rounded.Favorite, "central", "HEALTH"),
    ModuleShortcut("travel", "Viagens", Icons.Rounded.Flight, "central", "TRAVEL")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    userName: String,
    prefs: UserPreferences,
    tasksState: UiState<List<TaskRecord>>,
    eventsState: UiState<List<EventRecord>>,
    transactionsState: UiState<List<FinanceRecord>>,
    notesState: UiState<List<NoteRecord>>,
    documentsState: UiState<List<DocumentRecord>>,
    homeItemsState: UiState<List<HomeItemRecord>>,
    activeSpace: SharedSpace?,
    onSearch: (String) -> List<SearchHit>,
    onToggleTask: (TaskRecord) -> Unit,
    onNavigate: (route: String, subTab: String) -> Unit,
    onOpenSettings: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowTime = LocalTime.now()
            delay(15_000L)
        }
    }

    val greeting = when (nowTime.hour) {
        in 5..11 -> "Bom dia"
        in 12..17 -> "Boa tarde"
        else -> "Boa noite"
    }
    val dateLabel = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("pt", "BR")))
            .replaceFirstChar { it.uppercase() }
    }
    val timeLabel = remember(nowTime) {
        nowTime.format(DateTimeFormatter.ofPattern("HH:mm"))
    }

    val tasks = (tasksState as? UiState.Success)?.data ?: emptyList()
    val pendingTasks = remember(tasks) { tasks.filter { !it.completed }.take(5) }
    val events = (eventsState as? UiState.Success)?.data ?: emptyList()
    val upcomingEvents = remember(events) {
        val nowMs = System.currentTimeMillis() - 3_600_000L
        events.filter { !it.completed && it.endMillis >= nowMs }.sortedBy { it.startMillis }.take(4)
    }
    val txs = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val income = remember(txs) { txs.filter { it.kind == "INCOME" }.sumOf { it.amount } }
    val expense = remember(txs) { txs.filter { it.kind == "EXPENSE" || (it.kind == "BILL" && it.paid) }.sumOf { it.amount } }
    val overdueBills = remember(txs) {
        val nowMs = System.currentTimeMillis()
        txs.filter { it.kind == "BILL" && !it.paid && it.dueMillis in 1 until nowMs }
    }
    val notes = (notesState as? UiState.Success)?.data ?: emptyList()
    val docs = (documentsState as? UiState.Success)?.data ?: emptyList()
    val expiringDocs = remember(docs) {
        val soon = System.currentTimeMillis() + 30L * 86_400_000L
        docs.filter { it.expiryMillis in 1..soon }
    }
    val lowPantry = remember(homeItemsState) {
        ((homeItemsState as? UiState.Success)?.data ?: emptyList())
            .filter { it.section == "PANTRY" && it.quantity <= it.minQuantity }
    }

    val searchHits = remember(searchQuery, tasks, events, notes, txs, docs) {
        onSearch(searchQuery)
    }

    val timeFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StudioEyebrow("$dateLabel • $timeLabel")
                        ShinyText(
                            text = "$greeting, ${userName.substringBefore(" ")}",
                            style = MaterialTheme.typography.headlineLarge
                        )
                        if (activeSpace != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LivePulseDot(
                                    color = StudioTheme.colors.sage,
                                    active = true,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "Espaço ativo: ${activeSpace.name} (${activeSpace.memberUids.size} membros)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings)
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpar busca")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("universal_search_input")
                )
            }

            if (searchQuery.isNotBlank()) {
                item {
                    SpotlightBentoCard(cornerRadius = 18.dp) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioEyebrow("Resultados da Busca (${searchHits.size})")
                            if (searchHits.isEmpty()) {
                                Text(
                                    "Nenhum resultado encontrado para \"$searchQuery\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                searchHits.forEach { hit ->
                                    Surface(
                                        onClick = {
                                            searchQuery = ""
                                            onNavigate(hit.destinationRoute, hit.subTabHint)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(hit.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                Text(hit.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Text(
                                                hit.moduleLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (prefs.dashboardWidgets.contains("alerts") && (overdueBills.isNotEmpty() || expiringDocs.isNotEmpty() || lowPantry.isNotEmpty())) {
                item {
                    SpotlightBentoCard(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        cornerRadius = 18.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text("Notificações Importantes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            }
                            if (overdueBills.isNotEmpty()) {
                                Text("• ${overdueBills.size} conta(s) a pagar vencida(s)", style = MaterialTheme.typography.bodySmall)
                            }
                            if (expiringDocs.isNotEmpty()) {
                                Text("• ${expiringDocs.size} documento(s) próximo(s) do vencimento", style = MaterialTheme.typography.bodySmall)
                            }
                            if (lowPantry.isNotEmpty()) {
                                Text("• ${lowPantry.size} item(ns) com estoque baixo na despensa", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            if (prefs.dashboardWidgets.contains("favorites")) {
                item {
                    val favShortcuts = AllModuleShortcuts.filter { prefs.favoriteTools.contains(it.id) }
                    if (favShortcuts.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioEyebrow("Favoritos & Atalhos")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                favShortcuts.forEach { sc ->
                                    AssistChip(
                                        onClick = { onNavigate(sc.route, sc.subTab) },
                                        label = { Text(sc.label) },
                                        leadingIcon = {
                                            Icon(sc.icon, contentDescription = sc.label, modifier = Modifier.size(18.dp))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (prefs.dashboardWidgets.contains("finance")) {
                item {
                    SpotlightBentoCard(
                        borderBeamActive = true,
                        onClick = { onNavigate("finance", "") },
                        testTag = "dashboard_finance_card"
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StudioEyebrow("Resumo Financeiro")
                                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            val balance = income - expense
                            val shownBalance by animateFloatAsState(
                                targetValue = balance.toFloat(),
                                animationSpec = tween(700, easing = MotionTokens.EaseOutQuint),
                                label = "balance_count_up"
                            )
                            // Contagem animada (CountUp do react-bits); no fim mostra o valor exato
                            val display = if (shownBalance == balance.toFloat()) balance else shownBalance.toDouble()
                            Text(
                                text = "Saldo: R$ ${String.format(Locale("pt", "BR"), "%,.2f", display)}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (balance >= 0) StudioTheme.colors.sage else MaterialTheme.colorScheme.error
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    "Receitas: R$ ${String.format(Locale("pt", "BR"), "%,.2f", income)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioTheme.colors.sage
                                )
                                Text(
                                    "Despesas: R$ ${String.format(Locale("pt", "BR"), "%,.2f", expense)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            if (prefs.dashboardWidgets.contains("calendar")) {
                item {
                    SpotlightBentoCard(
                        onClick = { onNavigate("org", "CALENDAR") },
                        testTag = "dashboard_events_card"
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StudioEyebrow("Próximos Compromissos")
                                Text("${upcomingEvents.size} agendados", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (upcomingEvents.isEmpty()) {
                                Text(
                                    "Sem compromissos próximos. Toque para agendar no Calendário.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                upcomingEvents.forEach { ev ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ev.title, style = MaterialTheme.typography.titleSmall)
                                            if (ev.location.isNotBlank()) {
                                                Text(ev.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Text(
                                            timeFmt.format(Date(ev.startMillis)),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (prefs.dashboardWidgets.contains("tasks")) {
                item {
                    SpotlightBentoCard(testTag = "dashboard_tasks_card") {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StudioEyebrow("Tarefas Pendentes (${tasks.count { !it.completed }})")
                                AssistChip(
                                    onClick = { onNavigate("org", "TASKS") },
                                    label = { Text("Ver todas") }
                                )
                            }
                            if (pendingTasks.isEmpty()) {
                                Text(
                                    "Nenhuma tarefa pendente no momento.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                pendingTasks.forEach { task ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(onClick = { onToggleTask(task) }) {
                                            Icon(
                                                imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = "Alternar tarefa ${task.title}",
                                                tint = if (task.completed) StudioTheme.colors.sage else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(task.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text("${ptLabel(task.priority)} • ${task.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioEyebrow("Todos os Módulos do Central")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AllModuleShortcuts.forEach { mod ->
                            Surface(
                                onClick = { onNavigate(mod.route, mod.subTab) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.testTag("shortcut_${mod.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = mod.icon,
                                        contentDescription = mod.label,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(mod.label, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            if (prefs.dashboardWidgets.contains("summary") && notes.isNotEmpty()) {
                item {
                    SpotlightBentoCard(onClick = { onNavigate("central", "NOTES") }) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StudioEyebrow("Atividades Recentes • Notas")
                            notes.take(3).forEach { note ->
                                Text(
                                    "• ${note.title} (${note.folder})",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
