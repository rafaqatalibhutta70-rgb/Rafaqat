package com.rafaqat.tok

import android.app.Application
import com.rafaqat.tok.safety.AppSafety

class VibzaApplication : Application() {
    override fun onCreate() {
        AppSafety.onAppCreate(this)
        super.onCreate()
    }
}
