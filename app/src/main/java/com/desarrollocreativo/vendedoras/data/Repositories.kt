package com.desarrollocreativo.vendedoras.data

import android.content.Context
import android.net.Uri
import com.desarrollocreativo.vendedoras.core.ApiException
import com.desarrollocreativo.vendedoras.core.ApiUrls
import com.desarrollocreativo.vendedoras.core.NetworkMonitor
import com.desarrollocreativo.vendedoras.core.Session
import com.desarrollocreativo.vendedoras.core.SessionStore
import com.desarrollocreativo.vendedoras.core.apiCall
import com.desarrollocreativo.vendedoras.core.di.ApiFactory
import com.desarrollocreativo.vendedoras.openapi.models.ClientCreateRequest
import com.desarrollocreativo.vendedoras.openapi.models.ClientSearchHit
import com.desarrollocreativo.vendedoras.openapi.models.LoginRequest
import com.desarrollocreativo.vendedoras.openapi.models.Product
import com.desarrollocreativo.vendedoras.openapi.models.ProductIndexRequest
import com.desarrollocreativo.vendedoras.openapi.models.Sale
import com.desarrollocreativo.vendedoras.openapi.models.SaleCreateRequest
import com.desarrollocreativo.vendedoras.openapi.models.SaleIndexRequest
import com.desarrollocreativo.vendedoras.openapi.models.SalesConfigResponse
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody

@Singleton
class AuthRepository @Inject constructor(
    private val apiFactory: ApiFactory,
    private val sessionStore: SessionStore,
    private val network: NetworkMonitor,
) {
    suspend fun login(tenant: String, email: String, password: String): Session {
        ensureOnline()
        val baseUrl = ApiUrls.baseUrl(tenant)
        val schema = tenant.trim()
        sessionStore.primeTenant(schema)
        val response = try {
            apiCall {
                apiFactory.auth(baseUrl).login(
                    LoginRequest(email = email.trim(), password = password, tenant = schema),
                    xTenant = schema,
                )
            }
        } catch (e: Exception) {
            sessionStore.primeTenant(null)
            throw e
        }
        val token = response.accessToken ?: run {
            sessionStore.primeTenant(null)
            throw ApiException("El servidor no devolvió un token.")
        }
        val user = response.user
        val session = Session(
            token = token,
            tenant = tenant.trim(),
            baseUrl = baseUrl,
            fullName = user?.fullName?.trim().orEmpty().ifBlank { email.trim() },
            email = user?.email ?: email.trim(),
            sucursaleId = user?.sucursaleId,
            sucursaleName = user?.sucursale?.name,
            permissions = user?.permissions.orEmpty(),
        )
        sessionStore.save(session)
        return session
    }

    suspend fun logout() {
        val session = current()
        if (session != null && network.isOnline()) {
            runCatching { apiFactory.auth(session.baseUrl).logout() }
        }
        sessionStore.clear()
    }

    private suspend fun current(): Session? = sessionStore.session.first()

    private fun ensureOnline() {
        if (!network.isOnline()) {
            throw ApiException("Sin conexión. No se puede continuar sin internet.")
        }
    }
}

