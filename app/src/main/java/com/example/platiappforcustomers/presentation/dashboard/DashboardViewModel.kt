package com.example.platiappforcustomers.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.platiappforcustomers.core.export.CsvReportExporter
import com.example.platiappforcustomers.core.network.DigisellerApi
import com.example.platiappforcustomers.core.storage.AppSettingsStorage
import com.example.platiappforcustomers.data.local.AccountingDao
import com.example.platiappforcustomers.data.local.ExpenseEntity
import com.example.platiappforcustomers.data.local.SaleTransactionEntites
import com.example.platiappforcustomers.data.model.AccountBalanceResponse
import com.example.platiappforcustomers.domain.model.AppSettings
import com.example.platiappforcustomers.domain.model.AppThemeMode
import com.example.platiappforcustomers.domain.model.FinancialSummary
import com.example.platiappforcustomers.domain.model.OperationFilter
import com.example.platiappforcustomers.domain.model.PeriodFilter
import com.example.platiappforcustomers.domain.model.SyncInterval
import com.example.platiappforcustomers.domain.model.TaxRegime
import com.example.platiappforcustomers.domain.repository.SyncRepository
import com.example.platiappforcustomers.domain.useCase.CalculateFinancialSummaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class DashboardUiState(val selectedPeriod: PeriodFilter = PeriodFilter.MONTH, val operationFilter: OperationFilter = OperationFilter.ALL, val summary: FinancialSummary = FinancialSummary(), val transactions: List<SaleTransactionEntites> = emptyList(), val expenses: List<ExpenseEntity> = emptyList(), val settings: AppSettings = AppSettings(), val isSyncing: Boolean = false, val syncMessage: String? = null, val balance: AccountBalanceResponse? = null) {
    val filteredTransactions: List<SaleTransactionEntites>
        get() = when (operationFilter) {
            OperationFilter.ALL -> transactions
            OperationFilter.SUCCESS -> transactions.filter { !it.isRefunded }
            OperationFilter.REFUNDED -> transactions.filter { it.isRefunded }
        }
}

@HiltViewModel
class DashboardViewModel @Inject constructor(private val dao: AccountingDao, private val syncRepository: SyncRepository, private val calculateSummary: CalculateFinancialSummaryUseCase, private val api: DigisellerApi, private val csvReportExporter: CsvReportExporter, private val settingsStorage: AppSettingsStorage) : ViewModel() {

    private val _selectedPeriod = MutableStateFlow(PeriodFilter.MONTH)
    private val _operationFilter = MutableStateFlow(OperationFilter.ALL)
    private val _isSyncing = MutableStateFlow(false)
    private val _syncMessage = MutableStateFlow<String?>(null)
    private val _balance = MutableStateFlow<AccountBalanceResponse?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val transactionFlow = _selectedPeriod.flatMapLatest { period ->
        val fromMillis = LocalDateTime.now(ZoneOffset.UTC).minusDays(period.days).toInstant(ZoneOffset.UTC).toEpochMilli()
        dao.observeTransactions(fromMillis, Long.MAX_VALUE)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val periodDataFlow = _selectedPeriod.flatMapLatest { period ->
        val fromMillis = LocalDateTime.now(ZoneOffset.UTC).minusDays(period.days).toInstant(ZoneOffset.UTC).toEpochMilli()
        combine(dao.observeTransactions(fromMillis, Long.MAX_VALUE), dao.observeExpenses(fromMillis, Long.MAX_VALUE)) { transaction, expaneses ->
            Triple(period, transaction, expaneses)
        }
    }

    private val syncAndUiFlow = combine(
        _operationFilter,
        _isSyncing,
        _syncMessage,
        _balance
    ) { opFilter, syncing, message, balance ->
        listOf(opFilter, syncing, message, balance)
    }


    val uiState: StateFlow<DashboardUiState> = combine(
        periodDataFlow,
        settingsStorage.settingsFlow,
        syncAndUiFlow
    ) { (period, transactions, expenses), settings, extras ->

        val opFilter = extras[0] as OperationFilter
        val syncing = extras[1] as Boolean
        val message = extras[2] as String?
        val balance = extras[3] as AccountBalanceResponse?

        DashboardUiState(
            selectedPeriod = period,
            operationFilter = opFilter,
            summary = calculateSummary(transactions, expenses, settings),
            transactions = transactions,
            expenses = expenses,
            isSyncing = syncing,
            syncMessage = message,
            balance = balance,
            settings = settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    init {
        syncData(fullResync = false)
    }

    fun selectedPeriod(period: PeriodFilter) {
        _selectedPeriod.value = period
    }

    fun selectOperationFilter(filter: OperationFilter) {
        _operationFilter.value = filter
    }

    fun syncData(fullResync: Boolean = false) {
        if (_isSyncing.value) return
        viewModelScope.launch {

            _isSyncing.value = true
            _syncMessage.value = null

            syncRepository.syncAll(fullResync = fullResync)
                .onSuccess { count -> _syncMessage.value = if (fullResync) "Полная пересинхронизация: $count заказов" else { "Синхронизировано заказов: $count" } }
                .onFailure { error -> _syncMessage.value = "Ошибка: ${error.message}" }

            runCatching {
                api.getAccountBalance()
            }.onSuccess {
                if (it.retval == 0) _balance.value = it
            }

            _isSyncing.value = false
        }
    }

    fun addExpense(title: String, category: String, amountRub: Double, date: LocalDate = LocalDate.now()) {
        if (title.isBlank() || amountRub <= 0.0) return
        viewModelScope.launch {
            val timestamp = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val formatted = date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
            dao.insertExpense(ExpenseEntity(title = title.trim(), category = category.ifBlank { "Прочее" }, amountRub = amountRub, expenseTimestamp = timestamp, dateFormatted = formatted))
            _syncMessage.value = "Расход '${title.trim()}' добавлен"
        }
    }

    fun deleteExpense(expenseId: Long) {
        viewModelScope.launch {
            dao.deleteExpense(expenseId)
        }
    }

    fun updateTax(regime: TaxRegime, customRate: Double = 0.0) {
        viewModelScope.launch {
            settingsStorage.updateTax(regime, customRate)
        }
    }

    fun updateTheme(mode: AppThemeMode) {
        viewModelScope.launch {
            settingsStorage.updateTheme(mode)
        }
    }

    fun updateSyncInterval(interval: SyncInterval) {
        viewModelScope.launch {
            settingsStorage.updateSyncInterval(interval)
        }
    }

    fun exportCurrentReport() {
        val state = uiState.value
        if (state.transactions.isNotEmpty()) {
            csvReportExporter.exportAndShare(state.transactions, state.selectedPeriod.label)
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun saveReportToUri(uri: android.net.Uri) {
        val transactions = uiState.value.filteredTransactions
        if (transactions.isEmpty()) return

        csvReportExporter.saveToUri(uri, transactions).onSuccess { _syncMessage.value = "Отчёт сохранён на устройство" }.onFailure { error ->
            _syncMessage.value = "Операция по сохранению файла провалена. Ошибка: ${error.message}"
        }
    }
}
