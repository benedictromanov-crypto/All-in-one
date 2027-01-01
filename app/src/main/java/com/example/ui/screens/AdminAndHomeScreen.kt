package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.ContactRecord
import com.example.data.DocumentRecord
import com.example.data.HomeItemRecord
import com.example.data.UiState
import com.example.ui.components.SpotlightBentoCard
import com.example.ui.components.StudioEyebrow
import com.example.ui.theme.StudioTheme

@Composable
fun AdminDocsAndContactsView(
    documentsState: UiState<List<DocumentRecord>>,
    contactsState: UiState<List<ContactRecord>>,
    onAddDocument: (DocumentRecord) -> Unit,
    onToggleDocImportant: (DocumentRecord) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onAddContact: (ContactRecord) -> Unit,
    onDeleteContact: (String) -> Unit
) {
    val docs = (documentsState as? UiState.Success)?.data ?: emptyList()
    val contacts = (contactsState as? UiState.Success)?.data ?: emptyList()
    var showAddDoc by remember { mutableStateOf(false) }
    var showAddContact by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Buscar documentos e contatos") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StudioEyebrow("Documentos Administrativos (${docs.size})")
                Button(onClick = { showAddDoc = true }) { Icon(Icons.Rounded.Add, contentDescription = null); Text("Doc") }
            }
        }
        items(docs.filter { query.isBlank() || it.title.contains(query, true) || it.category.contains(query, true) }, key = { it.id }) { doc ->
            SpotlightBentoCard(cornerRadius = 16.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onToggleDocImportant(doc) }) {
                        Icon(Icons.Rounded.PriorityHigh, contentDescription = "Importante", tint = if (doc.important) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(doc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("${doc.category} • ${doc.attachmentName.ifBlank { "Sem anexo" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteDocument(doc.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Excluir documento") }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StudioEyebrow("Contatos (${contacts.size})")
                OutlinedButton(onClick = { showAddContact = true }) { Icon(Icons.Rounded.Add, contentDescription = null); Text("Contato") }
            }
        }
        items(contacts.filter { query.isBlank() || it.name.contains(query, true) || it.phone.contains(query) }, key = { it.id }) { c ->
            SpotlightBentoCard(cornerRadius = 16.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("${c.phone} • ${c.email} • ${c.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (c.birthday.isNotBlank()) Text("Aniversário: ${c.birthday}", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { onDeleteContact(c.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Excluir contato") }
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }

    if (showAddDoc) {
        var title by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Identidade") }
        var attachment by remember { mutableStateOf("") }
        val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) attachment = uri.lastPathSegment ?: "arquivo_anexado"
        }
        AlertDialog(
            onDismissRequest = { showAddDoc = false },
            title = { Text("Novo Documento") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nome do documento") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Categoria") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { docPicker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null)
                        Text(if (attachment.isBlank()) "Anexar arquivo" else attachment)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onAddDocument(DocumentRecord(title = title, category = cat, attachmentName = attachment, important = true))
                        showAddDoc = false
                    }
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showAddDoc = false }) { Text("Cancelar") } }
        )
    }

    if (showAddContact) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var birthday by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Pessoal") }
        AlertDialog(
            onDismissRequest = { showAddContact = false },
            title = { Text("Novo Contato") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("E-mail") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = birthday, onValueChange = { birthday = it }, label = { Text("Aniversário (DD/MM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Categoria") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onAddContact(ContactRecord(name = name, phone = phone, email = email, birthday = birthday, category = cat))
                        showAddContact = false
                    }
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showAddContact = false }) { Text("Cancelar") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeResidenceView(
    homeItemsState: UiState<List<HomeItemRecord>>,
    onAddHomeItem: (HomeItemRecord) -> Unit,
    onToggleComplete: (HomeItemRecord) -> Unit,
    onAdjustPantry: (HomeItemRecord, Double) -> Unit,
    onAddToShopping: (HomeItemRecord) -> Unit,
    onDeleteHomeItem: (String) -> Unit
) {
    val all = (homeItemsState as? UiState.Success)?.data ?: emptyList()
    var section by remember { mutableStateOf("PANTRY") }
    var showCreate by remember { mutableStateOf(false) }

    val filtered = all.filter { it.section == section }

    LazyColumn(
        modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "PANTRY" to "Despensa",
                    "INVENTORY" to "Inventário",
                    "MAINTENANCE" to "Manutenção",
                    "CLEANING" to "Limpeza",
                    "RECIPE" to "Receitas",
                    "MEAL" to "Cardápio"
                ).forEach { (k, lbl) ->
                    FilterChip(selected = section == k, onClick = { section = k }, label = { Text(lbl) })
                }
            }
        }
        item {
            Button(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text("Adicionar em $section")
            }
        }
        items(filtered, key = { it.id }) { item ->
            SpotlightBentoCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        if (item.section in setOf("CLEANING", "MAINTENANCE")) {
                            IconButton(onClick = { onToggleComplete(item) }) {
                                Icon(if (item.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, contentDescription = "Concluir", tint = StudioTheme.colors.sage)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${item.category} • ${item.location.ifBlank { item.condition }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteHomeItem(item.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Excluir") }
                    }
                    if (item.section == "PANTRY") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Qtd: ${item.quantity.toInt()} (mín ${item.minQuantity.toInt()})", style = MaterialTheme.typography.labelMedium)
                            AssistChip(onClick = { onAdjustPantry(item, -1.0) }, label = { Text("-1") })
                            AssistChip(onClick = { onAdjustPantry(item, 1.0) }, label = { Text("+1") })
                            if (item.quantity <= item.minQuantity) {
                                AssistChip(
                                    onClick = { onAddToShopping(item) },
                                    label = { Text("Lista Compras") },
                                    leadingIcon = { Icon(Icons.Rounded.AddShoppingCart, contentDescription = null) }
                                )
                            }
                        }
                    } else if (item.instructions.isNotBlank()) {
                        Text(item.instructions, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var qtyStr by remember { mutableStateOf("2") }
        var instructions by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Novo Item ($section)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Cômodo / Local / Categoria") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (section == "PANTRY" || section == "INVENTORY") {
                        OutlinedTextField(value = qtyStr, onValueChange = { qtyStr = it }, label = { Text("Quantidade") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Detalhes / Ingredientes / Preparo") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onAddHomeItem(
                            HomeItemRecord(
                                section = section,
                                title = title,
                                location = location,
                                quantity = qtyStr.toDoubleOrNull() ?: 1.0,
                                minQuantity = 1.0,
                                instructions = instructions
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
