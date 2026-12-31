package com.uaybalam.gaia.log

import android.util.Log
import com.uaybalam.gaia.core.log.Evt
import com.uaybalam.gaia.core.log.EvtFormat

object GaiaLog {
    const val TAG = "Gaia"

    fun evt(name: String, vararg kv: Pair<String, Any?>) {
        Log.i(TAG, EvtFormat.format(name, *kv))
    }

    fun emit(evt: Evt) {
        Log.i(TAG, evt.toString())
    }
}
