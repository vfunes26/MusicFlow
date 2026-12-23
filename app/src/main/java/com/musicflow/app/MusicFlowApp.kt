package com.musicflow.app

import android.app.Application
import com.musicflow.app.data.Store
import java.io.File

class MusicFlowApp : Application() {
    lateinit var store: Store
        private set

    override fun onCreate() {
        super.onCreate()
        store = Store(File(filesDir, "state.json"))
    }
}
