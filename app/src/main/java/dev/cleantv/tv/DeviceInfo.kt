package dev.cleantv.tv

data class DeviceInfo(
    val model: String,
    val manufacturer: String,
    val androidVersion: String,
    val sdk: Int,
    val serial: String,
    val host: String,
    val port: Int,
) {
    val title: String
        get() = listOf(manufacturer, model)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .ifBlank { "Android TV" }

    val androidLabel: String
        get() = if (androidVersion.isBlank()) "Android" else "Android $androidVersion"
}

object DeviceInfoReader {
    fun read(connection: TvConnection): DeviceInfo {
        val result = connection.shell(
            "getprop ro.product.model; " +
                "getprop ro.product.manufacturer; " +
                "getprop ro.build.version.release; " +
                "getprop ro.build.version.sdk; " +
                "getprop ro.serialno",
        )
        val lines = result.output.split('\n')
        fun at(index: Int): String = lines.getOrNull(index)?.trim().orEmpty()
        return DeviceInfo(
            model = at(0),
            manufacturer = at(1),
            androidVersion = at(2),
            sdk = at(3).toIntOrNull() ?: 0,
            serial = at(4),
            host = connection.host,
            port = connection.port,
        )
    }
}
