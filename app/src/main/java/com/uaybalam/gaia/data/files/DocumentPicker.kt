package com.uaybalam.gaia.data.files

class PickedFile(val name: String, val mime: String?, val bytes: ByteArray)

sealed interface PickResult {
    class Picked(val file: PickedFile) : PickResult

    data object Cancelled : PickResult

    data class Failed(val reason: String) : PickResult
}

interface DocumentPicker {
    suspend fun pick(mimeTypes: List<String>): PickResult

    companion object {
        const val TOO_LARGE = "too_large"
        const val UNREADABLE = "unreadable"
    }
}
