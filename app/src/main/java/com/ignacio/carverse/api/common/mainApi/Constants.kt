package com.ignacio.carverse.api.common.mainApi

object Constants {
    const val BASE_URL = "https://cv.navelsystems.com"

    const val GET_USERS = "/usuarios"
    const val GET_USERS_BY_ID = "/usuario/{id}"
    const val UPDATE_USER = "/usuario/{id}/update"
    const val REGISTER_USER = "/usuario/registro"
    const val GET_VEHICULOS = "/vehiculos"
    const val GET_VEHICULOS_USER = "/usuario/{id}/vehiculos"
    const val GET_VEHICULO_BY_ID = "/vehiculo/{id}"
    const val REGISTER_VEHICULO = "/vehiculo/create"
    const val UPDATE_VEHICULO = "/vehiculo/{id}"
    const val DELETE_VEHICULO = "/vehiculo/{id}"
}