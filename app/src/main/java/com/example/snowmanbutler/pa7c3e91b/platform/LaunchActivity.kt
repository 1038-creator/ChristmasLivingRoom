package com.example.snowmanbutler.pa7c3e91b.platform

import com.example.snowmanbutler.pa7c3e91b.content.ChristmasWorldHolder
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity

class LaunchActivity : SpatialLaunchActivity() {
    override fun onPause() {
        ChristmasWorldHolder.activeWorld.value?.onHostBackgrounded()
        super.onPause()
    }

    override fun onStop() {
        ChristmasWorldHolder.activeWorld.value?.onHostBackgrounded()
        super.onStop()
    }

    override fun onDestroy() {
        ChristmasWorldHolder.activeWorld.value?.onHostBackgrounded()
        super.onDestroy()
    }
}
