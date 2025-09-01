package org.ecommerce.service

import inventory.Inventory
import org.ecommerce.dto.StockCheckResult

interface InventoryService {
    fun allocateStock(lineItems: List<Inventory.LineItem>): List<StockCheckResult>
}