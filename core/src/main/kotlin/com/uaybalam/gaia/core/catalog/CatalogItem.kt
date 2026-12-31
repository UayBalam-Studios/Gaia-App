package com.uaybalam.gaia.core.catalog

import com.uaybalam.gaia.core.money.Currency
import com.uaybalam.gaia.core.money.Region

data class Prices(val mxn: Int, val usd: Int, val gbp: Int) {
    fun inRegion(region: Region): Int =
        when (region.currency) {
            Currency.MXN -> mxn
            Currency.USD -> usd
            Currency.GBP -> gbp
        }
}

data class CatalogLink(val label: String, val termEs: String, val termEnGb: String? = null, val shown: String = label)

data class CatalogItem(
    val id: String,
    val group: Group,
    val kind: Kind,
    val name: String,
    val note: String,
    val desc: String,
    val footprintW: Double,
    val footprintD: Double,
    val heightM: Double,
    val modelScale: Double,
    val insetM: Double,
    val surfaceY: Double,
    val swatch: String,
    val price: Prices,
    val links: List<CatalogLink>,
) {
    val initials: String
        get() = name.split(' ').take(MAX_INITIALS).joinToString("") { it.take(1).uppercase() }

    private companion object {
        const val MAX_INITIALS = 2
    }
}
