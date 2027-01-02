package com.example.ui.screens

import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiMode
import com.example.data.TaskRecord
import com.example.domain.QrCodeGenerator
import com.example.domain.SecureGenerators
import com.example.domain.TextAndVisualTools
import com.example.ui.AiUiState
import com.example.ui.components.SpotlightBentoCard
import com.example.ui.components.StudioEyebrow
import com.example.ui.theme.StudioTheme
import kotlin.math.roundToInt

enum class UtilitySection { QR, TEXT, COLOR, DRAW }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UtilitiesTabView(
    section: UtilitySection,
    onCopy: (String) -> Unit
) {
    var textInput by remember { mutableStateOf("") }
    var compareRight by remember { mutableStateOf("") }
    var utilityOutput by remember { mutableStateOf("") }
    var qrText by remember { mutableStateOf("https://central.app") }
    var red by remember { mutableFloatStateOf(100f) }
    var green by remember { mutableFloatStateOf(149f) }
    var blue by remember { mutableFloatStateOf(237f) }
    var diceResult by remember { mutableIntStateOf(6) }
    var coinResult by remember { mutableStateOf("Cara") }
    var optionPool by remember { mutableStateOf("Pizza, Sushi, Hambúrguer") }
    var pickedOption by remember { mutableStateOf("—") }

    val qrTooLong = qrText.toByteArray().size > QrCodeGenerator.MAX_BYTES
    val qrMatrix = remember(qrText) {
        if (qrTooLong) null else QrCodeGenerator.encode(qrText.ifBlank { "Central" })
    }
    val pickedColor = Color(red.toInt(), green.toInt(), blue.toInt())
    val hexColor = String.format("#%02X%02X%02X", red.toInt(), green.toInt(), blue.toInt())

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (section == UtilitySection.QR) item {
            SpotlightBentoCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioEyebrow("Gerador de QR Code Offline")
                    OutlinedTextField(
                        value = qrText,
                        onValueChange = { qrText = it },
                        label = { Text("Texto ou URL para QR Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (qrMatrix == null) {
                            Text("Texto longo demais. O limite é de ${QrCodeGenerator.MAX_BYTES} bytes.")
                        } else Canvas(
                            modifier = Modifier
                                .size(232.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(10.dp)
                        ) {
                            val n = qrMatrix.size
                            val cell = size.minDimension / n.toFloat()
                            for (r in 0 until n) {
                                for (c in 0 until n) {
                                    if (qrMatrix[r][c]) {
                                        drawRect(
                                            color = Color.Black,
                                            topLeft = Offset(c * cell, r * cell),
                                            size = Size(cell + 0.5f, cell + 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (section == UtilitySection.TEXT) item {
            SpotlightBentoCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioEyebrow("Texto, JSON, Base64 & Comparador")
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        label = { Text("Texto / JSON / Base64") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val words = remember(textInput) { textInput.trim().split(Regex("\\s+")).count { it.isNotEmpty() } }
                    Text("Palavras: $words • Caracteres: ${textInput.length} • Linhas: ${if (textInput.isEmpty()) 0 else textInput.lines().size}", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AssistChip(onClick = { textInput = textInput.uppercase() }, label = { Text("MAIÚSC") })
                        AssistChip(onClick = { textInput = textInput.lowercase() }, label = { Text("minúsc") })
                        AssistChip(onClick = { textInput = textInput.lines().sorted().joinToString("\n") }, label = { Text("Ordenar") })
                        AssistChip(onClick = { textInput = textInput.lines().distinct().joinToString("\n") }, label = { Text("Remover dup.") })
                        AssistChip(onClick = {
                            TextAndVisualTools.formatJson(textInput)
                                .onSuccess { textInput = it; utilityOutput = "JSON válido formatado." }
                                .onFailure { utilityOutput = it.localizedMessage ?: "JSON inválido" }
                        }, label = { Text("Formatar JSON") })
                        AssistChip(onClick = { utilityOutput = TextAndVisualTools.encodeBase64(textInput) }, label = { Text("Base64 +") })
                        AssistChip(onClick = {
                            TextAndVisualTools.decodeBase64(textInput)
                                .onSuccess { utilityOutput = it }
                                .onFailure { utilityOutput = it.localizedMessage ?: "Erro Base64" }
                        }, label = { Text("Base64 -") })
                    }
                    OutlinedTextField(
                        value = compareRight,
                        onValueChange = { compareRight = it },
                        label = { Text("Texto B para comparar diferenças (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (compareRight.isNotBlank()) {
                        val diff = TextAndVisualTools.diffTexts(textInput, compareRight)
                        Text(diff.take(8).joinToString("\n") { "${it.marker} ${it.content}" }, style = MaterialTheme.typography.bodySmall)
                    }
                    if (utilityOutput.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(utilityOutput, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
                            IconButton(onClick = { onCopy(utilityOutput) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar saída")
                            }
                        }
                    }
                }
            }
        }

        if (section == UtilitySection.COLOR) item {
            SpotlightBentoCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioEyebrow("Seletor de Cores, Gradiente & Régua Virtual")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.horizontalGradient(listOf(pickedColor, MaterialTheme.colorScheme.secondary)))
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("$hexColor • RGB(${red.toInt()}, ${green.toInt()}, ${blue.toInt()})", style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = { onCopy(hexColor) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar HEX")
                        }
                    }
                    Slider(value = red, onValueChange = { red = it }, valueRange = 0f..255f)
                    Slider(value = green, onValueChange = { green = it }, valueRange = 0f..255f)
                    Slider(value = blue, onValueChange = { blue = it }, valueRange = 0f..255f)

                    // Virtual ruler in cm (using device xdpi / 2.54)
                    val dm = LocalContext.current.resources.displayMetrics
                    Text("Régua de Referência (cm)", style = MaterialTheme.typography.labelSmall)
                    Canvas(modifier = Modifier.fillMaxWidth().height(42.dp)) {
                        val pxPerMm = (dm.xdpi / 25.4f).coerceAtLeast(3f)
                        var mm = 0
                        while (mm * pxPerMm < size.width) {
                            val x = mm * pxPerMm
                            val h = when {
                                mm % 10 == 0 -> 28.dp.toPx()
                                mm % 5 == 0 -> 18.dp.toPx()
                                else -> 10.dp.toPx()
                            }
                            drawLine(color = Color.Gray, start = Offset(x, 0f), end = Offset(x, h), strokeWidth = 1.5f)
                            mm++
                        }
                    }
                }
            }
        }

        if (section == UtilitySection.DRAW) item {
            SpotlightBentoCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioEyebrow("Sorteios, Dados, Moeda, UUID & Nomes")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(onClick = { diceResult = SecureGenerators.rollDie(20) }, label = { Text("Dado d20: $diceResult") })
                        AssistChip(onClick = { coinResult = if (SecureGenerators.flipCoin() == "Heads") "Cara" else "Coroa" }, label = { Text("Moeda: $coinResult") })
                        AssistChip(onClick = { onCopy(TextAndVisualTools.generateUuid()) }, label = { Text("Copiar UUID") })
                    }
                    OutlinedTextField(
                        value = optionPool,
                        onValueChange = { optionPool = it },
                        label = { Text("Opções para sorteio (vírgula)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            val opts = optionPool.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            if (opts.isNotEmpty()) pickedOption = opts.random()
                        }) { Text("Sortear Opção") }
                        Text("Resultado: $pickedOption", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(32.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiTabView(
    aiMode: AiMode,
    aiState: AiUiState,
    onSelectMode: (AiMode) -> Unit,
    onRunPrompt: (String, android.graphics.Bitmap?) -> Unit,
    onGenerateTasks: (String, (List<TaskRecord>) -> Unit) -> Unit,
    onInsertTasks: (List<TaskRecord>) -> Unit,
    onCopy: (String) -> Unit
) {
    val context = LocalContext.current
    var prompt by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            attachedBitmap = runCatching {
                if (Build.VERSION.SDK_INT >= 28) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.getOrNull()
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
            SpotlightBentoCard(borderBeamActive = true, cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        StudioEyebrow("Inteligência Artificial Central (Opcional)")
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AiMode.entries.forEach { mode ->
                            FilterChip(
                                selected = aiMode == mode,
                                onClick = { onSelectMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Descreva o que precisa (texto, dúvida, resumo, receita ou plano)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input")
                    )
                    if (attachedBitmap != null) {
                        Text("Imagem anexada (${attachedBitmap!!.width}x${attachedBitmap!!.height})", style = MaterialTheme.typography.labelSmall, color = StudioTheme.colors.sage)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Icon(Icons.Rounded.Image, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (attachedBitmap == null) "Imagem" else "Trocar")
                        }
                        Button(
                            onClick = { onRunPrompt(prompt, attachedBitmap) },
                            enabled = aiState !is AiUiState.Loading,
                            modifier = Modifier.weight(1f).testTag("ai_send_button")
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Executar")
                        }
                    }
                    OutlinedButton(
                        onClick = { onGenerateTasks(prompt, onInsertTasks) },
                        enabled = aiState !is AiUiState.Loading && prompt.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.TaskAlt, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Extrair e Criar Tarefas Reais no Módulo Organização")
                    }
                }
            }
        }

        item {
            when (aiState) {
                AiUiState.Idle -> Unit
                AiUiState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text("Processando resposta…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is AiUiState.Streaming -> {
                    SpotlightBentoCard(cornerRadius = 18.dp) {
                        Text(aiState.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                    }
                }
                is AiUiState.Success -> {
                    SpotlightBentoCard(cornerRadius = 18.dp) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                StudioEyebrow("Resposta da IA")
                                IconButton(onClick = { onCopy(aiState.text) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar resposta")
                                }
                            }
                            Text(aiState.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is AiUiState.Error -> {
                    SpotlightBentoCard(containerColor = MaterialTheme.colorScheme.errorContainer, cornerRadius = 16.dp) {
                        Text(aiState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp))
                    }
                }
            }
        }

        item { Spacer(Modifier.height(32.dp)) }
    }
}
