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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.NoteRecord
import com.example.data.SharedItem
import com.example.data.SharedSpace
import com.example.data.SpaceMessage
import com.example.data.UiState
import com.example.domain.PdfAndExportTools
import com.example.ui.components.SpotlightBentoCard
import com.example.ui.components.StudioEyebrow
import com.example.ui.theme.StudioTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotesModuleView(
    notesState: UiState<List<NoteRecord>>,
    onAddNote: (NoteRecord) -> Unit,
    onUpdateNote: (id: String, title: String, content: String, folder: String, pinned: Boolean, favorite: Boolean, archived: Boolean) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val context = LocalContext.current
    val notes = (notesState as? UiState.Success)?.data ?: emptyList()
    var query by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf("ATIVAS") }
    var editingNote by remember { mutableStateOf<NoteRecord?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    val filtered = remember(notes, query, filterType) {
        val q = query.trim().lowercase()
        notes.filter { n ->
            val typeOk = when (filterType) {
                "ATIVAS" -> !n.archived
                "FAVORITAS" -> n.favorite && !n.archived
                "FIXADAS" -> n.pinned && !n.archived
                "ARQUIVADAS" -> n.archived
                else -> n.noteType == filterType
            }
            val searchOk = q.isEmpty() || n.title.lowercase().contains(q) || n.content.lowercase().contains(q) || n.folder.lowercase().contains(q)
            typeOk && searchOk
        }.sortedByDescending { it.pinned }
    }

    LazyColumn(
        modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Pesquisar título, texto ou pasta") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { showCreate = true }, modifier = Modifier.testTag("add_note_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Nota")
                }
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ATIVAS", "FIXADAS", "FAVORITAS", "DIARY", "SHOPPING", "STUDY", "ARQUIVADAS").forEach { f ->
                    FilterChip(selected = filterType == f, onClick = { filterType = f }, label = { Text(f) })
                }
            }
        }
        items(filtered, key = { it.id }) { note ->
            SpotlightBentoCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${note.folder} • ${note.noteType}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onUpdateNote(note.id, note.title, note.content, note.folder, !note.pinned, note.favorite, note.archived) }) {
                            Icon(Icons.Rounded.PushPin, contentDescription = "Fixar", tint = if (note.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onUpdateNote(note.id, note.title, note.content, note.folder, note.pinned, !note.favorite, note.archived) }) {
                            Icon(Icons.Rounded.Star, contentDescription = "Favoritar", tint = if (note.favorite) StudioTheme.colors.brass else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { editingNote = note }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar nota")
                        }
                        IconButton(onClick = { onDeleteNote(note.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Excluir nota")
                        }
                    }
                    if (note.content.isNotBlank()) {
                        Text(note.content.take(220), style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistChip(
                            onClick = { onUpdateNote(note.id, note.title, note.content, note.folder, note.pinned, note.favorite, !note.archived) },
                            label = { Text(if (note.archived) "Desarquivar" else "Arquivar") },
                            leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) }
                        )
                        AssistChip(
                            onClick = {
                                val uri = PdfAndExportTools.exportTextPdf(context, note.title, note.content.lines(), "nota")
                                PdfAndExportTools.shareUri(context, uri, "application/pdf", "Exportar Nota em PDF")
                            },
                            label = { Text("PDF") },
                            leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) }
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }

    if (showCreate || editingNote != null) {
        val target = editingNote
        var title by remember(target) { mutableStateOf(target?.title ?: "") }
        var content by remember(target) { mutableStateOf(target?.content ?: "") }
        var folder by remember(target) { mutableStateOf(target?.folder ?: "Geral") }
        var noteType by remember(target) { mutableStateOf(target?.noteType ?: "QUICK") }

        AlertDialog(
            onDismissRequest = { showCreate = false; editingNote = null },
            title = { Text(if (target == null) "Nova Nota" else "Editar Nota") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = folder, onValueChange = { folder = it }, label = { Text("Pasta") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("QUICK", "DIARY", "IDEAS", "PROJECT", "STUDY", "SHOPPING", "DRAFT").forEach { t ->
                            FilterChip(selected = noteType == t, onClick = { noteType = t }, label = { Text(t) })
                        }
                    }
                    // Rich formatting helpers
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AssistChip(onClick = { content += "**negrito**" }, label = { Text("B") })
                        AssistChip(onClick = { content += "_itálico_" }, label = { Text("I") })
                        AssistChip(onClick = { content += "\n# Título" }, label = { Text("H1") })
                        AssistChip(onClick = { content += "\n- [ ] Item" }, label = { Text("Check") })
                        AssistChip(onClick = { content += "\n```\ncódigo\n```" }, label = { Text("Code") })
                        AssistChip(onClick = { content += "\n| Col A | Col B |\n| --- | --- |" }, label = { Text("Tabela") })
                    }
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Conteúdo") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        if (target == null) {
                            onAddNote(NoteRecord(title = title, content = content, folder = folder, noteType = noteType))
                        } else {
                            onUpdateNote(target.id, title, content, folder, target.pinned, target.favorite, target.archived)
                        }
                        showCreate = false
                        editingNote = null
                    }
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false; editingNote = null }) { Text("Cancelar") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedSpaceModuleView(
    currentUid: String,
    spacesState: UiState<List<SharedSpace>>,
    activeSpace: SharedSpace?,
    sharedItemsState: UiState<List<SharedItem>>,
    messagesState: UiState<List<SpaceMessage>>,
    onCreateSpace: (String) -> Unit,
    onJoinSpace: (String) -> Unit,
    onSelectSpace: (String) -> Unit,
    onAddSharedItem: (SharedItem) -> Unit,
    onToggleSharedItem: (SharedItem) -> Unit,
    onDeleteSharedItem: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onReactMessage: (String, String) -> Unit,
    onCopy: (String) -> Unit
) {
    val spaces = (spacesState as? UiState.Success)?.data ?: emptyList()
    val sharedItems = (sharedItemsState as? UiState.Success)?.data ?: emptyList()
    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()

    var newSpaceName by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }
    var newSharedTitle by remember { mutableStateOf("") }
    var newSharedKind by remember { mutableStateOf("TASK") }
    var chatInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SpotlightBentoCard(borderBeamActive = true, cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioEyebrow("Espaço Compartilhado (2 Usuários + Expansão)")
                    if (spaces.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            spaces.forEach { sp ->
                                FilterChip(
                                    selected = activeSpace?.id == sp.id,
                                    onClick = { onSelectSpace(sp.id) },
                                    label = { Text("${sp.name} (${sp.memberUids.size})") }
                                )
                            }
                        }
                    }
                    if (activeSpace != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Código de convite: ${activeSpace.inviteCode}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Membros: ${activeSpace.memberNames.values.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { onCopy(activeSpace.inviteCode) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar código de convite")
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = newSpaceName, onValueChange = { newSpaceName = it }, label = { Text("Criar espaço") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = { if (newSpaceName.isNotBlank()) { onCreateSpace(newSpaceName); newSpaceName = "" } }) { Text("Criar") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = joinCode, onValueChange = { joinCode = it }, label = { Text("Entrar com código") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { if (joinCode.isNotBlank()) { onJoinSpace(joinCode); joinCode = "" } }) {
                            Icon(Icons.Rounded.GroupAdd, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Entrar")
                        }
                    }
                }
            }
        }

        if (activeSpace != null) {
            item {
                SpotlightBentoCard(cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioEyebrow("Listas & Tarefas Compartilhadas")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("TASK" to "Tarefa", "SHOPPING" to "Compras", "EVENT" to "Evento", "MEDIA" to "Assistir", "NOTE" to "Aviso").forEach { (k, lbl) ->
                                FilterChip(selected = newSharedKind == k, onClick = { newSharedKind = k }, label = { Text(lbl) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = newSharedTitle, onValueChange = { newSharedTitle = it }, label = { Text("Adicionar item compartilhado") }, singleLine = true, modifier = Modifier.weight(1f))
                            Button(onClick = {
                                if (newSharedTitle.isNotBlank()) {
                                    onAddSharedItem(SharedItem(kind = newSharedKind, title = newSharedTitle))
                                    newSharedTitle = ""
                                }
                            }) { Text("+") }
                        }
                    }
                }
            }

            items(sharedItems.filter { it.kind != "EXPENSE_SPLIT" }, key = { it.id }) { item ->
                SpotlightBentoCard(cornerRadius = 14.dp) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onToggleSharedItem(item) }) {
                            Icon(
                                imageVector = if (item.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Alternar item compartilhado",
                                tint = if (item.completed) StudioTheme.colors.sage else MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text("${item.kind} • por ${item.authorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteSharedItem(item.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remover")
                        }
                    }
                }
            }

            item {
                SpotlightBentoCard(cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioEyebrow("Chat Privado do Espaço (${messages.size})")
                        messages.takeLast(12).forEach { msg ->
                            val isMe = msg.senderUid == currentUid
                            Surface(
                                color = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(msg.senderName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    AssistChip(
                                        onClick = { onReactMessage(msg.id, if (msg.reaction == "❤️") "👍" else "❤️") },
                                        label = { Text(msg.reaction.ifBlank { "👍" }) }
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = chatInput, onValueChange = { chatInput = it }, label = { Text("Mensagem privada…") }, singleLine = true, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                if (chatInput.isNotBlank()) {
                                    onSendMessage(chatInput)
                                    chatInput = ""
                                }
                            }) {
                                Icon(Icons.Rounded.Send, contentDescription = "Enviar mensagem")
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}
