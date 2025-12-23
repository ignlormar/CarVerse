package com.ignacio.carverse.api.service.miteco

import com.ignacio.carverse.api.GasolinerasResponse
import com.ignacio.carverse.api.common.miteco.Constants.GET_GASOLINERAS_TERRESTRES
import retrofit2.http.GET

interface GasolineraService {

    @GET(GET_GASOLINERAS_TERRESTRES)
    suspend fun getGasolinerasTerrestres(): GasolinerasResponse
}