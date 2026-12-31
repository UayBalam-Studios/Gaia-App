package com.uaybalam.gaia.debug

import com.uaybalam.gaia.data.export.ExportKind
import com.uaybalam.gaia.data.export.ExportResult
import com.uaybalam.gaia.data.export.Exporter
import com.uaybalam.gaia.log.GaiaLog

class FakeExporter : Exporter {
    override val mode = "fake"

    override suspend fun write(kind: ExportKind, fileName: String, bytes: ByteArray): ExportResult {
        if (kind == ExportKind.JSON) {
            val text = bytes.decodeToString()
            GaiaLog.evt(
                "export_captured",
                "kind" to kind.evt,
                "bytes" to bytes.size,
                "location" to if (text.contains(NULL_LOCATION)) "null" else "set",
                "anchor_ids" to ANCHOR_ID.findAll(text).count(),
            )
        } else {
            GaiaLog.evt("export_captured", "kind" to kind.evt, "bytes" to bytes.size)
        }
        return ExportResult.Done("$SCHEME${kind.evt}", mode, bytes.size)
    }

    private companion object {
        const val NULL_LOCATION = "\"location\":null"
        const val SCHEME = "fake://"

        val ANCHOR_ID = Regex("\"anchorId\":\"")
    }
}
