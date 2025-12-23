package com.ignacio.carverse.api

import com.google.gson.annotations.SerializedName
import com.ignacio.carverse.api.Gasolinera

data class GasolinerasResponse(
    @SerializedName("Fecha")
    val fecha: String?,

    @SerializedName("ListaEESSPrecio")
    val listaEESSPrecio: List<Gasolinera>
)
