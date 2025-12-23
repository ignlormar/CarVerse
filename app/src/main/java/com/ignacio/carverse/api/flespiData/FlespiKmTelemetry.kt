package com.ignacio.carverse.api.flespiData

import com.google.gson.annotations.SerializedName

data class FlespiKmTelemetry(
    @SerializedName("vehicle.mileage")
    val mileage: FlespiTelemetryValue
)