@Singleton
class CatalogRepository @Inject constructor(
    private val apiFactory: ApiFactory,
    private val sessionStore: SessionStore,
    private val network: NetworkMonitor,
    @ApplicationContext private val context: Context,
) {
    suspend fun ping(): Boolean {
        val session = current() ?: return false
        if (!network.isOnline()) return false
        return runCatching {
            apiFactory.health(session.baseUrl).health().isSuccessful
        }.getOrDefault(false)
    }

    suspend fun listProducts(search: String, page: Int): Pair<List<Product>, Int> {
        val session = requireSession()
        val response = apiCall {
            apiFactory.products(session.baseUrl).listProducts(
                page = page,
                productIndexRequest = ProductIndexRequest(search = search.ifBlank { null }),
            )
        }
        return response.products?.data.orEmpty() to (response.totalPage ?: 1)
    }

    suspend fun showProduct(id: Int): Product {
        val session = requireSession()
        val response = apiCall { apiFactory.products(session.baseUrl).showProduct(id) }
        return response.product ?: throw ApiException("Producto no encontrado.")
    }

    suspend fun saveProduct(
        id: Int?,
        title: String,
        sku: String,
        price: Double,
        imageUrl: String,
        imageUri: Uri?,
    ): Product {
        val session = requireSession()
        val filePart = imageUri?.let { uri ->
            val file = copyToCache(uri)
            val body = file.asRequestBody("image/*".toMediaTypeOrNull())
            MultipartBody.Part.createFormData("image", file.name, body)
        }
        val response = if (id == null) {
            apiCall {
                apiFactory.products(session.baseUrl).createMobileProduct(
                    title = title,
                    price = price,
                    sku = sku.ifBlank { null },
                    imagen = imageUrl.ifBlank { null },
                    image = filePart,
                )
            }
        } else {
            apiCall {
                apiFactory.products(session.baseUrl).updateMobileProduct(
                    id = id,
                    title = title,
                    price = price,
                    sku = sku.ifBlank { null },
                    imagen = imageUrl.ifBlank { null },
                    image = filePart,
                )
            }
        }
        return response.product ?: throw ApiException("No se pudo guardar el producto.")
    }

    suspend fun searchClients(query: String): List<ClientSearchHit> {
        val session = requireSession()
        val response = apiCall { apiFactory.sales(session.baseUrl).searchClient(query) }
        return response.clients.orEmpty()
    }

    suspend fun createClient(fullName: String, document: String, phone: String, typeClient: Int): ClientSearchHit {
        val session = requireSession()
        val response = apiCall {
            apiFactory.clients(session.baseUrl).createClient(
                ClientCreateRequest(
                    fullName = fullName,
                    nDocument = document,
                    phone = phone.ifBlank { null },
                    typeClient = typeClient,
                    typeDocument = "NIT",
                ),
            )
        }
        if (response.message == 403 || response.client?.id == null) {
            throw ApiException(response.messageText ?: "No se pudo crear el cliente.")
        }
        val client = response.client
        return ClientSearchHit(
            id = client.id,
            fullName = client.fullName,
            nDocument = client.nDocument,
            phone = client.phone,
            typeClient = client.typeClient,
            typeDocument = client.typeDocument,
        )
    }

    suspend fun searchProducts(query: String): List<Product> {
        val session = requireSession()
        val response = apiCall { apiFactory.sales(session.baseUrl).searchProduct(query) }
        return response.products?.data.orEmpty()
    }

    suspend fun salesConfig(): SalesConfigResponse {
        val session = requireSession()
        return apiCall { apiFactory.sales(session.baseUrl).salesConfig() }
    }

    suspend fun createSale(request: SaleCreateRequest) {
        val session = requireSession()
        apiCall { apiFactory.sales(session.baseUrl).createSale(request) }
    }

    suspend fun listSales(start: String?, end: String?, page: Int): Pair<List<Sale>, Int> {
        val session = requireSession()
        val response = apiCall {
            apiFactory.sales(session.baseUrl).listSales(
                page = page,
                saleIndexRequest = SaleIndexRequest(startDate = start, endDate = end),
            )
        }
        return response.sales?.data.orEmpty() to (response.totalPage ?: 1)
    }

    private suspend fun requireSession(): Session {
        if (!network.isOnline()) {
            throw ApiException("Sin conexión. No se puede continuar sin internet.")
        }
        return current() ?: throw ApiException("Sesión vencida. Vuelve a entrar.")
    }

    private suspend fun current(): Session? = sessionStore.session.first()

    private fun copyToCache(uri: Uri): File {
        val file = File(context.cacheDir, "producto-${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "No se pudo leer la imagen." }
            file.outputStream().use { output -> input.copyTo(output) }
        }
        return file
    }
}
