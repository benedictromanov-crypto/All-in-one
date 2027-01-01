package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CentralRepository
import com.example.data.ContactRecord
import com.example.data.DocumentRecord
import com.example.data.EventRecord
import com.example.data.FinanceRecord
import com.example.data.HabitRecord
import com.example.data.HomeItemRecord
import com.example.data.LifeItemRecord
import com.example.data.NoteRecord
import com.example.data.PreferencesRepository
import com.example.data.ProjectRecord
import com.example.data.SharedItem
import com.example.data.SharedSpace
import com.example.data.SpaceMessage
import com.example.data.TaskRecord
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.domain.UnitCategory
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class SearchHit(
    val title: String,
    val subtitle: String,
    val moduleLabel: String,
    val destinationRoute: String,
    val subTabHint: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
class CentralViewModel(
    val currentUid: String,
    private val repo: CentralRepository,
    private val prefsRepo: PreferencesRepository
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UserPreferences()
    )

    private fun <T> Flow<List<T>>.asUiState(errLabel: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                emit(UiState.Error(root.localizedMessage ?: errLabel))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val tasksState = repo.observeTasks().asUiState("Falha ao carregar tarefas")
    val projectsState = repo.observeProjects().asUiState("Falha ao carregar projetos")
    val eventsState = repo.observeEvents().asUiState("Falha ao carregar eventos")
    val habitsState = repo.observeHabits().asUiState("Falha ao carregar hábitos")
    val transactionsState = repo.observeTransactions().asUiState("Falha ao carregar finanças")
    val notesState = repo.observeNotes().asUiState("Falha ao carregar notas")
    val documentsState = repo.observeDocuments().asUiState("Falha ao carregar documentos")
    val contactsState = repo.observeContacts().asUiState("Falha ao carregar contatos")
    val homeItemsState = repo.observeHomeItems().asUiState("Falha ao carregar itens da casa")
    val lifeItemsState = repo.observeLifeItems().asUiState("Falha ao carregar registros")
    val spacesState = repo.observeUserSpaces().asUiState("Falha ao carregar espaços")

    val activeSpace: StateFlow<SharedSpace?> = combine(spacesState, preferences) { spacesUi, prefs ->
        val list = (spacesUi as? UiState.Success)?.data ?: emptyList()
        list.firstOrNull { it.id == prefs.activeSpaceId } ?: list.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null
    )

    val sharedItemsState: StateFlow<UiState<List<SharedItem>>> = activeSpace
        .flatMapLatest { space ->
            if (space == null) flowOf(UiState.Success(emptyList()))
            else repo.observeSharedItems(space.id)
                .map<List<SharedItem>, UiState<List<SharedItem>>> { UiState.Success(it) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Erro no espaço"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val messagesState: StateFlow<UiState<List<SpaceMessage>>> = activeSpace
        .flatMapLatest { space ->
            if (space == null) flowOf(UiState.Success(emptyList()))
            else repo.observeSpaceMessages(space.id)
                .map<List<SpaceMessage>, UiState<List<SpaceMessage>>> { UiState.Success(it) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Erro no chat"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repo.ensureUserProfile()
        }
    }

    private fun emitToast(msg: String) {
        _toastEvents.tryEmit(msg)
    }

    private fun launchMutation(successMsg: String? = null, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            val res = block()
            if (res.isSuccess) {
                if (!successMsg.isNullOrBlank()) emitToast(successMsg)
            } else {
                val err = res.exceptionOrNull()?.localizedMessage ?: "Operação falhou"
                emitToast(err)
            }
        }
    }

    // --- Preferences ---
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { prefsRepo.setAccentPreset(preset) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    fun setDefaultCategory(cat: UnitCategory) = viewModelScope.launch { prefsRepo.setDefaultCategory(cat) }
    fun setUiScale(scale: Float) = viewModelScope.launch { prefsRepo.setUiScale(scale) }
    fun toggleFavoriteTool(id: String) = viewModelScope.launch { prefsRepo.toggleFavoriteTool(id) }
    fun toggleDashboardWidget(id: String) = viewModelScope.launch { prefsRepo.toggleDashboardWidget(id) }

    // --- Tasks & Projects ---
    fun addTask(task: TaskRecord) = launchMutation("Tarefa salva") { repo.addTask(task) }
    fun toggleTask(task: TaskRecord) = launchMutation {
        val next = !task.completed
        val hist = (task.history + "${if (next) "Concluída" else "Reaberta"} em ${LocalDate.now()}").takeLast(40)
        repo.updateTask(task.id, mapOf("completed" to next, "history" to hist))
    }
    fun updateTaskSubtasks(task: TaskRecord, subtasks: List<String>) = launchMutation {
        repo.updateTask(task.id, mapOf("subtasks" to subtasks.take(50)))
    }
    fun addTaskComment(task: TaskRecord, comment: String) = launchMutation {
        val list = (task.comments + comment.trim()).takeLast(100)
        repo.updateTask(task.id, mapOf("comments" to list))
    }
    fun deleteTask(id: String) = launchMutation("Tarefa excluída") { repo.deleteTask(id) }

    fun addProject(project: ProjectRecord) = launchMutation("Projeto criado") { repo.addProject(project) }
    fun updateProjectStatus(project: ProjectRecord, newStatus: String, progress: Double) = launchMutation {
        val hist = (project.history + "Movido para $newStatus (${progress.toInt()}%)").takeLast(40)
        repo.updateProject(project.id, mapOf("status" to newStatus, "progressPercent" to progress, "history" to hist))
    }
    fun deleteProject(id: String) = launchMutation("Projeto removido") { repo.deleteProject(id) }

    // --- Events & Habits ---
    fun addEvent(event: EventRecord) = launchMutation("Compromisso salvo") { repo.addEvent(event) }
    fun toggleEventComplete(event: EventRecord) = launchMutation {
        repo.updateEvent(event.id, mapOf("completed" to !event.completed))
    }
    fun createTaskFromEvent(event: EventRecord) = launchMutation("Tarefa criada a partir do evento") {
        repo.addTask(
            TaskRecord(
                title = "Preparar: ${event.title}",
                description = event.description.ifBlank { "Vinculado ao compromisso em ${event.location}" },
                priority = "HIGH",
                category = event.category,
                dueAtMillis = event.startMillis
            )
        )
    }
    fun deleteEvent(id: String) = launchMutation("Evento excluído") { repo.deleteEvent(id) }

    fun addHabit(habit: HabitRecord) = launchMutation("Hábito adicionado") { repo.addHabit(habit) }
    fun toggleHabitToday(habit: HabitRecord) = launchMutation {
        val today = LocalDate.now().toString()
        val dates = habit.completedDates.toMutableList()
        val newStreak: Long
        if (dates.contains(today)) {
            dates.remove(today)
            newStreak = (habit.streak - 1L).coerceAtLeast(0L)
        } else {
            dates.add(today)
            newStreak = habit.streak + 1L
        }
        val best = maxOf(habit.bestStreak, newStreak)
        repo.updateHabit(
            habit.id,
            mapOf("completedDates" to dates.takeLast(400), "streak" to newStreak, "bestStreak" to best)
        )
    }
    fun deleteHabit(id: String) = launchMutation("Hábito removido") { repo.deleteHabit(id) }

    // --- Finance ---
    fun addTransaction(tx: FinanceRecord) = launchMutation("Registro financeiro salvo") { repo.addTransaction(tx) }
    fun toggleBillPaid(tx: FinanceRecord) = launchMutation {
        repo.updateTransaction(tx.id, mapOf("paid" to !tx.paid))
    }
    fun addGoalDeposit(goal: FinanceRecord, deposit: Double) = launchMutation("Depósito registrado") {
        val updated = (goal.amount + deposit).coerceAtLeast(0.0)
        repo.updateTransaction(goal.id, mapOf("amount" to updated, "paid" to (updated >= goal.targetAmount)))
    }
    fun logSubscriptionExpense(sub: FinanceRecord) = launchMutation("Cobrança lançada como despesa") {
        repo.addTransaction(
            FinanceRecord(
                kind = "EXPENSE",
                title = sub.title,
                description = "Assinatura (${sub.recurrence})",
                category = sub.category,
                amount = sub.amount,
                dateMillis = System.currentTimeMillis(),
                paymentMethod = sub.paymentMethod,
                paid = true
            )
        )
    }
    fun deleteTransaction(id: String) = launchMutation("Registro removido") { repo.deleteTransaction(id) }

    // --- Notes ---
    fun addNote(note: NoteRecord) = launchMutation("Nota salva") { repo.addNote(note) }
    fun updateNote(noteId: String, title: String, content: String, folder: String, pinned: Boolean, favorite: Boolean, archived: Boolean) =
        launchMutation("Nota atualizada") {
            repo.updateNote(
                noteId,
                mapOf(
                    "title" to title.trim().take(200),
                    "content" to content.take(40000),
                    "folder" to folder.take(80),
                    "pinned" to pinned,
                    "favorite" to favorite,
                    "archived" to archived
                )
            )
        }
    fun deleteNote(id: String) = launchMutation("Nota excluída") { repo.deleteNote(id) }

    // --- Documents & Contacts ---
    fun addDocument(doc: DocumentRecord) = launchMutation("Documento salvo") { repo.addDocument(doc) }
    fun toggleDocumentImportant(doc: DocumentRecord) = launchMutation {
        repo.updateDocument(doc.id, mapOf("important" to !doc.important))
    }
    fun deleteDocument(id: String) = launchMutation("Documento excluído") { repo.deleteDocument(id) }

    fun addContact(contact: ContactRecord) = launchMutation("Contato salvo") { repo.addContact(contact) }
    fun deleteContact(id: String) = launchMutation("Contato excluído") { repo.deleteContact(id) }

    // --- Home & Residence ---
    fun addHomeItem(item: HomeItemRecord) = launchMutation("Item da casa salvo") { repo.addHomeItem(item) }
    fun toggleHomeItemComplete(item: HomeItemRecord) = launchMutation {
        repo.updateHomeItem(item.id, mapOf("completed" to !item.completed))
    }
    fun adjustPantryQuantity(item: HomeItemRecord, delta: Double) = launchMutation {
        repo.updateHomeItem(item.id, mapOf("quantity" to (item.quantity + delta).coerceAtLeast(0.0)))
    }
    fun addPantryToShoppingList(item: HomeItemRecord) = launchMutation("Adicionado à lista de compras") {
        val noteRes = repo.addNote(
            NoteRecord(
                title = "Compra: ${item.title}",
                content = "- [ ] Comprar ${item.title} (${item.location.ifBlank { "Despensa" }})",
                folder = "Compras",
                noteType = "SHOPPING"
            )
        )
        val space = activeSpace.value
        if (space != null) {
            repo.addSharedItem(
                space,
                SharedItem(
                    kind = "SHOPPING",
                    title = item.title,
                    category = item.category,
                    description = "Estoque baixo na despensa"
                )
            )
        }
        noteRes
    }
    fun deleteHomeItem(id: String) = launchMutation("Item removido") { repo.deleteHomeItem(id) }

    // --- Lifestyle (Entertainment, Studies, Health, Travel) ---
    fun addLifeItem(item: LifeItemRecord) = launchMutation("Registro salvo") { repo.addLifeItem(item) }
    fun updateLifeItemProgress(item: LifeItemRecord, progress: Double, status: String) = launchMutation {
        repo.updateLifeItem(item.id, mapOf("progress" to progress, "status" to status))
    }
    fun deleteLifeItem(id: String) = launchMutation("Registro removido") { repo.deleteLifeItem(id) }

    // --- Shared 2-User Space ---
    fun createSpace(name: String) {
        viewModelScope.launch {
            val res = repo.createSpace(name)
            res.onSuccess { space ->
                prefsRepo.setActiveSpaceId(space.id)
                emitToast("Espaço criado! Código: ${space.inviteCode}")
            }.onFailure {
                emitToast(it.localizedMessage ?: "Erro ao criar espaço")
            }
        }
    }

    fun joinSpace(code: String) {
        viewModelScope.launch {
            val res = repo.joinSpaceByCode(code)
            res.onSuccess { space ->
                prefsRepo.setActiveSpaceId(space.id)
                emitToast("Conectado a ${space.name}")
            }.onFailure {
                emitToast(it.localizedMessage ?: "Código inválido")
            }
        }
    }

    fun selectActiveSpace(spaceId: String) = viewModelScope.launch {
        prefsRepo.setActiveSpaceId(spaceId)
    }

    fun shareTaskToSpace(task: TaskRecord) {
        val space = activeSpace.value
        if (space == null) {
            emitToast("Crie ou entre em um Espaço Compartilhado primeiro.")
            return
        }
        launchMutation("Tarefa compartilhada em ${space.name}") {
            repo.addSharedItem(
                space,
                SharedItem(
                    kind = "TASK",
                    title = task.title,
                    description = task.description,
                    category = task.category,
                    dueAtMillis = task.dueAtMillis
                )
            )
        }
    }

    fun addSharedItem(item: SharedItem) {
        val space = activeSpace.value ?: run {
            emitToast("Nenhum espaço ativo")
            return
        }
        launchMutation("Item compartilhado") { repo.addSharedItem(space, item) }
    }

    fun toggleSharedItemCompleted(item: SharedItem) {
        val space = activeSpace.value ?: return
        launchMutation { repo.updateSharedItem(space.id, item.id, mapOf("completed" to !item.completed)) }
    }

    fun settleSharedExpense(item: SharedItem) {
        val space = activeSpace.value ?: return
        launchMutation("Acerto atualizado") { repo.updateSharedItem(space.id, item.id, mapOf("settled" to !item.settled)) }
    }

    fun deleteSharedItem(itemId: String) {
        val space = activeSpace.value ?: return
        launchMutation("Item removido") { repo.deleteSharedItem(space.id, itemId) }
    }

    fun sendMessage(text: String) {
        val space = activeSpace.value ?: run {
            emitToast("Entre em um espaço para enviar mensagens")
            return
        }
        launchMutation { repo.sendSpaceMessage(space, text) }
    }

    fun reactMessage(messageId: String, reaction: String) {
        val space = activeSpace.value ?: return
        launchMutation { repo.reactToMessage(space.id, messageId, reaction) }
    }

    // --- Universal Search ---
    fun searchAll(query: String): List<SearchHit> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val hits = mutableListOf<SearchHit>()

        val toolCatalog = listOf(
            Triple("Calculadoras", "Matemática, financeira, tempo, medidas, energia", "tools" to "CALC"),
            Triple("Conversor de Medidas", "10 categorias de unidades", "tools" to "CONVERTER"),
            Triple("Cronômetro & Temporizador", "Foco, voltas, relógio mundial", "tools" to "TIMER"),
            Triple("Cofre de Senhas", "AES-256 Keystore + Gerador", "tools" to "VAULT"),
            Triple("Utilitários & QR Code", "Texto, Base64, JSON, QR, Régua, Cores", "tools" to "UTILITIES"),
            Triple("Arquivos & PDF", "Leitor e gerador de PDF/CSV", "tools" to "FILES"),
            Triple("Assistente IA Central", "Resumo, tradução, tarefas com Gemini", "tools" to "AI"),
            Triple("Anotações & Conhecimento", "Notas, pastas, diário, listas", "central" to "NOTES"),
            Triple("Espaço Compartilhado", "Chat privado, tarefas e divisão 2 usuários", "central" to "SHARED"),
            Triple("Documentos & Contatos", "Validades, anexos, agenda", "central" to "ADMIN"),
            Triple("Casa & Residência", "Inventário, despensa, limpeza, receitas", "central" to "HOME"),
            Triple("Entretenimento", "Filmes, séries, anime, jogos, livros", "central" to "MEDIA"),
            Triple("Estudos & Flashcards", "Matérias, revisões espaçadas, quiz", "central" to "STUDY"),
            Triple("Saúde & Rotina", "Água, sono, humor, treinos, remédios", "central" to "HEALTH"),
            Triple("Viagens & Transporte", "Roteiros, malas, combustível, veículos", "central" to "TRAVEL")
        )
        toolCatalog.filter {
            it.first.lowercase().contains(q) || it.second.lowercase().contains(q)
        }.forEach {
            hits += SearchHit(it.first, it.second, "Módulo", it.third.first, it.third.second)
        }

        (tasksState.value as? UiState.Success)?.data?.filter {
            it.title.lowercase().contains(q) || it.category.lowercase().contains(q)
        }?.take(5)?.forEach {
            hits += SearchHit(it.title, "Tarefa • ${it.category}", "Organização", "org", "TASKS")
        }

        (eventsState.value as? UiState.Success)?.data?.filter {
            it.title.lowercase().contains(q) || it.location.lowercase().contains(q)
        }?.take(5)?.forEach {
            hits += SearchHit(it.title, "Evento • ${it.location.ifBlank { it.category }}", "Calendário", "org", "CALENDAR")
        }

        (notesState.value as? UiState.Success)?.data?.filter {
            it.title.lowercase().contains(q) || it.content.lowercase().contains(q)
        }?.take(5)?.forEach {
            hits += SearchHit(it.title, "Nota • ${it.folder}", "Anotações", "central", "NOTES")
        }

        (transactionsState.value as? UiState.Success)?.data?.filter {
            it.title.lowercase().contains(q) || it.category.lowercase().contains(q)
        }?.take(5)?.forEach {
            hits += SearchHit(it.title, "R$ ${"%.2f".format(it.amount)} • ${it.category}", "Finanças", "finance", "")
        }

        (documentsState.value as? UiState.Success)?.data?.filter {
            it.title.lowercase().contains(q) || it.category.lowercase().contains(q)
        }?.take(3)?.forEach {
            hits += SearchHit(it.title, "Documento • ${it.category}", "Admin", "central", "ADMIN")
        }

        (contactsState.value as? UiState.Success)?.data?.filter {
            it.name.lowercase().contains(q) || it.phone.contains(q)
        }?.take(3)?.forEach {
            hits += SearchHit(it.name, "Contato • ${it.phone}", "Admin", "central", "ADMIN")
        }

        return hits.take(25)
    }
}
