package com.soa.homecare.customer.navigation

object AppRoutes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val PROFILE = "profile"
    const val SERVICE_DETAIL = "service_detail/{categoryName}"
    const val PAYMENT = "payment"

    fun serviceDetailRoute(categoryName: String): String {
        return "service_detail/$categoryName"
    }
}