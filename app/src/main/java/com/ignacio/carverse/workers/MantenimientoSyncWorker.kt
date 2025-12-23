package com.ignacio.carverse.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.ignacio.carverse.MantenimientoPrefs
import com.ignacio.carverse.OffsetData
import com.ignacio.carverse.api.common.mainApi.Constants
import com.ignacio.carverse.api.service.flespi.FlespiRetrofit
import com.ignacio.carverse.api.service.flespi.FlespiService
import com.ignacio.carverse.api.service.mainApi.VehiculoService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class MantenimientoSyncWorker(context: Context, params: WorkerParameters): CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val vehiculoId = inputData.getInt("vehiculoId", -1)
        val matricula = inputData.getString("matricula").orEmpty()
        val flespiId = inputData.getInt("flespiId", -1)

        val kmBaseVehiculo = inputData.getInt("kmBaseVehiculo", -1)
        val proximoMantenimientoBase = inputData.getInt("proximoMantenimiento", -1)

        if (vehiculoId <= 0 || flespiId <= 0 || kmBaseVehiculo < 0 || proximoMantenimientoBase < 0) {
            return@withContext Result.failure()
        }

        try {
            val mainRetrofit = Retrofit.Builder()
                .baseUrl(Constants.BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            val vehiculoService = mainRetrofit.create(VehiculoService::class.java)
            val flespiService = FlespiRetrofit.build().create(FlespiService::class.java)

            val kmFlespiActual = runCatching {
                val resp = flespiService.getKmVehiculo(flespiId = flespiId)
                resp.result.first().telemetry.mileage.value
            }.getOrElse {
                return@withContext Result.retry()
            }

            val offset = MantenimientoPrefs.getOffset(applicationContext, vehiculoId)
                ?: OffsetData(
                    kmFlespiInicial = kmFlespiActual,
                    kmCocheBase = kmBaseVehiculo,
                    timestamp = System.currentTimeMillis()
                ).also { MantenimientoPrefs.setOffset(applicationContext, vehiculoId, it)
                }

            var kmRecorridos = kmFlespiActual - offset.kmFlespiInicial
            if (kmRecorridos < 0) {
                val newOffset = OffsetData(
                    kmFlespiInicial = kmFlespiActual,
                    kmCocheBase = kmBaseVehiculo,
                    timestamp = System.currentTimeMillis()
                )
                MantenimientoPrefs.setOffset(applicationContext, vehiculoId, newOffset)
                kmRecorridos = 0.0
            }

            val deltaInt = kmRecorridos.toInt()
            val kmTotalesNuevo = offset.kmCocheBase + deltaInt
            val proximoMantenimientoNuevo = proximoMantenimientoBase - deltaInt

            runCatching {
                vehiculoService.updateKmYMantenimiento(
                    id = vehiculoId,
                    kmTotales = kmTotalesNuevo,
                    proximoMantenimiento = proximoMantenimientoNuevo
                )
            }.getOrElse {
                return@withContext Result.retry()
            }

            if (!MantenimientoPrefs.wasNotified(applicationContext, vehiculoId)
                && proximoMantenimientoNuevo <= 500) {
                MantenimientoPrefs.setNotified(applicationContext, vehiculoId, true)

                val data = workDataOf(
                    "vehiculoId" to vehiculoId,
                    "matricula" to matricula,
                    "kmRestantes" to proximoMantenimientoNuevo
                )

                val req = OneTimeWorkRequestBuilder<MantenimientoNotificationWorker>()
                    .setInputData(data)
                    .build()

                WorkManager.getInstance(applicationContext).enqueueUniqueWork(
                    "mnt_notif_$vehiculoId",
                    ExistingWorkPolicy.REPLACE,
                    req
                )
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}