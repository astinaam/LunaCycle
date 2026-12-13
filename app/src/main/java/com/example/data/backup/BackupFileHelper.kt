package com.example.data.backup

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/**
 * Handles writing temporary JSON backups to app cache and launching the native Android
 * share dialog via [FileProvider], plus reading user-selected backup files via SAF.
 */
object BackupFileHelper {

    private const val BACKUP_DIR_NAME = "backups"
    private const val MAX_RESTORE_BYTES = 2 * 1024 * 1024 // 2 MB safety cap

    /**
     * Writes [jsonContent] to a private cached file and opens Android's native share chooser
     * so the user can save the backup anywhere (Files, Downloads, Drive, email, etc.).
     */
    suspend fun shareBackupFile(
        context: Context,
        jsonContent: String,
        today: LocalDate = LocalDate.now(),
        chooserTitle: String = "Save or Share LunaCycle Backup"
    ): Result<Unit> = runCatching {
        val backupFile = withContext(Dispatchers.IO) {
            val backupDir = File(context.cacheDir, BACKUP_DIR_NAME).apply { mkdirs() }
            // Keep cache tidy by removing older temporary exports
            backupDir.listFiles()?.forEach { it.delete() }

            val fileName = "lunacycle-backup-$today.json"
            File(backupDir, fileName).apply {
                writeText(jsonContent, Charsets.UTF_8)
            }
        }

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            backupFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, "LunaCycle Backup ($today)")
            putExtra(Intent.EXTRA_TITLE, backupFile.name)
            clipData = ClipData.newRawUri(backupFile.name, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        withContext(Dispatchers.Main) {
            context.startActivity(chooser)
        }
    }

    /**
     * Reads UTF-8 text from a document [uri] chosen via Storage Access Framework.
     */
    suspend fun readBackupFromUri(
        context: Context,
        uri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openInputStream(uri)
                ?: error("Could not open the selected file.")
            stream.use { input ->
                val bytes = input.readNBytesCompat(MAX_RESTORE_BYTES + 1)
                if (bytes.size > MAX_RESTORE_BYTES) {
                    error("Selected file is too large to be a LunaCycle backup.")
                }
                bytes.toString(Charsets.UTF_8)
            }
        }
    }

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val buffer = ByteArray(8192)
        val out = java.io.ByteArrayOutputStream()
        var remaining = limit
        while (remaining > 0) {
            val read = read(buffer, 0, minOf(buffer.size, remaining))
            if (read == -1) break
            out.write(buffer, 0, read)
            remaining -= read
        }
        return out.toByteArray()
    }
}
