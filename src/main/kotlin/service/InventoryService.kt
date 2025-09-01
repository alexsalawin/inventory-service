package org.ecommerce.service

import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono

@Service
class InventoryService(
    private val builder: WebClient.Builder
) {
    private val webClient = builder
        .baseUrl("https://api.shipbob.com/1.0")
        .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
        .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer YOUR_API_KEY")
        .build()

    fun checkInventory(itemId: String): Mono<InventoryResponse> {
        return webClient.get()
            .uri("/inventory/$itemId")
            .retrieve()
            .bodyToMono(InventoryResponse::class.java)
    }
}