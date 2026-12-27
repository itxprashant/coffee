package com.coffee.modules.safexpress

import android.content.Context

class WaybillStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): String = prefs.getString(KEY_WAYBILL, "").orEmpty()

    fun save(waybill: String) {
        prefs.edit().putString(KEY_WAYBILL, waybill.trim()).apply()
    }

    companion object {
        const val DEFAULT_WAYBILL = "500051163409"

        private const val PREFS = "coffee_safexpress_tracker"
        private const val KEY_WAYBILL = "waybill"
    }
}
