package com.ignacio.carverse.api

import com.google.gson.annotations.SerializedName

data class Gasolinera(
    @SerializedName("IDEESS")
    val idEess: String?,

    @SerializedName("Rótulo")
    val rotulo: String?,

    @SerializedName("Dirección")
    val direccion: String?,

    @SerializedName("C.P.")
    val cp: String?,

    @SerializedName("Municipio")
    val municipio: String?,

    @SerializedName("Provincia")
    val provincia: String?,

    @SerializedName("Latitud")
    val latitud: String?,

    @SerializedName("Longitud (WGS84)")
    val longitud: String?,

    @SerializedName("Precio Gasoleo A")
    val precioGasoleoA: String?,

    @SerializedName("Precio Gasolina 95 E5")
    val precioGasolina95E5: String?
)