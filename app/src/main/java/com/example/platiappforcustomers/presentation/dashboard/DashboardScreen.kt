package com.example.platiappforcustomers.presentation.dashboard

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.platiappforcustomers.data.local.ExpenseEntity
import com.example.platiappforcustomers.data.local.SaleTransactionEntites
import com.example.platiappforcustomers.data.model.AccountBalanceResponse
import com.example.platiappforcustomers.domain.model.FinancialSummary
import com.example.platiappforcustomers.domain.model.OperationFilter
import com.example.platiappforcustomers.domain.model.PeriodFilter
import java.time.LocalDate
import java.util.Locale
import kotlin.collections.isNotEmpty


@Composable
fun DashboardScreen(onLogout: () -> Unit, viewModel: DashboardViewModel = hiltViewModel()) {

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    var showExportMenu by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var selectedTransaction by remember { mutableStateOf<SaleTransactionEntites?>(null) }

    val saveCsvLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            if (uri != null) {
                viewModel.saveReportToUri(uri)
            }
        }

    if (isLandscape) {
        DashboardLandscapeContent(
            state = state,
            showExportMenu = showExportMenu,
            onToggleExportMenu = { showExportMenu = it },
            onSync = { viewModel.syncData(fullResync = false) },
            onOpenSettings = { showSettingsDialog = true },
            onOpenAddExpense = { showAddExpenseDialog = true },
            onDeleteExpense = viewModel::deleteExpense,
            onClearMessage = viewModel::clearSyncMessage,
            onSelectPeriod = viewModel::selectedPeriod,
            onSelectOperationFilter = viewModel::selectOperationFilter,
            onTransactionClick = { selectedTransaction = it },
            onSaveCsv = { saveCsvLauncher.launch("plati_report_${LocalDate.now()}.csv") },
            onShareCsv = viewModel::exportCurrentReport,
            onLogout = onLogout
        )
    } else {
        DashboardPortraitContent(
            state = state,
            showExportMenu = showExportMenu,
            onToggleExportMenu = { showExportMenu = it },
            onSync = { viewModel.syncData(fullResync = false) },
            onOpenSettings = { showSettingsDialog = true },
            onOpenAddExpense = { showAddExpenseDialog = true },
            onDeleteExpense = viewModel::deleteExpense,
            onClearMessage = viewModel::clearSyncMessage,
            onSelectPeriod = viewModel::selectedPeriod,
            onSelectOperationFilter = viewModel::selectOperationFilter,
            onTransactionClick = { selectedTransaction = it },
            onSaveCsv = { saveCsvLauncher.launch("plati_report_${LocalDate.now()}.csv") },
            onShareCsv = viewModel::exportCurrentReport,
            onLogout = onLogout
        )
    }

    selectedTransaction?.let { tx ->
        TransactionDetailBottomSheet(
            tx = tx,
            onDismiss = { selectedTransaction = null }
        )
    }

    if (showAddExpenseDialog) {
        AddExpenseDialog(
            onDismiss = { showAddExpenseDialog = false },
            onAdd = { title, category, amount ->
                viewModel.addExpense(title, category, amount)
                showAddExpenseDialog = false
            }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            settings = state.settings,
            isSyncing = state.isSyncing,
            onDismiss = { showSettingsDialog = false },
            onUpdateTax = viewModel::updateTax,
            onUpdateTheme = viewModel::updateTheme,
            onUpdateSyncInterval = viewModel::updateSyncInterval,
            onFullResync = { viewModel.syncData(fullResync = true) }
        )
    }
}

