package com.ignacio.carverse.api.service.mainApi

import com.ignacio.carverse.api.Vehiculo
import com.ignacio.carverse.api.common.mainApi.Constants
import retrofit2.http.DELETE
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface VehiculoService {
    @GET(Constants.GET_VEHICULOS_USER)
    suspend fun getVehiculosByUser(
        @Path("id") userId: Int
    ): MutableList<Vehiculo>

    @GET(Constants.GET_VEHICULOS)
    suspend fun getVehiculos(): MutableList<Vehiculo>

    @GET(Constants.GET_VEHICULO_BY_ID)
    suspend fun getVehiculosById(
        @Path("id") vehiculoId: Int
    ): Vehiculo

    @FormUrlEncoded
    @POST(Constants.REGISTER_VEHICULO)
    suspend fun registerVehiculo(
        @Field("usuario_id") usuarioId: Int,
        @Field("foto") foto: String,
        @Field("marca") marca: String,
        @Field("modelo") modelo: String,
        @Field("matricula") matricula: String,
        @Field("anio_matriculacion") anioMatriculacion: Int,
        @Field("combustible") combustible: String,
        @Field("km") km: Int,
        @Field("proximo_mantenimiento") proximoMantenimiento: Int,
        @Field("fecha_itv") fechaItv: String?,
        @Field("dispositivo_id") dispositivoId: Int
    )

    @FormUrlEncoded
    @PUT(Constants.UPDATE_VEHICULO)
    suspend fun updateVehiculo(
        @Path("id") id: Int,
        @Field("foto") foto: String? = null,
        @Field("marca") marca: String? = null,
        @Field("modelo") modelo: String? = null,
        @Field("matricula") matricula: String? = null,
        @Field("anio_matriculacion") anioMatriculacion: Int? = null,
        @Field("combustible") combustible: String? = null,
        @Field("km") km: Int? = null,
        @Field("proximo_mantenimiento") proximoMantenimiento: Int? = null,
        @Field("fecha_itv") fechaItv: String? = null,
        @Field("dispositivo_id") dispositivoId: Int? = null,
    )

    @DELETE(Constants.DELETE_VEHICULO)
    suspend fun deleteVehiculo(
        @Path("id") vehiculoId: Int
    ): Vehiculo

    @FormUrlEncoded
    @PUT(Constants.UPDATE_VEHICULO)
    suspend fun updateKmYMantenimiento(
        @Path("id") id: Int,
        @Field("km") kmTotales: Int,
        @Field("proximo_mantenimiento") proximoMantenimiento: Int
    )
}