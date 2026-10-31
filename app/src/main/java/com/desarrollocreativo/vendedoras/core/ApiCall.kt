package com.desarrollocreativo.vendedoras.core

import com.google.gson.JsonParser
import java.io.IOException
import retrofit2.Response

class ApiException(message: String) : Exception(message)

fun parseApiError(raw: String?, code: Int): String {
    if (raw.isNullOrBlank()) {
        return if (code == 401) "Sesión vencida. Vuelve a entrar." else "No se pudo completar la operación ($code)."
    }
    return runCatching {
        val json = JsonParser.parseString(raw).asJsonObject
        val text = json.get("message_text")?.takeIf { it.isJsonPrimitive }?.asString
        val error = json.get("error")?.takeIf { it.isJsonPrimitive }?.asString
        val message = json.get("message")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
        text?.takeIf { it.isNotBlank() }
            ?: error?.takeIf { it.isNotBlank() }
            ?: message?.takeIf { it.isNotBlank() }
    }.getOrNull() ?: "No se pudo completar la operación ($code)."
}

suspend fun <T> apiCall(block: suspend () -> Response<T>): T {
    val response = try {
        block()
    } catch (e: IOException) {
        throw ApiException("Sin conexión. Revisa tu internet e inténtalo de nuevo.")
    }
    if (!response.isSuccessful) {
        val raw = response.errorBody()?.string()
        throw ApiException(parseApiError(raw, response.code()))
    }
    return response.body() ?: throw ApiException("El servidor no devolvió datos.")
}
