package com.unknown.foxyiswatching.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.unknown.foxyiswatching.service.FoxyService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED || !Settings.canDrawOverlays(context)) return
        try {
            val service = Intent(context, FoxyService::class.java)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service)
            else context.startService(service)
        } catch (_: Exception) {
            // Android may block background service starts; opening the app can resume it.
        }
    }
}
