package com.calvin.app

import android.app.Application
import java.io.File

class CalvinApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { File(filesDir, "crash.txt").writeText(e.stackTraceToString()) } catch (_: Exception) {}
            old?.uncaughtException(t, e)
        }
    }
}
