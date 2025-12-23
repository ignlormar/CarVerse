package com.ignacio.carverse.api

data class Usuario(
    var id: Int,
    var nombre: String,
    var email: String,
    var password: String,
    var telefono: String,
    var fechaRegistro: String
)
