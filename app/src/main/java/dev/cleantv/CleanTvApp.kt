package dev.cleantv

import android.app.Application
import dev.cleantv.tv.AdbIdentity

class CleanTvApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // The ADB private key must survive restarts, otherwise the TV asks for
        // approval again every time the phone app is reopened.
        AdbIdentity.configure(filesDir)
    }
}
