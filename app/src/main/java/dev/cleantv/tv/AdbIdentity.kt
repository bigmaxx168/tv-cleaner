package dev.cleantv.tv

import com.flyfishxu.kadb.cert.KadbCert
import com.flyfishxu.kadb.cert.OkioFilePrivateKeyStore
import okio.Path.Companion.toPath
import java.io.File

/**
 * Kadb keeps its host identity in memory unless a store is configured, which would
 * make the TV re-prompt for authorisation on every app start. Point it at app-private
 * storage instead.
 */
object AdbIdentity {
    @Volatile
    private var configured = false

    fun configure(filesDir: File) {
        if (configured) return
        synchronized(this) {
            if (configured) return
            val keyFile = File(File(filesDir, "adb"), "adbkey.pem")
            keyFile.parentFile?.mkdirs()
            KadbCert.configure(store = OkioFilePrivateKeyStore(keyFile.absolutePath.toPath()))
            configured = true
        }
    }
}
