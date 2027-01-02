package com.example.ui

import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiAssistantRepository
import com.example.data.AiMode
import com.example.data.GeneratedTaskDraft
import com.example.data.TaskRecord
import com.example.domain.ExpressionEvaluator
import com.example.domain.PasswordOptions
import com.example.domain.PasswordStrength
import com.example.domain.SecureGenerators
import com.example.domain.UnitCategory
import com.example.domain.UnitConverterEngine
import com.example.domain.UnitDef
import com.example.security.VaultCrypto
import com.example.security.VaultEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class CalcTapeEntry(
    val id: String,
    val expression: String,
    val result: String
)

data class CalcUiState(
    val expression: String = "",
    val previewResult: String = "",
    val scientificMode: Boolean = false,
    val errorCount: Int = 0,
    val justEvaluated: Boolean = false,
    val hasError: Boolean = false,
    val tape: List<CalcTapeEntry> = emptyList()
)

data class ConverterUiState(
    val category: UnitCategory = UnitCategory.LENGTH,
    val inputText: String = "1",
    val fromUnit: UnitDef = UnitCategory.LENGTH.units.first(),
    val toUnit: UnitDef = UnitCategory.LENGTH.units[1],
    val decimals: Int = 3,
    val convertedValue: String = "0.001",
    val allEquivalents: List<Pair<UnitDef, String>> = emptyList()
)

enum class TimerMode { COUNTDOWN, STOPWATCH }

data class LapEntry(
    val index: Int,
    val splitMillis: Long,
    val totalMillis: Long
)

data class TimerUiState(
    val mode: TimerMode = TimerMode.COUNTDOWN,
    val totalDurationMillis: Long = 5 * 60_000L,
    val remainingMillis: Long = 5 * 60_000L,
    val isTimerRunning: Boolean = false,
    val isTimerFinished: Boolean = false,
    val elapsedStopwatchMillis: Long = 0L,
    val isStopwatchRunning: Boolean = false,
    val laps: List<LapEntry> = emptyList()
) {
    val progress: Float
        get() = if (totalDurationMillis <= 0L) 0f
        else (remainingMillis.toFloat() / totalDurationMillis.toFloat()).coerceIn(0f, 1f)
}

data class VaultUiState(
    val hasPin: Boolean = false,
    val unlocked: Boolean = false,
    val entries: List<VaultEntry> = emptyList(),
    val generatedPassword: String = SecureGenerators.generatePassword(PasswordOptions()),
    val passwordOptions: PasswordOptions = PasswordOptions(),
    val passwordStrength: PasswordStrength = SecureGenerators.evaluateStrength(PasswordOptions()),
    val statusMessage: String? = null
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String, val drafts: List<GeneratedTaskDraft> = emptyList()) : AiUiState
    data class Error(val message: String) : AiUiState
}

