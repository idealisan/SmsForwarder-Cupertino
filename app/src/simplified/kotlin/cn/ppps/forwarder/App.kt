package cn.ppps.forwarder

import android.app.Application
import cn.ppps.forwarder.data.AppDatabase

class App : Application() {
    val database: AppDatabase by lazy { AppDatabase.get(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: App
            private set
    }
}