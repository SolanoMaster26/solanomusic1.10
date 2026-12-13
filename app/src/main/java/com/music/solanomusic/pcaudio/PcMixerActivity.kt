// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.pcaudio

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

/**
 * The see-through screen that holds the PC mixer dialog, opened by the player's mixer
 * button. It may have to ask for Android's local-network
 * permission first (Android 17+ when the app targets SDK 37+); without it the mixer
 * simply reports that the PC cannot be reached.
 */
class PcMixerActivity : ComponentActivity() {
    private var mixer: PcMixer? = null

    private val askLocalNetwork =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            open()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (needsLocalNetworkPermission()) askLocalNetwork.launch(LOCAL_NETWORK_PERMISSION) else open()
    }

    private fun needsLocalNetworkPermission(): Boolean =
        Build.VERSION.SDK_INT >= 37 &&
            applicationInfo.targetSdkVersion >= 37 &&
            checkSelfPermission(LOCAL_NETWORK_PERMISSION) != PackageManager.PERMISSION_GRANTED

    private fun open() {
        if (mixer != null || isFinishing || isDestroyed) return
        mixer = PcMixer(this) { finish() }.also { it.show() }
    }

    override fun onDestroy() {
        mixer?.release()
        mixer = null
        super.onDestroy()
    }

    private companion object {
        const val LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
    }
}