class ToolsAndAiViewModel(
    private val uid: String,
    private val vaultCrypto: VaultCrypto,
    private val aiRepo: AiAssistantRepository = AiAssistantRepository()
) : ViewModel() {

    private val _calcState = MutableStateFlow(CalcUiState())
    val calcState: StateFlow<CalcUiState> = _calcState.asStateFlow()

    private val _converterState = MutableStateFlow(computeConversion(ConverterUiState()))
    val converterState: StateFlow<ConverterUiState> = _converterState.asStateFlow()

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private val _vaultState = MutableStateFlow(
        VaultUiState(hasPin = vaultCrypto.hasMasterPin(uid))
    )
    val vaultState: StateFlow<VaultUiState> = _vaultState.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _aiMode = MutableStateFlow(AiMode.ASSISTANT)
    val aiMode: StateFlow<AiMode> = _aiMode.asStateFlow()

    private var countdownJob: Job? = null
    private var stopwatchJob: Job? = null
    private var autoLockJob: Job? = null
    private var aiJob: Job? = null

    fun toggleScientificMode() {
        _calcState.update { it.copy(scientificMode = !it.scientificMode) }
    }

    private fun previewOf(expression: String): String =
        (ExpressionEvaluator.evaluate(expression) as? ExpressionEvaluator.EvalResult.Success)?.formatted ?: ""

    fun appendCalcToken(token: String) {
        _calcState.update { current ->
            // Depois do "=", um número ou função começa outra conta; um operador continua
            val continues = token in setOf("+", "−", "-", "×", "÷", "^", "%")
            val base = if (current.justEvaluated && !continues) "" else current.expression
            val nextExpr = base + token
            current.copy(expression = nextExpr, previewResult = previewOf(nextExpr), hasError = false, justEvaluated = false)
        }
    }

    fun appendParenthesis() {
        _calcState.update { current ->
            val expr = if (current.justEvaluated) "" else current.expression
            val openCount = expr.count { it == '(' }
            val closeCount = expr.count { it == ')' }
            val last = expr.lastOrNull()
            val token = if (openCount > closeCount && last != null && (last.isDigit() || last == ')' || last == '%')) ")" else "("
            val nextExpr = expr + token
            val preview = (ExpressionEvaluator.evaluate(nextExpr) as? ExpressionEvaluator.EvalResult.Success)?.formatted ?: ""
            current.copy(expression = nextExpr, previewResult = preview, hasError = false, justEvaluated = false)
        }
    }

    fun backspaceCalc() {
        _calcState.update { current ->
            if (current.expression.isEmpty()) return@update current
            val nextExpr = current.expression.dropLast(1)
            val preview = (ExpressionEvaluator.evaluate(nextExpr) as? ExpressionEvaluator.EvalResult.Success)?.formatted ?: ""
            current.copy(expression = nextExpr, previewResult = preview, hasError = false, justEvaluated = false)
        }
    }

    fun clearCalc() {
        _calcState.update { it.copy(expression = "", previewResult = "", hasError = false, justEvaluated = false) }
    }

    fun evaluateCalc() {
        val current = _calcState.value
        if (current.expression.isBlank()) return
        when (val res = ExpressionEvaluator.evaluate(current.expression)) {
            is ExpressionEvaluator.EvalResult.Success -> {
                val entry = CalcTapeEntry(UUID.randomUUID().toString(), current.expression, res.formatted)
                _calcState.update {
                    it.copy(
                        expression = res.formatted.replace(" ", ""),
                        previewResult = res.formatted,
                        hasError = false,
                        justEvaluated = true,
                        tape = (listOf(entry) + it.tape).take(40)
                    )
                }
            }
            ExpressionEvaluator.EvalResult.Error -> {
                _calcState.update { it.copy(hasError = true, errorCount = it.errorCount + 1) }
            }
        }
    }

    fun reuseTapeEntry(entry: CalcTapeEntry) {
        _calcState.update {
            it.copy(
                expression = entry.result.replace(" ", ""),
                previewResult = entry.result,
                hasError = false
            )
        }
    }

    fun clearCalcTape() {
        _calcState.update { it.copy(tape = emptyList()) }
    }

    private var defaultCategoryApplied = false

    fun applyDefaultCategory(category: UnitCategory) {
        if (defaultCategoryApplied) return
        defaultCategoryApplied = true
        selectConverterCategory(category)
    }

    fun selectConverterCategory(category: UnitCategory) {
        _converterState.update {
            val units = category.units
            computeConversion(it.copy(category = category, fromUnit = units.first(), toUnit = units.getOrElse(1) { units.first() }))
        }
    }

    fun updateConverterInput(input: String) {
        _converterState.update { computeConversion(it.copy(inputText = input)) }
    }

    fun setFromUnit(unit: UnitDef) {
        _converterState.update { computeConversion(it.copy(fromUnit = unit)) }
    }

    fun setToUnit(unit: UnitDef) {
        _converterState.update { computeConversion(it.copy(toUnit = unit)) }
    }

    fun swapConverterUnits() {
        _converterState.update { computeConversion(it.copy(fromUnit = it.toUnit, toUnit = it.fromUnit)) }
    }

    fun setConverterDecimals(decimals: Int) {
        _converterState.update { computeConversion(it.copy(decimals = decimals.coerceIn(0, 6))) }
    }

    private fun computeConversion(s: ConverterUiState): ConverterUiState {
        val rawVal = s.inputText.replace(",", ".").toDoubleOrNull()
        if (rawVal == null) {
            return s.copy(convertedValue = "—", allEquivalents = s.category.units.map { it to "—" })
        }
        val out = UnitConverterEngine.convert(rawVal, s.category, s.fromUnit, s.toUnit)
        val eqs = s.category.units.map { u ->
            u to UnitConverterEngine.formatValue(UnitConverterEngine.convert(rawVal, s.category, s.fromUnit, u), s.decimals)
        }
        return s.copy(convertedValue = UnitConverterEngine.formatValue(out, s.decimals), allEquivalents = eqs)
    }

    fun setTimerMode(mode: TimerMode) = _timerState.update { it.copy(mode = mode) }

    fun setTimerPreset(durationMillis: Long) {
        countdownJob?.cancel()
        val safe = durationMillis.coerceIn(5_000L, 7_200_000L)
        _timerState.update {
            it.copy(totalDurationMillis = safe, remainingMillis = safe, isTimerRunning = false, isTimerFinished = false)
        }
    }

    fun toggleCountdown() {
        val cur = _timerState.value
        if (cur.isTimerRunning) {
            countdownJob?.cancel()
            _timerState.update { it.copy(isTimerRunning = false) }
        } else {
            val base = if (cur.remainingMillis <= 0L) cur.totalDurationMillis else cur.remainingMillis
            _timerState.update { it.copy(remainingMillis = base, isTimerRunning = true, isTimerFinished = false) }
            countdownJob?.cancel()
            countdownJob = viewModelScope.launch {
                var last = SystemClock.elapsedRealtime()
                while (true) {
                    delay(50L)
                    val now = SystemClock.elapsedRealtime()
                    val dt = now - last
                    last = now
                    val rem = (_timerState.value.remainingMillis - dt).coerceAtLeast(0L)
                    _timerState.update {
                        it.copy(
                            remainingMillis = rem,
                            isTimerRunning = rem > 0L,
                            isTimerFinished = rem == 0L
                        )
                    }
                    if (rem == 0L) break
                }
            }
        }
    }

    fun resetCountdown() {
        countdownJob?.cancel()
        _timerState.update {
            it.copy(remainingMillis = it.totalDurationMillis, isTimerRunning = false, isTimerFinished = false)
        }
    }

    fun toggleStopwatch() {
        val cur = _timerState.value
        if (cur.isStopwatchRunning) {
            stopwatchJob?.cancel()
            _timerState.update { it.copy(isStopwatchRunning = false) }
        } else {
            _timerState.update { it.copy(isStopwatchRunning = true) }
            stopwatchJob?.cancel()
            stopwatchJob = viewModelScope.launch {
                var last = SystemClock.elapsedRealtime()
                while (true) {
                    delay(35L)
                    val now = SystemClock.elapsedRealtime()
                    val dt = now - last
                    last = now
                    _timerState.update { it.copy(elapsedStopwatchMillis = it.elapsedStopwatchMillis + dt) }
                }
            }
        }
    }

    fun recordLap() {
        _timerState.update { cur ->
            val prevTotal = cur.laps.firstOrNull()?.totalMillis ?: 0L
            val split = (cur.elapsedStopwatchMillis - prevTotal).coerceAtLeast(0L)
            val entry = LapEntry(index = cur.laps.size + 1, splitMillis = split, totalMillis = cur.elapsedStopwatchMillis)
            cur.copy(laps = (listOf(entry) + cur.laps).take(50))
        }
    }

    fun resetStopwatch() {
        stopwatchJob?.cancel()
        _timerState.update { it.copy(elapsedStopwatchMillis = 0L, isStopwatchRunning = false, laps = emptyList()) }
    }

    fun setupMasterPin(pin: String) {
        if (pin.length < 4) {
            _vaultState.update { it.copy(statusMessage = "Use pelo menos 4 dígitos/caracteres.") }
            return
        }
        runCatching {
            vaultCrypto.setMasterPin(uid, pin)
            vaultCrypto.getEntries(uid)
        }.onSuccess { entries ->
            _vaultState.update {
                it.copy(hasPin = true, unlocked = true, entries = entries, statusMessage = "PIN mestre configurado.")
            }
            scheduleAutoLock()
        }.onFailure(::reportVaultError)
    }

    fun unlockWithPin(pin: String) {
        runCatching { vaultCrypto.verifyMasterPin(uid, pin) }
            .onSuccess { valid ->
                if (valid) openVault() else _vaultState.update { it.copy(statusMessage = "PIN incorreto.") }
            }
            .onFailure(::reportVaultError)
    }

    private fun openVault() {
        runCatching { vaultCrypto.getEntries(uid) }
            .onSuccess { entries ->
                _vaultState.update { it.copy(unlocked = true, entries = entries, statusMessage = null) }
                scheduleAutoLock()
            }
            .onFailure(::reportVaultError)
    }

    private fun reportVaultError(error: Throwable) {
        Log.e("ToolsAndAiVM", "Vault operation failed", error)
        _vaultState.update { it.copy(statusMessage = error.localizedMessage ?: "Falha no cofre.") }
    }

    fun unlockWithBiometricSuccess() = openVault()

    fun lockVault() {
        autoLockJob?.cancel()
        _vaultState.update { it.copy(unlocked = false, entries = emptyList()) }
    }

    fun saveVaultEntry(entry: VaultEntry) {
        // Nunca grava com o cofre bloqueado: a lista em memória estaria vazia e apagaria tudo
        if (!_vaultState.value.unlocked) {
            _vaultState.update { it.copy(statusMessage = "O cofre bloqueou. Desbloqueie e salve de novo.") }
            return
        }
        val current = _vaultState.value.entries.filterNot { it.id == entry.id }
        val updated = listOf(entry.copy(updatedAtMillis = System.currentTimeMillis())) + current
        runCatching { vaultCrypto.saveEntries(uid, updated) }
            .onSuccess {
                _vaultState.update { it.copy(entries = updated, statusMessage = "Credencial criptografada salva.") }
                scheduleAutoLock()
            }
            .onFailure(::reportVaultError)
    }

    fun deleteVaultEntry(entryId: String) {
        if (!_vaultState.value.unlocked) return
        val updated = _vaultState.value.entries.filterNot { it.id == entryId }
        runCatching { vaultCrypto.saveEntries(uid, updated) }
            .onSuccess { _vaultState.update { it.copy(entries = updated, statusMessage = "Credencial removida.") } }
            .onFailure(::reportVaultError)
    }

    fun updatePasswordOptions(options: PasswordOptions) {
        val pwd = SecureGenerators.generatePassword(options)
        val strength = SecureGenerators.evaluateStrength(options)
        _vaultState.update {
            it.copy(passwordOptions = options, generatedPassword = pwd, passwordStrength = strength)
        }
    }

    fun regeneratePassword() {
        val opts = _vaultState.value.passwordOptions
        _vaultState.update { it.copy(generatedPassword = SecureGenerators.generatePassword(opts)) }
    }

    fun exportEncryptedVaultBackup(passphrase: String): Result<String> = runCatching {
        vaultCrypto.exportEncryptedBackup(uid, passphrase)
    }

    fun importEncryptedVaultBackup(jsonBackup: String, passphrase: String): Result<Int> = runCatching {
        val count = vaultCrypto.importEncryptedBackup(uid, jsonBackup, passphrase)
        if (_vaultState.value.unlocked) {
            _vaultState.update { it.copy(entries = vaultCrypto.getEntries(uid), statusMessage = "$count itens importados.") }
        }
        count
    }

    private fun scheduleAutoLock() {
        autoLockJob?.cancel()
        autoLockJob = viewModelScope.launch {
            delay(180_000L)
            lockVault()
        }
    }

    fun setAiMode(mode: AiMode) {
        _aiMode.value = mode
    }

    fun runAiPrompt(prompt: String, bitmap: Bitmap? = null) {
        if (prompt.isBlank() && bitmap == null) return
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                var latest = ""
                aiRepo.streamPrompt(_aiMode.value, prompt.ifBlank { "Analise esta imagem em detalhes." }, bitmap)
                    .collect { partial ->
                        latest = partial
                        _aiState.value = AiUiState.Streaming(partial)
                    }
                _aiState.value = AiUiState.Success(latest)
            } catch (e: TimeoutCancellationException) {
                Log.e("ToolsAndAiVM", "AI request timed out", e)
                _aiState.value = AiUiState.Error("Tempo limite excedido. Tente novamente.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ToolsAndAiVM", "AI request failed", e)
                _aiState.value = AiUiState.Error(e.localizedMessage ?: "Falha ao consultar IA.")
            }
        }
    }

    fun generateTasksWithAi(sourceText: String, onInsertTasks: (List<TaskRecord>) -> Unit) {
        if (sourceText.isBlank()) return
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                val res = aiRepo.generateTasksFromText(sourceText)
                res.onSuccess { drafts ->
                    val tasks = drafts.map { d ->
                        TaskRecord(
                            title = d.title,
                            description = d.description,
                            priority = d.priority,
                            category = d.category
                        )
                    }
                    onInsertTasks(tasks)
                    _aiState.value = AiUiState.Success(
                        text = "${drafts.size} tarefa(s) extraída(s) e adicionada(s) ao módulo de Tarefas.",
                        drafts = drafts
                    )
                }.onFailure { err ->
                    _aiState.value = AiUiState.Error(err.localizedMessage ?: "Não foi possível gerar tarefas.")
                }
            } catch (e: TimeoutCancellationException) {
                _aiState.value = AiUiState.Error("Tempo limite excedido ao estruturar tarefas.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.value = AiUiState.Error(e.localizedMessage ?: "Erro na geração estruturada.")
            }
        }
    }
}
