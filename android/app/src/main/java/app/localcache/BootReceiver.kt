package app.localcache

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import app.localcache.server.ServerManager
import app.localcache.storage.StorageMode

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) {
            return
        }

        if (!Prefs.startOnBoot(context)) {
            Log.i(TAG, "Start on boot is disabled; skipping")
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val handler = Handler(Looper.getMainLooper())

        fun attemptStart(attempt: Int) {
            val usbSelected = Prefs.storageMode(appContext) == "usb"
            val ready = StorageMode.isReady(appContext)

            if (usbSelected && !ready && attempt < 15) {
                Log.i(TAG, "Waiting for USB mount before boot start (attempt ${attempt + 1}/15)")
                handler.postDelayed({ attemptStart(attempt + 1) }, 2_000L)
                return
            }

            try {
                Prefs.refreshDetectedLanIp(appContext)
                if (!ServerManager.isRunning()) {
                    ServerManager.start(appContext)
                }
                CacheForegroundService.start(appContext)
                Log.i(TAG, "Server and foreground service started silently on boot")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start server on boot", e)
            } finally {
                pendingResult.finish()
            }
        }

        attemptStart(0)
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
