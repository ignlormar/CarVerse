package com.ignacio.carverse

import android.content.Context
import org.json.JSONObject

data class OffsetData(
    val kmFlespiInicial: Double,
    val kmCocheBase: Int,
    val timestamp: Long
)

object MantenimientoPrefs {
    private const val PREFS_OFFSET = "mnt_offsets"
    private const val PREFS_NOTIF = "mnt_notif"

    fun getOffset(context: Context, vehiculoId: Int): OffsetData? {
        val sp = context.getSharedPreferences(PREFS_OFFSET, Context.MODE_PRIVATE)
        val raw = sp.getString("offset_$vehiculoId", null) ?: return null
        return runCatching {
            val j = JSONObject(raw)
            OffsetData(
                kmFlespiInicial = j.getDouble("kmFlespiInicial"),
                kmCocheBase = j.getInt("kmCocheBase"),
                timestamp = j.getLong("timestamp")
            )
        }.getOrNull()
    }

    fun setOffset(context: Context, vehiculoId: Int, data: OffsetData) {
        val sp = context.getSharedPreferences(PREFS_OFFSET, Context.MODE_PRIVATE)
        val j = JSONObject().apply {
            put("kmFlespiInicial", data.kmFlespiInicial)
            put("kmCocheBase", data.kmCocheBase)
            put("timestamp", data.timestamp)
        }
        sp.edit().putString("offset_$vehiculoId", j.toString()).apply()
    }

    fun wasNotified(context: Context, vehiculoId: Int): Boolean {
        val sp = context.getSharedPreferences(PREFS_NOTIF, Context.MODE_PRIVATE)
        return sp.getBoolean("notified_$vehiculoId", false)
    }

    fun setNotified(context: Context, vehiculoId: Int, value: Boolean) {
        val sp = context.getSharedPreferences(PREFS_NOTIF, Context.MODE_PRIVATE)
        sp.edit().putBoolean("notified_$vehiculoId", value).apply()
    }

    fun clearNotified(context: Context, vehiculoId: Int) {
        val sp = context.getSharedPreferences(PREFS_NOTIF, Context.MODE_PRIVATE)
        sp.edit().remove("notified_$vehiculoId").apply()
    }
}