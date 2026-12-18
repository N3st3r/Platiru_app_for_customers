package com.example.platiappforcustomers.core.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.room.Transaction
import com.example.platiappforcustomers.data.local.SaleTransactionEntites
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.lang.IllegalStateException
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject

class CsvReportExporter @Inject constructor(@ApplicationContext private val context: Context) {

    @Suppress("DEPRECATION")
    private val ruLocale = Locale("ru", "RU")

    fun saveToUri(uri: android.net.Uri, transactions: List<SaleTransactionEntites>): Result<Unit> = runCatching {
        val content = buildCsvContent(transactions)
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("Не удалось открыть файл")
    }

    fun exportAndShare(transactions: List<SaleTransactionEntites>, periodLabel: String) {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val fileName = "plati_report_${LocalDate.now()}.csv"
        val file = File(reportsDir, fileName)

        file.writeText(buildCsvContent(transactions), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Финансовый отчёт Plati.market ($periodLabel)")
            clipData = ClipData.newRawUri(fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Экспорт отчёта ($periodLabel)").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)

    }

    private fun buildCsvContent(transactions: List<SaleTransactionEntites>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("Номер заказа;Дата;ID товара;Название товара;Площадка;Способ оплаты;Оплачено;Зачислено;Валюта;Зачислено (RUB);Себестоимость (RUB);Прибыль (RUB);Статус")

        var totalCreditedRub = 0.0
        var totalCogsRub = 0.0
        var totalProfitRub = 0.0

        for (tx in transactions) {
            val profitRub = if (tx.isRefunded) 0.0 else (tx.creditedAmountRub - tx.costPriceSnapshotRub)
            val status = if (tx.isRefunded) "Возврат" else "Успешно"

            if (!tx.isRefunded) {
                totalCreditedRub += tx.creditedAmountRub
                totalCogsRub += tx.costPriceSnapshotRub
                totalProfitRub += profitRub
            }

            sb.appendLine(listOf(
                tx.invoiceId,
                tx.saleDateFormatted,
                tx.productId,
                sanitize(tx.productName),
                sanitize(tx.marketplace),
                sanitize(tx.paymentMethod),
                formatNum(tx.paidAmount),
                formatNum(tx.creditedAmount),
                tx.currency,
                formatNum(tx.creditedAmountRub),
                formatNum(tx.costPriceSnapshotRub),
                formatNum(profitRub),
                status
            ).joinToString(";"))
        }

        sb.appendLine(
            listOf(
                "ИТОГО", "", "", "", "", "", "", "", "", formatNum(totalCreditedRub), formatNum(totalCogsRub),formatNum(totalProfitRub), "Заказов: ${transactions.count { !it.isRefunded }}"
            ).joinToString(";")
        )

        return sb.toString()

    }

    private fun sanitize(value: String): String = value.replace(";", ",").replace("\n", " ").trim()

    private fun formatNum(paidAmount: Double) : String = String.format(ruLocale, "%.2f", paidAmount)
}