package com.soa.homecare.customer.core.model

import com.google.gson.annotations.SerializedName

data class CategoryDto(
    val id: Long,
    val name: String,
    val description: String? = null,
    @SerializedName("is_active") val isActive: Boolean = true
)

data class CareServiceDto(
    val id: Long,
    @SerializedName("category_id") val categoryId: Long,
    val name: String,
    val description: String? = null,
    @SerializedName("price_per_hour") val pricePerHour: Double,
    @SerializedName("service_status") val serviceStatus: String = "ACTIVE"
)