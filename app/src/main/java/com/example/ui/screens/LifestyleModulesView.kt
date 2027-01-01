package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.LifeItemRecord
import com.example.data.UiState
import com.example.ui.components.SpotlightBentoCard
import com.example.ui.components.StudioEyebrow
import com.example.ui.theme.StudioTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntertainmentMediaView(
    lifeItemsState: UiState<List<LifeItemRecord>>,
    onAddLifeItem: (LifeItemRecord) -> Unit,
    onUpdateProgress: (LifeItemRecord, Double, String) -> Unit,
    onDeleteLifeItem: (String) -> Unit
) {
    val all = ((lifeItemsState as? UiState.Success)?.data ?: emptyList()).filter { it.module == "MEDIA" }
    var subtype by remember { mutableStateOf("ALL") }
    var showCreate by remember { mutableStateOf(false) }

    val filtered = if (subtype == "ALL") all else all.filter { it.subtype == subtype }

    LazyColumn(
        modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL" to "Tudo", "MOVIE" to "Filmes", "SERIES" to "Séries", "ANIME" to "Anime", "MANGA" to "Mangá", "GAME" to "Jogos", "BOOK" to "Livros").forEach { (k, lbl) ->
                    FilterChip(selected = subtype == k, onClick = { subtype = k }, label = { Text(lbl) })
                }
            }
        }
        item {
            Button(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text("Adicionar Entretenimento")
            }
        }
        items(filtered, key = { it.id }) { item ->
            SpotlightBentoCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${item.subtype} • ${item.status} • Nota ${item.rating}/10", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = StudioTheme.colors.brass)
                        IconButton(onClick = { onDeleteLifeItem(item.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Remover") }
                    }
                    LinearProgressIndicator(
                        progress = { (item.progress / item.target.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(onClick = { onUpdateProgress(item, (item.progress + 1).coerceAtMost(item.target.coerceAtLeast(1.0)), "IN_PROGRESS") }, label = { Text("+1 Ep/Cap (${item.progress.toInt()}/${item.target.toInt()})") })
                        AssistChip(onClick = { onUpdateProgress(item, item.target, "COMPLETED") }, label = { Text("Concluir") })
                    }
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var sub by remember { mutableStateOf("MOVIE") }
        var targetStr by remember { mutableStateOf("10") }
        var ratingStr by remember { mutableStateOf("8.5") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Novo Título") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("MOVIE", "SERIES", "ANIME", "MANGA", "GAME", "BOOK").forEach { s ->
                            FilterChip(selected = sub == s, onClick = { sub = s }, label = { Text(s) })
                        }
                    }
                    OutlinedTextField(value = targetStr, onValueChange = { targetStr = it }, label = { Text("Total episódios / páginas") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ratingStr, onValueChange = { ratingStr = it }, label = { Text("Nota (0 a 10)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onAddLifeItem(
                            LifeItemRecord(
                                module = "MEDIA",
                                title = title,
                                subtype = sub,
                                status = "WATCHING",
                                target = targetStr.toDoubleOrNull() ?: 1.0,
                                rating = (ratingStr.toDoubleOrNull() ?: 8.0).coerceIn(0.0, 10.0)
                            )
                        )
                        showCreate = false
                    }
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun StudiesModuleView(
    lifeItemsState: UiState<List<LifeItemRecord>>,
    onAddLifeItem: (LifeItemRecord) -> Unit,
    onDeleteLifeItem: (String) -> Unit
) {
    val all = (lifeItemsState as? UiState.Success)?.data ?: emptyList()
    val subjects = all.filter { it.module == "STUDY_SUBJECT" }
    val cards = all.filter { it.module == "FLASHCARD" }
    var showCreateCard by remember { mutableStateOf(false) }
    var showCreateSubject by remember { mutableStateOf(false) }
    var flippedIds by remember { mutableStateOf(setOf<String>()) }

    LazyColumn(
        modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showCreateCard = true }, modifier = Modifier.weight(1f)) { Text("+ Flashcard") }
                OutlinedButton(onClick = { showCreateSubject = true }, modifier = Modifier.weight(1f)) { Text("+ Matéria / Prova") }
            }
        }
        if (subjects.isNotEmpty()) {
            item { StudioEyebrow("Matérias & Provas (${subjects.size})") }
            items(subjects, key = { it.id }) { s ->
                SpotlightBentoCard(cornerRadius = 16.dp) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(s.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${s.subtype} • Nota/Meta: ${s.rating} • ${s.secondaryValue}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onDeleteLifeItem(s.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Remover") }
                    }
                }
            }
        }
        item { StudioEyebrow("Flashcards de Revisão (${cards.size})") }
        items(cards, key = { it.id }) { card ->
            val flipped = flippedIds.contains(card.id)
            SpotlightBentoCard(
                onClick = { flippedIds = if (flipped) flippedIds - card.id else flippedIds + card.id },
                cornerRadius = 16.dp
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (flipped) "RESPOSTA" else "PERGUNTA (toque p/ virar)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(if (flipped) card.secondaryValue else card.title, style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = { onDeleteLifeItem(card.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Remover card") }
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }

    if (showCreateCard) {
        var q by remember { mutableStateOf("") }
        var a by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateCard = false },
            title = { Text("Novo Flashcard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = q, onValueChange = { q = it }, label = { Text("Pergunta / Conceito") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = a, onValueChange = { a = it }, label = { Text("Resposta") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (q.isNotBlank() && a.isNotBlank()) {
                        onAddLifeItem(LifeItemRecord(module = "FLASHCARD", title = q, subtype = "CARD", secondaryValue = a))
                        showCreateCard = false
                    }
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showCreateCard = false }) { Text("Cancelar") } }
        )
    }

    if (showCreateSubject) {
        var name by remember { mutableStateOf("") }
        var info by remember { mutableStateOf("") }
        var grade by remember { mutableStateOf("9.0") }
        AlertDialog(
            onDismissRequest = { showCreateSubject = false },
            title = { Text("Nova Matéria / Prova") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Disciplina") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = info, onValueChange = { info = it }, label = { Text("Horário / Data da prova") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = grade, onValueChange = { grade = it }, label = { Text("Nota atual / meta") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onAddLifeItem(LifeItemRecord(module = "STUDY_SUBJECT", title = name, subtype = "SUBJECT", secondaryValue = info, rating = grade.toDoubleOrNull() ?: 0.0))
                        showCreateSubject = false
                    }
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showCreateSubject = false }) { Text("Cancelar") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthAndTravelView(
    mode: String, // "HEALTH" or "TRAVEL"
    lifeItemsState: UiState<List<LifeItemRecord>>,
    onAddLifeItem: (LifeItemRecord) -> Unit,
    onDeleteLifeItem: (String) -> Unit
) {
    val all = (lifeItemsState as? UiState.Success)?.data ?: emptyList()
    val filtered = if (mode == "HEALTH") all.filter { it.module in setOf("HEALTH_LOG", "HEALTH_MED") }
    else all.filter { it.module in setOf("TRIP", "VEHICLE") }

    var showCreate by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (mode == "HEALTH") {
            item {
                val waterMl = filtered.filter { it.subtype == "HYDRATION" }.sumOf { it.progress }.toInt()
                SpotlightBentoCard(borderBeamActive = true, cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioEyebrow("Hidratação & Bem-estar")
                        Text("${waterMl} mL registrados", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                onAddLifeItem(LifeItemRecord(module = "HEALTH_LOG", title = "Água 250 mL", subtype = "HYDRATION", progress = 250.0, target = 2000.0))
                            }) {
                                Icon(Icons.Rounded.LocalDrink, contentDescription = null)
                                Text(" +250 mL")
                            }
                            OutlinedButton(onClick = { showCreate = true }) { Text("+ Registro Saúde") }
                        }
                    }
                }
            }
        } else {
            item {
                Button(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Text("Adicionar Viagem / Veículo / Combustível")
                }
            }
        }

        items(filtered, key = { it.id }) { item ->
            SpotlightBentoCard(cornerRadius = 16.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("${item.subtype} • ${item.secondaryValue.ifBlank { item.notes }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteLifeItem(item.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Excluir") }
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var sub by remember { mutableStateOf(if (mode == "HEALTH") "SLEEP" else "TRIP") }
        var detail by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(if (mode == "HEALTH") "Novo Registro de Saúde" else "Nova Viagem ou Veículo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val opts = if (mode == "HEALTH") listOf("SLEEP", "MOOD", "EXERCISE", "FOOD", "MEDICATION", "APPOINTMENT")
                        else listOf("TRIP", "ITINERARY", "PACKING", "FUEL", "MAINTENANCE")
                        opts.forEach { s ->
                            FilterChip(selected = sub == s, onClick = { sub = s }, label = { Text(s) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título / Descrição") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = detail, onValueChange = { detail = it }, label = { Text("Detalhes (horas, dose, roteiro, km)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        val mod = when {
                            sub in setOf("MEDICATION", "APPOINTMENT") -> "HEALTH_MED"
                            mode == "HEALTH" -> "HEALTH_LOG"
                            sub in setOf("FUEL", "MAINTENANCE") -> "VEHICLE"
                            else -> "TRIP"
                        }
                        onAddLifeItem(LifeItemRecord(module = mod, title = title, subtype = sub, secondaryValue = detail))
                        showCreate = false
                    }
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancelar") } }
        )
    }
}
