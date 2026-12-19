// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.fragments

import android.content.Context
import android.graphics.Color
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.Surface
import android.view.SurfaceHolder
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.dolphinemu.dolphinemu.NativeLibrary
import org.dolphinemu.dolphinemu.activities.EmulationActivity
import org.dolphinemu.dolphinemu.databinding.FragmentEmulationBinding
import org.dolphinemu.dolphinemu.features.netplay.NetplayManager
import org.dolphinemu.dolphinemu.features.settings.model.BooleanSetting
import org.dolphinemu.dolphinemu.features.settings.model.Settings
import org.dolphinemu.dolphinemu.overlay.InputOverlay
import org.dolphinemu.dolphinemu.utils.AfterDirectoryInitializationRunner
import org.dolphinemu.dolphinemu.utils.Log
import java.io.File

class EmulationFragment : Fragment(), SurfaceHolder.Callback {
    private var inputOverlay: InputOverlay? = null

    private var gamePaths: Array<String>? = null
    private var riivolution = false
    private var runWhenSurfaceIsValid = false
    private var loadPreviousTemporaryState = false
    private var launchSystemMenu = false

    private var emulationActivity: EmulationActivity? = null

    // The game can render either to this fragment's own SurfaceView or, when enabled and an
    // external display is connected, to a SurfaceView in a Presentation on that display.
    private var deviceSurfaceHolder: SurfaceHolder? = null
    private var externalSurfaceHolder: SurfaceHolder? = null
    private var activeSurface: Surface? = null
    private var externalDisplayPresentation: ExternalDisplayPresentation? = null
    private var isStarted = false
    private val mainHandler = Handler(Looper.getMainLooper())

    private var _binding: FragmentEmulationBinding? = null
    private val binding get() = _binding!!

    override fun onAttach(context: Context) {
        super.onAttach(context)
        if (context is EmulationActivity) {
            emulationActivity = context
            NativeLibrary.setEmulationActivity(context)
        } else {
            throw IllegalStateException("EmulationFragment must have EmulationActivity parent")
        }
    }

