package com.uaybalam.gaia.core.log

class Evt(val name: String, vararg kv: Pair<String, Any?>) {
    val fields: List<Pair<String, Any?>> = kv.toList()

    operator fun get(key: String): Any? = fields.firstOrNull { it.first == key }?.second

    override fun toString(): String = EvtFormat.format(name, *fields.toTypedArray())
}
