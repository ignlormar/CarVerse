package com.ignacio.carverse

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class CarVerseApp: Application() {
    override fun onCreate() {
        super.onCreate()
        crearCanalItv()
        crearCanalMantenimientos()
    }

    private fun crearCanalItv() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "itv_channel",
                "Avisos de ITV",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones sobre la ITV de los vehículos"
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
    private fun crearCanalMantenimientos() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "mantenimiento_channel",
                "Avisos de mantenimiento",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones sobre el mantenimiento de los vehículos."
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}