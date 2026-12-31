package com.uaybalam.gaia.core.rules

sealed interface ItemStatus {
    val key: String

    val isWarning: Boolean get() = false

    data object Ok : ItemStatus {
        override val key get() = "OK"
    }

    data class InContainer(val containerUid: String) : ItemStatus {
        override val key get() = "IN_CONTAINER"
    }

    data class TooClose(val otherUid: String) : ItemStatus {
        override val key get() = "TOO_CLOSE"
        override val isWarning get() = true
    }

    data class Overlap(val otherUid: String) : ItemStatus {
        override val key get() = "OVERLAP"
        override val isWarning get() = true
    }

    data object Outside : ItemStatus {
        override val key get() = "OUTSIDE"
        override val isWarning get() = true
    }
}