    /**
     * Initialize anything that doesn't depend on the layout / views in here.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requireArguments().apply {
            gamePaths = getStringArray(KEY_GAMEPATHS)
            riivolution = getBoolean(KEY_RIIVOLUTION)
            launchSystemMenu = getBoolean(KEY_SYSTEM_MENU)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEmulationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // The new Surface created here will get passed to the native code via onSurfaceChanged.
        val surfaceView = binding.surfaceEmulation
        surfaceView.holder.addCallback(this)

        inputOverlay = binding.surfaceInputOverlay

        val doneButton = binding.doneControlConfig
        doneButton?.setOnClickListener { stopConfiguringControls() }

        if (inputOverlay != null) {
            view.post {
                val overlayX = inputOverlay!!.left
                val overlayY = inputOverlay!!.top
                inputOverlay?.setSurfacePosition(
                    Rect(
                        surfaceView.left - overlayX,
                        surfaceView.top - overlayY,
                        surfaceView.right - overlayX,
                        surfaceView.bottom - overlayY
                    )
                )
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onStart() {
        super.onStart()
        isStarted = true
        displayManager.registerDisplayListener(displayListener, mainHandler)
    }

    override fun onResume() {
        super.onResume()
        if (NativeLibrary.IsGameMetadataValid()) {
            inputOverlay?.refreshControls()
        }

        AfterDirectoryInitializationRunner().runWithLifecycle(this) {
            updateExternalDisplay()
            run(emulationActivity!!.isActivityRecreated)
        }
    }

    override fun onStop() {
        isStarted = false
        displayManager.unregisterDisplayListener(displayListener)
        dismissExternalDisplay()
        super.onStop()
    }

    override fun onPause() {
        if (NativeLibrary.IsRunningAndUnpaused() && !NativeLibrary.IsShowingAlertMessage()) {
            Log.debug("[EmulationFragment] Pausing emulation.")
            NativeLibrary.PauseEmulation(true)
        }
        super.onPause()
    }

    override fun onDestroy() {
        inputOverlay?.onDestroy()
        super.onDestroy()
    }

    override fun onDetach() {
        NativeLibrary.clearEmulationActivity()
        super.onDetach()
    }

    fun toggleInputOverlayVisibility(settings: Settings?) {
        BooleanSetting.MAIN_SHOW_INPUT_OVERLAY.setBoolean(
            settings!!, !BooleanSetting.MAIN_SHOW_INPUT_OVERLAY.boolean
        )

        inputOverlay?.refreshControls()
    }

    fun initInputPointer() = inputOverlay?.initTouchPointer()

    fun refreshInputOverlay() = inputOverlay?.refreshControls()

    fun refreshOverlayPointer() = inputOverlay?.refreshOverlayPointer()

    fun resetInputOverlay() = inputOverlay?.resetButtonPlacement()

    override fun surfaceCreated(holder: SurfaceHolder) {
        // We purposely don't do anything here.
        // All work is done in surfaceChanged, which we are guaranteed to get even for surface creation.
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        Log.debug("[EmulationFragment] Surface changed. Resolution: $width x $height")
        deviceSurfaceHolder = holder
        // While the game is on an external display, this screen's surface is left unused.
        if (externalSurfaceHolder == null) {
            useSurface(holder.surface)
        }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        Log.debug("[EmulationFragment] Surface destroyed.")
        deviceSurfaceHolder = null
        if (activeSurface === holder.surface) {
            releaseActiveSurface()
        }
    }

    private val externalSurfaceCallback = object : SurfaceHolder.Callback {
        override fun surfaceCreated(holder: SurfaceHolder) {
        }

        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            Log.debug(
                "[EmulationFragment] External display surface changed. Resolution: $width x $height"
            )
            externalSurfaceHolder = holder
            useSurface(holder.surface)
        }

        override fun surfaceDestroyed(holder: SurfaceHolder) {
            Log.debug("[EmulationFragment] External display surface destroyed.")
            externalSurfaceHolder = null
            if (activeSurface === holder.surface) {
                // Emulation stays paused until the external display is back, or until
                // updateExternalDisplay moves the game back to this screen because the display
                // was disconnected.
                releaseActiveSurface()
            }
        }
    }

    private fun useSurface(surface: Surface) {
        activeSurface = surface
        NativeLibrary.SurfaceChanged(surface)
        if (runWhenSurfaceIsValid) {
            runWithValidSurface()
        }
    }

    private fun releaseActiveSurface() {
        // Pauses emulation until a new surface is passed to useSurface.
        NativeLibrary.SurfaceDestroyed()
        activeSurface = null
        runWhenSurfaceIsValid = true
    }

    private val displayManager: DisplayManager
        get() = requireContext().getSystemService(DisplayManager::class.java)

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = updateExternalDisplay()
        override fun onDisplayRemoved(displayId: Int) = updateExternalDisplay()
        override fun onDisplayChanged(displayId: Int) = updateExternalDisplay()
    }

    /**
     * Shows the game on the first presentation display if the user enabled that, and moves it back
     * to this screen otherwise. Presentations dismiss themselves when their display changes (for
     * instance when display glasses switch between 2D and 3D), so this is also called again then.
     */
    private fun updateExternalDisplay() {
        if (!isStarted) {
            return
        }

        val display = if (BooleanSetting.MAIN_USE_EXTERNAL_DISPLAY.boolean) {
            displayManager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).firstOrNull()
        } else {
            null
        }

        val current = externalDisplayPresentation
        if (current != null && current.isShowing &&
            current.display.displayId == display?.displayId
        ) {
            return
        }
        dismissExternalDisplay()
        if (display == null) {
            setDeviceSurfaceVisible(true)
            return
        }

        // Keep this screen black while an external display is in use, rather than showing a
        // stale frame or briefly showing the game here whenever the presentation is recreated.
        setDeviceSurfaceVisible(false)

