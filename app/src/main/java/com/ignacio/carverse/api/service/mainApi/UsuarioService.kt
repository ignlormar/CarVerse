package com.ignacio.carverse.api.service.mainApi

import com.ignacio.carverse.api.Usuario
import com.ignacio.carverse.api.common.mainApi.Constants
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface UsuarioService {
    @GET(Constants.GET_USERS)
    suspend fun getUsers(): List<Usuario>

    @GET(Constants.GET_USERS_BY_ID)
    suspend fun getUsersById(
        @Path("id") usuarioId: Int
    ): Usuario

    @FormUrlEncoded
    @POST(Constants.REGISTER_USER)
    suspend fun registerUser(
        @Field("nombre") nombre: String,
        @Field("email") email: String,
        @Field("password") password: String,
        @Field("telefono") telefono: String
    )

    @FormUrlEncoded
    @PUT(Constants.UPDATE_USER)
    suspend fun updateUser(
        @Path("id") userId: Int,
        @Field("nombre") nombre: String,
        @Field("email") email: String,
        @Field("password") password: String?,
        @Field("telefono") telefono: String
    )
}