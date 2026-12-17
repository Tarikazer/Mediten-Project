package com.example.pdf

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

object PdfStorageHelper {

    fun saveToDownloadsQPlus(context: Context, sourcePdf: File, fileName: String): Result<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return Result.failure(UnsupportedOperationException("SAF required below Android 10"))
        }
        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/MeditenSAV")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return Result.failure(IllegalStateException("Impossible de créer le fichier dans Téléchargements."))

            resolver.openOutputStream(uri)?.use { out ->
                sourcePdf.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: return Result.failure(IllegalStateException("Impossible d'écrire le fichier PDF."))

            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)

            Result.success("Enregistré dans Téléchargements/MeditenSAV/$fileName")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun copyPdfToUri(context: Context, sourcePdf: File, destUri: android.net.Uri): Result<Unit> {
        return try {
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                sourcePdf.inputStream().use { input -> input.copyTo(out) }
            } ?: return Result.failure(IllegalStateException("Impossible d'ouvrir la destination."))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun sharePdf(context: Context, pdfFile: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "$title — Mediten S.A.V")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Partager le rapport PDF")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
