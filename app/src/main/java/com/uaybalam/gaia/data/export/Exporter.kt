package com.uaybalam.gaia.data.export

enum class ExportKind(val evt: String, val mime: String, val extension: String) {
    PNG("png", "image/png", "png"),
    JSON("json", "application/json", "json"),
}

sealed interface ExportResult {
    data class Done(val uri: String, val folder: String, val bytes: Int) : ExportResult

    data class Failed(val reason: String) : ExportResult
}

interface Exporter {
    val mode: String

    suspend fun write(kind: ExportKind, fileName: String, bytes: ByteArray): ExportResult
}
