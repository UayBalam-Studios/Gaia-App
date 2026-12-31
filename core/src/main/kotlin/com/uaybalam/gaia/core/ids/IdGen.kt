package com.uaybalam.gaia.core.ids

import kotlin.random.Random

interface IdGen {
    fun next(prefix: String, hexDigits: Int): String

    fun itemUid(): String = next(ITEM_PREFIX, ITEM_DIGITS)

    fun pinUid(): String = next(PIN_PREFIX, ITEM_DIGITS)

    fun planId(): String = next(PLAN_PREFIX, PLAN_DIGITS)

    fun snapshotId(): String = next(SNAPSHOT_PREFIX, ITEM_DIGITS)

    private companion object {
        const val ITEM_PREFIX = "i"
        const val ITEM_DIGITS = 8
        const val PIN_PREFIX = "n"
        const val SNAPSHOT_PREFIX = "s"
        const val PLAN_PREFIX = "p"
        const val PLAN_DIGITS = 12
    }
}

class RandomIdGen(private val random: Random = Random.Default) : IdGen {
    override fun next(prefix: String, hexDigits: Int): String {
        val digits = StringBuilder(prefix).append('_')
        repeat(hexDigits) { digits.append(HEX[random.nextInt(HEX.length)]) }
        return digits.toString()
    }

    private companion object {
        const val HEX = "0123456789abcdef"
    }
}

class SequentialIdGen : IdGen {
    private val counters = HashMap<String, Long>()

    override fun next(prefix: String, hexDigits: Int): String {
        val value = (counters[prefix] ?: 0L) + 1
        counters[prefix] = value
        return prefix + "_" + value.toString(HEX_RADIX).padStart(hexDigits, '0')
    }

    private companion object {
        const val HEX_RADIX = 16
    }
}
