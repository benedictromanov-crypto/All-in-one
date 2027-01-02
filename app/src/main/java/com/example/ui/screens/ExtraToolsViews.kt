package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.CalcFieldResult
import com.example.domain.CalculatorSpec
import com.example.domain.ExtraTools
import com.example.ui.ToolsAndAiViewModel
import com.example.ui.components.RollingValueText
import com.example.ui.components.SmoothResizeCard
import com.example.ui.components.StudioEyebrow
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Coluna padrão de uma ferramenta: rolável, largura limitada e mesmo espaçamento. */
@Composable
internal fun ToolColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
internal fun ResultRow(label: String, value: String, onCopy: ((String) -> Unit)? = null) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        if (onCopy != null) {
            IconButton(onClick = { onCopy(value) }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar $label")
            }
        }
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, keyboard: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpecCalculatorView(spec: CalculatorSpec, onCopy: (String) -> Unit) {
    var values by remember(spec.id) { mutableStateOf(spec.fields.map { it.default }) }
    var result by remember(spec.id) { mutableStateOf<CalcFieldResult?>(null) }
    fun update(index: Int, value: String) {
        values = values.toMutableList().also { it[index] = value }
        result = null
    }
    ToolColumn {
        Text(spec.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        spec.fields.forEachIndexed { index, field ->
            if (field.options.isEmpty()) {
                // Teclado de texto nos campos numéricos negativos (ex.: equação do 2º grau)
                val keyboard = if (field.isText || spec.id == "quadratic") KeyboardType.Text else KeyboardType.Decimal
                Field(values[index], { update(index, it) }, field.label, keyboard)
            } else {
                Column {
                    StudioEyebrow(field.label)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        field.options.forEach { option ->
                            FilterChip(
                                selected = values[index] == option,
                                onClick = { update(index, option) },
                                label = { Text(option) }
                            )
                        }
                    }
                }
            }
        }
        Button(onClick = { result = spec.calculate(values) }, modifier = Modifier.fillMaxWidth()) {
            Text("Calcular")
        }
        result?.let { current ->
            SmoothResizeCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            current.headline,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onCopy(current.headline) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar resultado")
                        }
                    }
                    current.details.forEach { (label, value) -> ResultRow(label, value) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BaseConverterView(onCopy: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("255") }
    var radix by rememberSaveable { mutableStateOf(10) }
    ToolColumn {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(2 to "Binário", 8 to "Octal", 10 to "Decimal", 16 to "Hexadecimal").forEach { (value, label) ->
                FilterChip(selected = radix == value, onClick = { radix = value }, label = { Text(label) })
            }
        }
        Field(text, { text = it }, "Número de entrada")
        val rows = ExtraTools.convertBases(text, radix)
        if (rows == null) {
            Text("Esse número não é válido na base escolhida.", color = MaterialTheme.colorScheme.error)
        } else {
            rows.forEach { (label, value) -> ResultRow(label, value, onCopy) }
        }
    }
}

@Composable
internal fun RomanView(onCopy: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("2027") }
    val number = text.trim().toIntOrNull()
    val output = if (number != null) ExtraTools.toRoman(number) else ExtraTools.fromRoman(text)?.toString()
    ToolColumn {
        Field(text, { text = it }, "Número (1 a 3999) ou romano")
        if (output == null) {
            Text("Digite de 1 a 3999 ou um número romano válido.", color = MaterialTheme.colorScheme.error)
        } else {
            ResultRow("Resultado", output, onCopy)
        }
    }
}

@Composable
internal fun HashView(onCopy: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    ToolColumn {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Texto") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        if (text.isNotEmpty()) {
            ExtraTools.hashes(text).forEach { (label, value) -> ResultRow(label, value, onCopy) }
        }
        Text(
            "MD5 e SHA-1 servem só para conferir arquivos antigos, não para proteger senhas.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun CounterView() {
    var count by rememberSaveable { mutableStateOf(0) }
    ToolColumn {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            RollingValueText(text = count.toString(), style = MaterialTheme.typography.displayLarge)
        }
        Button(onClick = { count++ }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text("+1", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(vertical = 16.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { if (count > 0) count-- }, modifier = Modifier.weight(1f)) { Text("-1") }
            OutlinedButton(onClick = { count = 0 }, modifier = Modifier.weight(1f)) { Text("Zerar") }
        }
    }
}

@Composable
internal fun FlashlightView() {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    val cameraId = remember {
        runCatching {
            manager.cameraIdList.firstOrNull {
                manager.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }
    var on by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    DisposableEffect(cameraId) {
        onDispose { if (cameraId != null) runCatching { manager.setTorchMode(cameraId, false) } }
    }

    ToolColumn {
        if (cameraId == null) {
            Text("Este aparelho não tem flash.")
        } else {
            Button(
                onClick = {
                    runCatching { manager.setTorchMode(cameraId, !on) }
                        .onSuccess {
                            on = !on
                            failed = false
                        }
                        .onFailure { failed = true }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (on) "Desligar" else "Ligar", modifier = Modifier.padding(vertical = 24.dp))
            }
            if (failed) Text("A câmera está em uso por outro app.", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
internal fun LevelView() {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember { manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    var tilt by remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(sensor) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = event.values
                tilt = Offset(
                    Math.toDegrees(atan2(x.toDouble(), sqrt((y * y + z * z).toDouble()))).toFloat(),
                    Math.toDegrees(atan2(y.toDouble(), sqrt((x * x + z * z).toDouble()))).toFloat()
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { manager.unregisterListener(listener) }
    }

    val bubble by animateOffsetAsState(targetValue = tilt, label = "level_bubble")
    val level = abs(tilt.x) < 1f && abs(tilt.y) < 1f
    val color = if (level) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val ring = MaterialTheme.colorScheme.outline

    ToolColumn {
        if (sensor == null) {
            Text("Este aparelho não tem acelerômetro.")
        } else {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(240.dp)) {
                    val radius = size.minDimension / 2f
                    val bubbleRadius = 18.dp.toPx()
                    val travel = radius - bubbleRadius
                    drawCircle(color = ring, radius = radius, style = Stroke(2.dp.toPx()))
                    drawCircle(color = ring, radius = bubbleRadius * 1.3f, style = Stroke(1.dp.toPx()))
                    val dx = (bubble.x / 30f).coerceIn(-1f, 1f) * travel
                    val dy = -(bubble.y / 30f).coerceIn(-1f, 1f) * travel
                    drawCircle(color = color, radius = bubbleRadius, center = center + Offset(dx, dy))
                }
                Text(
                    if (level) "Nivelado" else "X ${tilt.x.roundToInt()}°  •  Y ${tilt.y.roundToInt()}°",
                    style = MaterialTheme.typography.titleLarge,
                    color = color
                )
            }
        }
    }
}

/** Vibra quando o temporizador termina, mesmo que outra tela do app esteja aberta. */
@Composable
fun TimerFinishedBuzz(toolsVm: ToolsAndAiViewModel, enabled: Boolean) {
    val context = LocalContext.current
    val state by toolsVm.timerState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isTimerFinished) {
        if (state.isTimerFinished && enabled) {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 150, 300), -1))
        }
    }
}
