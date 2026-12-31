package com.uaybalam.gaia.core.money

object RegionDefaults {
    fun fromCountry(country: String): Region =
        when (country) {
            "MX" -> Region.MX
            "GB" -> Region.UK
            else -> Region.US
        }
}
