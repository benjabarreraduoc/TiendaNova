package com.miapp.tiendanova

import android.app.Application
import com.miapp.tiendanova.data.Prefs

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
    }
}