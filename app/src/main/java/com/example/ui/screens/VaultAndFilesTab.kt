package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import android.widget.Toast
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import coil.compose.AsyncImage
import com.example.domain.PasswordOptions
import com.example.domain.PdfAndExportTools
import com.example.security.VaultCrypto
import com.example.security.VaultEntry
import com.example.security.findActivity
import com.example.ui.VaultUiState
import com.example.ui.components.SpotlightBentoCard
import com.example.ui.components.StudioEyebrow
import com.example.ui.theme.StudioTheme
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultTabView(
    state: VaultUiState,
    vaultCrypto: VaultCrypto,
    onSetupPin: (String) -> Unit,
    onUnlockPin: (String) -> Unit,
    onBiometricSuccess: () -> Unit,
    onLockVault: () -> Unit,
    onSaveEntry: (VaultEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onUpdateOptions: (PasswordOptions) -> Unit,
    onRegeneratePwd: () -> Unit,
    onExportBackup: (String) -> Result<String>,
    onImportBackup: (String, String) -> Result<Int>,
    onCopy: (String) -> Unit
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    // Senhas vão para a área de transferência marcadas como sensíveis (sem prévia na tela)
    val copySecret: (String) -> Unit = { secret ->
        val clip = ClipData.newPlainText("Senha", secret)
        clip.description.extras = PersistableBundle().apply {
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
        Toast.makeText(context, "Senha copiada", Toast.LENGTH_SHORT).show()
    }
    var showAddDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupResultMsg by remember { mutableStateOf<String?>(null) }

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
                    StudioEyebrow("Gerador de Senhas Seguras")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.generatedPassword,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onRegeneratePwd) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Gerar nova senha")
                        }
                        IconButton(onClick = { copySecret(state.generatedPassword) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar senha")
                        }
                    }
                    LinearProgressIndicator(
                        progress = { state.passwordStrength.score },
                        color = StudioTheme.colors.sage,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Robustez: ${state.passwordStrength.label} (${state.passwordOptions.length} caracteres)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = state.passwordOptions.length.toFloat(),
                        onValueChange = { onUpdateOptions(state.passwordOptions.copy(length = it.toInt())) },
                        valueRange = 8f..32f
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.passwordOptions.includeUpper,
                            onClick = { onUpdateOptions(state.passwordOptions.copy(includeUpper = !state.passwordOptions.includeUpper)) },
                            label = { Text("A–Z") }
                        )
                        FilterChip(
                            selected = state.passwordOptions.includeLower,
                            onClick = { onUpdateOptions(state.passwordOptions.copy(includeLower = !state.passwordOptions.includeLower)) },
                            label = { Text("a–z") }
                        )
                        FilterChip(
                            selected = state.passwordOptions.includeDigits,
                            onClick = { onUpdateOptions(state.passwordOptions.copy(includeDigits = !state.passwordOptions.includeDigits)) },
                            label = { Text("0–9") }
                        )
                        FilterChip(
                            selected = state.passwordOptions.includeSymbols,
                            onClick = { onUpdateOptions(state.passwordOptions.copy(includeSymbols = !state.passwordOptions.includeSymbols)) },
                            label = { Text("!@#") }
                        )
                    }
                }
            }
        }

        if (!state.unlocked) {
            item {
                SpotlightBentoCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (state.hasPin) "Cofre Protegido (AES-256 Keystore)" else "Configurar PIN Mestre do Cofre",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it },
                            label = { Text(if (state.hasPin) "Digite seu PIN mestre" else "Crie um PIN mestre (mín. 4 dígitos)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("vault_pin_input")
                        )
                        if (state.statusMessage != null) {
                            Text(state.statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    if (state.hasPin) onUnlockPin(pinInput) else onSetupPin(pinInput)
                                    pinInput = ""
                                },
                                modifier = Modifier.weight(1f).testTag("vault_unlock_button")
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.hasPin) "Desbloquear" else "Criar PIN")
                            }
                            if (state.hasPin && vaultCrypto.isBiometricAvailable()) {
                                OutlinedButton(
                                    onClick = {
                                        val act = context.findActivity() as? FragmentActivity
                                        if (act != null) {
                                            vaultCrypto.authenticateBiometric(
                                                activity = act,
                                                onSuccess = onBiometricSuccess,
                                                onError = {}
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Biometria")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showAddDialog = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Nova Senha")
                    }
                    OutlinedButton(onClick = { showBackupDialog = true }) {
                        Text("Backup")
                    }
                    OutlinedButton(onClick = onLockVault) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Bloquear cofre")
                    }
                }
            }
            if (state.statusMessage != null) {
                item { Text(state.statusMessage, style = MaterialTheme.typography.labelMedium, color = StudioTheme.colors.sage) }
            }
            items(state.entries, key = { it.id }) { entry ->
                var reveal by remember { mutableStateOf(false) }
                SpotlightBentoCard(cornerRadius = 16.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.serviceName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("${entry.username} • ${entry.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { reveal = !reveal }) {
                                Icon(if (reveal) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Mostrar senha")
                            }
                            IconButton(onClick = { copySecret(entry.password) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar senha")
                            }
                            IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remover")
                            }
                        }
                        if (reveal) {
                            Text("Senha: ${entry.password}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            if (entry.url.isNotBlank()) Text("URL: ${entry.url}", style = MaterialTheme.typography.bodySmall)
                            if (entry.notes.isNotBlank()) Text("Obs: ${entry.notes}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }

    if (showAddDialog && state.unlocked) {
        var service by remember { mutableStateOf("") }
        var user by remember { mutableStateOf("") }
        var pwd by remember { mutableStateOf(state.generatedPassword) }
        var url by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Conta") }
        var showPwd by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Nova Credencial Criptografada") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = service, onValueChange = { service = it }, label = { Text("Serviço") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("Usuário / E-mail") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = pwd,
                        onValueChange = { pwd = it },
                        label = { Text("Senha") },
                        visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPwd = !showPwd }) {
                                Icon(if (showPwd) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Alternar visibilidade")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Categoria") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (service.isNotBlank() && pwd.isNotBlank()) {
                        onSaveEntry(VaultEntry(id = UUID.randomUUID().toString(), serviceName = service, username = user, password = pwd, url = url, category = cat))
                        showAddDialog = false
                    }
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancelar") } }
        )
    }

    if (showBackupDialog && state.unlocked) {
        var passphrase by remember { mutableStateOf("") }
        var backupPayload by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("Backup Criptografado do Cofre") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Frase-chave (mín. 6 caracteres)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = backupPayload,
                        onValueChange = { backupPayload = it },
                        label = { Text("JSON criptografado (exportar ou colar p/ importar)") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (backupResultMsg != null) {
                        Text(backupResultMsg.orEmpty(), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        onExportBackup(passphrase)
                            .onSuccess {
                                backupPayload = it
                                onCopy(it)
                                backupResultMsg = "Backup gerado e copiado!"
                            }
                            .onFailure { backupResultMsg = it.localizedMessage }
                    }) { Text("Exportar") }
                    Button(onClick = {
                        onImportBackup(backupPayload, passphrase)
                            .onSuccess { count -> backupResultMsg = "$count item(ns) restaurados!" }
                            .onFailure { backupResultMsg = it.localizedMessage }
                    }) { Text("Importar") }
                }
            },
            dismissButton = { TextButton(onClick = { showBackupDialog = false }) { Text("Fechar") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilesAndPdfTabView(
    onCopy: (String) -> Unit
) {
    val context = LocalContext.current
    var pdfPageCount by remember { mutableIntStateOf(0) }
    var pdfPageIndex by remember { mutableIntStateOf(0) }
    var pdfBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var currentPdfUri by remember { mutableStateOf<Uri?>(null) }
    var extractedText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var newPdfTitle by remember { mutableStateOf("Documento Central") }
    var newPdfBody by remember { mutableStateOf("") }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            currentPdfUri = uri
            pdfPageIndex = 0
            val info = PdfAndExportTools.renderPdfPreview(context, uri, 0)
            if (info != null) {
                pdfPageCount = info.pageCount
                pdfBitmap = info.firstPageBitmap
            }
        }
    }

    val textPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            extractedText = PdfAndExportTools.readTextFromUri(context, uri) ?: "Não foi possível ler este arquivo."
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        selectedImageUri = uri
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SpotlightBentoCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioEyebrow("Leitor de PDF & Documentos")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Abrir PDF")
                        }
                        OutlinedButton(onClick = { textPicker.launch(arrayOf("text/*", "application/json")) }) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Ler TXT/CSV/JSON")
                        }
                        OutlinedButton(onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Text("Visualizar Imagem")
                        }
                    }

                    if (pdfBitmap != null) {
                        Text("Página ${pdfPageIndex + 1} de $pdfPageCount", style = MaterialTheme.typography.labelMedium)
                        Image(
                            bitmap = pdfBitmap!!.asImageBitmap(),
                            contentDescription = "Prévia da página PDF",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(
                                onClick = {
                                    val uri = currentPdfUri ?: return@AssistChip
                                    if (pdfPageIndex > 0) {
                                        pdfPageIndex--
                                        pdfBitmap = PdfAndExportTools.renderPdfPreview(context, uri, pdfPageIndex)?.firstPageBitmap
                                    }
                                },
                                label = { Text("Anterior") }
                            )
                            AssistChip(
                                onClick = {
                                    val uri = currentPdfUri ?: return@AssistChip
                                    if (pdfPageIndex + 1 < pdfPageCount) {
                                        pdfPageIndex++
                                        pdfBitmap = PdfAndExportTools.renderPdfPreview(context, uri, pdfPageIndex)?.firstPageBitmap
                                    }
                                },
                                label = { Text("Próxima") }
                            )
                        }
                    }

                    if (selectedImageUri != null) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Imagem selecionada",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    if (extractedText.isNotBlank()) {
                        Text(extractedText.take(1200), style = MaterialTheme.typography.bodySmall)
                        AssistChip(onClick = { onCopy(extractedText) }, label = { Text("Copiar texto extraído") })
                    }
                }
            }
        }

        item {
            SpotlightBentoCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioEyebrow("Criador Rápido de PDF")
                    OutlinedTextField(value = newPdfTitle, onValueChange = { newPdfTitle = it }, label = { Text("Título do PDF") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newPdfBody, onValueChange = { newPdfBody = it }, label = { Text("Conteúdo do documento") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (newPdfBody.isNotBlank()) {
                                val uri = PdfAndExportTools.exportTextPdf(context, newPdfTitle, newPdfBody.lines(), "central_pdf")
                                PdfAndExportTools.shareUri(context, uri, "application/pdf", "Compartilhar PDF gerado")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Gerar e Compartilhar PDF")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(32.dp)) }
    }
}
