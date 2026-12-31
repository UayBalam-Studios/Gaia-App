package com.uaybalam.gaia.core.money

import java.util.Locale

object MoneyFormat {
    fun format(amount: Int, region: Region): String =
        when (region) {
            Region.MX -> "${short(amount, region)} ${Currency.MXN}"
            Region.US, Region.UK -> short(amount, region)
        }

    fun short(amount: Int, region: Region): String {
        val symbol = if (region == Region.UK) "£" else "$"
        return symbol + String.format(Locale.US, "%,d", amount)
    }
}
