// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.fragments

import android.app.Presentation
import android.content.Context
import android.os.Bundle
import android.view.Display
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/**
 * A fullscreen window on an external display (monitor, TV, display glasses) that holds the
 * surface the game is rendered to, while the touch controls stay on the device's own screen.
 */
class ExternalDisplayPresentation(
    outerContext: Context,
    display: Display,
    private val surfaceCallback: SurfaceHolder.Callback
) : Presentation(outerContext, display) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val surfaceView = SurfaceView(context)
        surfaceView.holder.addCallback(surfaceCallback)
        setContentView(surfaceView)

        window?.let {
            it.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            WindowCompat.setDecorFitsSystemWindows(it, false)
            WindowCompat.getInsetsController(it, it.decorView)
                .hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
