package com.uaybalam.gaia.core.plan

import com.uaybalam.gaia.core.config.SaveConfig

object PlanNaming {
    fun cleaned(name: String): String? = name.trim().takeIf { it.length in 1..SaveConfig.MAX_NAME_CHARS }

    fun newPlan(existing: Collection<String>, numbered: (Int) -> String): String {
        var n = FIRST_NUMBER
        while (numbered(n) in existing) n++
        return numbered(n)
    }

    fun copy(source: String, copied: (String) -> String): String {
        val overflow = copied(source).length - SaveConfig.MAX_NAME_CHARS
        return if (overflow <= 0) copied(source) else copied(source.dropLast(overflow).trimEnd())
    }

    private const val FIRST_NUMBER = 2
}
