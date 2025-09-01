package org.ecommerce.service.impl

import inventory.Inventory.LineItem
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

    override fun allocateStock(lineItems: List<LineItem>): List<StockCheckResult> {
        val results = mutableListOf<StockCheckResult>()

        for (item in lineItems) {
            val sku = item.sku
            val requestedQty = item.quantity

            // --- Check local DB first ---
            val localStock = inventoryRepository.findBySku(sku)?.quantity ?: 0
            var isAvailable = localStock >= requestedQty
            var availableQuantity = localStock

            // --- Check WMS if local insufficient ---
            if (!isAvailable) {
                val wmsAvailable = checkShipBobStockWithRetry(sku)
                availableQuantity += wmsAvailable
                isAvailable = availableQuantity >= requestedQty
            }

            results.add(StockCheckResult(sku, availableQuantity, isAvailable))

            // --- Decrement local stock if available ---
            if (isAvailable) {
                inventoryRepository.decrementStock(sku, requestedQty)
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
                val availableQty = (response?.get("available") as? Int) ?: 0
                return availableQty
            } catch (ex: Exception) {
                logger.warn("Attempt ${attempt + 1} failed for SKU $sku: ${ex.message}")
                Thread.sleep(1000L * (attempt + 1))
            }
        }
        return 0
    }
}
