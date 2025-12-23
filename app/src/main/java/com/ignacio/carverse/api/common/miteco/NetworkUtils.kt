package com.ignacio.carverse.api.common.miteco

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlin.coroutines.Continuation

object NetworkUtils {
    fun hasNetwork(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}