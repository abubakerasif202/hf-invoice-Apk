package com.hfremovalsadelaide.invoices.pdf

import android.app.NotificationManager
import android.content.Context
import android.os.Build

internal fun removeLegacyDocumentNotifications(context: Context) {
    val manager = context.getSystemService(NotificationManager::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        manager.deleteNotificationChannel("hf_invoice_downloads")
    }
}
