package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.data.UserPreferences
import com.example.domain.ExpressionEvaluator
import com.example.domain.PasswordOptions
import com.example.domain.PasswordStrength
import com.example.domain.SecureGenerators
import com.example.domain.UnitCategory
import com.example.domain.UnitConverterEngine
import com.example.domain.UnitDef
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CalcTapeEntry(
    val id: Long,
    val expression: String,
    val result: String
)

data class CalcUiState(
    val expression: String = "",
    val previewResult: String = "0",
    val lastResult: String = "0",
    val errorCount: Int = 0,
    val hasError: Boolean = false,
    val tape: List<CalcTapeEntry> = emptyList()
)

data class ConverterUiState(
    val category: UnitCategory = UnitCategory.LENGTH,
    val fromUnit: UnitDef = UnitCategory.LENGTH.units[0],
    val toUnit: UnitDef = UnitCategory.LENGTH.units[4],
    val inputText: String = "1",
    val decimals: Int = 3
) {
    val numericInput: Double? get() = inputText.toDoubleOrNull()
    val convertedValue: String
        get() {
            val v = numericInput ?: return "—"
            val out = UnitConverterEngine.convert(v, category, fromUnit, toUnit)
            return UnitConverterEngine.formatValue(out, decimals)
        }
    val allEquivalents: List<Pair<UnitDef, String>>
        get() {
            val v = numericInput ?: return emptyList()
            return category.units.map { target ->
                val out = UnitConverterEngine.convert(v, category, fromUnit, target)
                target to UnitConverterEngine.formatValue(out, decimals)
            }
        }
}

enum class TimerMode {
    COUNTDOWN,
    STOPWATCH
}

data class LapRecord(
    val index: Int,
    val totalMillis: Long,
    val splitMillis: Long
)

data class TimerUiState(
    val mode: TimerMode = TimerMode.COUNTDOWN,
    val totalDurationMillis: Long = 25 * 60_000L,
    val remainingMillis: Long = 25 * 60_000L,
    val isTimerRunning: Boolean = false,
    val isTimerFinished: Boolean = false,
    val elapsedStopwatchMillis: Long = 0L,
    val isStopwatchRunning: Boolean = false,
    val laps: List<LapRecord> = emptyList()
) {
    val progress: Float
        get() = if (totalDurationMillis <= 0L) 0f
        else (remainingMillis.toFloat() / totalDurationMillis.toFloat()).coerceIn(0f, 1f)
}

enum class StudioTab {
    SCRATCHPAD,
    GENERATORS
}

data class ScratchUiState(
    val text: String = ""
) {
    val wordCount: Int
        get() = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    val charCount: Int get() = text.length
    val lineCount: Int
        get() = if (text.isEmpty()) 0 else text.lines().size
}

data class GeneratorUiState(
    val options: PasswordOptions = PasswordOptions(),
    val password: String = SecureGenerators.generatePassword(PasswordOptions()),
    val strength: PasswordStrength = SecureGenerators.evaluateStrength(PasswordOptions()),
    val passwordBump: Int = 0,
    val diceResult: String = "—",
    val diceLabel: String = "Tap to roll",
    val diceBump: Int = 0,
    val rangeMin: String = "1",
    val rangeMax: String = "100",
    val rangeResult: String = "—",
    val rangeBump: Int = 0,
    val rangeErrorCount: Int = 0
)

class AllInOneViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application.applicationContext)

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    private val _calcState = MutableStateFlow(CalcUiState())
    val calcState: StateFlow<CalcUiState> = _calcState.asStateFlow()

    private val _converterState = MutableStateFlow(ConverterUiState())
    val converterState: StateFlow<ConverterUiState> = _converterState.asStateFlow()

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private val _studioTab = MutableStateFlow(StudioTab.SCRATCHPAD)
    val studioTab: StateFlow<StudioTab> = _studioTab.asStateFlow()

    private val _scratchState = MutableStateFlow(ScratchUiState())
    val scratchState: StateFlow<ScratchUiState> = _scratchState.asStateFlow()

    private val _genState = MutableStateFlow(GeneratorUiState())
    val genState: StateFlow<GeneratorUiState> = _genState.asStateFlow()

    private var timerJob: Job? = null
    private var stopwatchJob: Job? = null
    private var timerEndElapsedRealtime = 0L
    private var stopwatchStartElapsedRealtime = 0L
    private var stopwatchAccumulatedMillis = 0L
    private var nextTapeId = 1L
    private var hasAppliedDefaultCategory = false

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                if (!hasAppliedDefaultCategory) {
                    hasAppliedDefaultCategory = true
                    selectConverterCategory(prefs.defaultCategory)
                }
            }
        }
    }

    // --- Preferences ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    }

    fun setDefaultCategory(category: UnitCategory) {
        viewModelScope.launch { prefsRepo.setDefaultCategory(category) }
        selectConverterCategory(category)
    }

    fun dismissImportNotice() {
        viewModelScope.launch { prefsRepo.dismissImportNotice() }
    }

    // --- Calculator ---
    fun appendCalcToken(token: String) {
        _calcState.update { state ->
            val next = if (token == "." && currentNumberHasDot(state.expression)) {
                state.expression
            } else if (isBinaryOperator(token) && state.expression.isEmpty()) {
                if (token == "−") token else ""
            } else if (isBinaryOperator(token) && state.expression.lastOrNull()?.let { isBinaryOperator(it.toString()) } == true) {
                state.expression.dropLast(1) + token
            } else {
                state.expression + token
            }
            val preview = computeLivePreview(next)
            state.copy(expression = next, previewResult = preview, hasError = false)
        }
    }

    fun appendParenthesis() {
        _calcState.update { state ->
            val opens = state.expression.count { it == '(' }
            val closes = state.expression.count { it == ')' }
            val last = state.expression.lastOrNull()
            val token = if (opens > closes && last != null && (last.isDigit() || last == ')' || last == '%')) {
                ")"
            } else {
                "("
            }
            val next = state.expression + token
            state.copy(expression = next, previewResult = computeLivePreview(next), hasError = false)
        }
    }

    fun backspaceCalc() {
        _calcState.update { state ->
            val next = state.expression.dropLast(1)
            state.copy(expression = next, previewResult = computeLivePreview(next), hasError = false)
        }
    }

    fun clearCalc() {
        _calcState.update { it.copy(expression = "", previewResult = "0", hasError = false) }
    }

    fun clearCalcTape() {
        _calcState.update { it.copy(tape = emptyList()) }
    }

    fun reuseTapeEntry(entry: CalcTapeEntry) {
        val raw = entry.result.replace(",", "")
        _calcState.update {
            it.copy(expression = raw, previewResult = entry.result, hasError = false)
        }
    }

    fun evaluateCalc() {
        val current = _calcState.value
        if (current.expression.isBlank()) return
        when (val result = ExpressionEvaluator.evaluate(current.expression)) {
            is ExpressionEvaluator.EvalResult.Success -> {
                val entry = CalcTapeEntry(
                    id = nextTapeId++,
                    expression = current.expression,
                    result = result.formatted
                )
                _calcState.update {
                    it.copy(
                        expression = result.formatted.replace(",", ""),
                        previewResult = result.formatted,
                        lastResult = result.formatted,
                        hasError = false,
                        tape = listOf(entry) + it.tape.take(19)
                    )
                }
            }
            is ExpressionEvaluator.EvalResult.Error -> {
                _calcState.update {
                    it.copy(hasError = true, errorCount = it.errorCount + 1)
                }
                vibrateLight(doublePulse = true)
            }
        }
    }

    private fun computeLivePreview(expr: String): String {
        if (expr.isBlank()) return "0"
        val trimmed = expr.trimEnd('+', '−', '×', '÷', '(')
        if (trimmed.isBlank()) return "0"
        return when (val r = ExpressionEvaluator.evaluate(trimmed)) {
            is ExpressionEvaluator.EvalResult.Success -> r.formatted
            is ExpressionEvaluator.EvalResult.Error -> _calcState.value.previewResult
        }
    }

    private fun isBinaryOperator(token: String): Boolean = token in setOf("+", "−", "×", "÷")

    private fun currentNumberHasDot(expr: String): Boolean {
        val lastOpIndex = expr.indexOfLast { !it.isDigit() && it != '.' }
        val tail = if (lastOpIndex == -1) expr else expr.substring(lastOpIndex + 1)
        return tail.contains('.')
    }

    // --- Converter ---
    fun selectConverterCategory(category: UnitCategory) {
        val first = category.units.first()
        val second = category.units.getOrElse(if (category.units.size > 4) 4 else 1) { first }
        _converterState.update {
            it.copy(category = category, fromUnit = first, toUnit = second)
        }
    }

    fun updateConverterInput(text: String) {
        val filtered = buildString {
            var hasDot = false
            for ((index, c) in text.withIndex()) {
                when {
                    c.isDigit() -> append(c)
                    c == '.' && !hasDot -> {
                        hasDot = true
                        append(c)
                    }
                    c == '-' && index == 0 && _converterState.value.category == UnitCategory.TEMPERATURE -> append(c)
                }
            }
        }.take(14)
        _converterState.update { it.copy(inputText = filtered) }
    }

    fun setFromUnit(unit: UnitDef) {
        _converterState.update { it.copy(fromUnit = unit) }
    }

    fun setToUnit(unit: UnitDef) {
        _converterState.update { it.copy(toUnit = unit) }
    }

    fun swapConverterUnits() {
        _converterState.update { it.copy(fromUnit = it.toUnit, toUnit = it.fromUnit) }
    }

    fun setConverterDecimals(decimals: Int) {
        _converterState.update { it.copy(decimals = decimals.coerceIn(0, 6)) }
    }

    // --- Timer & Stopwatch ---
    fun setTimerMode(mode: TimerMode) {
        _timerState.update { it.copy(mode = mode) }
    }

    fun setTimerPreset(durationMillis: Long) {
        timerJob?.cancel()
        _timerState.update {
            it.copy(
                totalDurationMillis = durationMillis.coerceAtLeast(1000L),
                remainingMillis = durationMillis.coerceAtLeast(1000L),
                isTimerRunning = false,
                isTimerFinished = false
            )
        }
    }

    fun toggleCountdown() {
        val current = _timerState.value
        if (current.isTimerRunning) {
            timerJob?.cancel()
            val remaining = (timerEndElapsedRealtime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            _timerState.update { it.copy(isTimerRunning = false, remainingMillis = remaining) }
        } else {
            val baseRemaining = if (current.remainingMillis <= 0L) current.totalDurationMillis else current.remainingMillis
            timerEndElapsedRealtime = SystemClock.elapsedRealtime() + baseRemaining
            _timerState.update {
                it.copy(
                    remainingMillis = baseRemaining,
                    isTimerRunning = true,
                    isTimerFinished = false
                )
            }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (true) {
                    val left = (timerEndElapsedRealtime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                    if (left == 0L) {
                        _timerState.update {
                            it.copy(remainingMillis = 0L, isTimerRunning = false, isTimerFinished = true)
                        }
                        vibrateLight(doublePulse = true)
                        break
                    }
                    _timerState.update { it.copy(remainingMillis = left) }
                    delay(50L)
                }
            }
        }
    }

    fun resetCountdown() {
        timerJob?.cancel()
        _timerState.update {
            it.copy(
                remainingMillis = it.totalDurationMillis,
                isTimerRunning = false,
                isTimerFinished = false
            )
        }
    }

    fun toggleStopwatch() {
        val current = _timerState.value
        if (current.isStopwatchRunning) {
            stopwatchJob?.cancel()
            stopwatchAccumulatedMillis += SystemClock.elapsedRealtime() - stopwatchStartElapsedRealtime
            _timerState.update {
                it.copy(isStopwatchRunning = false, elapsedStopwatchMillis = stopwatchAccumulatedMillis)
            }
        } else {
            stopwatchStartElapsedRealtime = SystemClock.elapsedRealtime()
            _timerState.update { it.copy(isStopwatchRunning = true) }
            stopwatchJob?.cancel()
            stopwatchJob = viewModelScope.launch {
                while (true) {
                    val total = stopwatchAccumulatedMillis + (SystemClock.elapsedRealtime() - stopwatchStartElapsedRealtime)
                    _timerState.update { it.copy(elapsedStopwatchMillis = total) }
                    delay(33L)
                }
            }
        }
    }

    fun recordLap() {
        val current = _timerState.value
        if (!current.isStopwatchRunning && current.elapsedStopwatchMillis == 0L) return
        val lastTotal = current.laps.firstOrNull()?.totalMillis ?: 0L
        val lap = LapRecord(
            index = current.laps.size + 1,
            totalMillis = current.elapsedStopwatchMillis,
            splitMillis = (current.elapsedStopwatchMillis - lastTotal).coerceAtLeast(0L)
        )
        _timerState.update { it.copy(laps = listOf(lap) + it.laps) }
    }

    fun resetStopwatch() {
        stopwatchJob?.cancel()
        stopwatchAccumulatedMillis = 0L
        _timerState.update {
            it.copy(
                elapsedStopwatchMillis = 0L,
                isStopwatchRunning = false,
                laps = emptyList()
            )
        }
    }

    // --- Studio: Scratchpad & Generators ---
    fun setStudioTab(tab: StudioTab) {
        _studioTab.value = tab
    }

    fun updateScratchText(text: String) {
        _scratchState.value = ScratchUiState(text = text)
    }

    fun transformScratch(transform: (String) -> String) {
        _scratchState.update { it.copy(text = transform(it.text)) }
    }

    fun updatePasswordOptions(transform: (PasswordOptions) -> PasswordOptions) {
        _genState.update { current ->
            val updated = transform(current.options)
            val safe = if (!updated.includeUpper && !updated.includeLower && !updated.includeDigits && !updated.includeSymbols) {
                updated.copy(includeLower = true)
            } else {
                updated
            }
            current.copy(
                options = safe,
                password = SecureGenerators.generatePassword(safe),
                strength = SecureGenerators.evaluateStrength(safe),
                passwordBump = current.passwordBump + 1
            )
        }
    }

    fun regeneratePassword() {
        _genState.update { current ->
            current.copy(
                password = SecureGenerators.generatePassword(current.options),
                passwordBump = current.passwordBump + 1
            )
        }
    }

    fun rollDie(sides: Int) {
        val result = SecureGenerators.rollDie(sides)
        _genState.update {
            it.copy(
                diceResult = result.toString(),
                diceLabel = "d$sides roll",
                diceBump = it.diceBump + 1
            )
        }
    }

    fun flipCoin() {
        val result = SecureGenerators.flipCoin()
        _genState.update {
            it.copy(
                diceResult = result,
                diceLabel = "Coin flip",
                diceBump = it.diceBump + 1
            )
        }
    }

    fun updateRangeMin(text: String) {
        val cleaned = text.filter { it.isDigit() || it == '-' }.take(8)
        _genState.update { it.copy(rangeMin = cleaned) }
    }

    fun updateRangeMax(text: String) {
        val cleaned = text.filter { it.isDigit() || it == '-' }.take(8)
        _genState.update { it.copy(rangeMax = cleaned) }
    }

    fun drawRandomInRange() {
        val current = _genState.value
        val min = current.rangeMin.toIntOrNull()
        val max = current.rangeMax.toIntOrNull()
        if (min == null || max == null) {
            _genState.update { it.copy(rangeErrorCount = it.rangeErrorCount + 1) }
            vibrateLight(doublePulse = true)
            return
        }
        val picked = SecureGenerators.pickInRange(min, max)
        _genState.update {
            it.copy(
                rangeResult = picked.toString(),
                rangeBump = it.rangeBump + 1
            )
        }
    }

    private fun vibrateLight(doublePulse: Boolean = false) {
        if (!preferences.value.hapticsEnabled) return
        val ctx = getApplication<Application>().applicationContext
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        try {
            val effect = if (doublePulse) {
                VibrationEffect.createWaveform(longArrayOf(0, 45, 70, 65), -1)
            } else {
                VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            vibrator.vibrate(effect)
        } catch (_: Exception) {
            // Safe fallback if vibrator hardware is unavailable
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        stopwatchJob?.cancel()
    }
}
