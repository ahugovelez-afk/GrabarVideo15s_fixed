package com.ahugovelez.grabarvideo15s

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.Log

/**
 * Receiver de arranque. En muchos dispositivos (especialmente Motorola con Android 9)
 * el sistema no está listo para abrir la cámara inmediatamente después de BOOT_COMPLETED.
 * Por eso intentamos arrancar el servicio en el momento y además programamos
 * reintentos con AlarmManager a los 20 y 45 segundos.
 */
class BootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootReceiver"
        private const val ACTION_DELAYED_START = "com.ahugovelez.grabarvideo15s.ACTION_DELAYED_START"
        private const val EXTRA_ATTEMPT = "attempt"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        Log.i(TAG, "onReceive: $action")

        val isBoot = action == Intent.ACTION_BOOT_COMPLETED ||
                action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
                action == "android.intent.action.QUICKBOOT_POWERON" ||
                action == "com.htc.intent.action.QUICKBOOT_POWERON" ||
                action == "android.intent.action.REBOOT" ||
                action == ACTION_DELAYED_START

        if (!isBoot) return

        if (!PrefsManager.isServiceEnabled(context)) {
            Log.i(TAG, "Servicio deshabilitado en preferencias, no se arranca.")
            return
        }

        // Intento inmediato
        tryStartService(context)

        // Si es el boot original, programamos reintentos diferidos
        // (útil cuando la cámara o el MediaServer todavía no están listos).
        if (action != ACTION_DELAYED_START) {
            scheduleDelayedStart(context, 20_000L, 1)
            scheduleDelayedStart(context, 45_000L, 2)
        } else {
            // Reintento diferido: si el servicio ya está corriendo no hacemos nada más
            val attempt = intent.getIntExtra(EXTRA_ATTEMPT, 0)
            Log.i(TAG, "Reintento diferido #$attempt")
        }
    }

    private fun tryStartService(context: Context) {
        try {
            Log.i(TAG, "Intentando arrancar CameraRecorderService...")
            CameraRecorderService.startService(context)
        } catch (e: Exception) {
            Log.e(TAG, "Error al arrancar el servicio", e)
        }
    }

    private fun scheduleDelayedStart(context: Context, delayMs: Long, attempt: Int) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, BootReceiver::class.java).apply {
                action = ACTION_DELAYED_START
                putExtra(EXTRA_ATTEMPT, attempt)
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pending = PendingIntent.getBroadcast(context, attempt, intent, flags)

            val triggerAt = SystemClock.elapsedRealtime() + delayMs
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAt,
                    pending
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAt,
                    pending
                )
            }
            Log.i(TAG, "Programado reintento #$attempt en ${delayMs / 1000}s")
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo programar reintento diferido", e)
        }
    }
}
