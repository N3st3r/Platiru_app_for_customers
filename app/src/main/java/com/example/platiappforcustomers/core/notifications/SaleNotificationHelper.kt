package com.example.platiappforcustomers.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.platiappforcustomers.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SaleNotificationHelper @Inject constructor(@ApplicationContext private val context: Context) {

    init {
        createChannel()
    }

    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Новые продажи и возвраты",
            NotificationManager.IMPORTANCE_DEFAULT).apply { description = "Уведомления о новых заказах на Plati.market" }

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    fun showNewSalesNotification(newOrdersCount: Int) {
        if (newOrdersCount <= 0) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
             var granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) return

        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID).setSmallIcon(R.drawable.ic_launcher_foreground).setContentTitle("Plati.Market: новые операции").setContentText("Загружено новых или обновлённых заказов: $newOrdersCount").setPriority(
            NotificationCompat.PRIORITY_DEFAULT).setAutoCancel(true).build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val CHANNEL_ID = "plati_sales_channed"
        private const val NOTIFICATION_ID = 1001
    }

}

