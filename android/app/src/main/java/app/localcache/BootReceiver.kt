package app.localcache

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import app.localcache.storage.StorageMode

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) {
            return
        }

        if (!Prefs.startOnBoot(context)) {
            Log.i(TAG, "Start on boot is disabled; skipping")
            return
        }

        if (!StorageMode.isReady(context)) {
            Log.w(TAG, "Storage not ready on boot; skipping auto-start")
            return
        }

        Log.i(TAG, "Starting CacheForegroundService silently on boot ($action)")
        Prefs.refreshDetectedLanIp(context)
        CacheForegroundService.start(context)
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
