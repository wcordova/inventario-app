package com.desarrollocreativo.vendedoras.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.desarrollocreativo.vendedoras.openapi.models.ClientSearchHit
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.posDataStore by preferencesDataStore(name = "pos_prefs")

@Singleton
class PosStore @Inject constructor(
    @ApplicationContext context: Context,
    private val gson: Gson,
) {
    private val dataStore = context.posDataStore
    private val lastClientKey = stringPreferencesKey("last_client_json")
    private val favoriteIdsKey = stringSetPreferencesKey("favorite_product_ids")

    val lastClient: Flow<ClientSearchHit?> = dataStore.data.map { prefs ->
        val json = prefs[lastClientKey] ?: return@map null
        runCatching { gson.fromJson(json, ClientSearchHit::class.java) }.getOrNull()
    }

    val favoriteIds: Flow<Set<Int>> = dataStore.data.map { prefs ->
        prefs[favoriteIdsKey].orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
    }

    suspend fun saveLastClient(client: ClientSearchHit) {
        dataStore.edit { it[lastClientKey] = gson.toJson(client) }
    }

    suspend fun toggleFavorite(productId: Int): Boolean {
        var nowFavorite = false
        dataStore.edit { prefs ->
            val current = prefs[favoriteIdsKey].orEmpty().toMutableSet()
            val key = productId.toString()
            if (current.contains(key)) {
                current.remove(key)
                nowFavorite = false
            } else {
                current.add(key)
                nowFavorite = true
            }
            prefs[favoriteIdsKey] = current
        }
        return nowFavorite
    }
}
