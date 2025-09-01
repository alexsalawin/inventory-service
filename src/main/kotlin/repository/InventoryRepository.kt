package org.ecommerce.repository

import org.ecommerce.entity.InventoryEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface InventoryRepository : JpaRepository<InventoryEntity, Long> {

    fun findBySku(sku: String): InventoryEntity?

    @Modifying
    @Transactional
    @Query("UPDATE InventoryEntity i SET i.quantity = i.quantity - :quantity WHERE i.sku = :sku AND i.quantity >= :quantity")
    fun decrementStock(sku: String, quantity: Int): Int
}
