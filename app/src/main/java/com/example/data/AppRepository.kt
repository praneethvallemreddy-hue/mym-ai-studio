package com.example.data

import kotlinx.coroutines.flow.Flow

class AppRepository(private val dao: AppDao) {

    // --- Organizations ---
    val allOrganizations: Flow<List<Organization>> = dao.getAllOrganizationsFlow()

    suspend fun createOrganization(name: String, inviteCode: String): Int {
        val org = Organization(name = name, inviteCode = inviteCode)
        return dao.insertOrganization(org).toInt()
    }

    suspend fun findOrganizationByInviteCode(code: String): Organization? {
        return dao.getOrganizationByInviteCode(code)
    }

    suspend fun findOrganizationById(id: Int): Organization? {
        return dao.getOrganizationById(id)
    }


    // --- Users ---
    suspend fun registerUser(username: String, fullName: String, role: String, orgId: Int): AppUser {
        val user = AppUser(username = username, fullName = fullName, role = role, orgId = orgId)
        dao.insertUser(user)
        return user
    }

    suspend fun getUserByUsername(username: String): AppUser? {
        return dao.getUserByUsername(username)
    }

    fun getUsersInOrganizationFlow(orgId: Int): Flow<List<AppUser>> {
        return dao.getUsersInOrganizationFlow(orgId)
    }

    suspend fun getUsersInOrganization(orgId: Int): List<AppUser> {
        return dao.getUsersInOrganization(orgId)
    }

    suspend fun deleteUser(user: AppUser) {
        dao.deleteUser(user)
    }


    // --- Stock Purchases ---
    fun getStockPurchases(orgId: Int, user: AppUser): Flow<List<StockPurchase>> {
        return if (user.role == "OPERATOR") {
            // OPERATOR only views entries they made
            dao.getStockPurchasesByOperatorFlow(orgId, user.username)
        } else {
            // ADMIN and MANAGER view all entries
            dao.getStockPurchasesFlow(orgId)
        }
    }

    // Always keep an unfiltered flow for compiling overall statistics
    fun getOverallStockPurchases(orgId: Int): Flow<List<StockPurchase>> {
        return dao.getStockPurchasesFlow(orgId)
    }

    suspend fun insertStockPurchase(stock: StockPurchase): Int {
        return dao.insertStockPurchase(stock).toInt()
    }

    suspend fun updateStockPurchase(stock: StockPurchase) {
        dao.updateStockPurchase(stock)
    }

    suspend fun getStockPurchaseById(id: Int): StockPurchase? {
        return dao.getStockPurchaseById(id)
    }

    suspend fun deleteStockPurchase(id: Int) {
        dao.deleteStockPurchaseById(id)
    }


    // --- Sales ---
    fun getSales(orgId: Int, user: AppUser): Flow<List<Sale>> {
        return if (user.role == "OPERATOR") {
            // OPERATOR only views entries they made
            dao.getSalesByOperatorFlow(orgId, user.username)
        } else {
            // ADMIN and MANAGER view all entries
            dao.getSalesFlow(orgId)
        }
    }

    fun getOverallSales(orgId: Int): Flow<List<Sale>> {
        return dao.getSalesFlow(orgId)
    }

    suspend fun insertSale(sale: Sale): Int {
        val saleId = dao.insertSale(sale).toInt()
        
        // Let's decrement the bags in stock_purchase if linked!
        if (sale.linkedStockPurchaseId != null) {
            val stock = dao.getStockPurchaseById(sale.linkedStockPurchaseId)
            if (stock != null) {
                val newRemBags = (stock.remainingBags - sale.bags).coerceAtLeast(0)
                val updatedStock = stock.copy(remainingBags = newRemBags)
                dao.updateStockPurchase(updatedStock)
            }
        }
        return saleId
    }

    suspend fun updateSale(sale: Sale) {
        // If updating sale, retrieve old sale first to handle linked stock adjustments if bags changed
        val oldSale = dao.getSaleById(sale.id)
        dao.updateSale(sale)

        if (sale.linkedStockPurchaseId != null && oldSale != null) {
            val stock = dao.getStockPurchaseById(sale.linkedStockPurchaseId)
            if (stock != null) {
                // Return old sale bags, deduct new sale bags
                val diff = sale.bags - oldSale.bags
                val newRemBags = (stock.remainingBags - diff).coerceAtLeast(0)
                dao.updateStockPurchase(stock.copy(remainingBags = newRemBags))
            }
        }
    }

    suspend fun getSaleById(id: Int): Sale? {
        return dao.getSaleById(id)
    }

    suspend fun deleteSale(id: Int) {
        val sale = dao.getSaleById(id)
        if (sale != null && sale.linkedStockPurchaseId != null) {
            val stock = dao.getStockPurchaseById(sale.linkedStockPurchaseId)
            if (stock != null) {
                val newRemBags = stock.remainingBags + sale.bags
                dao.updateStockPurchase(stock.copy(remainingBags = newRemBags))
            }
        }
        dao.deleteSaleById(id)
    }
}
