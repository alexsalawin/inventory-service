package org.ecommerce.service.impl

import inventory.Inventory
import org.ecommerce.entity.InventoryEntity
import org.ecommerce.repository.InventoryRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.web.reactive.function.client.WebClient
import reactor.core.publisher.Mono

class InventoryServiceImplTest {

    private lateinit var inventoryRepository: InventoryRepository
    private lateinit var shipBobWebClient: WebClient
    private lateinit var webClientRequest: WebClient.RequestHeadersUriSpec<*>
    private lateinit var webClientResponse: WebClient.ResponseSpec
    private lateinit var inventoryService: InventoryServiceImpl

    @BeforeEach
    fun setup() {
        inventoryRepository = mock(InventoryRepository::class.java)
        shipBobWebClient = mock(WebClient::class.java)
        webClientRequest = mock(WebClient.RequestHeadersUriSpec::class.java)
        webClientResponse = mock(WebClient.ResponseSpec::class.java)

        `when`(shipBobWebClient.get()).thenReturn(webClientRequest)
        `when`(webClientRequest.uri(anyString())).thenReturn(webClientRequest)
        `when`(webClientRequest.retrieve()).thenReturn(webClientResponse)

        inventoryService = InventoryServiceImpl(inventoryRepository, shipBobWebClient)
    }

    @Test
    fun `allocateStock returns available stock from local repository`() {
        val lineItem = Inventory.LineItem.newBuilder()
            .setSku("sku123")
            .setQuantity(5)
            .build()

        `when`(inventoryRepository.findBySku("sku123")).thenReturn(mockInventoryEntity(10))

        val results = inventoryService.allocateStock(listOf(lineItem))

        assertEquals(1, results.size)
        assertEquals("sku123", results[0].sku)
        assertEquals(10, results[0].availableQuantity)
        assertEquals(true, results[0].isAvailable)
        verify(inventoryRepository).decrementStock("sku123", 5)
    }

    @Test
    fun `allocateStock checks WMS when local stock insufficient`() {
        val lineItem = Inventory.LineItem.newBuilder()
            .setSku("sku456")
            .setQuantity(8)
            .build()

        `when`(inventoryRepository.findBySku("sku456")).thenReturn(mockInventoryEntity(3))
        `when`(webClientResponse.bodyToMono(Map::class.java))
            .thenReturn(Mono.just(mapOf("available" to 10)))

        val results = inventoryService.allocateStock(listOf(lineItem))

        assertEquals(1, results.size)
        assertEquals("sku456", results[0].sku)
        assertEquals(13, results[0].availableQuantity)
        assertEquals(true, results[0].isAvailable)
        verify(inventoryRepository).decrementStock("sku456", 8)
    }

    @Test
    fun `allocateStock fails when not enough stock locally or in WMS`() {
        val lineItem = Inventory.LineItem.newBuilder()
            .setSku("sku789")
            .setQuantity(15)
            .build()

        `when`(inventoryRepository.findBySku("sku789")).thenReturn(mockInventoryEntity(5))
        `when`(webClientResponse.bodyToMono(Map::class.java))
            .thenReturn(Mono.just(mapOf("available" to 5)))

        val results = inventoryService.allocateStock(listOf(lineItem))

        assertEquals(1, results.size)
        assertEquals("sku789", results[0].sku)
        assertEquals(10, results[0].availableQuantity)
        assertEquals(false, results[0].isAvailable)
        verify(inventoryRepository, never()).decrementStock(anyString(), anyInt())
    }

    private fun mockInventoryEntity(quantity: Int): InventoryEntity {
        return InventoryEntity(
            id = 1L,
            sku = "dummySku",
            quantity = quantity
        )
    }
}
