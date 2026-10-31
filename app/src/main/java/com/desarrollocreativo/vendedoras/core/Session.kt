package com.desarrollocreativo.vendedoras.core

data class Session(
    val token: String,
    val tenant: String,
    val baseUrl: String,
    val fullName: String,
    val email: String,
    val sucursaleId: Int?,
    val sucursaleName: String?,
    val permissions: List<String>,
) {
    fun can(permission: String): Boolean = permissions.contains(permission)
}
