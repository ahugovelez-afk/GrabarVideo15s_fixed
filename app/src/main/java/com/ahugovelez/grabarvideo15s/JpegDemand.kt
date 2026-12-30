package com.ahugovelez.grabarvideo15s

import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * El JPG (vista previa y web) solo se genera si alguien lo está mirando:
 *  - la pantalla de la app está visible, o
 *  - hubo un pedido web (/shot.jpg o /video) en los últimos 5 segundos.
 * Si nadie mira, no se gasta CPU en comprimir imágenes. Los videos no dependen de esto.
 */
object JpegDemand {
    private const val WEB_WINDOW_MS = 5000L
    private const val FRESH_MS = 1000L
    private const val WAIT_MS = 1500L

    private val lastWebRequestMs = AtomicLong(0L)

    fun isNeeded(previewVisible: Boolean, nowMs: Long): Boolean =
        previewVisible || nowMs - lastWebRequestMs.get() < WEB_WINDOW_MS

    /**
     * Para el servidor web: avisa que hay alguien mirando y devuelve un cuadro reciente.
     * Si la generación estaba detenida, espera (hasta 1.5 s) a que salga uno nuevo,
     * para no entregar nunca una imagen vieja. Devuelve null si no llega ninguno.
     */
    fun frameForWeb(frame: AtomicReference<ByteArray?>, frameTimeMs: AtomicLong): ByteArray? {
        val deadline = System.currentTimeMillis() + WAIT_MS
        while (true) {
            val now = System.currentTimeMillis()
            lastWebRequestMs.set(now)
            val jpeg = frame.get()
            if (jpeg != null && now - frameTimeMs.get() < FRESH_MS) return jpeg
            if (now >= deadline) return null
            try {
                Thread.sleep(50L)
            } catch (_: InterruptedException) {
                return null
            }
        }
    }
}
