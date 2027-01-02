package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDateTime
import com.example.domain.ptLabel
import com.example.domain.habitStreak
import com.example.ui.components.PillTabs
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.EventRecord
import com.example.data.HabitRecord
import com.example.data.ProjectRecord
import com.example.data.TaskRecord
import com.example.data.UiState
import com.example.ui.components.SpotlightBentoCard
import com.example.ui.components.StudioEyebrow
import com.example.ui.theme.StudioTheme
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

enum class OrgTab(val label: String) {
    CALENDAR("Calendário & Agenda"),
    TASKS("Tarefas"),
    PROJECTS("Projetos Kanban"),
    HABITS("Hábitos & Metas")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrganizationScreen(
    initialTab: OrgTab = OrgTab.CALENDAR,
    tasksState: UiState<List<TaskRecord>>,
    projectsState: UiState<List<ProjectRecord>>,
    eventsState: UiState<List<EventRecord>>,
    habitsState: UiState<List<HabitRecord>>,
    onAddTask: (TaskRecord) -> Unit,
    onToggleTask: (TaskRecord) -> Unit,
    onAddTaskComment: (TaskRecord, String) -> Unit,
    onShareTask: (TaskRecord) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddProject: (ProjectRecord) -> Unit,
    onUpdateProjectStatus: (ProjectRecord, String, Double) -> Unit,
    onDeleteProject: (String) -> Unit,
    onAddEvent: (EventRecord) -> Unit,
    onToggleEvent: (EventRecord) -> Unit,
    onCreateTaskFromEvent: (EventRecord) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onAddHabit: (HabitRecord) -> Unit,
    onToggleHabit: (HabitRecord) -> Unit,
    onDeleteHabit: (String) -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val tasks = (tasksState as? UiState.Success)?.data ?: emptyList()
    val projects = (projectsState as? UiState.Success)?.data ?: emptyList()
    val events = (eventsState as? UiState.Success)?.data ?: emptyList()
    val habits = (habitsState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("org_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Criar novo item")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PillTabs(
                labels = OrgTab.entries.map { it.label },
                selected = activeTab.ordinal,
                onSelect = { activeTab = OrgTab.entries[it] }
            )

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                when (activeTab) {
                    OrgTab.CALENDAR -> CalendarAndAgendaView(
                        events = events,
                        onToggleEvent = onToggleEvent,
                        onCreateTaskFromEvent = onCreateTaskFromEvent,
                        onDeleteEvent = onDeleteEvent
                    )
                    OrgTab.TASKS -> TasksView(
                        tasks = tasks,
                        onToggleTask = onToggleTask,
                        onAddComment = onAddTaskComment,
                        onShareTask = onShareTask,
                        onDeleteTask = onDeleteTask
                    )
                    OrgTab.PROJECTS -> ProjectsKanbanView(
                        projects = projects,
                        onUpdateStatus = onUpdateProjectStatus,
                        onDeleteProject = onDeleteProject
                    )
                    OrgTab.HABITS -> HabitsAndPlanningView(
                        habits = habits,
                        onToggleHabit = onToggleHabit,
                        onDeleteHabit = onDeleteHabit
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        when (activeTab) {
            OrgTab.CALENDAR -> CreateEventDialog(
                onDismiss = { showCreateDialog = false },
                onSave = { onAddEvent(it); showCreateDialog = false }
            )
            OrgTab.TASKS -> CreateTaskDialog(
                projects = projects,
                onDismiss = { showCreateDialog = false },
                onSave = { onAddTask(it); showCreateDialog = false }
            )
            OrgTab.PROJECTS -> CreateProjectDialog(
                onDismiss = { showCreateDialog = false },
                onSave = { onAddProject(it); showCreateDialog = false }
            )
            OrgTab.HABITS -> CreateHabitDialog(
                onDismiss = { showCreateDialog = false },
                onSave = { onAddHabit(it); showCreateDialog = false }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarAndAgendaView(
    events: List<EventRecord>,
    onToggleEvent: (EventRecord) -> Unit,
    onCreateTaskFromEvent: (EventRecord) -> Unit,
    onDeleteEvent: (String) -> Unit
) {
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var viewFilter by remember { mutableStateOf("MENSAL") }
    var query by remember { mutableStateOf("") }

    val timeFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
    val zone = ZoneId.systemDefault()
    val filteredEvents = remember(events, selectedDate, viewFilter, query, currentMonth) {
        val q = query.trim().lowercase()
        val nowMs = System.currentTimeMillis()
        events.filter { ev ->
            val evDate = Instant.ofEpochMilli(ev.startMillis).atZone(zone).toLocalDate()
            val matchesScope = when (viewFilter) {
                "DIÁRIO" -> evDate == selectedDate
                "SEMANAL" -> !evDate.isBefore(selectedDate.minusDays(3)) && !evDate.isAfter(selectedDate.plusDays(3))
                "MENSAL" -> YearMonth.from(evDate) == currentMonth
                "ANUAL" -> evDate.year == currentMonth.year
                "ATRASADOS" -> !ev.completed && ev.endMillis < nowMs
                "CONCLUÍDOS" -> ev.completed
                else -> true
            }
            val matchesSearch = q.isEmpty() || ev.title.lowercase().contains(q) || ev.location.lowercase().contains(q)
            matchesScope && matchesSearch
        }.sortedBy { it.startMillis }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("DIÁRIO", "SEMANAL", "MENSAL", "ANUAL", "ATRASADOS", "CONCLUÍDOS").forEach { mode ->
                    FilterChip(
                        selected = viewFilter == mode,
                        onClick = { viewFilter = mode },
                        label = { Text(mode) }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Filtrar eventos por título ou local") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            SpotlightBentoCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Mês anterior")
                        }
                        Text(
                            text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("pt", "BR")))
                                .replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Próximo mês")
                        }
                    }

                    val firstDay = currentMonth.atDay(1)
                    val offset = firstDay.dayOfWeek.value - 1
                    val daysInMonth = currentMonth.lengthOfMonth()
                    val eventDays = events.mapNotNull {
                        val d = Instant.ofEpochMilli(it.startMillis).atZone(zone).toLocalDate()
                        if (YearMonth.from(d) == currentMonth) d.dayOfMonth else null
                    }.toSet()

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        listOf("S", "T", "Q", "Q", "S", "S", "D").forEach {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    val totalCells = ((offset + daysInMonth + 6) / 7) * 7
                    for (row in 0 until (totalCells / 7)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            for (col in 0 until 7) {
                                val cellIdx = row * 7 + col
                                val dayNum = cellIdx - offset + 1
                                if (dayNum in 1..daysInMonth) {
                                    val date = currentMonth.atDay(dayNum)
                                    val isSelected = date == selectedDate
                                    val hasEvent = eventDays.contains(dayNum)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else Color.Transparent
                                            )
                                            .clickable { selectedDate = date }
                                            .padding(top = 6.dp)
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (hasEvent) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                        else StudioTheme.colors.brass
                                                    )
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.size(38.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (filteredEvents.isEmpty()) {
            item {
                Text(
                    "Nenhum compromisso neste filtro. Use o botão + para cadastrar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(filteredEvents, key = { it.id }) { ev ->
                SpotlightBentoCard(cornerRadius = 16.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                IconButton(onClick = { onToggleEvent(ev) }) {
                                    Icon(
                                        imageVector = if (ev.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "Concluir evento",
                                        tint = if (ev.completed) StudioTheme.colors.sage else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column {
                                    Text(ev.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${timeFmt.format(Date(ev.startMillis))} • ${ev.category} • ${ptLabel(ev.recurrence)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteEvent(ev.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Excluir evento")
                            }
                        }
                        if (ev.location.isNotBlank() || ev.description.isNotBlank()) {
                            Text(
                                listOf(ev.location, ev.description).filter { it.isNotBlank() }.joinToString(" — "),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        AssistChip(
                            onClick = { onCreateTaskFromEvent(ev) },
                            label = { Text("Criar tarefa vinculada") },
                            leadingIcon = { Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TasksView(
    tasks: List<TaskRecord>,
    onToggleTask: (TaskRecord) -> Unit,
    onAddComment: (TaskRecord, String) -> Unit,
    onShareTask: (TaskRecord) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    var filterMode by remember { mutableStateOf("TODAS") }
    var commentTarget by remember { mutableStateOf<TaskRecord?>(null) }

    val filtered = remember(tasks, filterMode) {
        when (filterMode) {
            "PENDENTES" -> tasks.filter { !it.completed }
            "CONCLUÍDAS" -> tasks.filter { it.completed }
            "URGENTES" -> tasks.filter { !it.completed && (it.priority == "HIGH" || it.priority == "URGENT") }
            else -> tasks
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("TODAS", "PENDENTES", "URGENTES", "CONCLUÍDAS").forEach { m ->
                    FilterChip(selected = filterMode == m, onClick = { filterMode = m }, label = { Text(m) })
                }
            }
        }
        items(filtered, key = { it.id }) { task ->
            SpotlightBentoCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = { onToggleTask(task) }) {
                            Icon(
                                imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Alternar ${task.title}",
                                tint = if (task.completed) StudioTheme.colors.sage else MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${ptLabel(task.priority)} • ${task.category} • ${ptLabel(task.recurrence)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onShareTask(task) }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Compartilhar no espaço")
                        }
                        IconButton(onClick = { onDeleteTask(task.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Excluir tarefa")
                        }
                    }
                    if (task.description.isNotBlank()) {
                        Text(task.description, style = MaterialTheme.typography.bodySmall)
                    }
                    if (task.subtasks.isNotEmpty()) {
                        Text("Subtarefas: ${task.subtasks.joinToString(" • ")}", style = MaterialTheme.typography.labelSmall)
                    }
                    if (task.comments.isNotEmpty()) {
                        Text("Comentários: ${task.comments.last()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    AssistChip(
                        onClick = { commentTarget = task },
                        label = { Text("Comentar (${task.comments.size})") }
                    )
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (commentTarget != null) {
        var commentText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { commentTarget = null },
            title = { Text("Comentário em ${commentTarget?.title}") },
            text = {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    label = { Text("Escreva um comentário") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val t = commentTarget
                    if (t != null && commentText.isNotBlank()) onAddComment(t, commentText)
                    commentTarget = null
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { commentTarget = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProjectsKanbanView(
    projects: List<ProjectRecord>,
    onUpdateStatus: (ProjectRecord, String, Double) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    val columns = listOf("BACKLOG" to "Planejamento", "IN_PROGRESS" to "Em andamento", "REVIEW" to "Revisão", "DONE" to "Concluído")
    var selectedCol by remember { mutableStateOf("ALL") }
    val visible = if (selectedCol == "ALL") projects else projects.filter { it.status == selectedCol }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedCol == "ALL", onClick = { selectedCol = "ALL" }, label = { Text("Todos (${projects.size})") })
                columns.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedCol == key,
                        onClick = { selectedCol = key },
                        label = { Text("$label (${projects.count { it.status == key }})") }
                    )
                }
            }
        }
        items(visible, key = { it.id }) { proj ->
            SpotlightBentoCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(proj.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(proj.objective, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteProject(proj.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Excluir projeto")
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (proj.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Progresso: ${proj.progressPercent.toInt()}% • Etapa: ${ptLabel(proj.status)}", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        columns.forEach { (statusKey, statusLabel) ->
                            val targetPct = when (statusKey) {
                                "BACKLOG" -> 10.0
                                "IN_PROGRESS" -> 50.0
                                "REVIEW" -> 85.0
                                else -> 100.0
                            }
                            FilterChip(
                                selected = proj.status == statusKey,
                                onClick = { onUpdateStatus(proj, statusKey, targetPct) },
                                label = { Text(statusLabel) }
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun HabitsAndPlanningView(
    habits: List<HabitRecord>,
    onToggleHabit: (HabitRecord) -> Unit,
    onDeleteHabit: (String) -> Unit
) {
    val today = remember { LocalDate.now().toString() }
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SpotlightBentoCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioEyebrow("Consistência Diária")
                    val doneToday = habits.count { it.completedDates.contains(today) }
                    Text(
                        "$doneToday de ${habits.size} hábitos concluídos hoje",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        progress = { if (habits.isEmpty()) 0f else doneToday.toFloat() / habits.size },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        items(habits, key = { it.id }) { habit ->
            val checked = habit.completedDates.contains(today)
            SpotlightBentoCard(cornerRadius = 16.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onToggleHabit(habit) }) {
                        Icon(
                            imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Marcar hábito ${habit.title}",
                            tint = if (checked) StudioTheme.colors.sage else MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(habit.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${ptLabel(habit.frequency)} • ${habit.reminderTime} • Recorde: ${habit.bestStreak}d",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = StudioTheme.colors.brass, modifier = Modifier.size(18.dp))
                        Text("${habitStreak(habit.completedDates, habit.frequency, LocalDate.now())}d", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { onDeleteHabit(habit.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remover hábito")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateTaskDialog(
    projects: List<ProjectRecord>,
    onDismiss: () -> Unit,
    onSave: (TaskRecord) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Pessoal") }
    var priority by remember { mutableStateOf("MEDIUM") }
    var recurrence by remember { mutableStateOf("NONE") }
    var subtasksRaw by remember { mutableStateOf("") }
    var selectedProjectId by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova Tarefa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoria") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subtasksRaw, onValueChange = { subtasksRaw = it }, label = { Text("Subtarefas (separe por vírgula)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("LOW", "MEDIUM", "HIGH", "URGENT").forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(ptLabel(p)) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("NONE", "DAILY", "WEEKLY", "MONTHLY").forEach { r ->
                        FilterChip(selected = recurrence == r, onClick = { recurrence = r }, label = { Text(ptLabel(r)) })
                    }
                }
                if (projects.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        projects.take(3).forEach { pr ->
                            FilterChip(
                                selected = selectedProjectId == pr.id,
                                onClick = { selectedProjectId = if (selectedProjectId == pr.id) "" else pr.id },
                                label = { Text(pr.title) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(
                        TaskRecord(
                            title = title,
                            description = desc,
                            priority = priority,
                            category = category,
                            recurrence = recurrence,
                            projectId = selectedProjectId,
                            subtasks = subtasksRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        )
                    )
                }
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateEventDialog(
    onDismiss: () -> Unit,
    onSave: (EventRecord) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Compromisso") }
    var desc by remember { mutableStateOf("") }
    val context = LocalContext.current
    var startAt by remember {
        mutableStateOf(LocalDateTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0))
    }
    var recurrence by remember { mutableStateOf("NONE") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo Compromisso") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Local") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoria") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Observações") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                startAt = startAt.with(LocalDate.of(year, month + 1, day))
                            },
                            startAt.year, startAt.monthValue - 1, startAt.dayOfMonth
                        ).show()
                    }) { Text(startAt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))) }
                    OutlinedButton(onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, minute -> startAt = startAt.withHour(hour).withMinute(minute) },
                            startAt.hour, startAt.minute, true
                        ).show()
                    }) { Text(startAt.format(DateTimeFormatter.ofPattern("HH:mm"))) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("NONE", "WEEKLY", "MONTHLY", "YEARLY").forEach { r ->
                        FilterChip(selected = recurrence == r, onClick = { recurrence = r }, label = { Text(ptLabel(r)) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    val start = startAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    onSave(
                        EventRecord(
                            title = title,
                            location = location,
                            category = category,
                            description = desc,
                            startMillis = start,
                            endMillis = start + 3_600_000L,
                            recurrence = recurrence
                        )
                    )
                }
            }) { Text("Agendar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun CreateProjectDialog(
    onDismiss: () -> Unit,
    onSave: (ProjectRecord) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var objective by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(15) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo Projeto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nome do projeto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = objective, onValueChange = { objective = it }, label = { Text("Objetivo principal") }, modifier = Modifier.fillMaxWidth())
                Text("Progresso inicial: $progress%")
                Slider(value = progress.toFloat(), onValueChange = { progress = it.toInt() }, valueRange = 0f..100f)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(ProjectRecord(title = title, objective = objective, status = "BACKLOG", progressPercent = progress.toDouble()))
                }
            }) { Text("Criar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateHabitDialog(
    onDismiss: () -> Unit,
    onSave: (HabitRecord) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf("DAILY") }
    var time by remember { mutableStateOf("08:00") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo Hábito") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nome do hábito") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Horário (HH:MM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DAILY", "WEEKDAYS", "WEEKLY").forEach { f ->
                        FilterChip(selected = frequency == f, onClick = { frequency = f }, label = { Text(ptLabel(f)) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(HabitRecord(title = title, frequency = frequency, reminderTime = time))
                }
            }) { Text("Criar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
