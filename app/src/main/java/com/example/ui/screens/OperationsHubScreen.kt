package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ClientInstallation
import com.example.model.InventoryItem
import com.example.model.SavedQuote
import com.example.model.ServiceLog
import com.example.model.ShopProfile
import com.example.viewmodel.UiState

@Composable
fun OperationsHubScreen(
    shop: ShopProfile,
    quotesState: UiState<List<SavedQuote>>,
    installationsState: UiState<List<ClientInstallation>>,
    serviceLogsState: UiState<List<ServiceLog>>,
    inventoryState: UiState<List<InventoryItem>>,
    isSaving: Boolean,
    onCompleteMaintenance: (ClientInstallation) -> Unit,
    onMarkLogCompleted: (String) -> Unit,
    onGoToClients: () -> Unit,
    onSaveInventoryItem: (InventoryItem) -> Unit,
    onAdjustInventoryStock: (InventoryItem, Long) -> Unit,
    onDeleteInventoryItem: (String) -> Unit,
    onSeedStarterInventory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("التنبيهات", "المخزون", "التقارير")
    val currency = shop.currency.ifBlank { "ر.س" }

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("ops_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> MaintenanceAlertsScreen(
                installationsState = installationsState,
                serviceLogsState = serviceLogsState,
                shop = shop,
                onCompleteMaintenance = onCompleteMaintenance,
                onMarkLogCompleted = onMarkLogCompleted,
                onGoToClients = onGoToClients
            )
            1 -> InventoryScreen(
                inventoryState = inventoryState,
                currency = currency,
                isSaving = isSaving,
                onSaveItem = onSaveInventoryItem,
                onAdjustStock = onAdjustInventoryStock,
                onDeleteItem = onDeleteInventoryItem,
                onSeedStarters = onSeedStarterInventory
            )
            else -> ReportsScreen(
                quotesState = quotesState,
                installationsState = installationsState,
                serviceLogsState = serviceLogsState,
                inventoryState = inventoryState,
                currency = currency
            )
        }
    }
}
