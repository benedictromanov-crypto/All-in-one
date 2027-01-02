package com.example.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.CalculatorSpec
import com.example.domain.CalculatorSpecs

internal data class ToolItem(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val icon: ImageVector
)

private const val TEXT = "Texto e dados"
private const val SAFE = "Arquivos e segurança"

internal fun toolCatalog(specs: List<CalculatorSpec>): List<ToolItem> {
    val main = listOf(
        ToolItem("calc", "Calculadora", "Básica e científica, com histórico", CalculatorSpecs.MATH, Icons.Rounded.Calculate),
        ToolItem("converter", "Conversor", "${com.example.domain.UnitCategory.entries.size} tipos de unidades", CalculatorSpecs.MATH, Icons.Rounded.SwapHoriz),
        ToolItem("timer", "Cronômetro", "Temporizador, foco e voltas", CalculatorSpecs.TIME, Icons.Rounded.Timer),
        ToolItem("worldclock", "Relógio mundial", "Hora em 9 cidades", CalculatorSpecs.TIME, Icons.Rounded.Public),
        ToolItem("torch", "Lanterna", "Liga o flash da câmera", CalculatorSpecs.DAILY, Icons.Rounded.FlashlightOn),
        ToolItem("level", "Nível", "Confere se está nivelado", CalculatorSpecs.DAILY, Icons.Rounded.Straighten),
        ToolItem("counter", "Contador", "Conta pessoas, voltas, itens", CalculatorSpecs.DAILY, Icons.Rounded.Exposure),
        ToolItem("draw", "Sorteios", "Dado, moeda, opções e UUID", CalculatorSpecs.DAILY, Icons.Rounded.Casino),
        ToolItem("qr", "QR Code", "Gerar sem internet", TEXT, Icons.Rounded.QrCode2),
        ToolItem("text", "Texto", "Contar, ordenar, JSON e Base64", TEXT, Icons.Rounded.TextFields),
        ToolItem("color", "Cores e régua", "HEX, RGB e régua em cm", TEXT, Icons.Rounded.Palette),
        ToolItem("bases", "Bases numéricas", "Binário, octal, decimal e hex", TEXT, Icons.Rounded.Numbers),
        ToolItem("roman", "Números romanos", "Converte nos dois sentidos", TEXT, Icons.Rounded.Tune),
        ToolItem("hash", "Hash", "SHA-256, SHA-1, SHA-512 e MD5", TEXT, Icons.Rounded.Fingerprint),
        ToolItem("vault", "Cofre", "Senhas criptografadas e gerador", SAFE, Icons.Rounded.Key),
        ToolItem("files", "Arquivos e PDF", "Ler e criar PDF", SAFE, Icons.Rounded.Folder),
        ToolItem("ai", "IA Central", "Resumir, traduzir e criar tarefas", SAFE, Icons.Rounded.AutoAwesome)
    )
    val calculators = specs.map {
        val icon = when (it.group) {
            CalculatorSpecs.FINANCE -> Icons.Rounded.Payments
            CalculatorSpecs.TIME -> Icons.Rounded.Schedule
            else -> Icons.Rounded.Calculate
        }
        ToolItem(it.id, it.title, it.description, it.group, icon)
    }
    val order = listOf(CalculatorSpecs.MATH, CalculatorSpecs.FINANCE, CalculatorSpecs.TIME, CalculatorSpecs.DAILY, TEXT, SAFE)
    return (main + calculators).sortedBy { order.indexOf(it.category) }
}
