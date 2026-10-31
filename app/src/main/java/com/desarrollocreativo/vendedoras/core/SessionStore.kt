package com.desarrollocreativo.vendedoras.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore by preferencesDataStore(name = "session")

@Singleton
class SessionStore @Inject constructor(
    @ApplicationContext context: Context,
    private val gson: Gson,
) {
    private val dataStore = context.sessionDataStore
    private val key = stringPreferencesKey("session_json")
    private val tokenRef = AtomicReference<String?>(null)
    private val tenantRef = AtomicReference<String?>(null)

    val session: Flow<Session?> = dataStore.data.map { prefs ->
        val json = prefs[key] ?: return@map null
        runCatching { gson.fromJson(json, Session::class.java) }.getOrNull()
    }.map { value ->
        tokenRef.set(value?.token)
        tenantRef.set(value?.tenant)
        value
    }

    fun token(): String? = tokenRef.get()

    /** Subdominio del tenant; la API lo exige vía X-Tenant en hosts locales/IP. */
    fun tenant(): String? = tenantRef.get()

    /** Disponible antes del login para que el interceptor envíe X-Tenant. */
    fun primeTenant(value: String?) {
        tenantRef.set(value?.trim()?.takeIf { it.isNotEmpty() })
    }

    suspend fun save(session: Session) {
        tokenRef.set(session.token)
        tenantRef.set(session.tenant)
        dataStore.edit { it[key] = gson.toJson(session) }
    }

    suspend fun clear() {
        tokenRef.set(null)
        tenantRef.set(null)
        dataStore.edit { it.remove(key) }
    }
}
