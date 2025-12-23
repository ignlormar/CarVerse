package com.ignacio.carverse.api.service.flespi

import com.ignacio.carverse.api.flespiData.FlespiPositionResponse
import com.ignacio.carverse.api.common.flespi.Constants
import com.ignacio.carverse.api.flespiData.FlespiKmResponse
import retrofit2.http.GET
import retrofit2.http.Path

interface FlespiService {
    @GET(Constants.GET_POSICION_VEHICULO)
    suspend fun getPosicionVehiculo(
        @Path("flespi_id") flespiId: Int
    ): FlespiPositionResponse

    @GET(Constants.GET_KM_VEHICULO)
    suspend fun getKmVehiculo(
        @Path("flespi_id") flespiId: Int
    ): FlespiKmResponse
}