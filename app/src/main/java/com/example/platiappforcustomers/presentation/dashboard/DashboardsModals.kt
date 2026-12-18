package com.example.platiappforcustomers.presentation.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.platiappforcustomers.data.local.SaleTransactionEntites
import com.example.platiappforcustomers.domain.model.AppSettings
import com.example.platiappforcustomers.domain.model.AppThemeMode
import com.example.platiappforcustomers.domain.model.SyncInterval
import com.example.platiappforcustomers.domain.model.TaxRegime
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailBottomSheet(
    tx: SaleTransactionEntites,
    onDismiss: () -> Unit
) {
    val feeInOriginal = (tx.paidAmount - tx.creditedAmount).coerceAtLeast(0.0)
    val profitRub = if (tx.isRefunded) 0.0 else (tx.creditedAmountRub - tx.costPriceSnapshotRub)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Заказ #${tx.invoiceId}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (tx.isRefunded) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Text(
                        text = if (tx.isRefunded) "Возврат" else "Успешно",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (tx.isRefunded) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = tx.productName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Дата: ${tx.saleDateFormatted} • ID товара: ${tx.productId}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            DetailRow("Оплачено покупателем", "${fmt(tx.paidAmount)} ${tx.currency}")
            DetailRow("Комиссия площадки / шлюза", "−${fmt(feeInOriginal)} ${tx.currency}")
            if ((tx.partnerId ?: 0L) > 0L || tx.partnerFee > 0.0) {
                DetailRow(
                    "Агент (ID ${tx.partnerId ?: "-"})",
                    "комиссия ${fmt(tx.partnerFee)} ${tx.currency}"
                )
            }
            DetailRow(
                "Зачислено продавцу",
                "${fmt(tx.creditedAmount)} ${tx.currency} (${fmt(tx.creditedAmountRub)} ₽)"
            )
            DetailRow("Себестоимость (COGS)", "−${fmt(tx.costPriceSnapshotRub)} ₽")

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Чистая прибыль",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (tx.isRefunded) "0.00 ₽" else "${if (profitRub >= 0) "+" else ""}${fmt(profitRub)} ₽",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (tx.isRefunded || profitRub < 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (tx.paymentMethod.isNotBlank()) {
                DetailRow("Способ оплаты", tx.paymentMethod)
            }
            if (tx.marketplace.isNotBlank()) {
                DetailRow("Площадка", tx.marketplace)
            }
            if (!tx.promoCode.isNullOrBlank()) {
                DetailRow("Промокод", tx.promoCode)
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseDialog(
    onDismiss: () -> Unit,
    onAdd: (title: String, category: String, amountRub: Double) -> Unit
) {
    val categories = listOf("Реклама", "Прокси / софт", "Комиссия вывода", "Подписки", "Прочее")
    var title by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(categories.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "Добавить расход (P&L)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название расхода") },
                    placeholder = { Text("Например: Реклама в Telegram") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.replace(",", ".") },
                    label = { Text("Сумма (RUB)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Категория",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            val amount = amountInput.toDoubleOrNull() ?: 0.0
            Button(
                onClick = { onAdd(title, selectedCategory, amount) },
                enabled = title.isNotBlank() && amount > 0.0,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Добавить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    settings: AppSettings,
    isSyncing: Boolean,
    onDismiss: () -> Unit,
    onUpdateTax: (TaxRegime, Double) -> Unit,
    onUpdateTheme: (AppThemeMode) -> Unit,
    onUpdateSyncInterval: (SyncInterval) -> Unit,
    onFullResync: () -> Unit
) {
    var selectedRegime by remember(settings.taxRegime) { mutableStateOf(settings.taxRegime) }
    var customRateText by remember(settings.customTaxRate) {
        mutableStateOf(if (settings.customTaxRate > 0) settings.customTaxRate.toString() else "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "Настройки",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Налоговый режим",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TaxRegime.entries.forEach { regime ->
                        FilterChip(
                            selected = selectedRegime == regime,
                            onClick = {
                                selectedRegime = regime
                                val rate = customRateText.toDoubleOrNull() ?: 0.0
                                onUpdateTax(regime, rate)
                            },
                            label = { Text(regime.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (selectedRegime == TaxRegime.CUSTOM) {
                    OutlinedTextField(
                        value = customRateText,
                        onValueChange = { input ->
                            val clean = input.replace(",", ".")
                            customRateText = clean
                            clean.toDoubleOrNull()?.let { rate ->
                                onUpdateTax(TaxRegime.CUSTOM, rate)
                            }
                        },
                        label = { Text("Ставка налога (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Тема оформления",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateTheme(mode) },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Фоновая синхронизация (WorkManager)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SyncInterval.entries.forEach { interval ->
                        FilterChip(
                            selected = settings.syncInterval == interval,
                            onClick = { onUpdateSyncInterval(interval) },
                            label = { Text(interval.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                HorizontalDivider()

                OutlinedButton(
                    onClick = {
                        onFullResync()
                        onDismiss()
                    },
                    enabled = !isSyncing,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Полная пересинхронизация истории")
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(10.dp)) {
                Text("Готово")
            }
        }
    )
}

private fun fmt(value: Double): String = String.format(Locale.US, "%.2f", value)