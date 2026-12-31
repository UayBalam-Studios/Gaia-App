package com.uaybalam.gaia.core.money

enum class SearchLanguage { ES, EN, EN_GB }

enum class Currency { MXN, USD, GBP }

enum class Region(val domain: String, val currency: Currency, val language: SearchLanguage, val shortLabel: String) {
    MX("www.amazon.com.mx", Currency.MXN, SearchLanguage.ES, "Amazon MX"),
    US("www.amazon.com", Currency.USD, SearchLanguage.EN, "Amazon US"),
    UK("www.amazon.co.uk", Currency.GBP, SearchLanguage.EN_GB, "Amazon UK"),
}
