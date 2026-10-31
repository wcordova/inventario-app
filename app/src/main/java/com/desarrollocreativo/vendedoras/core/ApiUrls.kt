package com.desarrollocreativo.vendedoras.core

import com.desarrollocreativo.vendedoras.BuildConfig

object ApiUrls {
    fun baseUrl(tenant: String): String {
        val host = BuildConfig.API_HOST.trim()
        val scheme = BuildConfig.API_SCHEME.trim().ifBlank { "https" }
        val port = BuildConfig.API_PORT.trim()
        val authority = if (port.isBlank()) host else "$host:$port"
        val local = host == "localhost" ||
            host == "127.0.0.1" ||
            host == "10.0.2.2" ||
            host.matches(Regex("""\d+(\.\d+){3}"""))
        return if (local) {
            "$scheme://$authority/"
        } else {
            "$scheme://${tenant.trim()}.$authority/"
        }
    }
}
