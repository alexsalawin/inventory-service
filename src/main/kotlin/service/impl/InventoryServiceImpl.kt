package org.ecommerce.service.impl

import inventory.Inventory
import org.ecommerce.dto.StockCheckResult
import org.ecommerce.repository.InventoryRepository
import org.ecommerce.service.InventoryService
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.web.reactive.function.client.WebClient
import java.time.Duration

@Service
class InventoryServiceImpl(
    private val inventoryRepository: InventoryRepository,
    private val shipBobWebClient: WebClient
) : InventoryService {

    private val logger = LoggerFactory.getLogger(InventoryServiceImpl::class.java)

    override fun allocateStock(lineItems: List<Inventory.LineItem>): List<StockCheckResult> {
        val results = mutableListOf<StockCheckResult>()

        for (item in lineItems) {
            val sku = item.sku
            val qty = item.quantity

            val localStock = inventoryRepository.findBySku(sku)?.quantity ?: 0
            var isAvailable = localStock >= qty
            var availableQty = localStock

            if (!isAvailable) {
                val shipBobQty = checkShipBobStockWithRetry(sku)
                availableQty += shipBobQty
                isAvailable = availableQty >= qty
            }

            results.add(StockCheckResult(sku, availableQty, isAvailable))
        }

        // Decrement local stock for items that are available
        lineItems.forEach { item ->
            val stockResult = results.find { it.sku == item.sku }
            if (stockResult != null && stockResult.isAvailable) {
                inventoryRepository.decrementStock(item.sku, item.quantity)
            }
        }

        return results
    }

    private fun checkShipBobStockWithRetry(sku: String, attempts: Int = 3): Int {
        repeat(attempts) { attempt ->
            try {
                val response = shipBobWebClient.get()
                    .uri("/inventory?sku=$sku")
                    .retrieve()
                    .bodyToMono(Map::class.java)
                    .block(Duration.ofSeconds(5))

                return (response?.get("available") as? Int) ?: 0
            } catch (ex: Exception) {
                logger.warn("Attempt ${attempt + 1} failed for SKU $sku: ${ex.message}")
                Thread.sleep((1000L * (attempt + 1)))
            }
        }
        return 0
    }
}
