package com.ahugovelez.grabarvideo15s

/**
 * Formato de la línea de estado que se dibuja bajo la fecha y hora, por ejemplo: "T38C W70% B100%+"
 *   T = Temperatura de la batería en grados centígrados (Android no deja leer la del procesador)
 *   W = WiFi (señal aproximada en %, o "--" si no hay WiFi conectado)
 *   B = Batería (% y un "+" si está cargando)
 */
object StatusLineFormat {

    /**
     * Convierte la señal WiFi (RSSI en dBm) a un porcentaje aproximado:
     * -100 dBm = 0 %, -50 dBm o mejor = 100 %. Es una conversión orientativa, no una medida exacta.
     */
    fun wifiPercent(rssiDbm: Int): Int = (2 * (rssiDbm + 100)).coerceIn(0, 100)

    /**
     * Android informa la temperatura de la batería en décimas de grado (385 = 38.5 °C).
     * Devuelve grados enteros, o null si el valor no existe o no es creíble.
     */
    fun batteryTempCelsius(tenthsOfDegree: Int?): Int? {
        if (tenthsOfDegree == null || tenthsOfDegree < -300 || tenthsOfDegree > 1500) return null
        return Math.round(tenthsOfDegree / 10.0).toInt()
    }

    fun format(tempCelsius: Int?, wifiPercent: Int?, batteryPercent: Int?, charging: Boolean): String {
        val t = if (tempCelsius == null) "T--" else "T${tempCelsius}C"
        val w = if (wifiPercent == null) "W--" else "W$wifiPercent%"
        val b = if (batteryPercent == null) "B--" else "B$batteryPercent%" + if (charging) "+" else ""
        return "$t $w $b"
    }
}
