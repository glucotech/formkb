package com.example.engine

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.OutputFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedExportLocation(
    val fileName: String,
    val internalFile: File,
    val publicUri: Uri?,
)

object StorageHelper {

    private const val ALBUM_FOLDER = "SizeMitra"

    private fun providerAuthority(context: Context): String = "${context.packageName}.fileprovider"

    fun createCameraCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, providerAuthority(context), file)
    }

    fun buildFileName(prefix: String, format: OutputFormat): String {
        val cleanPrefix = prefix
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "sizemitra" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return "${cleanPrefix}_$stamp.${format.extension}"
    }

    /**
     * Saves the bytes both to an internal cache directory (for instant reliable re-sharing via FileProvider)
     * and to the public device Gallery / Downloads folder under "SizeMitra".
     */
    suspend fun saveExport(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        format: OutputFormat,
    ): SavedExportLocation? = withContext(Dispatchers.IO) {
        try {
            // 1. Internal durable copy for Recent Exports re-share & previews
            val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
            val internalFile = File(exportsDir, fileName)
            FileOutputStream(internalFile).use { it.write(bytes) }

            // 2. Public device Gallery (Pictures/SizeMitra) or Downloads (Download/SizeMitra)
            val publicUri = if (format == OutputFormat.PDF) {
                saveToPublicDownloads(context, bytes, fileName, format.mimeType)
            } else {
                saveToPublicPictures(context, bytes, fileName, format.mimeType)
            }

            SavedExportLocation(
                fileName = fileName,
                internalFile = internalFile,
                publicUri = publicUri,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun saveToPublicPictures(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
    ): Uri? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/$ALBUM_FOLDER",
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return null
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    ALBUM_FOLDER,
                ).apply { mkdirs() }
                val dest = File(dir, fileName)
                FileOutputStream(dest).use { it.write(bytes) }
                MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf(mimeType), null)
                Uri.fromFile(dest)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun saveToPublicDownloads(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
    ): Uri? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        "${Environment.DIRECTORY_DOWNLOADS}/$ALBUM_FOLDER",
                    )
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return null
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    ALBUM_FOLDER,
                ).apply { mkdirs() }
                val dest = File(dir, fileName)
                FileOutputStream(dest).use { it.write(bytes) }
                MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf(mimeType), null)
                Uri.fromFile(dest)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String,
    ): Boolean {
        if (!file.exists()) return false
        return try {
            val uri = FileProvider.getUriForFile(context, providerAuthority(context), file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareTempBytes(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        chooserTitle: String,
    ): Boolean {
        return try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val temp = File(dir, fileName)
            FileOutputStream(temp).use { it.write(bytes) }
            shareFile(context, temp, mimeType, chooserTitle)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Copies an exported image or PDF file as a FileProvider content:// URI onto the Android
     * system clipboard so users can paste it directly into Chrome, WhatsApp, Gmail, or forms.
     */
    fun copyFileToClipboard(
        context: Context,
        file: File,
        label: String,
    ): Boolean {
        if (!file.exists()) return false
        return try {
            val uri = FileProvider.getUriForFile(context, providerAuthority(context), file)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            val clip = ClipData.newUri(context.contentResolver, label, uri)
            clipboard.setPrimaryClip(clip)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun copyTempBytesToClipboard(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        label: String,
    ): Boolean {
        return try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val temp = File(dir, fileName)
            FileOutputStream(temp).use { it.write(bytes) }
            copyFileToClipboard(context, temp, label)
        } catch (_: Exception) {
            false
        }
    }

    fun formatSize(bytes: Long): String {
        val kb = bytes / 1024.0
        return if (kb >= 1024.0) {
            String.format(Locale.US, "%.2f MB", kb / 1024.0)
        } else {
            String.format(Locale.US, "%.1f KB", kb)
        }
    }
}
