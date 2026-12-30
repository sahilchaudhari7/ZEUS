package com.zeus.tracker.data

import android.content.Context

/** Local-only persistence using a private SharedPreferences file. No cloud, backup or network. */
class ZeusStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): ZeusData {
        val raw = prefs.getString(KEY_STATE, null) ?: return ZeusData()
        return ZeusJson.decode(raw)
    }

    fun save(data: ZeusData) {
        val json = ZeusJson.encode(data)
        val saved = prefs.edit().putString(KEY_STATE, json).commit()
        check(saved) { "Local storage could not be written" }
    }

    companion object {
        private const val PREFS_NAME = "zeus_local_state"
        private const val KEY_STATE = "state_v1"
    }
}
