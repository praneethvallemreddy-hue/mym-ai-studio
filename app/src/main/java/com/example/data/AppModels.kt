package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "organizations")
data class Organization(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val inviteCode: String
)

@Entity(tableName = "users")
data class AppUser(
    @PrimaryKey val username: String,
    val fullName: String,
    val role: String, // "ADMIN", "MANAGER", "OPERATOR"
    val orgId: Int
)

@Entity(tableName = "stock_purchases")
data class StockPurchase(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val farmerName: String,
    val date: String,
    val bags: Int,
    val remainingBags: Int,
    val weight: Double,
    val rate: Double,
    val variety: String,
    val amount: Double,
    val coldStorageCompartment: String,
    val bondNumber: String,
    val purchaseType: String, // e.g., "Commission", "Direct"
    val parts: String,
    val enteredBy: String, // username
    val orgId: Int
)

@Entity(tableName = "sales")
data class Sale(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateOfSale: String,
    val bags: Int,
    val saleAc: String, // Buyer / Account Name
    val weight: Double,
    val rate: Double,
    val amount: Double,
    val paymentReceived: Boolean,
    val linkedStockPurchaseId: Int? = null,
    val enteredBy: String, // username
    val orgId: Int
)
