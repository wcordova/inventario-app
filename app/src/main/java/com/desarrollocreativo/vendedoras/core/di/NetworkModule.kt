package com.desarrollocreativo.vendedoras.core.di

import com.desarrollocreativo.vendedoras.core.SessionStore
import com.desarrollocreativo.vendedoras.core.UnauthorizedNotifier
import com.desarrollocreativo.vendedoras.openapi.apis.AuthApi
import com.desarrollocreativo.vendedoras.openapi.apis.ClientesApi
import com.desarrollocreativo.vendedoras.openapi.apis.HealthApi
import com.desarrollocreativo.vendedoras.openapi.apis.ProductosApi
import com.desarrollocreativo.vendedoras.openapi.apis.VentasApi
import com.google.gson.Gson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.lang.reflect.Type
import javax.inject.Singleton
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Converter
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun gson(): Gson = Gson()

    @Provides
    @Singleton
    fun okHttp(sessionStore: SessionStore, unauthorized: UnauthorizedNotifier): OkHttpClient {
        val auth = Interceptor { chain ->
            val request = chain.request()
            val path = request.url.encodedPath
            val token = sessionStore.token()
            val tenant = sessionStore.tenant()
            val builder = request.newBuilder()
            // En local/IP la API no tiene subdominio; el schema se resuelve con X-Tenant.
            if (!tenant.isNullOrBlank() && request.header("X-Tenant").isNullOrBlank()) {
                builder.header("X-Tenant", tenant)
            }
            if (!token.isNullOrBlank() && !path.endsWith("/auth/login")) {
                builder.header("Authorization", "Bearer $token")
            }
            val response = chain.proceed(builder.build())
            if (response.code == 401 && !path.endsWith("/auth/login")) {
                unauthorized.notifyUnauthorized()
            }
            response
        }
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .addInterceptor(auth)
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun apiFactory(okHttp: OkHttpClient, gson: Gson): ApiFactory = ApiFactory(okHttp, gson)
}

class ApiFactory(
    private val okHttp: OkHttpClient,
    private val gson: Gson,
) {
    private fun retrofit(baseUrl: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttp)
            .addConverterFactory(ScalarPartConverter())
            .addConverterFactory(ScalarsConverterFactory.create())
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    fun auth(baseUrl: String): AuthApi = retrofit(baseUrl).create(AuthApi::class.java)
    fun products(baseUrl: String): ProductosApi = retrofit(baseUrl).create(ProductosApi::class.java)
    fun clients(baseUrl: String): ClientesApi = retrofit(baseUrl).create(ClientesApi::class.java)
    fun sales(baseUrl: String): VentasApi = retrofit(baseUrl).create(VentasApi::class.java)
    fun health(baseUrl: String): HealthApi = retrofit(baseUrl).create(HealthApi::class.java)
}

/** Convierte textos y números de multipart a texto plano, no a JSON. */
private class ScalarPartConverter : Converter.Factory() {
    override fun requestBodyConverter(
        type: Type,
        parameterAnnotations: Array<out Annotation>,
        methodAnnotations: Array<out Annotation>,
        retrofit: Retrofit,
    ): Converter<*, RequestBody>? {
        val raw = type as? Class<*> ?: return null
        if (raw == String::class.java || raw == java.lang.Double::class.java || raw == java.lang.Integer::class.java) {
            return Converter<Any, RequestBody> { value ->
                value.toString().toRequestBody("text/plain".toMediaType())
            }
        }
        return null
    }
}
