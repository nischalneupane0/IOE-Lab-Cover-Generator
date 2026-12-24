package com.ioe.labcover.util

import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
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
import android.util.LruCache
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/** A cover PDF previously saved by this app. */
data class SavedCover(
    val uri: Uri,
    val name: String,
    val modifiedMillis: Long,
    val sizeBytes: Long,
    val legacyFile: File? = null
)

/**
 * Lists, opens, shares and deletes the cover PDFs saved via "Save PDF"
 * (Downloads/LabCovers on API 29+, app-specific Documents/LabCovers below).
 */
object SavedCoversRepository {

    private const val MIME_PDF = "application/pdf"

    // In-memory cache of rendered PDF thumbnails & viewer pages (up to 16 MB)
    private val maxCacheKb: Int = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L)
        .toInt()
        .coerceIn(2 * 1024, 16 * 1024)

    private val bitmapCache = object : LruCache<String, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.byteCount / 1024).coerceAtLeast(1)
    }

    @Volatile
    private var cachedList: List<SavedCover>? = null

    fun getCachedList(): List<SavedCover>? = cachedList

    fun invalidateListCache() {
        cachedList = null
    }

    private fun cacheKey(cover: SavedCover, widthPx: Int): String =
        "${cover.uri}@${cover.modifiedMillis}@${cover.sizeBytes}@$widthPx"

    fun getCachedThumbnail(cover: SavedCover, widthPx: Int): Bitmap? =
        bitmapCache.get(cacheKey(cover, widthPx))?.takeIf { !it.isRecycled }

    /** Warms the list cache and first few thumbnails off the main thread. */
    fun preload(context: Context, maxThumbnails: Int = 6) {
        val covers = runCatching { list(context) }.getOrNull() ?: return
        covers.take(maxThumbnails).forEach { cover ->
            if (getCachedThumbnail(cover, 180) == null) {
                renderThumbnail(context, cover, 180)
            }
        }
    }

    fun legacyDir(context: Context): File = File(
        context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir,
        "LabCovers"
    )

    fun list(context: Context): List<SavedCover> {
        val loaded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.DATE_MODIFIED,
                MediaStore.MediaColumns.SIZE
            )
            val selection =
                "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.MIME_TYPE} = ?"
            val args = arrayOf("${Environment.DIRECTORY_DOWNLOADS}/LabCovers%", MIME_PDF)
            val result = mutableListOf<SavedCover>()
            context.contentResolver.query(
                collection, projection, selection, args,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val dateCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                while (c.moveToNext()) {
                    result += SavedCover(
                        uri = ContentUris.withAppendedId(collection, c.getLong(idCol)),
                        name = c.getString(nameCol) ?: "Cover.pdf",
                        modifiedMillis = c.getLong(dateCol) * 1000L,
                        sizeBytes = c.getLong(sizeCol)
                    )
                }
            }
            result
        } else {
            legacyDir(context)
                .listFiles { f -> f.isFile && f.name.endsWith(".pdf", ignoreCase = true) }
                .orEmpty()
                .sortedByDescending { it.lastModified() }
                .map { f ->
                    SavedCover(
                        uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f),
                        name = f.name,
                        modifiedMillis = f.lastModified(),
                        sizeBytes = f.length(),
                        legacyFile = f
                    )
                }
        }
        cachedList = loaded
        return loaded
    }

    fun open(context: Context, cover: SavedCover): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(cover.uri, MIME_PDF)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            error("No PDF viewer app installed")
        }
    }

    fun share(context: Context, cover: SavedCover): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = MIME_PDF
            putExtra(Intent.EXTRA_STREAM, cover.uri)
            putExtra(Intent.EXTRA_SUBJECT, cover.name.removeSuffix(".pdf"))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Lab Cover PDF"))
    }

    fun delete(context: Context, cover: SavedCover): Boolean = runCatching {
        val deleted = cover.legacyFile?.delete() ?: (context.contentResolver.delete(cover.uri, null, null) > 0)
        if (deleted) {
            cachedList = cachedList?.filterNot { it.uri == cover.uri }
            val prefix = "${cover.uri}@"
            bitmapCache.snapshot().keys.filter { it.startsWith(prefix) }.forEach {
                bitmapCache.remove(it)
            }
        }
        deleted
    }.getOrDefault(false)

    /** Prints an already-saved cover PDF via the system print dialog. */
    fun print(context: Context, cover: SavedCover): Result<Unit> = runCatching {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = cover.name.removeSuffix(".pdf")
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled(); return
                }
                val info = PrintDocumentInfo.Builder(cover.name)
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
                try {
                    context.contentResolver.openInputStream(cover.uri)?.use { input ->
                        FileOutputStream(destination.fileDescriptor).use { out -> input.copyTo(out) }
                    } ?: error("Unable to read file")
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message ?: "Failed to print")
                }
            }
        }, attributes)
    }

    /** Renders page 1 of the PDF into a white-backed thumbnail bitmap (cached in memory). */
    fun renderThumbnail(context: Context, cover: SavedCover, widthPx: Int): Bitmap? {
        val key = cacheKey(cover, widthPx)
        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        return runCatching {
            context.contentResolver.openFileDescriptor(cover.uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount == 0) return@use null
                    renderer.openPage(0).use { page ->
                        val heightPx = (widthPx * page.height.toFloat() / page.width).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmapCache.put(key, bmp)
                        bmp
                    }
                }
            }
        }.getOrNull()
    }
}
