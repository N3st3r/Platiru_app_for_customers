package com.example.platiappforcustomers.presentation.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.platiappforcustomers.data.local.AccountingDao
import com.example.platiappforcustomers.data.local.ProductEntites
import com.example.platiappforcustomers.domain.model.ProductAbcItem
import com.example.platiappforcustomers.domain.useCase.CalculateFinancialSummaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ProductSortMode(val label: String) {
    BY_PROFIT("По прибыли (ABC)"),
    BY_NAME("По названию")
}

data class ProductsUiState(
    val products: List<ProductEntites> = emptyList(),
    val abcByProductId: Map<Long, ProductAbcItem> = emptyMap(),
    val searchQuery: String = "",
    val sortMode: ProductSortMode = ProductSortMode.BY_PROFIT,
    val editingProduct: ProductEntites? = null
) {
    val filteredProducts: List<ProductEntites>
        get() {
            val base = if (searchQuery.isBlank()) {
                products
            } else {
                products.filter {
                    it.name.contains(searchQuery, ignoreCase = true) || it.productId.toString()
                        .contains(searchQuery)
                }
            }
            return when (sortMode) {
                ProductSortMode.BY_PROFIT -> base.sortedByDescending {
                    abcByProductId[it.productId]?.netProfitRub ?: Double.NEGATIVE_INFINITY
                }

                ProductSortMode.BY_NAME -> base.sortedBy { it.name.lowercase() }
            }
        }
}

    @HiltViewModel
    class ProductsViewModel @Inject constructor(private val dao: AccountingDao, private val calculateSummary: CalculateFinancialSummaryUseCase) : ViewModel() {

        private val _searchQuery = MutableStateFlow("")
        private val _sortMode = MutableStateFlow(ProductSortMode.BY_PROFIT)
        private val _editingProduct = MutableStateFlow<ProductEntites?>(null)

        val uiState: StateFlow<ProductsUiState> = combine(
            dao.observeProducts(),
            dao.observeAllTransactions(),
            _searchQuery,
            _sortMode,
            _editingProduct
        ) { products, transactions, query, sortMode, editing ->
            val abcMap = calculateSummary.calculateAbcAnalytics(transactions)
                .associateBy { it.productId }

            ProductsUiState(
                products = products,
                abcByProductId = abcMap,
                searchQuery = query,
                sortMode = sortMode,
                editingProduct = editing
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProductsUiState()
        )

        fun onSearchQueryChanged(query: String) {
            _searchQuery.value = query
        }

        fun onSortModeChanged(mode: ProductSortMode) {
            _sortMode.value = mode
        }

        fun openCastEditing(product: ProductEntites) {
            _editingProduct.value = product
        }

        fun dismissCostEditor() {
            _editingProduct.value = null
        }

        fun saveProjectCost(
            product: ProductEntites,
            newCostRub: Double,
            applyToPastSales: Boolean
        ) {
            viewModelScope.launch {
                dao.updateProductCost(
                    productId = product.productId,
                    costPrice = newCostRub,
                    costCurrency = "RUB"
                )
                if (applyToPastSales) {
                    dao.UpdateTransactionsCostForProduct(
                        productId = product.productId,
                        costRub = newCostRub
                    )
                }
                _editingProduct.value = null
            }
        }
    }

