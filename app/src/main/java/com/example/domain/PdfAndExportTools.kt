package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import com.example.data.FinanceRecord
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PdfPreviewInfo(
    val pageCount: Int,
    val firstPageBitmap: Bitmap?
)

object PdfAndExportTools {

    private fun exportsDir(context: Context): File {
        return File(context.cacheDir, "exports").apply { mkdirs() }
    }

    fun exportFinanceCsv(context: Context, items: List<FinanceRecord>): Uri {
        val file = File(exportsDir(context), "central_financas_${System.currentTimeMillis()}.csv")
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val sb = StringBuilder("Tipo,Titulo,Categoria,Valor,Pago,Data,Metodo,Descricao\n")
        for (item in items) {
            val dateStr = fmt.format(Date(item.dateMillis.takeIf { it > 0 } ?: System.currentTimeMillis()))
            sb.append(csvEsc(item.kind)).append(',')
                .append(csvEsc(item.title)).append(',')
                .append(csvEsc(item.category)).append(',')
                .append(String.format(Locale.US, "%.2f", item.amount)).append(',')
                .append(if (item.paid) "Sim" else "Nao").append(',')
                .append(dateStr).append(',')
                .append(csvEsc(item.paymentMethod)).append(',')
                .append(csvEsc(item.description)).append('\n')
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun exportTextPdf(context: Context, title: String, lines: List<String>, filenamePrefix: String = "central_doc"): Uri {
        val file = File(exportsDir(context), "${filenamePrefix}_${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val titlePaint = Paint().apply {
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            textSize = 11.5f
            isAntiAlias = true
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 56f
        canvas.drawText(title.take(60), 40f, y, titlePaint)
        y += 28f

        val wrappedLines = lines.flatMap { raw ->
            wrapText(raw, 78)
        }
        for (line in wrappedLines) {
            if (y > pageHeight - 48f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
            canvas.drawText(line, 40f, y, bodyPaint)
            y += 17f
        }
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun shareUri(context: Context, uri: Uri, mimeType: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun renderPdfPreview(context: Context, uri: Uri, pageIndex: Int = 0): PdfPreviewInfo? {
        return try {
            val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
            pfd.use {
                val renderer = PdfRenderer(it)
                renderer.use { pdf ->
                    val count = pdf.pageCount
                    if (count <= 0) return PdfPreviewInfo(0, null)
                    val safeIdx = pageIndex.coerceIn(0, count - 1)
                    val page = pdf.openPage(safeIdx)
                    page.use { p ->
                        // Mesma escala nos dois eixos para não distorcer a página
                        val scale = minOf(2f, 1400f / p.width, 1900f / p.height)
                        val bmp = Bitmap.createBitmap(
                            (p.width * scale).toInt().coerceAtLeast(1),
                            (p.height * scale).toInt().coerceAtLeast(1),
                            Bitmap.Config.ARGB_8888
                        )
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        PdfPreviewInfo(count, bmp)
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun readTextFromUri(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = CharArray(24_000)
                val reader = stream.bufferedReader()
                var total = 0
                while (total < buffer.size) {
                    val read = reader.read(buffer, total, buffer.size - total)
                    if (read < 0) break
                    total += read
                }
                String(buffer, 0, total)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun csvEsc(raw: String): String {
        val clean = raw.replace("\"", "\"\"")
        return "\"$clean\""
    }
}
