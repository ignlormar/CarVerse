package com.ignacio.carverse.api

import java.sql.Date

data class Dispositivo(
    val id: Int,
    val imei: String,
    val flespiId: Int,
    val descripcion: String,
    val fecha_alta: Date
)
