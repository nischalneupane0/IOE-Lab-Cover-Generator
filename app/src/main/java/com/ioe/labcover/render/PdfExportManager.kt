package com.ioe.labcover.render

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.ioe.labcover.model.CoverUiState
import com.ioe.labcover.util.SavedCoversRepository
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

/**
 * Handles native vector A4 PDF generation, Android PrintManager integration,
 * MediaStore Downloads saving, and FileProvider sharing.
 */
object PdfExportManager {

    fun buildFileName(state: CoverUiState): String {
        val rawBase = when {
            state.title.isNotBlank() -> state.title.trim()
            !state.hideLabNumber && state.labNumber.isNotBlank() -> "Lab_${state.labNumber.trim()}_Cover"
            else -> "Lab_Report_Cover"
        }
        val sanitized = rawBase
            .replace(Regex("[^A-Za-z0-9_\\- ]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .take(48)
            .ifBlank { "Lab_Report_Cover" }
        return "$sanitized.pdf"
    }

    /**
     * Writes a crisp, single-page A4 vector PDF (595 x 842 pt) directly into [outputStream].
     */
    fun writePdfToStream(
        renderer: CoverRenderer,
        state: CoverUiState,
        emblem: Bitmap?,
        outputStream: OutputStream
    ) {
        val pdfDocument = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(
                CoverRenderer.PDF_WIDTH_INT,
                CoverRenderer.PDF_HEIGHT_INT,
                1
            ).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas
            val scaleX = CoverRenderer.PDF_WIDTH_INT / CoverRenderer.PAGE_WIDTH
            val scaleY = CoverRenderer.PDF_HEIGHT_INT / CoverRenderer.PAGE_HEIGHT
            canvas.save()
            canvas.scale(scaleX, scaleY)
            renderer.draw(canvas, state, emblem)
            canvas.restore()
            pdfDocument.finishPage(page)
            pdfDocument.writeTo(outputStream)
        } finally {
            pdfDocument.close()
        }
    }

    /**
     * Saves the A4 PDF to Downloads/LabCovers/ (API 29+ via MediaStore, API 24-28 via public Downloads).
     */
    fun saveToDownloads(
        context: Context,
        renderer: CoverRenderer,
        state: CoverUiState,
        emblem: Bitmap?
    ): Result<String> = runCatching {
        val fileName = buildFileName(state)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/LabCovers"
            // Replace an older copy with the same name instead of creating "name (1).pdf"
            runCatching {
                resolver.delete(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
                    arrayOf(fileName, "$relativePath%")
                )
            }
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create Downloads entry")
            resolver.openOutputStream(uri)?.use { out ->
                writePdfToStream(renderer, state, emblem, out)
            } ?: error("Unable to open Downloads stream")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            SavedCoversRepository.invalidateListCache()
            "Saved to Downloads/LabCovers/$fileName"
        } else {
            val dir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir,
                "LabCovers"
            ).apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { out ->
                writePdfToStream(renderer, state, emblem, out)
            }
            SavedCoversRepository.invalidateListCache()
            "Saved to ${outFile.absolutePath}"
        }
    }

    /**
     * Creates a cached PDF and opens the Android Share Sheet via FileProvider.
     */
    fun sharePdf(
        context: Context,
        renderer: CoverRenderer,
        state: CoverUiState,
        emblem: Bitmap?
    ): Result<Unit> = runCatching {
        val cacheDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val fileName = buildFileName(state)
        val pdfFile = File(cacheDir, fileName)
        FileOutputStream(pdfFile).use { out ->
            writePdfToStream(renderer, state, emblem, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName.removeSuffix(".pdf"))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Lab Cover PDF"))
    }

    /**
     * Launches Android's native Print / Save as A4 PDF dialog with zero-margin A4 attributes.
     */
    fun printCover(
        context: Context,
        renderer: CoverRenderer,
        state: CoverUiState,
        emblem: Bitmap?
    ): Result<Unit> = runCatching {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = buildFileName(state).removeSuffix(".pdf")
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        printManager.print(
            jobName,
            CoverPrintAdapter(jobName, renderer, state, emblem),
            attributes
        )
    }

    private class CoverPrintAdapter(
        private val jobName: String,
        private val renderer: CoverRenderer,
        private val state: CoverUiState,
        private val emblem: Bitmap?
    ) : PrintDocumentAdapter() {

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("$jobName.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                return
            }
            try {
                FileOutputStream(destination.fileDescriptor).use { out ->
                    writePdfToStream(renderer, state, emblem, out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message ?: "Failed to render PDF")
            }
        }
    }
}
