package org.ecommerce.client

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker
import io.github.resilience4j.retry.annotation.Retry
import org.ecommerce.dto.ShipBobInventoryListResponse
import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestParam

@FeignClient(name = "shipbobClient", url = "\${shipbob.api.base-url}")
    interface ShipBobClient {

        @GetMapping("/2.0/inventory")
        @Retry(name = "shipbobRetry", fallbackMethod = "inventoryFallback")
        @CircuitBreaker(name = "shipbobCircuit", fallbackMethod = "inventoryFallback")
        fun searchInventory(
            @RequestHeader("Authorization") authorization: String,
            @RequestParam("search") sku: String
        ): ShipBobInventoryListResponse

        // Fallback signature must match but add exception last
        fun inventoryFallback(
            authorization: String,
            sku: String,
            ex: Throwable
        ): ShipBobInventoryListResponse = ShipBobInventoryListResponse(emptyList())
    }
