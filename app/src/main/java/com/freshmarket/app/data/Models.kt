package com.freshmarket.app.data

data class Product(
    val id: Int,
    val nameEs: String,
    val nameEn: String,
    val descriptionEs: String = "",
    val descriptionEn: String = "",
    val categoryEs: String = "",
    val categoryEn: String = "",
    val price: Double,
    val stock: Int,
    val imageUrl: String? = null
) {
    fun name(language: String) = if (language == "en") nameEn.ifBlank { nameEs } else nameEs.ifBlank { nameEn }
    fun description(language: String) = if (language == "en") descriptionEn.ifBlank { descriptionEs } else descriptionEs.ifBlank { descriptionEn }
    fun category(language: String) = if (language == "en") categoryEn.ifBlank { categoryEs } else categoryEs.ifBlank { categoryEn }
}

data class CartItem(val product: Product, val quantity: Int)
data class ProductResponse(val status: String = "", val products: List<Product> = emptyList())
data class OrderResponse(val status: String = "", val pedidoId: Int? = null, val mensaje: String? = null)
data class OrderLine(val productoId: Int, val cantidad: Int, val precioUnitario: Double)
data class CreateOrderRequest(
    val clienteNombre: String,
    val direccion: String,
    val total: Double,
    val lineas: List<OrderLine>,
    val requestId: String
)
data class OrderLineSummary(val productId: Int, val nameEs: String, val nameEn: String, val quantity: Int, val unitPrice: Double) {
    fun name(language: String) = if (language == "en") nameEn.ifBlank { nameEs } else nameEs.ifBlank { nameEn }
}
data class OrderSummary(
    val id: Int, val customerName: String, val date: String, val total: Double,
    val lineCount: Int, val lines: List<OrderLineSummary> = emptyList()
)
data class HistoryResponse(val status: String = "", val pedidos: List<OrderSummary> = emptyList())
