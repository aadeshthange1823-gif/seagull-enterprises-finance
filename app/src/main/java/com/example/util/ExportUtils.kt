package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.DateUtils
import com.example.model.Agreement
import com.example.model.COMPANY_CONTACT
import com.example.model.COMPANY_NAME
import com.example.model.COMPANY_PUBLIC_NAME
import com.example.model.FinanceCategory
import com.example.model.PaymentMode
import com.example.model.PaymentRecord
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ExportUtils {
    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f

    private fun exportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    private fun safeFileName(base: String, ext: String): String {
        val cleaned = base.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(50).ifBlank { "seagull_doc" }
        return "${cleaned}_${System.currentTimeMillis()}.$ext"
    }

    fun generateTextDocumentPdf(
        context: Context,
        fileBaseName: String,
        docTitle: String,
        subtitle: String,
        bodyLines: List<String>,
        footerLine: String = "Prepared by $COMPANY_NAME · $COMPANY_PUBLIC_NAME · $COMPANY_CONTACT"
    ): Result<File> {
        return try {
            val pdf = PdfDocument()
            val navyPaint = Paint().apply { color = Color.rgb(10, 36, 63) }
            val goldPaint = Paint().apply { color = Color.rgb(201, 155, 43); strokeWidth = 2f }
            val headerPaint = Paint().apply {
                color = Color.WHITE
                textSize = 15f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val subHeaderPaint = Paint().apply {
                color = Color.rgb(245, 230, 179)
                textSize = 10f
                isAntiAlias = true
            }
            val titlePaint = Paint().apply {
                color = Color.rgb(10, 36, 63)
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(24, 38, 56)
                textSize = 10.5f
                isAntiAlias = true
            }
            val footerPaint = Paint().apply {
                color = Color.rgb(100, 114, 132)
                textSize = 8.5f
                isAntiAlias = true
            }

            val wrapped = mutableListOf<String>()
            val maxTextWidth = PAGE_WIDTH - MARGIN * 2
            bodyLines.forEach { rawLine ->
                if (rawLine.isEmpty()) {
                    wrapped.add("")
                } else {
                    wrapped.addAll(wrapText(rawLine, bodyPaint, maxTextWidth))
                }
            }

            var pageNum = 1
            var lineIdx = 0
            while (lineIdx < wrapped.size || pageNum == 1) {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
                val page = pdf.startPage(pageInfo)
                val c = page.canvas

                // Navy letterhead header
                c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 84f, navyPaint)
                c.drawRect(0f, 84f, PAGE_WIDTH.toFloat(), 87f, goldPaint)
                c.drawText(COMPANY_NAME, MARGIN, 36f, headerPaint)
                c.drawText("$COMPANY_PUBLIC_NAME  |  Contact: $COMPANY_CONTACT", MARGIN, 58f, subHeaderPaint)

                var y = 116f
                if (pageNum == 1) {
                    c.drawText(docTitle, MARGIN, y, titlePaint)
                    y += 18f
                    if (subtitle.isNotBlank()) {
                        c.drawText(subtitle, MARGIN, y, footerPaint)
                        y += 12f
                    }
                    c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, goldPaint)
                    y += 22f
                }

                while (lineIdx < wrapped.size && y < PAGE_HEIGHT - 56f) {
                    val line = wrapped[lineIdx]
                    if (line.isNotEmpty()) {
                        c.drawText(line, MARGIN, y, bodyPaint)
                    }
                    y += 15.5f
                    lineIdx++
                }

                c.drawLine(MARGIN, PAGE_HEIGHT - 38f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 38f, goldPaint)
                c.drawText(footerLine, MARGIN, PAGE_HEIGHT - 22f, footerPaint)
                c.drawText("Page $pageNum", PAGE_WIDTH - MARGIN - 40f, PAGE_HEIGHT - 22f, footerPaint)

                pdf.finishPage(page)
                pageNum++
                if (lineIdx >= wrapped.size) break
            }

            val outFile = File(exportsDir(context), safeFileName(fileBaseName, "pdf"))
            FileOutputStream(outFile).use { pdf.writeTo(it) }
            pdf.close()
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun generateAgreementPdf(context: Context, agreement: Agreement): Result<File> {
        val cat = FinanceCategory.fromRaw(agreement.category).label
        val lines = buildList {
            add("Customer Name: ${agreement.customerName}")
            add("Mobile Number: ${agreement.mobile}")
            add("Finance Category: $cat")
            if (agreement.vehicleNumber.isNotBlank()) add("Vehicle Number: ${agreement.vehicleNumber}")
            add("Agreement Date: ${DateUtils.formatDateKey(agreement.agreementDateKey)}")
            add("Prepared By: ${agreement.employeeName}")
            add("")
            addAll(agreement.renderedText.lines())
            add("")
            add("")
            add("__________________________                    __________________________")
            add("Customer Signature                            Authorized Signatory")
        }
        return generateTextDocumentPdf(
            context = context,
            fileBaseName = "Agreement_${agreement.customerName}",
            docTitle = agreement.draftTitle.ifBlank { "Finance Agreement" },
            subtitle = "Date: ${DateUtils.formatDateKey(agreement.agreementDateKey)}  ·  $cat",
            bodyLines = lines
        )
    }

    fun generatePaymentReceiptPdf(context: Context, payment: PaymentRecord): Result<File> {
        val mode = PaymentMode.fromRaw(payment.paymentMode).label
        val lines = buildList {
            add("RECEIPT NO: ${payment.receiptNo}")
            add("PAYMENT DATE: ${DateUtils.formatDateKey(payment.paymentDateKey)}")
            add("VERIFICATION STATUS: ${payment.verificationStatus}")
            add("")
            add("Received With Thanks From: ${payment.customerName}")
            add("Customer Mobile: ${payment.mobile}")
            add("Amount Received: Rs. ${String.format("%.2f", payment.amountReceived)}")
            add("Payment Mode: $mode")
            if (payment.referenceNo.isNotBlank()) add("Reference / UTR No: ${payment.referenceNo}")
            if (payment.notes.isNotBlank()) add("Notes: ${payment.notes}")
            add("")
            add("Recorded By: ${payment.employeeName}")
            if (payment.verifiedByName.isNotBlank()) add("Verified By: ${payment.verifiedByName}")
            add("")
            add("Note: This receipt acknowledges payment received under company records. No automatic EMI or interest calculation is applied.")
            add("")
            add("")
            add("__________________________                    __________________________")
            add("Customer Copy                                 For $COMPANY_NAME")
        }
        return generateTextDocumentPdf(
            context = context,
            fileBaseName = "Receipt_${payment.receiptNo}",
            docTitle = "PAYMENT RECEIPT",
            subtitle = "Official Acknowledgement · Receipt #${payment.receiptNo}",
            bodyLines = lines
        )
    }

    fun generateCsvFile(
        context: Context,
        fileBaseName: String,
        headers: List<String>,
        rows: List<List<String>>
    ): Result<File> {
        return try {
            val sb = StringBuilder()
            sb.append('\uFEFF') // UTF-8 BOM for clean Excel opening
            sb.appendLine(headers.joinToString(",") { escapeCsv(it) })
            rows.forEach { row ->
                sb.appendLine(row.joinToString(",") { escapeCsv(it) })
            }
            val file = File(exportsDir(context), safeFileName(fileBaseName, "csv"))
            file.writeText(sb.toString(), Charsets.UTF_8)
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun generateJsonFile(context: Context, fileBaseName: String, json: String): Result<File> {
        return try {
            val file = File(exportsDir(context), safeFileName(fileBaseName, "json"))
            file.writeText(json, Charsets.UTF_8)
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    private fun escapeCsv(value: String): String {
        val safe = value.replace("\"", "\"\"")
        return "\"$safe\""
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        val words = text.split(Regex("\\s+"))
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) result.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) result.add(current)
        return result
    }
}
