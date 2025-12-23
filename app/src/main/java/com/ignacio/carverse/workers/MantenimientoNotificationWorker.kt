package com.ignacio.carverse.workers

import android.R
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Worker
import androidx.work.WorkerParameters

class MantenimientoNotificationWorker(context: Context, params: WorkerParameters): Worker(context, params) {
    override fun doWork(): Result {
        val vehiculoId = inputData.getInt("vehiculoId", -1)
        val matricula = inputData.getString("matricula").orEmpty()
        val kmRestantes = inputData.getInt("kmRestantes", Int.MAX_VALUE)

        mostrarNotificacion(vehiculoId, matricula, kmRestantes)
        return Result.success()
    }

    private fun mostrarNotificacion(vehiculoId: Int, matricula: String, kmRestantes: Int) {
        val title = "Mantenimiento proximo"
        val text = if (matricula.isNotBlank()) {
            "El vehículo con matricula $matricula necesita mantenimiento en $kmRestantes Km."
        } else {
            "Uno de tus vehiculos necesita mantenimiento próximamente."
        }

        val notification = NotificationCompat.Builder(applicationContext, "mantenimiento_channel")
            .setSmallIcon(R.drawable.ic_menu_manage)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val notifId = if (vehiculoId > 0) 30000 + vehiculoId else System.currentTimeMillis().toInt()
        NotificationManagerCompat.from(applicationContext).notify(notifId, notification)
    }
}