package com.rafto.app.export

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.rafto.app.data.local.entity.DailyClosingEntity
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    fun generatePdfReport(context: Context, fileName: String, title: String, lines: List<String>): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            textSize = 18f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            textSize = 12f
        }

        var y = 50f
        canvas.drawText("RAFTO — $title", 40f, y, titlePaint)
        y += 28f
        lines.forEach { line ->
            if (y > 800f) return@forEach
            canvas.drawText(line, 40f, y, bodyPaint)
            y += 20f
        }
        doc.finishPage(page)

        val outDir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(outDir, fileName)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun generateDailyClosingPdf(context: Context, closing: DailyClosingEntity): File {
        val lines = listOf(
            "Date: ${closing.closingDate}",
            "Closed By: ${closing.closedByName} (${closing.closedByRole.name})",
            "--------------------------------------------------",
            "Total Trips: ${closing.totalTrips}",
            "Total Kilometres: ${closing.totalKm} km",
            "Total Trip Income: Rs. ${closing.totalTripIncome.toInt()}",
            "Total Advance Received: Rs. ${closing.totalAdvance.toInt()}",
            "Total Remaining Due: Rs. ${closing.totalRemaining.toInt()}",
            "--------------------------------------------------",
            "Diesel Expense: Rs. ${closing.dieselExpense.toInt()}",
            "Toll & Parking Expense: Rs. ${closing.tollParkingExpense.toInt()}",
            "Other Expenses: Rs. ${closing.otherExpense.toInt()}",
            "--------------------------------------------------",
            "Cash Received: Rs. ${closing.cashReceived.toInt()}",
            "Online (UPI/Bank) Received: Rs. ${closing.onlineReceived.toInt()}",
            "Cash Expenses: Rs. ${closing.cashExpense.toInt()}",
            "Operating Balance: Rs. ${closing.operatingBalance.toInt()}"
        )
        return generatePdfReport(context, "Rafto_DailyClosing_${closing.closingDate}.pdf", "Daily Closing Summary", lines)
    }

    fun generateCsvExcelReport(context: Context, fileName: String, headers: List<String>, rows: List<List<String>>): File {
        val outDir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(outDir, fileName)
        file.bufferedWriter().use { writer ->
            writer.appendLine(headers.joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" })
            rows.forEach { row ->
                writer.appendLine(row.joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" })
            }
        }
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }
}
