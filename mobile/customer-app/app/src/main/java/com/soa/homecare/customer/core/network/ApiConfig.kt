package com.soa.homecare.customer.core.network

import com.soa.homecare.customer.BuildConfig
object ApiConfig {
    val BASE_URL: String = BuildConfig.API_BASE_URL

    const val CONNECT_TIMEOUT_SECONDS = 15L
    const val READ_TIMEOUT_SECONDS = 15L
    const val WRITE_TIMEOUT_SECONDS = 15L
}