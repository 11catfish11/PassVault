package com.passvault.app

import android.app.Application
import com.passvault.app.data.CrashLog

class PassVaultApp : Application() {

    override fun onCreate() {
        super.onCreate()
        CrashLog(this).install()
    }
}
