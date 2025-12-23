package com.ignacio.carverse.api

import com.google.gson.annotations.SerializedName
import java.sql.Date

data class Vehiculo(
    val id: Int,
    val usuario: Usuario,
    val foto: String,
    val marca: String,
    val modelo: String,
    val matricula: String,
    val anioMatriculacion: Int,
    val combustible: String,
    val km: Int,
    val proximoMantenimiento: Int,
    val fechaItv: String,
    val dispositivo: Dispositivo
)
