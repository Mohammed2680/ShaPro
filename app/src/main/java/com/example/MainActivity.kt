package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.SolarPower
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.SolarRepository
import com.example.model.ShopProfile
import com.example.ui.components.ShopProfileSheet
import com.example.ui.components.SyncStatusBadge
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ClientsWarrantyScreen
import com.example.ui.screens.LoadCalculatorScreen
import com.example.ui.screens.OperationsHubScreen
import com.example.ui.screens.ProposalsScreen
import com.example.ui.screens.QuoteScreen
import com.example.ui.theme.LocalSolarColors
import com.example.ui.theme.SolarProTheme
import com.example.util.DateUtils
import com.example.util.signOut
import com.example.viewmodel.SolarViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class SolarDestination(
    val route: String,
    val labelAr: String,
    val titleAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CALCULATOR("calculator", "الأحمال", "حاسبة الأحمال", Icons.Rounded.Calculate, Icons.Outlined.Calculate),
    PROPOSALS("proposals", "الباقات", "اقتراح المنظومة", Icons.Rounded.SolarPower, Icons.Outlined.SolarPower),
    QUOTE("quote", "العرض", "عرض السعر", Icons.Rounded.RequestQuote, Icons.Outlined.RequestQuote),
    CLIENTS("clients", "الضمان", "العملاء والضمان", Icons.Rounded.VerifiedUser, Icons.Outlined.VerifiedUser),
    ALERTS("alerts", "الإدارة", "إدارة المتجر والصيانة", Icons.Rounded.DashboardCustomize, Icons.Outlined.DashboardCustomize)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SolarProTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            SolarProMainShell(currentUserId = user.uid)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SolarProMainShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SolarViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = SolarRepository.createConfiguredDb(app.applicationContext)
                SolarViewModel(SolarRepository(db), currentUserId)
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: SolarDestination.CALCULATOR.route
    val currentDestination = SolarDestination.entries.firstOrNull { it.route == currentRoute } ?: SolarDestination.CALCULATOR

    val calcState by viewModel.calcState.collectAsStateWithLifecycle()
    val shopState by viewModel.shopProfileState.collectAsStateWithLifecycle()
    val quotesState by viewModel.quotesState.collectAsStateWithLifecycle()
    val installationsState by viewModel.installationsState.collectAsStateWithLifecycle()
    val serviceLogsState by viewModel.serviceLogsState.collectAsStateWithLifecycle()
    val inventoryState by viewModel.inventoryState.collectAsStateWithLifecycle()
    val syncState by viewModel.syncBadgeState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val shopProfile = (shopState as? UiState.Success)?.data ?: ShopProfile(userId = currentUserId)
    var showShopSheet by remember { mutableStateOf(false) }
    var logoRevision by remember { mutableIntStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val dueAlertCount = remember(installationsState, inventoryState) {
        val list = (installationsState as? UiState.Success)?.data ?: emptyList()
        val maintCount = list.count { inst ->
            val maintDays = DateUtils.daysUntil(inst.nextMaintenanceMillis)
            val warDays = DateUtils.daysUntil(DateUtils.addMonths(inst.installedAtMillis, inst.warrantyMonths.toInt()))
            maintDays <= 60 || warDays <= 60
        }
        val lowStockCount = ((inventoryState as? UiState.Success)?.data ?: emptyList())
            .count { it.stockQty <= it.lowStockThreshold }
        maintCount + lowStockCount
    }

    fun navigateTo(dest: SolarDestination) {
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.WbSunny,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    currentDestination.titleAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    shopProfile.shopName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        SyncStatusBadge(state = syncState, modifier = Modifier.padding(end = 4.dp))
                        IconButton(
                            onClick = { showShopSheet = true },
                            modifier = Modifier.testTag("shop_settings_button")
                        ) {
                            Icon(Icons.Outlined.Storefront, contentDescription = "إعدادات المحل")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        SolarDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                                icon = {
                                    if (dest == SolarDestination.ALERTS && dueAlertCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = MaterialTheme.colorScheme.error) {
                                                    Text("$dueAlertCount")
                                                }
                                            }
                                        ) {
                                            Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.labelAr)
                                        }
                                    } else {
                                        Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.labelAr)
                                    }
                                },
                                label = { Text(dest.labelAr, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.width(8.dp))
                        SolarDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    if (dest == SolarDestination.ALERTS && dueAlertCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$dueAlertCount") } }) {
                                            Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.labelAr)
                                        }
                                    } else {
                                        Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.labelAr)
                                    }
                                },
                                label = { Text(dest.labelAr) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = SolarDestination.CALCULATOR.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        composable(SolarDestination.CALCULATOR.route) {
                            LoadCalculatorScreen(
                                calcState = calcState,
                                onAddPreset = viewModel::addPresetAppliance,
                                onAddCustom = viewModel::addCustomAppliance,
                                onQtyChange = viewModel::updateApplianceQuantity,
                                onHoursChange = viewModel::updateApplianceHours,
                                onRemove = viewModel::removeAppliance,
                                onReset = viewModel::resetAppliances,
                                onGoToProposals = { navigateTo(SolarDestination.PROPOSALS) }
                            )
                        }

                        composable(SolarDestination.PROPOSALS.route) {
                            ProposalsScreen(
                                calcState = calcState,
                                currency = shopProfile.currency.ifBlank { "ر.س" },
                                onSelectTier = viewModel::selectTier,
                                onSelectBatteryType = viewModel::selectBatteryType,
                                onSunHoursChange = viewModel::setPeakSunHours,
                                onGoToQuote = { navigateTo(SolarDestination.QUOTE) }
                            )
                        }

                        composable(SolarDestination.QUOTE.route) {
                            QuoteScreen(
                                calcState = calcState,
                                shop = shopProfile,
                                quotesState = quotesState,
                                inventoryState = inventoryState,
                                isSaving = isSaving,
                                logoRevision = logoRevision,
                                onCustomerChanged = viewModel::updateQuoteCustomer,
                                onPriceOverrideChanged = viewModel::updateQuotePriceOverride,
                                onApplyInventoryPrice = viewModel::applyInventoryPriceToQuote,
                                onNotesChanged = viewModel::updateQuoteNotes,
                                onEditShopProfile = { showShopSheet = true },
                                onSaveQuote = { num, warranty -> viewModel.saveCurrentQuote(shopProfile, num, warranty) },
                                onUpdateQuoteStatus = viewModel::updateQuoteStatus,
                                onDeleteQuote = viewModel::deleteQuote,
                                onConvertToInstallation = {
                                    viewModel.prepareInstallationFromCurrentQuote(shopProfile)
                                    navigateTo(SolarDestination.CLIENTS)
                                },
                                onConvertSavedQuoteToInstallation = { quote ->
                                    viewModel.prepareInstallationFromSavedQuote(quote, shopProfile)
                                    navigateTo(SolarDestination.CLIENTS)
                                }
                            )
                        }

                        composable(SolarDestination.CLIENTS.route) {
                            ClientsWarrantyScreen(
                                installationsState = installationsState,
                                serviceLogsState = serviceLogsState,
                                shop = shopProfile,
                                pendingPrefill = calcState.pendingInstallationPrefill,
                                onConsumePrefill = viewModel::consumeInstallationPrefill,
                                onSaveInstallation = viewModel::saveInstallation,
                                onDeleteInstallation = viewModel::deleteInstallation,
                                onAddServiceLog = viewModel::addServiceLog
                            )
                        }

                        composable(SolarDestination.ALERTS.route) {
                            OperationsHubScreen(
                                shop = shopProfile,
                                quotesState = quotesState,
                                installationsState = installationsState,
                                serviceLogsState = serviceLogsState,
                                inventoryState = inventoryState,
                                isSaving = isSaving,
                                onCompleteMaintenance = viewModel::completeRoutineMaintenance,
                                onMarkLogCompleted = viewModel::markServiceCompleted,
                                onGoToClients = { navigateTo(SolarDestination.CLIENTS) },
                                onSaveInventoryItem = viewModel::saveInventoryItem,
                                onAdjustInventoryStock = viewModel::adjustInventoryStock,
                                onDeleteInventoryItem = viewModel::deleteInventoryItem,
                                onSeedStarterInventory = viewModel::addStarterInventory
                            )
                        }
                    }
                }
            }
        }
    }

    if (showShopSheet) {
        val quotesCount = (quotesState as? UiState.Success)?.data?.size ?: 0
        val clientsCount = (installationsState as? UiState.Success)?.data?.size ?: 0
        val logsCount = (serviceLogsState as? UiState.Success)?.data?.size ?: 0
        val inventoryCount = (inventoryState as? UiState.Success)?.data?.size ?: 0
        ShopProfileSheet(
            currentProfile = shopProfile,
            quotesCount = quotesCount,
            clientsCount = clientsCount,
            logsCount = logsCount,
            inventoryCount = inventoryCount,
            onLogoChanged = { logoRevision++ },
            onDismiss = { showShopSheet = false },
            onSave = viewModel::saveShopProfile,
            onSignOut = {
                signOut(credentialManager = credentialManager, scope = scope)
            }
        )
    }
}
