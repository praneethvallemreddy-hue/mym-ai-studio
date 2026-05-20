package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.data.AppUser
import com.example.data.Organization
import com.example.data.Sale
import com.example.data.StockPurchase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AppRepository
    
    // UI Language State
    val language = MutableStateFlow(AppLanguage.ENGLISH)
    
    // User Session States
    val currentOrg = MutableStateFlow<Organization?>(null)
    val currentUser = MutableStateFlow<AppUser?>(null)
    
    // Form / Navigation Screen state
    // Screens: "auth", "dashboard", "purchases", "sales", "analytics", "setup_org_screen"
    val currentScreen = MutableStateFlow("auth")
    
    // Selected records for editing (if any)
    val editingPurchase = MutableStateFlow<StockPurchase?>(null)
    val editingSale = MutableStateFlow<Sale?>(null)

    // Current lists of users in the active organization
    val orgUsers = MutableStateFlow<List<AppUser>>(emptyList())

    // Direct filters for lists
    val paymentFilter = MutableStateFlow("ALL") // "ALL", "RECEIVED", "NOT_RECEIVED"
    val varietyFilter = MutableStateFlow("ALL") // Chilli varieties filter
    val operatorFilter = MutableStateFlow("ALL") // Filter records by who entered it

    init {
        val database = AppDatabase.getDatabase(application)
        repository = AppRepository(database.dao())
        
        // Seed some sample organization and users on initial start to make testing instantaneous & beautiful!
        viewModelScope.launch {
            var isInitialized = false
            repository.allOrganizations.collect { orgList ->
                if (isInitialized) return@collect
                isInitialized = true
                if (orgList.isEmpty()) {
                    seedSampleData()
                } else {
                    // Try to auto-log in first user for instantaneous convenience but allow swiping
                    val firstOrg = orgList.first()
                    currentOrg.value = firstOrg
                    val users = repository.getUsersInOrganization(firstOrg.id)
                    if (users.isNotEmpty()) {
                        currentUser.value = users.firstOrNull { it.role == "ADMIN" } ?: users.first()
                        orgUsers.value = users
                        currentScreen.value = "dashboard"
                    }
                }
            }
        }
    }

    private suspend fun seedSampleData() {
        val orgId = repository.createOrganization("Sri Lakshmi Mirchi Yard", "MIRCHI-77")
        val admin = repository.registerUser("admin1", "Chandra Sekhar (Admin)", "ADMIN", orgId)
        val manager = repository.registerUser("mgr_venkat", "Venkat Rao (Manager)", "MANAGER", orgId)
        val operator = repository.registerUser("opt_ramu", "Ramu K. (Operator)", "OPERATOR", orgId)
        
        // Save some sample purchases
        repository.insertStockPurchase(
            StockPurchase(
                farmerName = "Koteswara Rao",
                date = "2026-05-18",
                bags = 120,
                remainingBags = 70,
                weight = 84.5,
                rate = 18500.0,
                variety = "Teja Star",
                amount = 1563250.0,
                coldStorageCompartment = "Block A-3",
                bondNumber = "B-23114",
                purchaseType = "Commission Base",
                parts = "Rack 4 / Tier 2",
                enteredBy = "admin1",
                orgId = orgId
            )
        )
        repository.insertStockPurchase(
            StockPurchase(
                farmerName = "Y. Sambasiva Rao",
                date = "2026-05-19",
                bags = 200,
                remainingBags = 200,
                weight = 142.0,
                rate = 16200.0,
                variety = "341 Guntur",
                amount = 2300400.0,
                coldStorageCompartment = "Block B-1",
                bondNumber = "B-99232",
                purchaseType = "Direct Purchase",
                parts = "Rack 1-2 / General Area",
                enteredBy = "opt_ramu",
                orgId = orgId
            )
        )

        // Save some sample sales
        repository.insertSale(
            Sale(
                dateOfSale = "2026-05-19",
                bags = 50,
                saleAc = "Srinivasa Traders",
                weight = 35.2,
                rate = 19100.0,
                amount = 672320.0,
                paymentReceived = true,
                linkedStockPurchaseId = 1,
                enteredBy = "mgr_venkat",
                orgId = orgId
            )
        )
        repository.insertSale(
            Sale(
                dateOfSale = "2026-05-20",
                bags = 40,
                saleAc = "Nataraj Masala Corp",
                weight = 28.0,
                rate = 16800.0,
                amount = 470400.0,
                paymentReceived = false,
                linkedStockPurchaseId = 2,
                enteredBy = "opt_ramu",
                orgId = orgId
            )
        )

        val updatedUsers = repository.getUsersInOrganization(orgId)
        currentOrg.value = Organization(id = orgId, name = "Sri Lakshmi Mirchi Yard", inviteCode = "MIRCHI-77")
        currentUser.value = admin
        orgUsers.value = updatedUsers
        currentScreen.value = "dashboard"
    }

    // --- Authentication Actions ---
    fun handleSetupOrg(orgName: String, adminUsername: String, adminFullName: String) {
        viewModelScope.launch {
            val code = "MIRCHI-${Random.nextInt(100, 999)}"
            val orgId = repository.createOrganization(orgName, code)
            val admin = repository.registerUser(adminUsername.trim().lowercase(), adminFullName, "ADMIN", orgId)
            
            val createdOrg = repository.findOrganizationById(orgId)
            currentOrg.value = createdOrg
            currentUser.value = admin
            
            refreshUsersList()
            currentScreen.value = "dashboard"
        }
    }

    fun handleJoinOrg(inviteCode: String, username: String, fullName: String, role: String) {
        viewModelScope.launch {
            val org = repository.findOrganizationByInviteCode(inviteCode.trim().uppercase())
            if (org != null) {
                val registered = repository.registerUser(username.trim().lowercase(), fullName, role, org.id)
                currentOrg.value = org
                currentUser.value = registered
                refreshUsersList()
                currentScreen.value = "dashboard"
            }
        }
    }

    fun switchActiveUser(user: AppUser) {
        viewModelScope.launch {
            currentUser.value = user
            // Reset filters on user switch to prevent weird views
            paymentFilter.value = "ALL"
            varietyFilter.value = "ALL"
            operatorFilter.value = "ALL"
        }
    }

    fun addUserToOrganization(username: String, fullName: String, role: String) {
        val org = currentOrg.value ?: return
        viewModelScope.launch {
            repository.registerUser(username.trim().lowercase(), fullName, role, org.id)
            refreshUsersList()
        }
    }

    private suspend fun refreshUsersList() {
        val org = currentOrg.value ?: return
        orgUsers.value = repository.getUsersInOrganization(org.id)
    }

    fun logout() {
        currentUser.value = null
        currentOrg.value = null
        currentScreen.value = "auth"
    }

    // --- Dynamic Reactive Queries for UI ---
    
    // User scoped Stock Purchases
    val stockPurchases: StateFlow<List<StockPurchase>> = combine(
        currentOrg,
        currentUser
    ) { org, user ->
        Pair(org, user)
    }.flatMapLatest { (org, user) ->
        if (org == null || user == null) {
            flowOf(emptyList())
        } else {
            repository.getStockPurchases(org.id, user)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Overall unfiltered lists for Analytics & Admin reports
    val overallStockPurchases: StateFlow<List<StockPurchase>> = currentOrg.flatMapLatest { org ->
        if (org == null) {
            flowOf(emptyList())
        } else {
            repository.getOverallStockPurchases(org.id)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // User scoped Sales
    val sales: StateFlow<List<Sale>> = combine(
        currentOrg,
        currentUser
    ) { org, user ->
        Pair(org, user)
    }.flatMapLatest { (org, user) ->
        if (org == null || user == null) {
            flowOf(emptyList())
        } else {
            repository.getSales(org.id, user)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Overall unfiltered sales for Analytics & Admin reports
    val overallSales: StateFlow<List<Sale>> = currentOrg.flatMapLatest { org ->
        if (org == null) {
            flowOf(emptyList())
        } else {
            repository.getOverallSales(org.id)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered scoped collections
    val filteredStockPurchases: StateFlow<List<StockPurchase>> = combine(
        stockPurchases,
        varietyFilter,
        operatorFilter
    ) { list, variety, operator ->
        var result = list
        if (variety != "ALL") {
            result = result.filter { it.variety.equals(variety, ignoreCase = true) }
        }
        if (operator != "ALL") {
            result = result.filter { it.enteredBy.equals(operator, ignoreCase = true) }
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSales: StateFlow<List<Sale>> = combine(
        sales,
        paymentFilter,
        varietyFilter, // In sales we can match against variety from overall stock if linked, or direct variety
        operatorFilter,
        overallStockPurchases
    ) { list, payment, variety, operator, purchases ->
        var result = list
        if (payment == "RECEIVED") {
            result = result.filter { it.paymentReceived }
        } else if (payment == "NOT_RECEIVED") {
            result = result.filter { !it.paymentReceived }
        }
        if (operator != "ALL") {
            result = result.filter { it.enteredBy.equals(operator, ignoreCase = true) }
        }
        if (variety != "ALL") {
            // Find stock parent to check variety
            result = result.filter { sale ->
                val matchingStock = purchases.find { it.id == sale.linkedStockPurchaseId }
                matchingStock?.variety?.equals(variety, ignoreCase = true) ?: false
            }
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Action Methods ---
    fun savePurchase(
        id: Int = 0,
        farmerName: String,
        date: String,
        bags: Int,
        weight: Double,
        rate: Double,
        variety: String,
        amount: Double,
        coldStorageCompartment: String,
        bondNumber: String,
        purchaseType: String,
        parts: String
    ) {
        val org = currentOrg.value ?: return
        val user = currentUser.value ?: return
        val finalDate = if (date.isBlank()) SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) else date
        
        viewModelScope.launch {
            if (id == 0) {
                val stock = StockPurchase(
                    id = 0,
                    farmerName = farmerName,
                    date = finalDate,
                    bags = bags,
                    remainingBags = bags,
                    weight = weight,
                    rate = rate,
                    variety = variety,
                    amount = amount,
                    coldStorageCompartment = coldStorageCompartment,
                    bondNumber = bondNumber,
                    purchaseType = purchaseType,
                    parts = parts,
                    enteredBy = user.username,
                    orgId = org.id
                )
                repository.insertStockPurchase(stock)
            } else {
                val old = repository.getStockPurchaseById(id) ?: return@launch
                val updated = old.copy(
                    farmerName = farmerName,
                    date = finalDate,
                    bags = bags,
                    remainingBags = bags - (old.bags - old.remainingBags), // compensate remaining bags
                    weight = weight,
                    rate = rate,
                    variety = variety,
                    amount = amount,
                    coldStorageCompartment = coldStorageCompartment,
                    bondNumber = bondNumber,
                    purchaseType = purchaseType,
                    parts = parts
                )
                repository.updateStockPurchase(updated)
            }
            editingPurchase.value = null
            currentScreen.value = "purchases"
        }
    }

    fun saveSale(
        id: Int = 0,
        dateOfSale: String,
        bags: Int,
        saleAc: String,
        weight: Double,
        rate: Double,
        amount: Double,
        paymentReceived: Boolean,
        linkedStockPurchaseId: Int?
    ) {
        val org = currentOrg.value ?: return
        val user = currentUser.value ?: return
        val finalDate = if (dateOfSale.isBlank()) SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) else dateOfSale

        viewModelScope.launch {
            if (id == 0) {
                val sale = Sale(
                    id = 0,
                    dateOfSale = finalDate,
                    bags = bags,
                    saleAc = saleAc,
                    weight = weight,
                    rate = rate,
                    amount = amount,
                    paymentReceived = paymentReceived,
                    linkedStockPurchaseId = linkedStockPurchaseId,
                    enteredBy = user.username,
                    orgId = org.id
                )
                repository.insertSale(sale)
            } else {
                val old = repository.getSaleById(id) ?: return@launch
                val updated = old.copy(
                    dateOfSale = finalDate,
                    bags = bags,
                    saleAc = saleAc,
                    weight = weight,
                    rate = rate,
                    amount = amount,
                    paymentReceived = paymentReceived,
                    linkedStockPurchaseId = linkedStockPurchaseId
                )
                repository.updateSale(updated)
            }
            editingSale.value = null
            currentScreen.value = "sales"
        }
    }

    fun deletePurchase(purchaseId: Int) {
        viewModelScope.launch {
            repository.deleteStockPurchase(purchaseId)
        }
    }

    fun deleteSale(saleId: Int) {
        viewModelScope.launch {
            repository.deleteSale(saleId)
        }
    }

    // --- Import and Export Mechanics (CSV formatting for Microsoft Excel / Google Sheets compatibility containing enteredby tags) ---
    fun exportDataToCsv(): String {
        val org = currentOrg.value ?: return "No Active Org Selected"
        val purchases = overallStockPurchases.value
        val saleList = overallSales.value

        val builder = StringBuilder()
        
        // Header
        builder.append("=== MIRCHI LEDGER EXPORT ===\n")
        builder.append("Organization Name,${org.name}\n")
        builder.append("Invite Code,${org.inviteCode}\n")
        builder.append("Export Date,${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}\n\n")

        // Stock Purchases Sheet
        builder.append("--- PURCHASES & STOCK INWARD ---\n")
        builder.append("Record ID,Farmer Name,Inward Date,Bags Count,Remaining Bags,Weight (Quintals),Rate (Per Bag/Qtl),Variety,Total Amount,Cold Storage Block,Bond Number,Purchase Type,Parts/Compartments,Entered By\n")
        for (item in purchases) {
            builder.append("${item.id},\"${item.farmerName}\",${item.date},${item.bags},${item.remainingBags},${item.weight},${item.rate},\"${item.variety}\",${item.amount},\"${item.coldStorageCompartment}\",\"${item.bondNumber}\",\"${item.purchaseType}\",\"${item.parts}\",\"${item.enteredBy}\"\n")
        }
        
        builder.append("\n")
        
        // Sales Sheet
        builder.append("--- SALES & OUTWARD ---\n")
        builder.append("Sale ID,Date of Sale,Bags Sold,Sale Account (Buyer),Weight Sold,Sale Rate,Total Sale Amount,Payment Status,Linked Stock ID,Entered By\n")
        for (sale in saleList) {
            val status = if (sale.paymentReceived) "RECEIVED" else "PENDING"
            builder.append("${sale.id},${sale.dateOfSale},${sale.bags},\"${sale.saleAc}\",${sale.weight},${sale.rate},${sale.amount},$status,${sale.linkedStockPurchaseId ?: ""},\"${sale.enteredBy}\"\n")
        }

        return builder.toString()
    }

    fun importDataFromCsv(csvText: String): Pair<Boolean, String> {
        val org = currentOrg.value ?: return Pair(false, "No active organization selected to import to.")
        val lines = csvText.lines()
        if (lines.isEmpty() || !csvText.contains("=== MIRCHI LEDGER EXPORT ===")) {
            return Pair(false, "Invalid template header. Please paste a valid Mirchi Yard exported CSV string.")
        }

        var isPurchaseSection = false
        var isSaleSection = false
        var pSuccess = 0
        var sSuccess = 0

        viewModelScope.launch {
            try {
                for (line in lines) {
                    val trimmed = line.trim()
                    if (trimmed.isEmpty()) continue
                    
                    if (trimmed.startsWith("--- PURCHASES")) {
                        isPurchaseSection = true
                        isSaleSection = false
                        continue
                    }
                    if (trimmed.startsWith("--- SALES")) {
                        isPurchaseSection = false
                        isSaleSection = true
                        continue
                    }
                    
                    // Skip column headers
                    if (trimmed.startsWith("Record ID") || trimmed.startsWith("Sale ID")) {
                        continue
                    }

                    if (isPurchaseSection) {
                        val parts = parseCsvLine(trimmed)
                        if (parts.size >= 14) {
                            val farmer = parts[1]
                            val dateStr = parts[2]
                            val bags = parts[3].toIntOrNull() ?: 0
                            val remBags = parts[4].toIntOrNull() ?: bags
                            val weight = parts[5].toDoubleOrNull() ?: 0.0
                            val rate = parts[6].toDoubleOrNull() ?: 0.0
                            val variety = parts[7]
                            val amount = parts[8].toDoubleOrNull() ?: 0.0
                            val coldStorage = parts[9]
                            val bondNum = parts[10]
                            val pType = parts[11]
                            val pParts = parts[12]
                            val enteredBy = parts[13]

                            repository.insertStockPurchase(
                                StockPurchase(
                                    farmerName = farmer,
                                    date = dateStr,
                                    bags = bags,
                                    remainingBags = remBags,
                                    weight = weight,
                                    rate = rate,
                                    variety = variety,
                                    amount = amount,
                                    coldStorageCompartment = coldStorage,
                                    bondNumber = bondNum,
                                    purchaseType = pType,
                                    parts = pParts,
                                    enteredBy = enteredBy.ifBlank { currentUser.value?.username ?: "importer" },
                                    orgId = org.id
                                )
                            )
                            pSuccess++
                        }
                    }

                    if (isSaleSection) {
                        val parts = parseCsvLine(trimmed)
                        if (parts.size >= 10) {
                            val sDate = parts[1]
                            val bags = parts[2].toIntOrNull() ?: 0
                            val buyer = parts[3]
                            val weight = parts[4].toDoubleOrNull() ?: 0.0
                            val rate = parts[5].toDoubleOrNull() ?: 0.0
                            val amount = parts[6].toDoubleOrNull() ?: 0.0
                            val payStatus = parts[7] == "RECEIVED"
                            val linkedId = parts[8].toIntOrNull()
                            val enteredBy = parts[9]

                            repository.insertSale(
                                Sale(
                                    dateOfSale = sDate,
                                    bags = bags,
                                    saleAc = buyer,
                                    weight = weight,
                                    rate = rate,
                                    amount = amount,
                                    paymentReceived = payStatus,
                                    linkedStockPurchaseId = linkedId,
                                    enteredBy = enteredBy.ifBlank { currentUser.value?.username ?: "importer" },
                                    orgId = org.id
                                )
                            )
                            sSuccess++
                        }
                    }
                }
            } catch (e: Exception) {
                // Log/Handle error gracefully
            }
        }

        return Pair(true, "Successfully imported $pSuccess purchases and $sSuccess sales records!")
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '\"') {
                inQuotes = !inQuotes
            } else if (c == ',' && !inQuotes) {
                result.add(cur.toString().trim())
                cur = StringBuilder()
            } else {
                cur.append(c)
            }
            i++
        }
        result.add(cur.toString().trim())
        return result
    }
}
