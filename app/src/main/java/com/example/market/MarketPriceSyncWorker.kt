package com.example.market

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.model.MarketPriceRecord
import com.example.data.model.PriceAlertRecord
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class MarketPriceSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        private const val TAG = "MarketPriceSyncWorker"
        private const val PERIODIC_WORK_NAME = "agribridge_daily_market_sync"
        private const val ONETIME_WORK_NAME = "agribridge_immediate_market_sync"
        const val ALERT_CHANNEL_ID = "agribridge_price_alerts"

        fun schedulePeriodicSync(context: Context, intervalHours: Int) {
            val safeHours = intervalHours.coerceIn(6, 72).toLong()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<MarketPriceSyncWorker>(safeHours, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun triggerImmediateSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<MarketPriceSyncWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                ONETIME_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun evaluateAndNotifyAlerts(
            context: Context,
            alerts: List<PriceAlertRecord>,
            previousRecords: List<MarketPriceRecord>,
            freshRecords: List<MarketPriceRecord>,
        ): List<Pair<PriceAlertRecord, String>> {
            if (alerts.isEmpty() || freshRecords.isEmpty()) return emptyList()
            val triggered = mutableListOf<Pair<PriceAlertRecord, String>>()

            for (alert in alerts) {
                if (!alert.notificationEnabled) continue
                val matchingFresh = freshRecords.filter { rec ->
                    PriceForecastingEngine.matchesCommodity(rec.cropName, alert.commodityName) &&
                        (alert.district.isBlank() || alert.district.equals("All Districts", ignoreCase = true) ||
                            rec.district.equals(alert.district, ignoreCase = true))
                }
                val latest = matchingFresh.maxByOrNull {
                    PriceForecastingEngine.parseDateToEpochDay(it.recordedDate) ?: 0L
                } ?: continue

                if (alert.lastNotifiedDate == latest.recordedDate) continue

                val prev = previousRecords
                    .filter {
                        PriceForecastingEngine.matchesCommodity(it.cropName, alert.commodityName) &&
                            it.recordedDate != latest.recordedDate
                    }
                    .maxByOrNull { PriceForecastingEngine.parseDateToEpochDay(it.recordedDate) ?: 0L }

                val targetQuintal = PriceUnitConverter.toPerQuintal(alert.targetPrice, alert.priceUnit)
                val modal = latest.modalPricePerQuintal

                val reason = when (alert.alertCondition) {
                    "ABOVE_TARGET" -> if (modal >= targetQuintal) {
                        "${latest.cropName} in ${latest.mandi} reached ₹${modal.roundToInt()}/qtl (above your target)."
                    } else null
                    "BELOW_TARGET" -> if (modal <= targetQuintal) {
                        "${latest.cropName} in ${latest.mandi} dropped to ₹${modal.roundToInt()}/qtl (below your target)."
                    } else null
                    "PRICE_INCREASE" -> if (prev != null && modal > prev.modalPricePerQuintal) {
                        "${latest.cropName} increased from ₹${prev.modalPricePerQuintal.roundToInt()} to ₹${modal.roundToInt()}/qtl at ${latest.mandi}."
                    } else null
                    "PRICE_DECREASE" -> if (prev != null && modal < prev.modalPricePerQuintal) {
                        "${latest.cropName} fell from ₹${prev.modalPricePerQuintal.roundToInt()} to ₹${modal.roundToInt()}/qtl at ${latest.mandi}."
                    } else null
                    "NEW_DATA" -> "New official mandi price for ${latest.cropName} (${latest.recordedDate}): ₹${modal.roundToInt()}/qtl at ${latest.mandi}."
                    else -> null
                }

                if (reason != null) {
                    triggered += (alert to reason)
                    postLocalNotification(context, "Market Price Alert: ${alert.commodityName}", reason, alert.id.hashCode())
                }
            }
            return triggered
        }

        private fun postLocalNotification(context: Context, title: String, body: String, notifId: Int) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    ALERT_CHANNEL_ID,
                    "Market Price Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                nm.createNotificationChannel(channel)
            }
            val notif = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .build()
            runCatching { NotificationManagerCompat.from(context).notify(notifId, notif) }
        }
    }

    override suspend fun doWork(): Result {
        val prefs = MarketPricePreferences(applicationContext)
        val settings = prefs.getSettingsOnce()
        val previousCached = prefs.getCachedOfficialPricesOnce()
        val client = GovernmentMarketApiClient()

        return try {
            val result = client.syncLatestOfficialPrices(
                preferredState = settings.savedState,
                preferredCommodity = null,
                enforceRateLimit = false
            )
            prefs.mergeOfficialPricesAndLogSync(
                newRecords = result.records,
                sourceName = result.sourceName,
                syncStatus = result.syncStatus,
                duplicatesSkipped = result.duplicatesSkipped,
                errorMessage = result.errorMessage
            )
            when (result.syncStatus) {
                "SUCCESS", "PARTIAL", "KEY_MISSING" -> Result.success()
                else -> if (runAttemptCount < 2) Result.retry() else Result.success()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Background market sync error", e)
            prefs.mergeOfficialPricesAndLogSync(
                newRecords = emptyList(),
                sourceName = GovernmentMarketApiClient.SOURCE_OGD_AGMARKNET,
                syncStatus = "FAILED",
                duplicatesSkipped = 0,
                errorMessage = e.localizedMessage ?: "Background sync failed"
            )
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}
