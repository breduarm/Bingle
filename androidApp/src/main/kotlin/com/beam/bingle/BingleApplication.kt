package com.beam.bingle

import android.app.Application
import com.beam.bingle.di.initKoin
import org.koin.android.ext.koin.androidContext

class BingleApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin { androidContext(this@BingleApplication) }
    }
}
