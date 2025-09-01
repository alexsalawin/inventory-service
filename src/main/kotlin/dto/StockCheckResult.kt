package org.ecommerce.dto

data class StockCheckResult(
    val sku: String,
    val availableQuantity: Int,
    val isAvailable: Boolean
)
