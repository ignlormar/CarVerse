package com.ignacio.carverse.api.flespiData

import com.google.gson.annotations.SerializedName

data class FlespiTelemetry(
    @SerializedName("position.latitude")
    val latitude: FlespiTelemetryValue,

    @SerializedName("position.longitude")
    val longitude: FlespiTelemetryValue
)
