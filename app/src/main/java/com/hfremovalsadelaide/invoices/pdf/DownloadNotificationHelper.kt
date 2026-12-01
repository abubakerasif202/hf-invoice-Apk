package com.hfremovalsadelaide.invoices.pdf

import android.app.NotificationManager
import android.content.Context
import android.os.Build

internal fun removeLegacyDocumentNotifications(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        runCatching {
            context.getSystemService(NotificationManager::class.java)
                ?.deleteNotificationChannel("hf_invoice_downloads")
        }
    }
}
