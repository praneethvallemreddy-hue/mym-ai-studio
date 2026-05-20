package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppUser
import com.example.data.Sale
import com.example.data.StockPurchase
import com.example.data.Organization

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainLedgerScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val language by viewModel.language.collectAsState()
    val currentScreen by viewModel.currentScreen.collectAsState()
    val activeOrg by viewModel.currentOrg.collectAsState()
    val activeUser by viewModel.currentUser.collectAsState()
    val usersList by viewModel.orgUsers.collectAsState()

    // Scoped / Filtered datasets
    val purchasesList by viewModel.filteredStockPurchases.collectAsState()
    val salesList by viewModel.filteredSales.collectAsState()
    val overallStock by viewModel.overallStockPurchases.collectAsState()
    val overallSalesList by viewModel.overallSales.collectAsState()

    // Editing states
    val editingPurchase by viewModel.editingPurchase.collectAsState()
    val editingSale by viewModel.editingSale.collectAsState()

    // Local trigger to show form overlays
    var showAddPurchaseForm by remember { mutableStateOf(false) }
    var showAddSaleForm by remember { mutableStateOf(false) }

    // Helpers to easily fetch localization keys
    fun t(key: String): String = LanguageSupport.translate(key, language)

    val userRef = activeUser

    // Layout Scaffold
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Agriculture,
                                contentDescription = "Logo",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = activeOrg?.name ?: t("app_title"),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                lineHeight = 18.sp
                            )
                            Text(
                                text = if (userRef != null) "${userRef.fullName} • ${userRef.role}" else t("tagline"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                },
                actions = {
                    // Quick user switch dropdown matching high density specs
                    if (activeOrg != null && userRef != null) {
                        var showUserDropdown by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.padding(end = 4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape)
                                    .clickable { showUserDropdown = true }
                                    .testTag("user_switch_chip"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = "Role",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showUserDropdown,
                                onDismissRequest = { showUserDropdown = false }
                            ) {
                                Text(
                                    text = t("switch_user"),
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                usersList.forEach { user ->
                                    DropdownMenuItem(
                                        text = { Text("${user.fullName} (${user.role})") },
                                        onClick = {
                                            viewModel.switchActiveUser(user)
                                            showUserDropdown = false
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(t("switch_user") + " / " + t("cancel")) },
                                    leadingIcon = { Icon(Icons.Default.Logout, contentDescription = "Exit", modifier = Modifier.size(16.dp)) },
                                    onClick = {
                                        viewModel.logout()
                                        showUserDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    // Translator language toggler button text-style matching HTML spec "తె"
                    IconButton(
                        onClick = {
                            viewModel.language.value = if (language == AppLanguage.ENGLISH) AppLanguage.TELUGU else AppLanguage.ENGLISH
                        },
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(32.dp)
                            .testTag("lang_toggle_button")
                    ) {
                        Text(
                            text = if (language == AppLanguage.ENGLISH) "తె" else "EN",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            if (activeUser != null) {
                NavigationBar(modifier = Modifier.testTag("app_navigation_bar")) {
                    NavigationBarItem(
                        selected = currentScreen == "dashboard",
                        onClick = { viewModel.currentScreen.value = "dashboard" },
                        icon = { Icon(Icons.Default.Dashboard, contentDescription = "DashboardView") },
                        label = { Text(t("dashboard"), fontSize = 11.sp) },
                        modifier = Modifier.testTag("nav_btn_dashboard")
                    )
                    NavigationBarItem(
                        selected = currentScreen == "purchases",
                        onClick = { viewModel.currentScreen.value = "purchases" },
                        icon = { Icon(Icons.Default.ReceiptLong, contentDescription = "StockView") },
                        label = { Text(t("stock_purchase"), fontSize = 11.sp) },
                        modifier = Modifier.testTag("nav_btn_purchases")
                    )
                    NavigationBarItem(
                        selected = currentScreen == "sales",
                        onClick = { viewModel.currentScreen.value = "sales" },
                        icon = { Icon(Icons.Default.ShoppingBag, contentDescription = "SaleView") },
                        label = { Text(t("sales"), fontSize = 11.sp) },
                        modifier = Modifier.testTag("nav_btn_sales")
                    )
                    NavigationBarItem(
                        selected = currentScreen == "analytics",
                        onClick = { viewModel.currentScreen.value = "analytics" },
                        icon = { Icon(Icons.Default.BarChart, contentDescription = "ReportsView") },
                        label = { Text(t("analytics"), fontSize = 11.sp) },
                        modifier = Modifier.testTag("nav_btn_analytics")
                    )
                    NavigationBarItem(
                        selected = currentScreen == "organization",
                        onClick = { viewModel.currentScreen.value = "organization" },
                        icon = { Icon(Icons.Default.Business, contentDescription = "OrgView") },
                        label = { Text(t("organization"), fontSize = 11.sp) },
                        modifier = Modifier.testTag("nav_btn_organization")
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Role restriction notification banner to help test role differences transparently
            if (activeUser != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Lock",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${t("role")}: ${activeUser?.role} • Mode: ${if (activeUser?.role == "OPERATOR") t("my_entries") else t("overall_results")}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Text(
                            text = "${t("current_user_tag")}: ${activeUser?.username}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                // Determine Screens
                when (currentScreen) {
                    "auth" -> OnboardingAuthScreen(viewModel, t = ::t)
                    
                    "dashboard" -> DashboardView(
                        overallPurchases = overallStock,
                        overallSales = overallSalesList,
                        t = ::t,
                        onNavigate = { viewModel.currentScreen.value = it }
                    )
                    
                    "purchases" -> PurchasesInwardView(
                        purchases = purchasesList,
                        viewModel = viewModel,
                        editingPurchase = editingPurchase,
                        onAddClick = { showAddPurchaseForm = true },
                        onEditClick = { viewModel.editingPurchase.value = it },
                        t = ::t
                    )
                    
                    "sales" -> SalesOutwardView(
                        sales = salesList,
                        purchasesList = overallStock,
                        viewModel = viewModel,
                        editingSale = editingSale,
                        onAddClick = { showAddSaleForm = true },
                        onEditClick = { viewModel.editingSale.value = it },
                        t = ::t
                    )
                    
                    "analytics" -> AnalyticsReportsView(
                        purchases = overallStock,
                        sales = overallSalesList,
                        viewModel = viewModel,
                        t = ::t
                    )
                    
                    "organization" -> OrganizationView(
                        activeOrg = activeOrg,
                        activeUser = activeUser,
                        usersList = usersList,
                        onAddUser = { uname, name, role -> viewModel.addUserToOrganization(uname, name, role) },
                        t = ::t
                    )
                }

                // Smooth Sliding / Overlay Dialogs for Adding records
                if (showAddPurchaseForm) {
                    PurchaseFormDialog(
                        onDismiss = { showAddPurchaseForm = false },
                        onSave = { farmer, date, bags, weight, rate, variety, amt, storage, bond, ptype, pts ->
                            viewModel.savePurchase(
                                id = 0, farmer, date, bags, weight, rate, variety, amt, storage, bond, ptype, pts
                            )
                            showAddPurchaseForm = false
                        },
                        t = ::t
                    )
                }

                if (editingPurchase != null) {
                    PurchaseFormDialog(
                        initial = editingPurchase,
                        onDismiss = { viewModel.editingPurchase.value = null },
                        onSave = { farmer, date, bags, weight, rate, variety, amt, storage, bond, ptype, pts ->
                            viewModel.savePurchase(
                                id = editingPurchase!!.id, farmer, date, bags, weight, rate, variety, amt, storage, bond, ptype, pts
                            )
                            viewModel.editingPurchase.value = null
                        },
                        t = ::t
                    )
                }

                if (showAddSaleForm) {
                    SaleFormDialog(
                        stockList = overallStock,
                        onDismiss = { showAddSaleForm = false },
                        onSave = { date, bags, buyer, weight, rate, amt, status, linkedId ->
                            viewModel.saveSale(
                                id = 0, date, bags, buyer, weight, rate, amt, status, linkedId
                            )
                            showAddSaleForm = false
                        },
                        t = ::t
                    )
                }

                if (editingSale != null) {
                    SaleFormDialog(
                        initial = editingSale,
                        stockList = overallStock,
                        onDismiss = { viewModel.editingSale.value = null },
                        onSave = { date, bags, buyer, weight, rate, amt, status, linkedId ->
                            viewModel.saveSale(
                                id = editingSale!!.id, date, bags, buyer, weight, rate, amt, status, linkedId
                            )
                            viewModel.editingSale.value = null
                        },
                        t = ::t
                    )
                }
            }
        }
    }
}

// ================= AUTH / ONBOARDING SCREEN =================
@Composable
fun OnboardingAuthScreen(
    viewModel: AppViewModel,
    t: (String) -> String
) {
    var isSetupMode by remember { mutableStateOf(false) }
    
    // Org Setup Fields
    var orgName by remember { mutableStateOf("") }
    var adminUsername by remember { mutableStateOf("") }
    var adminFullName by remember { mutableStateOf("") }

    // Join Org Fields
    var inviteCode by remember { mutableStateOf("") }
    var joinUsername by remember { mutableStateOf("") }
    var joinFullName by remember { mutableStateOf("") }
    var joinRole by remember { mutableStateOf("OPERATOR") } // Default Operator

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("auth_container"),
        contentPadding = PaddingValues(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Analytics,
                        contentDescription = "Logo",
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = t("app_title"),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = t("tagline"),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { isSetupMode = false },
                    modifier = Modifier.weight(1f).testTag("select_join_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!isSetupMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (!isSetupMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(t("join_org"))
                }

                Button(
                    onClick = { isSetupMode = true },
                    modifier = Modifier.weight(1f).testTag("select_setup_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSetupMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isSetupMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(t("setup_org"))
                }
            }
        }

        if (isSetupMode) {
            // Setup Organization as Admin
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = t("setup_org"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        OutlinedTextField(
                            value = orgName,
                            onValueChange = { orgName = it },
                            label = { Text(t("org_name") + " *") },
                            modifier = Modifier.fillMaxWidth().testTag("setup_org_name_input")
                        )
                        OutlinedTextField(
                            value = adminUsername,
                            onValueChange = { adminUsername = it },
                            label = { Text(t("username") + " *") },
                            modifier = Modifier.fillMaxWidth().testTag("setup_admin_username")
                        )
                        OutlinedTextField(
                            value = adminFullName,
                            onValueChange = { adminFullName = it },
                            label = { Text(t("fullname") + " *") },
                            modifier = Modifier.fillMaxWidth().testTag("setup_admin_fullname")
                        )
                        Text(
                            text = "💡 ${t("admin_desc")}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Button(
                            onClick = {
                                if (orgName.isNotBlank() && adminUsername.isNotBlank() && adminFullName.isNotBlank()) {
                                    viewModel.handleSetupOrg(orgName, adminUsername, adminFullName)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("submit_setup_btn"),
                            enabled = orgName.isNotBlank() && adminUsername.isNotBlank() && adminFullName.isNotBlank()
                        ) {
                            Text(t("register") + " (Admin)")
                        }
                    }
                }
            }
        } else {
            // Join Existing Organization
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = t("join_org"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        OutlinedTextField(
                            value = inviteCode,
                            onValueChange = { inviteCode = it },
                            label = { Text(t("org_invite_code") + " (e.g. MIRCHI-77) *") },
                            placeholder = { Text("MIRCHI-XX") },
                            modifier = Modifier.fillMaxWidth().testTag("join_invite_input")
                        )
                        OutlinedTextField(
                            value = joinUsername,
                            onValueChange = { joinUsername = it },
                            label = { Text(t("username") + " *") },
                            modifier = Modifier.fillMaxWidth().testTag("join_username")
                        )
                        OutlinedTextField(
                            value = joinFullName,
                            onValueChange = { joinFullName = it },
                            label = { Text(t("fullname") + " *") },
                            modifier = Modifier.fillMaxWidth().testTag("join_fullname")
                        )

                        Text(
                            text = t("role") + " *",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            arrayOf("OPERATOR", "MANAGER", "ADMIN").forEach { roleName ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (joinRole == roleName) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { joinRole = roleName }
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = roleName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (joinRole == roleName) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Text(
                            text = when(joinRole) {
                                "ADMIN" -> "💡 ${t("admin_desc")}"
                                "MANAGER" -> "💡 ${t("manager_desc")}"
                                else -> "💡 ${t("operator_desc")}"
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        Button(
                            onClick = {
                                if (inviteCode.isNotBlank() && joinUsername.isNotBlank() && joinFullName.isNotBlank()) {
                                    viewModel.handleJoinOrg(inviteCode, joinUsername, joinFullName, joinRole)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("submit_join_btn"),
                            enabled = inviteCode.isNotBlank() && joinUsername.isNotBlank() && joinFullName.isNotBlank()
                        ) {
                            Text(t("join_org"))
                        }
                    }
                }
            }
        }
    }
}

// ================= DASHBOARD SCREEN =================
@Composable
fun DashboardView(
    overallPurchases: List<StockPurchase>,
    overallSales: List<Sale>,
    t: (String) -> String,
    onNavigate: (String) -> Unit
) {
    // Dynamic analytics metrics compiles
    val bagsInward = overallPurchases.sumOf { it.bags }
    val bagsSold = overallSales.sumOf { it.bags }
    val unpaidSalesAmt = overallSales.filter { !it.paymentReceived }.sumOf { it.amount }
    val totalWeightQuintals = overallPurchases.sumOf { it.weight }

    val formattedUnpaid = if (unpaidSalesAmt >= 100000.0) {
        "₹${String.format("%.1f", unpaidSalesAmt / 100000.0)}L"
    } else {
        "₹${String.format("%,.0f", unpaidSalesAmt)}"
    }

    val formattedVolume = String.format("%.1f", totalWeightQuintals / 10.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("dashboard_container"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Gorgeous, bespoke chili agricultural brand hero board card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(Color.White.copy(alpha = 0.2f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "YARD LIVE STATUS",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = t("app_title"),
                                fontWeight = FontWeight.Black,
                                fontSize = 22.sp,
                                color = Color.White,
                                letterSpacing = 0.2.sp
                            )
                            Text(
                                text = t("tagline"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Agriculture,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier
                                .size(64.dp)
                                .offset(x = 8.dp, y = (-4).dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column {
                            Text(
                                text = "TOTAL DIRECT DEALS",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.7f),
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "${overallPurchases.filter { it.purchaseType == "DIRECT" }.size} Active",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = "COMMISSION CONTRACTS",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.7f),
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "${overallPurchases.filter { it.purchaseType == "COMMISSION" }.size} Contract(s)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = t("key_metrics").uppercase(),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp
            )
        }

        // Key Metric Grid (high density modern layout)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard(
                        title = t("total_bags_in"),
                        value = String.format("%,d", bagsInward),
                        unit = "Bags",
                        icon = Icons.Default.Inventory2,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        onColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = t("total_bags_sold"),
                        value = String.format("%,d", bagsSold),
                        unit = "Bags",
                        icon = Icons.Default.TrendingUp,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        onColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard(
                        title = t("unpaid_sales_count"),
                        value = formattedUnpaid,
                        unit = "Pending",
                        icon = Icons.Default.Payments,
                        color = MaterialTheme.colorScheme.errorContainer,
                        onColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    val remainingStock = if (bagsInward - bagsSold >= 0) bagsInward - bagsSold else 0
                    MetricCard(
                        title = t("current_stock"),
                        value = String.format("%,d", remainingStock),
                        unit = "Bags",
                        icon = Icons.Default.QueryStats,
                        color = Color(0xFFE8F5E9),
                        onColor = Color(0xFF1B5E20),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick navigators styled as stylish task items
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "LEDGER QUICK DESK",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onNavigate("purchases") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("quick_inward_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("STOCK +", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                        }
                        Button(
                            onClick = { onNavigate("sales") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("quick_sale_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = "Sale", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SALES +", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    unit: String = "",
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        border = BorderStroke(1.dp, onColor.copy(alpha = 0.12f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = onColor.copy(alpha = 0.9f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = onColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = value,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = onColor,
                    lineHeight = 22.sp
                )
                if (unit.isNotBlank()) {
                    Text(
                        text = unit,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = onColor.copy(alpha = 0.7f),
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
        }
    }
}


// ================= PURCHASES / INWARD VIEW =================
@Composable
fun PurchasesInwardView(
    purchases: List<StockPurchase>,
    viewModel: AppViewModel,
    editingPurchase: StockPurchase?,
    onAddClick: () -> Unit,
    onEditClick: (StockPurchase) -> Unit,
    t: (String) -> String
) {
    val activeUser = viewModel.currentUser.value
    val operatorFilterVal by viewModel.operatorFilter.collectAsState()
    val varietyFilterVal by viewModel.varietyFilter.collectAsState()

    // Retrieve lists of entering handlers and varieties to feed search filters
    val operators = purchases.map { it.enteredBy }.distinct()
    val varieties = purchases.map { it.variety }.distinct()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).testTag("purchases_container")) {
        // Upper section buttons & filters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = t("stock_purchase"),
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = (-0.3).sp
                )
                Text(
                    text = "Farmer crop arrival ledger",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(40.dp).testTag("add_purchase_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Purchases", modifier = Modifier.size(20.dp))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Horizontal filter selections row (asymmetric, sleek)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Variety Dropdown selector chip
            Box {
                var expandedVariety by remember { mutableStateOf(false) }
                FilterChip(
                    selected = varietyFilterVal != "ALL",
                    onClick = { expandedVariety = true },
                    label = { Text("${t("variety")}: $varietyFilterVal", fontSize = 11.sp) },
                    trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(14.dp)) }
                )
                DropdownMenu(expanded = expandedVariety, onDismissRequest = { expandedVariety = false }) {
                    DropdownMenuItem(text = { Text("ALL") }, onClick = { viewModel.varietyFilter.value = "ALL"; expandedVariety = false })
                    varieties.forEach { v ->
                        DropdownMenuItem(text = { Text(v) }, onClick = { viewModel.varietyFilter.value = v; expandedVariety = false })
                    }
                }
            }

            // Operator Dropdown selector chip
            if (activeUser?.role != "OPERATOR") {
                Box {
                    var expandedOperator by remember { mutableStateOf(false) }
                    FilterChip(
                        selected = operatorFilterVal != "ALL",
                        onClick = { expandedOperator = true },
                        label = { Text("${t("operator_tag")}: $operatorFilterVal", fontSize = 11.sp) },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    )
                    DropdownMenu(expanded = expandedOperator, onDismissRequest = { expandedOperator = false }) {
                        DropdownMenuItem(text = { Text("ALL") }, onClick = { viewModel.operatorFilter.value = "ALL"; expandedOperator = false })
                        operators.forEach { op ->
                            DropdownMenuItem(text = { Text(op) }, onClick = { viewModel.operatorFilter.value = op; expandedOperator = false })
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Grid List of stock purchases
        if (purchases.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Inbox,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Text(
                        text = t("no_data"),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(purchases, key = { it.id }) { item ->
                    Card(
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            // Top Row: Variety & Inbound status badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.variety} (${t("variety")})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${item.date} • ${item.coldStorageCompartment} • Bond #${item.bondNumber}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFE8F5E9),
                                    modifier = Modifier.padding(start = 6.dp)
                                ) {
                                    Text(
                                        text = t("inbound").uppercase(),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            Spacer(modifier = Modifier.height(8.dp))

                            // Custom 4-Column High Density Metric Grid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t("bags").uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), letterSpacing = 0.5.sp)
                                    Text("${item.bags} (${item.remainingBags} rm)", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t("rate").uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), letterSpacing = 0.5.sp)
                                    Text("₹${String.format("%,.0f", item.rate)}", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t("weight").uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), letterSpacing = 0.5.sp)
                                    Text("${item.weight}q", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Column(modifier = Modifier.weight(1.1f), horizontalAlignment = Alignment.End) {
                                    Text("TOTAL", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), letterSpacing = 0.5.sp)
                                    Text("₹${String.format("%,.0f", item.amount)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                            Spacer(modifier = Modifier.height(8.dp))

                            // Bottom Row: Operator Attribution & Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val initials = if (item.enteredBy.length >= 2) item.enteredBy.substring(0, 2).uppercase() else item.enteredBy.take(1).uppercase()
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initials,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Text(
                                        text = "${t("entered_by")} ${item.enteredBy} • ${item.farmerName} • ${item.purchaseType}",
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }

                                if (activeUser?.role != "OPERATOR") {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onEditClick(item) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.deletePurchase(item.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


// ================= SALES / OUTWARD VIEW =================
@Composable
fun SalesOutwardView(
    sales: List<Sale>,
    purchasesList: List<StockPurchase>,
    viewModel: AppViewModel,
    editingSale: Sale?,
    onAddClick: () -> Unit,
    onEditClick: (Sale) -> Unit,
    t: (String) -> String
) {
    val activeUser = viewModel.currentUser.value
    val payFilter by viewModel.paymentFilter.collectAsState()
    val saleOperators = sales.map { it.enteredBy }.distinct()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).testTag("sales_container")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = t("sales"),
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = (-0.3).sp
                )
                Text(
                    text = "Buyer dispatch & billing book",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(40.dp).testTag("add_sale_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Sales", modifier = Modifier.size(20.dp))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Modern Ripple-Feedback Horizontal selectors for payments
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            arrayOf("ALL", "RECEIVED", "NOT_RECEIVED").forEach { statusKey ->
                val isSelected = payFilter == statusKey
                val lbl = when(statusKey) {
                    "RECEIVED" -> t("only_received")
                    "NOT_RECEIVED" -> t("only_pending")
                    else -> t("all")
                }
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.paymentFilter.value = statusKey },
                    label = { Text(lbl, fontSize = 11.sp) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Grid list showing sales ledger cards
        if (sales.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Inbox,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Text(
                        text = t("no_data"),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sales, key = { it.id }) { sale ->
                    val matchingStock = purchasesList.find { it.id == sale.linkedStockPurchaseId }
                    
                    Card(
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            // Top Row: Sale A/C & Payment Badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sale.saleAc,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${sale.dateOfSale}${if (matchingStock != null) " • Bond #${matchingStock.bondNumber}" else ""}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }
                                
                                // Beautiful payment tag with editable check toggle
                                ClickablePaymentStatusBadge(
                                    received = sale.paymentReceived,
                                    onClick = {
                                        viewModel.saveSale(
                                            id = sale.id,
                                            dateOfSale = sale.dateOfSale,
                                            bags = sale.bags,
                                            saleAc = sale.saleAc,
                                            weight = sale.weight,
                                            rate = sale.rate,
                                            amount = sale.amount,
                                            paymentReceived = !sale.paymentReceived,
                                            linkedStockPurchaseId = sale.linkedStockPurchaseId
                                        )
                                    },
                                    t = t
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            Spacer(modifier = Modifier.height(8.dp))

                            // Custom 4-Column High Density Metric Grid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t("bags").uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), letterSpacing = 0.5.sp)
                                    Text("${sale.bags}", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t("rate").uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), letterSpacing = 0.5.sp)
                                    Text("₹${String.format("%,.0f", sale.rate)}", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t("weight").uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), letterSpacing = 0.5.sp)
                                    Text("${sale.weight}q", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Column(modifier = Modifier.weight(1.1f), horizontalAlignment = Alignment.End) {
                                    Text("TOTAL", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), letterSpacing = 0.5.sp)
                                    Text("₹${String.format("%,.0f", sale.amount)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                            Spacer(modifier = Modifier.height(8.dp))

                            // Bottom Row: Operator Attribution & Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val initials = if (sale.enteredBy.length >= 2) sale.enteredBy.substring(0, 2).uppercase() else sale.enteredBy.take(1).uppercase()
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initials,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    Text(
                                        text = "${t("entered_by")} ${sale.enteredBy}${if (matchingStock != null) " • From: ${matchingStock.farmerName} (${matchingStock.variety})" else ""}",
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }

                                if (activeUser?.role != "OPERATOR") {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onEditClick(sale) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteSale(sale.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClickablePaymentStatusBadge(
    received: Boolean,
    onClick: () -> Unit,
    t: (String) -> String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (received) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (received) Icons.Default.CheckCircle else Icons.Default.Cancel,
                contentDescription = null,
                tint = if (received) Color(0xFF2E7D32) else Color(0xFFC62828),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (received) t("payment_received") else t("payment_not_received"),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (received) Color(0xFF2E7D32) else Color(0xFFC62828)
            )
        }
    }
}


// ================= CUSTOM CHARTS & GRAPHICS =================

@Composable
fun BespokePieChart(
    slices: List<Pair<String, Float>>,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    val totalValue = slices.sumOf { it.second.toDouble() }.toFloat()
    
    if (totalValue <= 0f) {
        Box(
            modifier = modifier.fillMaxWidth().height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No trade transactions logged yet", fontSize = 11.sp, color = Color.Gray)
        }
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // The Pie/Donut Chart Canvas
        Box(
            modifier = Modifier
                .size(130.dp)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                var startAngle = 0f
                slices.forEachIndexed { index, slice ->
                    val sweepAngle = (slice.second / totalValue) * 360f
                    val color = colors[index % colors.size]
                    
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(
                            width = 20.dp.toPx(),
                            cap = StrokeCap.Butt
                        )
                    )
                    startAngle += sweepAngle
                }
            }
            
            // Central Info Donut text
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "TOTAL",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = if (totalValue >= 10000000) {
                        String.format("₹%.1fM", totalValue / 1000000)
                    } else if (totalValue >= 100000) {
                        String.format("₹%.1fL", totalValue / 100000)
                    } else {
                        String.format("₹%,.0f", totalValue)
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Legends List
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.forEachIndexed { index, slice ->
                val color = colors[index % colors.size]
                val percent = (slice.second / totalValue) * 100
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(color)
                    )
                    Column {
                        Text(
                            text = slice.first,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = String.format("₹%,.0f (%.1f%%)", slice.second, percent),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BespokeComparisonBarChart(
    varietyBagsIn: List<Pair<String, Int>>,
    varietyBagsOut: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val allVarieties = (varietyBagsIn.map { it.first } + varietyBagsOut.map { it.first }).distinct()

    if (allVarieties.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth().height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No trade volumes logged yet", fontSize = 11.sp, color = Color.Gray)
        }
        return
    }

    val maxSingleValue = (allVarieties.map { variety ->
        val bagsIn = varietyBagsIn.firstOrNull { it.first == variety }?.second ?: 0
        val bagsOut = varietyBagsOut.firstOrNull { it.first == variety }?.second ?: 0
        maxOf(bagsIn, bagsOut)
    }.maxOrNull() ?: 10).toFloat()

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "CROP TRADE VOLUME COMPARATIVE (BAGS)",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(14.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                allVarieties.forEach { variety ->
                    val bagsIn = varietyBagsIn.firstOrNull { it.first == variety }?.second ?: 0
                    val bagsOut = varietyBagsOut.firstOrNull { it.first == variety }?.second ?: 0

                    val percentIn = if (maxSingleValue > 0) bagsIn / maxSingleValue else 0f
                    val percentOut = if (maxSingleValue > 0) bagsOut / maxSingleValue else 0f

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = variety.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Bags In (Inward stock) - Coral/Red Theme Primary Accent
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(percentIn.coerceIn(0.01f, 1f))
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                                // Bags Out (Sold stock) - Harvest Gold / Orange Theme Secondary Accent
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(percentOut.coerceIn(0.01f, 1f))
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.secondary)
                                    )
                                }
                            }

                            // High precision numeric stats panel
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.width(90.dp)
                            ) {
                                Text(
                                    text = "IN: $bagsIn Bags",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "SOLD: $bagsOut Bags",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(10.dp))

            // Chart Legends
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp, 6.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Text("Inward Crop Arrival", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp, 6.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                    Text("Outward Dispatches", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ================= ANALYTICS & REPORTS (CSV Import/Export) =================
@Composable
fun AnalyticsReportsView(
    purchases: List<StockPurchase>,
    sales: List<Sale>,
    viewModel: AppViewModel,
    t: (String) -> String
) {
    var rawCsvInput by remember { mutableStateOf("") }
    var actionStatusString by remember { mutableStateOf("") }

    val totalPurchasedAmt = purchases.sumOf { it.amount }
    val totalSalesAmt = sales.sumOf { it.amount }
    
    // Grouping analytics math
    val varietyStats = purchases.groupBy { it.variety }.mapValues { entry ->
        val sumBags = entry.value.sumOf { it.bags }
        val sumAmount = entry.value.sumOf { it.amount }
        Pair(sumBags, sumAmount)
    }

    val paymentsStats = sales.groupBy { it.paymentReceived }.mapValues { entry ->
        entry.value.sumOf { it.amount }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("analytics_container"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = t("analytics"),
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = (-0.3).sp
                )
                Text(
                    text = "Real-time crop yards balance indices",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }

        // Custom live comparison bar chart item for crop arrival vs sales dispatches
        item {
            val varietyBagsIn = varietyStats.map { Pair(it.key, it.value.first) }
            val varietyBagsOut = sales.map { sale ->
                val matchingStock = purchases.find { it.id == sale.linkedStockPurchaseId }
                Pair(matchingStock?.variety ?: "Unknown", sale.bags)
            }.groupBy { it.first }.map { entry ->
                Pair(entry.key, entry.value.sumOf { it.second })
            }
            BespokeComparisonBarChart(
                varietyBagsIn = varietyBagsIn,
                varietyBagsOut = varietyBagsOut
            )
        }

        // Custom Donut/Pie Chart item representing payments
        item {
            val receivedSum = paymentsStats[true] ?: 0.0
            val pendingSum = paymentsStats[false] ?: 0.0
            
            Card(
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = t("payment_status_analytics").uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    val slices = listOf(
                        Pair(t("payment_received"), receivedSum.toFloat()),
                        Pair(t("payment_not_received"), pendingSum.toFloat())
                    )
                    val sliceColors = listOf(
                        Color(0xFF2E7D32), // Inbound/Received Fresh Mint Green
                        Color(0xFFC62828)  // Red Pending Crimson
                    )
                    
                    BespokePieChart(slices = slices, colors = sliceColors)
                }
            }
        }

        // CSV DATA IMPORT & EXPORT CENTER
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Google Sheets / Excel Backup Center", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Text(
                        "Easily move database files containing 'Entered By' tags. Generates standard Excel-compatible CSV formats.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Export CSV Action
                        Button(
                            onClick = {
                                val csv = viewModel.exportDataToCsv()
                                rawCsvInput = csv
                                actionStatusString = "📋 Data exported to text field below! Copy it out to move to excel."
                            },
                            modifier = Modifier.weight(1f).testTag("export_csv_btn")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(t("export"))
                        }

                        // Import CSV Action
                        Button(
                            onClick = {
                                if (rawCsvInput.isNotBlank()) {
                                    val (success, message) = viewModel.importDataFromCsv(rawCsvInput)
                                    actionStatusString = if (success) "✅ $message" else "❌ $message"
                                } else {
                                    actionStatusString = "⚠️ Paste valid exported CSV text first."
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("import_csv_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(t("import"))
                        }
                    }

                    if (actionStatusString.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text(
                                text = actionStatusString,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(8.dp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    
                    OutlinedTextField(
                        value = rawCsvInput,
                        onValueChange = { rawCsvInput = it },
                        label = { Text("CSV Text Holder (Excel/Google Sheet String Map)") },
                        modifier = Modifier.fillMaxWidth().height(150.dp).testTag("csv_raw_textarea"),
                        maxLines = 10,
                        textStyle = LocalTextStyle.current.copy(fontSize = 11.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    )
                }
            }
        }
    }
}


// ================= ORGANIZATION MANAGEMENT VIEW =================
@Composable
fun OrganizationView(
    activeOrg: Organization?,
    activeUser: AppUser?,
    usersList: List<AppUser>,
    onAddUser: (username: String, fullName: String, role: String) -> Unit,
    t: (String) -> String
) {
    var newUname by remember { mutableStateOf("") }
    var newFullName by remember { mutableStateOf("") }
    var newRole by remember { mutableStateOf("OPERATOR") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("organization_container"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = t("organization"),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Invitation Details
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(t("org_name") + ": ${activeOrg?.name}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t("org_invite_code") + ": ", fontSize = 14.sp)
                        Text(
                            text = activeOrg?.inviteCode ?: "",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("org_code_display")
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Share this join code with your team to invite them in under specific permission roles.", fontSize = 11.sp)
                }
            }
        }

        // Add User Form (ADMIN rights strictly enforced!)
        if (activeUser?.role == "ADMIN") {
            item {
                Card(
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(t("add_user") + " (${t("admin")} Privileges)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        
                        OutlinedTextField(
                            value = newUname,
                            onValueChange = { newUname = it },
                            label = { Text(t("username") + " *") },
                            modifier = Modifier.fillMaxWidth().testTag("add_user_uname")
                        )

                        OutlinedTextField(
                            value = newFullName,
                            onValueChange = { newFullName = it },
                            label = { Text(t("fullname") + " *") },
                            modifier = Modifier.fillMaxWidth().testTag("add_user_fullname")
                        )

                        Text(t("role") + ":", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            arrayOf("OPERATOR", "MANAGER", "ADMIN").forEach { selected ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (newRole == selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { newRole = selected }
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = selected,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (newRole == selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (newUname.isNotBlank() && newFullName.isNotBlank()) {
                                    onAddUser(newUname, newFullName, newRole)
                                    newUname = ""
                                    newFullName = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("submit_add_user"),
                            enabled = newUname.isNotBlank() && newFullName.isNotBlank()
                        ) {
                            Text(t("add_user"))
                        }
                    }
                }
            }
        }

        // Users Active roster list inside Company
        item {
            Text(t("users"), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
        }

        items(usersList) { u ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(u.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("@${u.username}", fontSize = 12.sp, color = Color.Gray)
                    }
                    Badge(containerColor = when(u.role) {
                        "ADMIN" -> MaterialTheme.colorScheme.errorContainer
                        "MANAGER" -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.secondaryContainer
                    }) {
                        Text(
                            text = u.role,
                            modifier = Modifier.padding(4.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = when(u.role) {
                                "ADMIN" -> MaterialTheme.colorScheme.onErrorContainer
                                "MANAGER" -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                    }
                }
            }
        }
    }
}


// ================= PURCHASE / STOCK ENTRY POPUPS =================
@Composable
fun PurchaseFormDialog(
    initial: StockPurchase? = null,
    onDismiss: () -> Unit,
    onSave: (
        farmer: String,
        date: String,
        bags: Int,
        weight: Double,
        rate: Double,
        variety: String,
        amount: Double,
        storage: String,
        bond: String,
        ptype: String,
        parts: String
    ) -> Unit,
    t: (String) -> String
) {
    var farmer by remember { mutableStateOf(initial?.farmerName ?: "") }
    var dateVal by remember { mutableStateOf(initial?.date ?: "") }
    var bagsVal by remember { mutableStateOf(initial?.bags?.toString() ?: "") }
    var weightVal by remember { mutableStateOf(initial?.weight?.toString() ?: "") }
    var rateVal by remember { mutableStateOf(initial?.rate?.toString() ?: "") }
    var varietyVal by remember { mutableStateOf(initial?.variety ?: "") }
    var storageVal by remember { mutableStateOf(initial?.coldStorageCompartment ?: "") }
    var bondVal by remember { mutableStateOf(initial?.bondNumber ?: "") }
    var purchaseTypeVal by remember { mutableStateOf(initial?.purchaseType ?: "Commission Base") }
    var partsVal by remember { mutableStateOf(initial?.parts ?: "") }

    // Auto Amount calculations math reactive
    val computedAmount = remember(weightVal, rateVal) {
        val w = weightVal.toDoubleOrNull() ?: 0.0
        val r = rateVal.toDoubleOrNull() ?: 0.0
        w * r
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) t("add_purchase") else "Edit Purchase Entry", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(
                        value = farmer,
                        onValueChange = { farmer = it },
                        label = { Text(t("farmer_name") + " *") },
                        modifier = Modifier.fillMaxWidth().testTag("form_purchase_farmer")
                    )
                }
                item {
                    OutlinedTextField(
                        value = dateVal,
                        onValueChange = { dateVal = it },
                        label = { Text(t("date") + " (YYYY-MM-DD)") },
                        placeholder = { Text("e.g. 2026-05-20") },
                        modifier = Modifier.fillMaxWidth().testTag("form_purchase_date")
                    )
                }
                item {
                    OutlinedTextField(
                        value = bagsVal,
                        onValueChange = { bagsVal = it },
                        label = { Text(t("bags") + " *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("form_purchase_bags")
                    )
                }
                item {
                    OutlinedTextField(
                        value = weightVal,
                        onValueChange = { weightVal = it },
                        label = { Text(t("weight") + " (Quintals) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("form_purchase_weight")
                    )
                }
                item {
                    OutlinedTextField(
                        value = rateVal,
                        onValueChange = { rateVal = it },
                        label = { Text(t("rate") + " (₹/Quintal) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("form_purchase_rate")
                    )
                }
                item {
                    OutlinedTextField(
                        value = varietyVal,
                        onValueChange = { varietyVal = it },
                        label = { Text(t("variety") + " *") },
                        placeholder = { Text("e.g. Teja, Guntur 341") },
                        modifier = Modifier.fillMaxWidth().testTag("form_purchase_variety")
                    )
                }
                
                // Display calculated amount clearly to prevent entry mismatch
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Calculated Amount (₹):", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text("₹ ${String.format("%,.2f", computedAmount)}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = storageVal,
                        onValueChange = { storageVal = it },
                        label = { Text(t("cold_storage") + " *") },
                        modifier = Modifier.fillMaxWidth().testTag("form_purchase_storage")
                    )
                }
                item {
                    OutlinedTextField(
                        value = bondVal,
                        onValueChange = { bondVal = it },
                        label = { Text(t("bond_number") + " *") },
                        modifier = Modifier.fillMaxWidth().testTag("form_purchase_bond")
                    )
                }
                
                item {
                    Text(t("purchase_type") + ":", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        arrayOf("Commission Base", "Direct Purchase").forEach { pt ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (purchaseTypeVal == pt) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { purchaseTypeVal = pt }
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = pt,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (purchaseTypeVal == pt) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = partsVal,
                        onValueChange = { partsVal = it },
                        label = { Text(t("parts") + " (Rack No, Levels)") },
                        modifier = Modifier.fillMaxWidth().testTag("form_purchase_parts")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bCount = bagsVal.toIntOrNull() ?: 0
                    val weight = weightVal.toDoubleOrNull() ?: 0.0
                    val rate = rateVal.toDoubleOrNull() ?: 0.0
                    
                    if (farmer.isNotBlank() && bCount > 0 && weight > 0 && rate > 0 && varietyVal.isNotBlank() && storageVal.isNotBlank() && bondVal.isNotBlank()) {
                        onSave(farmer, dateVal, bCount, weight, rate, varietyVal, computedAmount, storageVal, bondVal, purchaseTypeVal, partsVal)
                    }
                },
                modifier = Modifier.testTag("form_purchase_save")
            ) {
                Text(t("save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t("cancel"))
            }
        }
    )
}


// ================= SALES / OUTWARD ENTRY POPUPS =================
@Composable
fun SaleFormDialog(
    initial: Sale? = null,
    stockList: List<StockPurchase>,
    onDismiss: () -> Unit,
    onSave: (
        date: String,
        bags: Int,
        buyer: String,
        weight: Double,
        rate: Double,
        amount: Double,
        paymentStatus: Boolean,
        linkedStockId: Int?
    ) -> Unit,
    t: (String) -> String
) {
    var dateVal by remember { mutableStateOf(initial?.dateOfSale ?: "") }
    var bagsVal by remember { mutableStateOf(initial?.bags?.toString() ?: "") }
    var buyerVal by remember { mutableStateOf(initial?.saleAc ?: "") }
    var weightVal by remember { mutableStateOf(initial?.weight?.toString() ?: "") }
    var rateVal by remember { mutableStateOf(initial?.rate?.toString() ?: "") }
    var paymentReceived by remember { mutableStateOf(initial?.paymentReceived ?: false) }
    
    // Linked Stock Selection
    var linkedStockId by remember { mutableStateOf<Int?>(initial?.linkedStockPurchaseId) }
    var showStockDropdown by remember { mutableStateOf(false) }

    // Auto Amount math calculations
    val computedAmount = remember(weightVal, rateVal) {
        val w = weightVal.toDoubleOrNull() ?: 0.0
        val r = rateVal.toDoubleOrNull() ?: 0.0
        w * r
    }

    val selectedStock = stockList.find { it.id == linkedStockId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) t("add_sale") else "Edit Sale Entry", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Link inward chilli stock record
                item {
                    Text("Link Inward Stock *", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showStockDropdown = true },
                            modifier = Modifier.fillMaxWidth().testTag("form_sale_stock_picker")
                        ) {
                            Text(
                                text = if (selectedStock != null) "Farmer: ${selectedStock.farmerName} (${selectedStock.variety} • Stock: ${selectedStock.remainingBags} bg)" else "Select Stock Source Inward",
                                fontSize = 11.sp
                            )
                        }
                        DropdownMenu(
                            expanded = showStockDropdown,
                            onDismissRequest = { showStockDropdown = false },
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            stockList.filter { it.remainingBags > 0 || it.id == linkedStockId }.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text("Farmer: ${s.farmerName} | Breed: ${s.variety} | Left: ${s.remainingBags} bags") },
                                    onClick = {
                                        linkedStockId = s.id
                                        showStockDropdown = false
                                        // Auto suggestion helper to autofills variety
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = buyerVal,
                        onValueChange = { buyerVal = it },
                        label = { Text(t("buyer_name") + " *") },
                        modifier = Modifier.fillMaxWidth().testTag("form_sale_buyer")
                    )
                }
                item {
                    OutlinedTextField(
                        value = dateVal,
                        onValueChange = { dateVal = it },
                        label = { Text(t("date") + " (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth().testTag("form_sale_date")
                    )
                }
                item {
                    OutlinedTextField(
                        value = bagsVal,
                        onValueChange = { bagsVal = it },
                        label = { Text(t("bags") + " *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("form_sale_bags")
                    )
                }
                item {
                    OutlinedTextField(
                        value = weightVal,
                        onValueChange = { weightVal = it },
                        label = { Text(t("weight") + " (Quintals) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("form_sale_weight")
                    )
                }
                item {
                    OutlinedTextField(
                        value = rateVal,
                        onValueChange = { rateVal = it },
                        label = { Text(t("rate") + " (₹/Quintal) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("form_sale_rate")
                    )
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Calculated Outward Amount:", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text("₹ ${String.format("%,.2f", computedAmount)}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                // Payment Toggle
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = paymentReceived,
                            onCheckedChange = { paymentReceived = it },
                            modifier = Modifier.testTag("form_sale_pay_toggle")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(t("payment_received"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sBags = bagsVal.toIntOrNull() ?: 0
                    val weight = weightVal.toDoubleOrNull() ?: 0.0
                    val rate = rateVal.toDoubleOrNull() ?: 0.0
                    
                    if (sBags > 0 && buyerVal.isNotBlank() && weight > 0 && rate > 0) {
                        onSave(dateVal, sBags, buyerVal, weight, rate, computedAmount, paymentReceived, linkedStockId)
                    }
                },
                modifier = Modifier.testTag("form_sale_save")
            ) {
                Text(t("save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t("cancel"))
            }
        }
    )
}
