package com.soa.homecare.caregiver.core.network

import com.soa.homecare.caregiver.BuildConfig

object ApiConfig {
    val BASE_URL: String = BuildConfig.API_BASE_URL
    const val CONNECT_TIMEOUT_SECONDS = 20L
    const val READ_TIMEOUT_SECONDS = 20L
    const val WRITE_TIMEOUT_SECONDS = 20L
}