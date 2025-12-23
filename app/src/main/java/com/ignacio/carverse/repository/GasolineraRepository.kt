package com.ignacio.carverse.repository

import com.ignacio.carverse.api.GasolinerasResponse
import com.ignacio.carverse.api.service.miteco.GasolineraService
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class GasolineraRepository(private val service: GasolineraService) {
    private val mutex = Mutex()

    private var cached: GasolinerasResponse? = null
    private var cachedAtMs: Long = 0L

    private val ttlMs = 6L * 60L * 60L * 1000L

    suspend fun getGasolineras(forceRefresh: Boolean = false): GasolinerasResponse {
        val now = System.currentTimeMillis()

        return mutex.withLock {
            val valid = cached != null && (now - cachedAtMs) < ttlMs
            if (!forceRefresh && valid) {
                return@withLock cached!!
            }

            val fresh = service.getGasolinerasTerrestres()
            cached = fresh
            cachedAtMs = now
            fresh
        }
    }

    fun clear() {
        cached = null
        cachedAtMs = 0L
    }
}