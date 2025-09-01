package org.ecommerce.grpc

import io.grpc.stub.StreamObserver
import net.devh.boot.grpc.server.service.GrpcService
import org.ecommerce.service.InventoryService
import inventory.Inventory
import inventory.InventoryServiceGrpc
import org.slf4j.LoggerFactory

@GrpcService
class InventoryGrpcService(
    private val inventoryService: InventoryService
) : InventoryServiceGrpc.InventoryServiceImplBase() {

    private val logger = LoggerFactory.getLogger(InventoryGrpcService::class.java)

    override fun allocateStock(
        request: Inventory.AllocateStockRequest,
        responseObserver: StreamObserver<Inventory.AllocateStockResponse>
    ) {
        try {
            // Call service and get list of stock results
            val results = inventoryService.allocateStock(request.lineItemsList)

            // Determine overall success: all items must be available
            val allAvailable = results.all { it.isAvailable }

            // Construct message summarizing any out-of-stock items
            val failedItems = results.filter { !it.isAvailable }
                .joinToString { "${it.sku} (available: ${it.availableQuantity})" }
            val message = if (allAvailable) {
                "All items allocated successfully"
            } else {
                "Insufficient stock for: $failedItems"
            }

            val response = Inventory.AllocateStockResponse.newBuilder()
                .setSuccess(allAvailable)
                .setMessage(message)
                .build()

            responseObserver.onNext(response)
            responseObserver.onCompleted()
        } catch (ex: Exception) {
            logger.error("Error allocating stock", ex)
            val response = Inventory.AllocateStockResponse.newBuilder()
                .setSuccess(false)
                .setMessage("Error allocating stock: ${ex.message}")
                .build()
            responseObserver.onNext(response)
            responseObserver.onCompleted()
        }
    }
}
