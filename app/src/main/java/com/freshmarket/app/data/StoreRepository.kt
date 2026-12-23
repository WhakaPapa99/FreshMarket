package com.freshmarket.app.data

import android.content.Context
import com.freshmarket.app.BuildConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class StoreRepository(context: Context) {
    val local = LocalStore(context.applicationContext)
    private val api = Retrofit.Builder().baseUrl(BuildConfig.API_BASE_URL)
        .addConverterFactory(GsonConverterFactory.create()).build().create(StoreApi::class.java)

    suspend fun products(language: String): List<Product> = api.products(language).products.filter { it.stock > 0 }
    suspend fun checkout(request: CreateOrderRequest) = api.createOrder(request)
    suspend fun history() = api.orderHistory().pedidos
}
