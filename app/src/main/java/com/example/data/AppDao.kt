package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // --- Organization ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrganization(organization: Organization): Long

    @Query("SELECT * FROM organizations WHERE inviteCode = :code LIMIT 1")
    suspend fun getOrganizationByInviteCode(code: String): Organization?

    @Query("SELECT * FROM organizations WHERE id = :id LIMIT 1")
    suspend fun getOrganizationById(id: Int): Organization?

    @Query("SELECT * FROM organizations")
    fun getAllOrganizationsFlow(): Flow<List<Organization>>


    // --- User ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: AppUser)

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): AppUser?

    @Query("SELECT * FROM users WHERE orgId = :orgId")
    fun getUsersInOrganizationFlow(orgId: Int): Flow<List<AppUser>>

    @Query("SELECT * FROM users WHERE orgId = :orgId")
    suspend fun getUsersInOrganization(orgId: Int): List<AppUser>

    @Delete
    suspend fun deleteUser(user: AppUser)


    // --- Stock Purchase ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockPurchase(stockPurchase: StockPurchase): Long

    @Update
    suspend fun updateStockPurchase(stockPurchase: StockPurchase)

    @Query("SELECT * FROM stock_purchases WHERE orgId = :orgId ORDER BY id DESC")
    fun getStockPurchasesFlow(orgId: Int): Flow<List<StockPurchase>>

    @Query("SELECT * FROM stock_purchases WHERE orgId = :orgId AND enteredBy = :username ORDER BY id DESC")
    fun getStockPurchasesByOperatorFlow(orgId: Int, username: String): Flow<List<StockPurchase>>

    @Query("SELECT * FROM stock_purchases WHERE id = :id LIMIT 1")
    suspend fun getStockPurchaseById(id: Int): StockPurchase?

    @Query("DELETE FROM stock_purchases WHERE id = :id")
    suspend fun deleteStockPurchaseById(id: Int)


    // --- Sales ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: Sale): Long

    @Update
    suspend fun updateSale(sale: Sale)

    @Query("SELECT * FROM sales WHERE orgId = :orgId ORDER BY id DESC")
    fun getSalesFlow(orgId: Int): Flow<List<Sale>>

    @Query("SELECT * FROM sales WHERE orgId = :orgId AND enteredBy = :username ORDER BY id DESC")
    fun getSalesByOperatorFlow(orgId: Int, username: String): Flow<List<Sale>>

    @Query("SELECT * FROM sales WHERE id = :id LIMIT 1")
    suspend fun getSaleById(id: Int): Sale?

    @Query("DELETE FROM sales WHERE id = :id")
    suspend fun deleteSaleById(id: Int)
}
