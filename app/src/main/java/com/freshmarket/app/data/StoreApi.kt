package com.freshmarket.app.data

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface StoreApi {
    @GET("productos.php") suspend fun products(@Query("idioma") language: String): ProductResponse
    @POST("crear_pedido.php") suspend fun createOrder(@Body request: CreateOrderRequest): OrderResponse
    @GET("historial_pedidos.php") suspend fun orderHistory(): HistoryResponse
}
