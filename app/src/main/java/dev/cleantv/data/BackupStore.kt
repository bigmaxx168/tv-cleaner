package dev.cleantv.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class SnapshotPackage(val pkg: String, val enabled: Boolean)

data class Snapshot(
    val id: String,
    val createdAt: Long,
    val deviceLabel: String,
    val host: String,
    val packages: List<SnapshotPackage>,
    val launcher: String?,
    val dnsMode: String?,
    val dnsSpecifier: String?,
) {
    val disabledCount: Int get() = packages.count { !it.enabled }

    fun toJson(): JSONObject = JSONObject().apply {
        put("version", 1)
        put("id", id)
        put("createdAt", createdAt)
        put("device", deviceLabel)
        put("host", host)
        put("launcher", launcher ?: JSONObject.NULL)
        put("dnsMode", dnsMode ?: JSONObject.NULL)
        put("dnsSpecifier", dnsSpecifier ?: JSONObject.NULL)
        put(
            "packages",
            JSONArray().apply {
                packages.forEach { entry ->
                    put(JSONObject().put("pkg", entry.pkg).put("enabled", entry.enabled))
                }
            },
        )
    }

    companion object {
        fun fromJson(json: JSONObject): Snapshot {
            val entries = json.optJSONArray("packages") ?: JSONArray()
            val packages = buildList {
                for (index in 0 until entries.length()) {
                    val item = entries.optJSONObject(index) ?: continue
                    val pkg = item.optString("pkg")
                    if (pkg.isNotBlank()) add(SnapshotPackage(pkg, item.optBoolean("enabled", true)))
                }
            }
            return Snapshot(
                id = json.optString("id"),
                createdAt = json.optLong("createdAt"),
                deviceLabel = json.optString("device"),
                host = json.optString("host"),
                packages = packages,
                launcher = json.optString("launcher").takeIf { it.isNotBlank() && it != "null" },
                dnsMode = json.optString("dnsMode").takeIf { it.isNotBlank() && it != "null" },
                dnsSpecifier = json.optString("dnsSpecifier").takeIf { it.isNotBlank() && it != "null" },
            )
        }
    }
}

data class BackupSummary(
    val id: String,
    val createdAt: Long,
    val deviceLabel: String,
    val host: String,
    val disabledCount: Int,
    val total: Int,
)

/** Snapshots of package state, kept on the phone so nothing depends on the TV staying reachable. */
class BackupStore(private val directory: File) {

    init {
        directory.mkdirs()
    }

    fun save(snapshot: Snapshot): Snapshot {
        File(directory, "backup-${snapshot.id}.json").writeText(snapshot.toJson().toString(2))
        return snapshot
    }

    fun list(): List<BackupSummary> = directory.listFiles()
        .orEmpty()
        .filter { it.isFile && it.name.startsWith("backup-") && it.name.endsWith(".json") }
        .mapNotNull { file ->
            val id = file.name.removePrefix("backup-").removeSuffix(".json")
            runCatching { read(id) }.getOrNull()
        }
        .sortedByDescending { it.createdAt }
        .map {
            BackupSummary(
                id = it.id,
                createdAt = it.createdAt,
                deviceLabel = it.deviceLabel,
                host = it.host,
                disabledCount = it.disabledCount,
                total = it.packages.size,
            )
        }

    fun read(id: String): Snapshot? {
        val file = File(directory, "backup-$id.json")
        if (!file.exists()) return null
        return runCatching { Snapshot.fromJson(JSONObject(file.readText())) }.getOrNull()
    }

    fun latestFor(host: String): Snapshot? = list()
        .firstOrNull { it.host == host }
        ?.let { read(it.id) }

    fun delete(id: String) {
        File(directory, "backup-$id.json").delete()
    }
}
