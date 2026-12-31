package com.uaybalam.gaia.data.export

import android.content.Context
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppExternalExporter(private val context: Context) : Exporter {
    override val mode = "app_external"

    override suspend fun write(kind: ExportKind, fileName: String, bytes: ByteArray): ExportResult =
        withContext(Dispatchers.IO) {
            val folder = context.getExternalFilesDir(FOLDER) ?: return@withContext ExportResult.Failed("no_external_storage")
            try {
                val file = File(folder, fileName)
                file.writeBytes(bytes)
                ExportResult.Done(folder.toURI().toString(), PLACE, bytes.size)
            } catch (e: IOException) {
                ExportResult.Failed("write_failed")
            }
        }

    private companion object {
        const val FOLDER = "exports"
        const val PLACE = "Android/data/com.uaybalam.gaia/files/exports"
    }
}
