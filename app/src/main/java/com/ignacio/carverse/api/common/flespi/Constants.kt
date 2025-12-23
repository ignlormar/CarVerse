package com.ignacio.carverse.api.common.flespi

object Constants {
    const val BASE_URL = "https://flespi.io"

    const val GET_POSICION_VEHICULO = "/gw/devices/{flespi_id}/telemetry/position.latitude%2Cposition.longitude"
    const val GET_KM_VEHICULO = "/gw/devices/{flespi_id}/telemetry/vehicle.mileage"
}