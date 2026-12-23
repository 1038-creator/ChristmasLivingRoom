package com.example.snowmanbutler.pa7c3e91b.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.example.snowmanbutler.pa7c3e91b.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
