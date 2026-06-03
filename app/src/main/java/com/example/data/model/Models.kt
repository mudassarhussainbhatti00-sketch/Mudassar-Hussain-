package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val price: Double,
    val category: String = "General"
)

data class BillItem(
    val name: String,
    val price: Double,
    val quantity: Int
) {
    val total: Double
        get() = price * quantity
}

@Entity(tableName = "bills")
data class Bill(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerName: String,
    val customerPhone: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val itemsJson: String, // Stringified List<BillItem>
    val discount: Double = 0.0,
    val tax: Double = 0.0,
    val isPaid: Boolean = true
)
