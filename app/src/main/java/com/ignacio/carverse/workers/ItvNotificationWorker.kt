package com.ignacio.carverse.workers

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.ignacio.carverse.R
import com.ignacio.carverse.api.Vehiculo

class ItvNotificationWorker(context: Context, params: WorkerParameters): Worker(context, params) {
    override fun doWork(): Result {
        val vehiculoId = inputData.getInt("vehiculoId", -1)
        val matricula = inputData.getString("matricula").orEmpty()
        val fechaItv = inputData.getString("fechaItv").orEmpty()

        mostrarNotificacion(vehiculoId, matricula, fechaItv)
        return Result.success()
    }

    private fun mostrarNotificacion(vehiculoId: Int, matricula: String, fechaItv: String) {
        val title = "ITV próxima"
        val text = if (matricula.isNotBlank()) {
            "El vehículo con matrícula $matricula tiene la ITV cerca (fecha: $fechaItv)."
        } else {
            "Uno de tus vehículos tiene la ITV próximamente."
        }

        val notification = NotificationCompat.Builder(applicationContext, "itv_channel")
            .setSmallIcon(R.drawable.ic_search)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val notifId = if (vehiculoId > 0) vehiculoId else System.currentTimeMillis().toInt()
        NotificationManagerCompat.from(applicationContext).notify(notifId, notification)
    }

}