        val presentation =
            ExternalDisplayPresentation(requireActivity(), display, externalSurfaceCallback)
        presentation.setOnDismissListener {
            if (externalDisplayPresentation === presentation) {
                externalDisplayPresentation = null
                mainHandler.post { updateExternalDisplay() }
            }
        }
        try {
            presentation.show()
            externalDisplayPresentation = presentation
            Log.info("[EmulationFragment] Showing game on external display ${display.displayId}")
        } catch (e: WindowManager.InvalidDisplayException) {
            Log.warning("[EmulationFragment] Can't show game on external display: ${e.message}")
            setDeviceSurfaceVisible(true)
        }
    }

    private fun setDeviceSurfaceVisible(visible: Boolean) {
        val binding = _binding ?: return
        // Hiding the SurfaceView destroys its surface, which surfaceDestroyed handles.
        binding.surfaceEmulation.visibility = if (visible) View.VISIBLE else View.INVISIBLE
        binding.root.setBackgroundColor(if (visible) Color.TRANSPARENT else Color.BLACK)
    }

    private fun dismissExternalDisplay() {
        val presentation = externalDisplayPresentation
        externalDisplayPresentation = null
        if (presentation != null && presentation.isShowing) {
            presentation.dismiss()
        }
    }

    fun resetEmulation() {
        Log.debug("[EmulationFragment] Resetting emulation.")
        NativeLibrary.ResetEmulation()
    }

    fun stopEmulation() {
        Log.debug("[EmulationFragment] Stopping emulation.")
        NativeLibrary.StopEmulation()
    }

    fun startConfiguringControls() {
        binding.doneControlConfig?.visibility = View.VISIBLE
        inputOverlay?.editMode = true
    }

    fun stopConfiguringControls() {
        binding.doneControlConfig?.visibility = View.GONE
        inputOverlay?.editMode = false
    }

    val isConfiguringControls: Boolean
        get() = inputOverlay != null && inputOverlay!!.isInEditMode

    private fun run(isActivityRecreated: Boolean) {
        if (isActivityRecreated) {
            if (NativeLibrary.IsUninitialized()) {
                loadPreviousTemporaryState = true
            } else {
                loadPreviousTemporaryState = false
                deleteFile(temporaryStateFilePath)
            }
        } else {
            Log.debug("[EmulationFragment] activity resumed or fresh start")
            loadPreviousTemporaryState = false
            // activity resumed without being killed or this is the first run
            deleteFile(temporaryStateFilePath)
        }

        // If the surface is set, run now. Otherwise, wait for it to get set.
        if (NativeLibrary.HasSurface()) {
            runWithValidSurface()
        } else {
            runWhenSurfaceIsValid = true
        }
    }

    private fun runWithValidSurface() {
        runWhenSurfaceIsValid = false
        if (NativeLibrary.IsUninitialized()) {
            NativeLibrary.SetIsBooting()
            val emulationThread = Thread({
                // Don't load temporary saves when launching Netplay, this path can trigger
                // when a game starts due to orientation changes caused by a mismatch in menu
                // vs emulation activity orientations.
                val netplaySession = NetplayManager.activeSession
                if (loadPreviousTemporaryState && netplaySession?.isLaunching != true) {
                    Log.debug("[EmulationFragment] Starting emulation thread from previous state.")
                    val paths = requireNotNull(gamePaths) {
                        "Cannot start emulation without any game paths"
                    }
                    NativeLibrary.Run(paths, riivolution, temporaryStateFilePath, true)
                }
                if (launchSystemMenu) {
                    Log.debug("[EmulationFragment] Starting emulation thread for the Wii Menu.")
                    NativeLibrary.RunSystemMenu()
                } else if (netplaySession?.isLaunching == true) {
                    Log.debug("[EmulationFragment] Starting emulation thread for Netplay.")
                    val paths = requireNotNull(gamePaths) {
                        "Cannot start emulation without any game paths"
                    }
                    lifecycleScope.launch {
                        netplaySession.stopGame.first()
                        stopEmulation()
                    }
                    netplaySession
                        .desyncMessages
                        .onEach { Toast.makeText(requireContext(), it.message(requireContext()), Toast.LENGTH_SHORT).show() }
                        .launchIn(lifecycleScope)
                    NativeLibrary.RunNetPlay(
                        paths,
                        riivolution,
                        netplaySession.consumeBootSessionData()
                    )
                } else {
                    Log.debug("[EmulationFragment] Starting emulation thread.")
                    val paths = requireNotNull(gamePaths) {
                        "Cannot start emulation without any game paths"
                    }
                    NativeLibrary.Run(paths, riivolution)
                }
                EmulationActivity.stopIgnoringLaunchRequests()
            }, "NativeEmulation")
            emulationThread.start()
        } else {
            if (!EmulationActivity.hasUserPausedEmulation && !NativeLibrary.IsShowingAlertMessage()) {
                Log.debug("[EmulationFragment] Resuming emulation.")
                NativeLibrary.UnPauseEmulation()
            }
        }
    }

    fun saveTemporaryState() = NativeLibrary.SaveStateAs(temporaryStateFilePath)

    private val temporaryStateFilePath: String
        get() = "${requireContext().filesDir}${File.separator}temp.sav"

    companion object {
        private const val KEY_GAMEPATHS = "gamepaths"
        private const val KEY_RIIVOLUTION = "riivolution"
        private const val KEY_SYSTEM_MENU = "systemMenu"

        fun newInstance(
            gamePaths: Array<String>?, riivolution: Boolean, systemMenu: Boolean
        ): EmulationFragment {
            val args = Bundle()
            args.apply {
                putStringArray(KEY_GAMEPATHS, gamePaths)
                putBoolean(KEY_RIIVOLUTION, riivolution)
                putBoolean(KEY_SYSTEM_MENU, systemMenu)
            }
            val fragment = EmulationFragment()
            fragment.arguments = args
            return fragment
        }

        private fun deleteFile(path: String) {
            try {
                val file = File(path)
                if (!file.delete()) {
                    Log.error("[EmulationFragment] Failed to delete ${file.absolutePath}")
                }
            } catch (ignored: Exception) {
            }
        }
    }
}
