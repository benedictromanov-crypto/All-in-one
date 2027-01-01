package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FinanceRecord
import com.example.data.SharedItem
import com.example.data.SharedSpace
import com.example.data.UiState
import com.example.domain.PdfAndExportTools
import com.example.ui.components.SpotlightBentoCard
import com.example.ui.components.StudioEyebrow
import com.example.ui.theme.StudioTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class FinanceTab(val label: String) {
    OVERVIEW("Resumo & Relatórios"),
    LEDGER("Receitas, Despesas & Contas"),
    GOALS_SUBS("Metas & Assinaturas"),
    SPLIT("Divisão 2 Usuários")
}

@Composable
fun FinanceScreen(
    transactionsState: UiState<List<FinanceRecord>>,
    sharedItemsState: UiState<List<SharedItem>>,
    activeSpace: SharedSpace?,
    onAddTransaction: (FinanceRecord) -> Unit,
    onTogglePaid: (FinanceRecord) -> Unit,
    onAddGoalDeposit: (FinanceRecord, Double) -> Unit,
    onLogSubscriptionExpense: (FinanceRecord) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onAddSharedSplit: (SharedItem) -> Unit,
    onSettleSharedSplit: (SharedItem) -> Unit
) {
    var activeTab by remember { mutableStateOf(FinanceTab.OVERVIEW) }
    var showCreateDialog by remember { mutableStateOf(false) }
    val items = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val sharedSplits = ((sharedItemsState as? UiState.Success)?.data ?: emptyList()).filter { it.kind == "EXPENSE_SPLIT" }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("finance_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Novo lançamento financeiro")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = activeTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                edgePadding = 12.dp
            ) {
                FinanceTab.entries.forEach { tab ->
                    Tab(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        text = { Text(tab.label, maxLines = 1) }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                when (activeTab) {
                    FinanceTab.OVERVIEW -> FinanceOverviewTab(items = items)
                    FinanceTab.LEDGER -> FinanceLedgerTab(
                        items = items.filter { it.kind in setOf("INCOME", "EXPENSE", "BILL") },
                        onTogglePaid = onTogglePaid,
                        onDelete = onDeleteTransaction
                    )
                    FinanceTab.GOALS_SUBS -> FinanceGoalsAndSubsTab(
                        items = items.filter { it.kind in setOf("GOAL", "SUBSCRIPTION", "BUDGET") },
                        allExpenses = items.filter { it.kind == "EXPENSE" },
                        onAddGoalDeposit = onAddGoalDeposit,
                        onLogSubscription = onLogSubscriptionExpense,
                        onDelete = onDeleteTransaction
                    )
                    FinanceTab.SPLIT -> FinanceSplitTab(
                        activeSpace = activeSpace,
                        splits = sharedSplits,
                        onSettle = onSettleSharedSplit
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateFinanceDialog(
            isSplitTab = activeTab == FinanceTab.SPLIT,
            activeSpace = activeSpace,
            onDismiss = { showCreateDialog = false },
            onSaveTx = { onAddTransaction(it); showCreateDialog = false },
            onSaveSplit = { onAddSharedSplit(it); showCreateDialog = false }
        )
    }
}

@Composable
private fun FinanceOverviewTab(items: List<FinanceRecord>) {
    val context = LocalContext.current
    val income = items.filter { it.kind == "INCOME" }.sumOf { it.amount }
    val expense = items.filter { it.kind == "EXPENSE" || (it.kind == "BILL" && it.paid) }.sumOf { it.amount }
    val pendingBills = items.filter { it.kind == "BILL" && !it.paid }.sumOf { it.amount }
    val balance = income - expense

    val categoryTotals = remember(items) {
        items.filter { it.kind == "EXPENSE" }
            .groupBy { it.category.ifBlank { "Geral" } }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .take(6)
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val sageColor = StudioTheme.colors.sage
    val roseColor = MaterialTheme.colorScheme.error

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
                    StudioEyebrow("Balanço Geral")
                    Text(
                        text = "R$ ${money(balance)}",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (balance >= 0) sageColor else roseColor
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Receitas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("R$ ${money(income)}", style = MaterialTheme.typography.titleMedium, color = sageColor)
                        }
                        Column {
                            Text("Despesas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("R$ ${money(expense)}", style = MaterialTheme.typography.titleMedium, color = roseColor)
                        }
                        Column {
                            Text("Contas Pendentes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("R$ ${money(pendingBills)}", style = MaterialTheme.typography.titleMedium, color = StudioTheme.colors.brass)
                        }
                    }
                }
            }
        }

        item {
            SpotlightBentoCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioEyebrow("Comparativo Receitas vs Despesas")
                    val maxVal = maxOf(income, expense, 1.0)
                    Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                        val barH = 26.dp.toPx()
                        val inW = ((income / maxVal).toFloat().coerceIn(0f, 1f)) * size.width
                        val exW = ((expense / maxVal).toFloat().coerceIn(0f, 1f)) * size.width
                        drawRoundRect(
                            color = sageColor,
                            topLeft = Offset(0f, 8.dp.toPx()),
                            size = Size(inW.coerceAtLeast(8f), barH),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawRoundRect(
                            color = roseColor,
                            topLeft = Offset(0f, 48.dp.toPx()),
                            size = Size(exW.coerceAtLeast(8f), barH),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }
                }
            }
        }

        if (categoryTotals.isNotEmpty()) {
            item {
                SpotlightBentoCard(cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioEyebrow("Despesas por Categoria")
                        val maxCat = categoryTotals.maxOf { it.value }.coerceAtLeast(1.0)
                        categoryTotals.forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(entry.key, style = MaterialTheme.typography.bodySmall)
                                Text("R$ ${money(entry.value)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                            LinearProgressIndicator(
                                progress = { (entry.value / maxCat).toFloat().coerceIn(0f, 1f) },
                                color = primaryColor,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val uri = PdfAndExportTools.exportFinanceCsv(context, items)
                        PdfAndExportTools.shareUri(context, uri, "text/csv", "Exportar CSV Financeiro")
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Exportar CSV")
                }

                Button(
                    onClick = {
                        val lines = listOf(
                            "Receitas: R$ ${money(income)}",
                            "Despesas: R$ ${money(expense)}",
                            "Saldo: R$ ${money(balance)}",
                            "Contas a pagar: R$ ${money(pendingBills)}",
                            "----------------------------------------"
                        ) + items.map { "${it.kind} | ${it.title} | ${it.category} | R$ ${money(it.amount)}" }
                        val uri = PdfAndExportTools.exportTextPdf(context, "Relatorio Financeiro Central", lines, "financas")
                        PdfAndExportTools.shareUri(context, uri, "application/pdf", "Exportar PDF Financeiro")
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Exportar PDF")
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinanceLedgerTab(
    items: List<FinanceRecord>,
    onTogglePaid: (FinanceRecord) -> Unit,
    onDelete: (String) -> Unit
) {
    var filter by remember { mutableStateOf("TODOS") }
    val fmt = remember { SimpleDateFormat("dd/MM/yy", Locale.getDefault()) }
    val filtered = when (filter) {
        "RECEITAS" -> items.filter { it.kind == "INCOME" }
        "DESPESAS" -> items.filter { it.kind == "EXPENSE" }
        "CONTAS" -> items.filter { it.kind == "BILL" }
        else -> items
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
                listOf("TODOS", "RECEITAS", "DESPESAS", "CONTAS").forEach { f ->
                    FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f) })
                }
            }
        }
        items(filtered, key = { it.id }) { tx ->
            SpotlightBentoCard(cornerRadius = 16.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (tx.kind == "BILL") {
                        IconButton(onClick = { onTogglePaid(tx) }) {
                            Icon(
                                imageVector = if (tx.paid) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Marcar conta paga",
                                tint = if (tx.paid) StudioTheme.colors.sage else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tx.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${tx.category} • ${tx.paymentMethod.ifBlank { tx.source }} • ${fmt.format(Date(tx.dateMillis.takeIf { it > 0 } ?: System.currentTimeMillis()))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${if (tx.kind == "INCOME") "+" else "-"}R$ ${money(tx.amount)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (tx.kind == "INCOME") StudioTheme.colors.sage else MaterialTheme.colorScheme.error
                    )
                    IconButton(onClick = { onDelete(tx.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Excluir")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun FinanceGoalsAndSubsTab(
    items: List<FinanceRecord>,
    allExpenses: List<FinanceRecord>,
    onAddGoalDeposit: (FinanceRecord, Double) -> Unit,
    onLogSubscription: (FinanceRecord) -> Unit,
    onDelete: (String) -> Unit
) {
    var depositTarget by remember { mutableStateOf<FinanceRecord?>(null) }
    val budgets = items.filter { it.kind == "BUDGET" }
    val goals = items.filter { it.kind == "GOAL" }
    val subs = items.filter { it.kind == "SUBSCRIPTION" }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (budgets.isNotEmpty()) {
            item { StudioEyebrow("Orçamentos Mensais") }
            items(budgets, key = { it.id }) { b ->
                val spent = allExpenses.filter { it.category.equals(b.category, ignoreCase = true) }.sumOf { it.amount }
                val limit = b.limitAmount.takeIf { it > 0 } ?: b.amount.coerceAtLeast(1.0)
                SpotlightBentoCard(cornerRadius = 16.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${b.title} (${b.category})", style = MaterialTheme.typography.titleSmall)
                            IconButton(onClick = { onDelete(b.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Remover orçamento") }
                        }
                        LinearProgressIndicator(progress = { (spent / limit).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        Text("Gasto: R$ ${money(spent)} / Limite: R$ ${money(limit)}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item { StudioEyebrow("Metas de Economia (${goals.size})") }
        items(goals, key = { it.id }) { g ->
            val target = g.targetAmount.coerceAtLeast(1.0)
            SpotlightBentoCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(g.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("R$ ${money(g.amount)} de R$ ${money(target)}", style = MaterialTheme.typography.bodySmall)
                        }
                        AssistChip(onClick = { depositTarget = g }, label = { Text("+ Depósito") })
                        IconButton(onClick = { onDelete(g.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Remover meta") }
                    }
                    LinearProgressIndicator(progress = { (g.amount / target).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item { StudioEyebrow("Assinaturas (${subs.size})") }
        items(subs, key = { it.id }) { s ->
            SpotlightBentoCard(cornerRadius = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("R$ ${money(s.amount)} • ${s.recurrence}", style = MaterialTheme.typography.bodySmall)
                    }
                    AssistChip(
                        onClick = { onLogSubscription(s) },
                        label = { Text("Lançar") },
                        leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null) }
                    )
                    IconButton(onClick = { onDelete(s.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Remover assinatura") }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (depositTarget != null) {
        var amountStr by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { depositTarget = null },
            title = { Text("Registrar depósito em ${depositTarget?.title}") },
            text = {
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Valor (R$)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val v = amountStr.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val target = depositTarget
                    if (target != null && v > 0) onAddGoalDeposit(target, v)
                    depositTarget = null
                }) { Text("Confirmar") }
            },
            dismissButton = { TextButton(onClick = { depositTarget = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun FinanceSplitTab(
    activeSpace: SharedSpace?,
    splits: List<SharedItem>,
    onSettle: (SharedItem) -> Unit
) {
    val pendingTotal = splits.filter { !it.settled }.sumOf { it.amount * (1.0 - it.splitRatio / 100.0) }
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SpotlightBentoCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioEyebrow("Divisão Compartilhada")
                    if (activeSpace == null) {
                        Text(
                            "Crie ou entre em um Espaço Compartilhado na aba Central para dividir despesas entre os 2 usuários.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Text("Espaço: ${activeSpace.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Total pendente de acerto: R$ ${money(pendingTotal)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioTheme.colors.brass
                        )
                    }
                }
            }
        }
        items(splits, key = { it.id }) { sp ->
            SpotlightBentoCard(cornerRadius = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSettle(sp) }) {
                        Icon(
                            imageVector = if (sp.settled) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Marcar acertado",
                            tint = if (sp.settled) StudioTheme.colors.sage else StudioTheme.colors.brass
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Pago por ${sp.paidByName} • ${sp.splitMode} (${sp.splitRatio.toInt()}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("R$ ${money(sp.amount)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateFinanceDialog(
    isSplitTab: Boolean,
    activeSpace: SharedSpace?,
    onDismiss: () -> Unit,
    onSaveTx: (FinanceRecord) -> Unit,
    onSaveSplit: (SharedItem) -> Unit
) {
    var kind by remember { mutableStateOf(if (isSplitTab && activeSpace != null) "SPLIT" else "EXPENSE") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Casa") }
    var amountStr by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("PIX") }
    var splitRatioStr by remember { mutableStateOf("50") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo Lançamento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val options = mutableListOf(
                        "INCOME" to "Receita",
                        "EXPENSE" to "Despesa",
                        "BILL" to "Conta",
                        "GOAL" to "Meta",
                        "SUBSCRIPTION" to "Assinatura",
                        "BUDGET" to "Orçamento"
                    )
                    if (activeSpace != null) options += "SPLIT" to "Dividir 2P"
                    options.forEach { (k, lbl) ->
                        FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título / Descrição") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text(if (kind == "GOAL") "Meta desejada (R$)" else if (kind == "BUDGET") "Limite mensal (R$)" else "Valor (R$)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoria") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (kind == "SPLIT") {
                    OutlinedTextField(
                        value = splitRatioStr,
                        onValueChange = { splitRatioStr = it },
                        label = { Text("% de sua parte (ex: 50)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text("Pagamento / Origem") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountStr.replace(",", ".").toDoubleOrNull() ?: 0.0
                if (title.isNotBlank() && amt > 0.0) {
                    if (kind == "SPLIT") {
                        val ratio = splitRatioStr.toDoubleOrNull()?.coerceIn(1.0, 99.0) ?: 50.0
                        onSaveSplit(
                            SharedItem(
                                kind = "EXPENSE_SPLIT",
                                title = title,
                                category = category,
                                amount = amt,
                                splitMode = if (ratio == 50.0) "EQUAL" else "PROPORTIONAL",
                                splitRatio = ratio
                            )
                        )
                    } else {
                        onSaveTx(
                            FinanceRecord(
                                kind = kind,
                                title = title,
                                category = category,
                                amount = if (kind == "GOAL") 0.0 else amt,
                                targetAmount = if (kind == "GOAL") amt else 0.0,
                                limitAmount = if (kind == "BUDGET") amt else 0.0,
                                dateMillis = System.currentTimeMillis(),
                                paymentMethod = method,
                                source = method,
                                paid = kind != "BILL" && kind != "GOAL",
                                recurrence = if (kind == "SUBSCRIPTION") "MONTHLY" else "NONE",
                                dueMillis = System.currentTimeMillis() + 5L * 86_400_000L
                            )
                        )
                    }
                }
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

private fun money(v: Double): String = String.format(Locale("pt", "BR"), "%,.2f", v)