@Composable
private fun DashboardLandscapeContent(
    state: DashboardUiState,
    showExportMenu: Boolean,
    onToggleExportMenu: (Boolean) -> Unit,
    onSync: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAddExpense: () -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onClearMessage: () -> Unit,
    onSelectPeriod: (PeriodFilter) -> Unit,
    onSelectOperationFilter: (OperationFilter) -> Unit,
    onTransactionClick: (SaleTransactionEntites) -> Unit,
    onSaveCsv: () -> Unit,
    onShareCsv: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(
                    text = "PlatiFinancy",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                state.syncMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(onClick = onClearMessage)
                    )
                }
            }

            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(PeriodFilter.entries) { period ->
                    FilterChip(
                        selected = state.selectedPeriod == period,
                        onClick = { onSelectPeriod(period) },
                        label = { Text(period.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onSync, enabled = !state.isSyncing) {
                    if (state.isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Обновить",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Настройки",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onLogout) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = "Выйти",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetricsGrid(summary = state.summary, compact = true)

                state.balance?.let { bal ->
                    BalanceCard(bal = bal, compact = true)
                }

                ExpensesCard(
                    expenses = state.expenses,
                    totalOtherExpenses = state.summary.otherExpensesRub,
                    onAddClick = onOpenAddExpense,
                    onDeleteClick = onDeleteExpense
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                item {
                    DailyProfitChartCard(
                        transactions = state.transactions,
                        period = state.selectedPeriod,
                        chartHeight = 84.dp
                    )
                }

                item {
                    OperationsHeader(
                        count = state.filteredTransactions.size,
                        selectedFilter = state.operationFilter,
                        onSelectFilter = onSelectOperationFilter,
                        showExportMenu = showExportMenu,
                        onToggleExportMenu = onToggleExportMenu,
                        onSaveCsv = onSaveCsv,
                        onShareCsv = onShareCsv
                    )
                }

                if (state.filteredTransactions.isEmpty()) {
                    item { EmptyTransactionsCard() }
                } else {
                    items(state.filteredTransactions, key = { it.invoiceId }) { tx ->
                        TransactionCard(tx = tx, onClick = { onTransactionClick(tx) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpensesCard(
    expenses: List<ExpenseEntity>,
    totalOtherExpenses: Double,
    onAddClick: () -> Unit,
    onDeleteClick: (Long) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Прочие расходы (P&L)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "За период: ${formatMoney(totalOtherExpenses)} ₽",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onAddClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Добавить расход",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Расход", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (expenses.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                expenses.forEach { expense ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = expense.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${expense.category} • ${expense.dateFormatted}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "−${formatMoney(expense.amountRub)} ₽",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                            IconButton(
                                onClick = { onDeleteClick(expense.id) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Удалить расход",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardPortraitContent(
    state: DashboardUiState,
    showExportMenu: Boolean,
    onToggleExportMenu: (Boolean) -> Unit,
    onSync: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAddExpense: () -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onClearMessage: () -> Unit,
    onSelectPeriod: (PeriodFilter) -> Unit,
    onSelectOperationFilter: (OperationFilter) -> Unit,
    onTransactionClick: (SaleTransactionEntites) -> Unit,
    onSaveCsv: () -> Unit,
    onShareCsv: () -> Unit,
    onLogout: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PlatiFinancy",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Учёт доходов для продавцов Plati.market",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSync, enabled = !state.isSyncing) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Обновить",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Настройки",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onLogout) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = "Выйти",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        state.syncMessage?.let { msg ->
            item {
                AssistChip(onClick = onClearMessage, label = { Text(msg) })
            }
        }

        state.balance?.let { bal ->
            item {
                BalanceCard(bal = bal, compact = false)
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PeriodFilter.entries) { period ->
                    FilterChip(
                        selected = state.selectedPeriod == period,
                        onClick = { onSelectPeriod(period) },
                        label = { Text(period.label) })
                }
            }
        }

        item { SummaryMetricsGrid(summary = state.summary, compact = false) }

        item {
            DailyProfitChartCard(transactions = state.transactions, period = state.selectedPeriod)
        }

        item {
            ExpensesCard(
                expenses = state.expenses,
                totalOtherExpenses = state.summary.otherExpensesRub,
                onAddClick = onOpenAddExpense,
                onDeleteClick = onDeleteExpense
            )
        }

        item {
            OperationsHeader(
                count = state.filteredTransactions.size,
                selectedFilter = state.operationFilter,
                onSelectFilter = onSelectOperationFilter,
                showExportMenu = showExportMenu,
                onToggleExportMenu = onToggleExportMenu,
                onSaveCsv = onSaveCsv,
                onShareCsv = onShareCsv
            )
        }

        if (state.filteredTransactions.isEmpty()) {
            item { EmptyTransactionsCard() }
        } else {
            items(state.filteredTransactions, key = { it.invoiceId }) { tx ->
                TransactionCard(tx = tx, onClick = { onTransactionClick(tx) })
            }
        }
    }
}

@Composable
private fun BalanceCard(bal: AccountBalanceResponse, compact: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(if (compact) 10.dp else 14.dp)) {
            Text(
                text = "Баланс личного счёта Digiseller",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(if (compact) 6.dp else 10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BalanceCurrencyItem("WMZ", bal.wmz, bal.wmzLock)
                BalanceCurrencyItem("WMT", bal.wmt, bal.wmtLock)
                BalanceCurrencyItem("WME", bal.wme, bal.wmeLock)
                BalanceCurrencyItem("WMX", bal.wmx, bal.wmxLock)
                BalanceCurrencyItem("WML", bal.wml, bal.wmlLock)
            }
        }
    }
}

@Composable
private fun OperationsHeader(
    count: Int,
    showExportMenu: Boolean,
    onToggleExportMenu: (Boolean) -> Unit,
    onSaveCsv: () -> Unit,
    onShareCsv: () -> Unit,
    selectedFilter: OperationFilter,
    onSelectFilter: (OperationFilter) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Операции за период ($count)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Box {
                OutlinedButton(
                    onClick = { onToggleExportMenu(true) },
                    enabled = count > 0,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CSV")
                }

                DropdownMenu(
                    expanded = showExportMenu,
                    onDismissRequest = { onToggleExportMenu(false) }) {
                    DropdownMenuItem(text = { Text("Сохранить на устройство") }, onClick = {
                        onToggleExportMenu(false)
                        onSaveCsv()
                    }
                    )
                    DropdownMenuItem(text = { Text("Поделиться") }, onClick = {
                        onToggleExportMenu(false)
                        onShareCsv()
                    }
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(OperationFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyTransactionsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(contentColor = MaterialTheme.colorScheme.surface)
    ) {
        Text(
            text = "За выбранный период продаж не найдено",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun BalanceCurrencyItem(code: String, free: Double, locked: Double) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = code,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = formatMoney(free),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (locked > 0.0) {
            Text(
                text = "холд ${formatMoney(locked)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

@Composable
private fun SummaryMetricsGrid(summary: FinancialSummary, compact: Boolean = false) {
    val hasTax = summary.taxRatePercent > 0.0
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)) {
        Card(
            shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(if (compact) 14.dp else 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasTax) "Чистая прибыль (после налогов)" else "Чистая прибыль",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "Маржинальность: ${
                                String.format(
                                    Locale.US,
                                    "%.1f",
                                    summary.marginPercent
                                )
                            }%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))
                Text(
                    text = "${formatMoney(if (hasTax) summary.netProfitAfterTaxRub else summary.netProfitRub)} ₽",
                    style = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                if (hasTax) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Налог (${summary.taxRegimeLabel} • ${
                            String.format(Locale.US, "%.1f", summary.taxRatePercent)
                        }%): −${formatMoney(summary.taxAmountRub)} ₽",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            MetricBox(
                title = "Зачтено",
                value = "${formatMoney(summary.netRevenueRub)} ₽",
                subtitle = "Заказов: ${summary.successfulOrdersCount}",
                modifier = Modifier.weight(1f)
            )
            MetricBox(
                title = "Себестоимость + расходы",
                value = "${formatMoney(summary.totalCogsRub + summary.otherExpensesRub)} ₽",
                subtitle = "Возвраты: ${formatMoney(summary.refundedAmountRub)} ₽",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricBox(
    title: String,
    value: String,
    subtitle: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(if (compact) 10.dp else 14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(if (compact) 4.dp else 6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TransactionCard(tx: SaleTransactionEntites, onClick: () -> Unit) {
    val profitRub = if (tx.isRefunded) 0.0 else (tx.creditedAmountRub - tx.costPriceSnapshotRub)
    val badgeBg = when {
        tx.isRefunded || profitRub < 0 -> MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val badgeText = when {
        tx.isRefunded || profitRub < 0 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${tx.invoiceId} • ${tx.saleDateFormatted}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                    Text(
                        text = if (tx.isRefunded) "Возврат" else "+${formatMoney(profitRub)} ₽",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tx.productName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Зачислено: ${formatMoney(tx.creditedAmount)} (${formatMoney(tx.creditedAmountRub)} ₽)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tx.paymentMethod.isNotBlank()) {
                    Text(
                        text = tx.paymentMethod,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun formatMoney(value: Double): String = String.format(Locale.US, "%.2f", value)
