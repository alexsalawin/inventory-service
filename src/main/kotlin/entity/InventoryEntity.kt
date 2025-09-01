package org.ecommerce.entity

import jakarta.persistence.*

@Entity
@Table(
    name = "inventory",
    uniqueConstraints = [UniqueConstraint(name = "uk_inventory_sku", columnNames = ["sku"])]
)
data class InventoryEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0L,

    @Column(name = "sku", nullable = false, unique = true)
    val sku: String,

    @Column(name = "quantity", nullable = false)
    var quantity: Int
)

