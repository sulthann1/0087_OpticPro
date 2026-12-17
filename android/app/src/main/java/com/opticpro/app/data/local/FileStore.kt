package com.opticpro.app.data.local

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class SavedFile(val uri: Uri, val name: String, val sizeBytes: Long, val modifiedMillis: Long)

@Singleton
class FileStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val folder = "OpticPro"
    private val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$folder" // Download/OpticPro

    // Menyimpan PDF; file dengan nama sama diganti (REQ-FIL-04 dan REQ-FIL-05). Panggil dari thread I/O
    fun savePdf(name: String, bytes: ByteArray): Uri =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) saveMediaStore(name, bytes) else saveLegacy(name, bytes)

    // Daftar file PDF aplikasi, terbaru di atas (REQ-FIL-06)
    fun list(): List<SavedFile> =
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) listMediaStore() else listLegacy()).sortedByDescending { it.modifiedMillis }

    fun delete(file: SavedFile): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.delete(file.uri, null, null) > 0
        } else {
            legacyDir().resolve(file.name).delete()
        }
    } catch (e: SecurityException) {
        false // mis. file dibuat oleh pemasangan aplikasi sebelumnya
    }

    // ---- Android 10 ke atas: MediaStore ----

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveMediaStore(name: String, bytes: ByteArray): Uri {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        // Hapus file lama bernama sama supaya tidak muncul "nama (1).pdf"
        resolver.delete(
            collection,
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
            arrayOf(name, "$relativePath%"),
        )
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1) // belum terlihat sampai selesai ditulis
        }
        val uri = resolver.insert(collection, values) ?: error("Tidak dapat membuat file")
        resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("Tidak dapat menulis file")
        resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        return uri
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun listMediaStore(): List<SavedFile> {
        val result = mutableListOf<SavedFile>()
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
        )
        context.contentResolver.query(
            collection, projection, "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?", arrayOf("$relativePath%"), null,
        )?.use { c ->
            val id = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val name = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val size = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val date = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
            while (c.moveToNext()) {
                result += SavedFile(
                    uri = ContentUris.withAppendedId(collection, c.getLong(id)),
                    name = c.getString(name),
                    sizeBytes = c.getLong(size),
                    modifiedMillis = c.getLong(date) * 1000, // DATE_MODIFIED dalam detik
                )
            }
        }
        return result
    }

    // ---- Android 8 dan 9: file langsung + FileProvider ----

    @Suppress("DEPRECATION")
    private fun legacyDir(): File =
        File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), folder).apply { mkdirs() }

    private fun legacyUri(file: File): Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    private fun saveLegacy(name: String, bytes: ByteArray): Uri {
        val file = File(legacyDir(), name)
        file.writeBytes(bytes) // menimpa file lama
        return legacyUri(file)
    }

    private fun listLegacy(): List<SavedFile> =
        legacyDir().listFiles { f -> f.isFile && f.extension.equals("pdf", ignoreCase = true) }.orEmpty()
            .map { SavedFile(legacyUri(it), it.name, it.length(), it.lastModified()) }
}