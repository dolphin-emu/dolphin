// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.features.input.model

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import org.dolphinemu.dolphinemu.NativeLibrary
import org.dolphinemu.dolphinemu.features.input.model.controlleremu.EmulatedController
import org.dolphinemu.dolphinemu.features.settings.model.BooleanSetting
import org.dolphinemu.dolphinemu.features.settings.model.IntSetting
import org.dolphinemu.dolphinemu.features.settings.model.NativeConfig
import org.dolphinemu.dolphinemu.utils.AfterDirectoryInitializationRunner
import org.dolphinemu.dolphinemu.utils.DirectoryInitialization
import java.io.File

/**
 * Automatically assigns the virtual gamepads of Gaming Control Center (GCC) to GameCube ports.
 *
 * GCC merges physical controllers into virtual gamepads named "Virtual-P1" to "Virtual-P8", where
 * the number is the player number. While Virtual-Pn is connected, GameCube port n uses it with a
 * default mapping. Once it has been gone for [RELEASE_DELAY_MS], the port goes back to the mapping
 * chosen by the user.
 *
 * While GCC is running, the ports whose virtual gamepad isn't connected yet are prepared: if the
 * user has no mapping for them, they get the default one, but they stay unplugged in the game.
 *
 * The user's own configuration is never modified: the mapping only exists in memory (see [save]),
 * and the port type is only overridden in the config layer which isn't saved to disk. A mapping
 * edited by the user while GCC holds the port is saved in a separate file.
 *
 * Everything in this class runs on the main thread.
 */
object GccVirtualPads {
    private const val PORT_COUNT = 4

    // GCC recreates its gamepads when its service restarts, which can take up to 20 seconds.
    private const val RELEASE_DELAY_MS = 30000L

    // Booting a game reloads the mappings from disk, without any notification.
    private const val CHECK_INTERVAL_MS = 1000L

    private const val SI_DEVICE_NONE = 0
    private const val SI_DEVICE_GC_CONTROLLER = 6

    // The native code gives ID 1 to the gamepads of GCC, and ID 2 to the copies of them which the
    // firmware of certain handhelds exposes. Sometimes only the copy is visible.
    private val VIRTUAL_PAD_REGEX = Regex("Android/(\\d+)/Virtual-P([1-$PORT_COUNT])")
    private const val ORIGINAL_ID = 1
    private const val COPY_ID = 2

    private const val ALWAYS_CONNECTED_KEY = "Options/Always Connected"

    private class Port(val index: Int) {
        var held = false

        // Whether the port is only held in advance, while its virtual gamepad isn't connected.
        var prepared = false

        // The load count for which it's known that the port can't be prepared.
        var unpreparableLoadCount: Int? = null

        var lostSince: Long? = null

        // The automatic mapping which was last applied, in the form in which Dolphin saves it.
        var automaticMapping: String? = null
        var portTypeOverridden = false

        // Reloading the mappings from disk replaces the one of the virtual gamepad. The default
        // device isn't enough to notice it, since loading an empty mapping doesn't change it.
        var loadCount = 0
        val hasVirtualPadMapping: Boolean
            get() = held && loadCount == EmulatedController.getGcPadLoadCount() &&
                controller.getDefaultDevice().matches(VIRTUAL_PAD_REGEX)

        val controller: EmulatedController
            get() = EmulatedController.getGcPad(index)
        val portType: IntSetting
            get() = IntSetting.getSettingForSIDevice(index)

        // The mapping which the user made for the virtual gamepad, if any.
        val customMapping: File
            get() = File(
                DirectoryInitialization.getUserDirectory(),
                "Config/GCC/Virtual-P${index + 1}.ini"
            )
    }

    private val handler = Handler(Looper.getMainLooper())
    private val ports = List(PORT_COUNT) { Port(it) }
    private var emulationVisible = false

    private val syncRunnable = Runnable { sync() }
    private val checkRunnable = object : Runnable {
        override fun run() {
            sync()
            if (emulationVisible) {
                handler.postDelayed(this, CHECK_INTERVAL_MS)
            }
        }
    }

    /** Must be called once, when the app starts. */
    fun start() {
        AfterDirectoryInitializationRunner().runWithoutLifecycle {
            ControllerInterface.devicesChanged.observeForever { sync(devicesChanged = true) }
        }
    }

    fun setEmulationVisible(visible: Boolean) {
        emulationVisible = visible
        handler.removeCallbacks(checkRunnable)
        if (visible) {
            handler.post(checkRunnable)
        }
    }

    /** Makes every port match the gamepads which are currently connected. */
    fun sync(devicesChanged: Boolean = false) {
        if (!DirectoryInitialization.areDolphinDirectoriesReady()) {
            return
        }

        if (!BooleanSetting.MAIN_GCC_VIRTUAL_PADS.boolean) {
            ports.filter { it.held }.forEach { release(it) }
            return
        }

        val devices = findVirtualPads()
        // All virtual gamepads normally have the same controls.
        val model = devices.values.firstOrNull()
        for (port in ports) {
            val device = devices[port.index]
            if (device != null) {
                port.lostSince = null
                hold(port, device, devicesChanged)
                continue
            }

            if (port.held && (!port.prepared || model == null)) {
                releaseAfterDelay(port)
            }
            if (model != null && (!port.held || port.prepared)) {
                port.lostSince = null
                prepare(port, model, devicesChanged)
            }
        }
        if (model != null) {
            assignFastForward()
        }
    }

    /**
     * Saves all mappings, except that for the ports held by GCC, the mapping of the user is left
     * as it is on disk.
     */
    fun save() {
        for (port in ports) {
            if (port.hasVirtualPadMapping) {
                saveCustomMapping(port)
            } else if (port.prepared && port.loadCount == EmulatedController.getGcPadLoadCount()) {
                // The user has chosen another device.
                forget(port)
            }
        }
        MappingCommon.save(BooleanArray(PORT_COUNT) { ports[it].held })
    }

    /**
     * Loads the default mapping of the virtual gamepad if GCC holds the port of this controller.
     *
     * @return false if GCC doesn't hold the port, in which case nothing was done.
     */
    fun loadDefaultSettings(controller: EmulatedController): Boolean {
        val port = ports.find { it.held && it.controller.isSameAs(controller) } ?: return false
        val devices = findVirtualPads()
        val device = devices[port.index] ?: getOriginalDevice(port.index)
        applyAutomaticMapping(port, device, devices[port.index] ?: devices.values.firstOrNull())
        return true
    }

    private fun findVirtualPads(): Map<Int, String> {
        return ControllerInterface.getAllDeviceStrings()
            .mapNotNull { VIRTUAL_PAD_REGEX.matchEntire(it) }
            .sortedByDescending { it.groupValues[1].toInt() == ORIGINAL_ID }
            .distinctBy { it.groupValues[2] }
            .associate { it.groupValues[2].toInt() - 1 to it.value }
    }

    private fun getOriginalDevice(index: Int) = getDevice(ORIGINAL_ID, index)

    private fun getDevice(id: Int, index: Int) = "Android/$id/Virtual-P${index + 1}"

    private fun hold(port: Port, device: String, devicesChanged: Boolean) {
        if (port.prepared || !port.hasVirtualPadMapping ||
            port.controller.getDefaultDevice() != device
        ) {
            // A profile chosen for the current game takes precedence over GCC.
            if (EmulatedController.hasGameProfile(port.index)) {
                forget(port)
                return
            }

            if (port.prepared && port.hasVirtualPadMapping) {
                saveCustomMapping(port)
            }
            port.prepared = false
            applyMapping(port, device, device)
        } else if (devicesChanged && readMapping(port) == port.automaticMapping) {
            // The gamepad can be replaced by one of another kind, with other controls.
            applyAutomaticMapping(port, device, device)
        }

        // If the user has chosen something else than "None", it's on purpose.
        if (port.portType.int == SI_DEVICE_NONE && !isPortTypeSetByGame(port)) {
            port.portType.setInt(NativeConfig.LAYER_CURRENT, SI_DEVICE_GC_CONTROLLER)
            port.portTypeOverridden = true
        }
    }

    private fun prepare(port: Port, model: String, devicesChanged: Boolean) {
        val loadCount = EmulatedController.getGcPadLoadCount()
        if (port.prepared) {
            if (port.hasVirtualPadMapping) {
                return
            }
            val reloaded = port.loadCount != loadCount
            forget(port)
            if (!reloaded) {
                // The user has chosen another device.
                port.unpreparableLoadCount = loadCount
                return
            }
        }

        if (port.unpreparableLoadCount == loadCount && !devicesChanged) {
            return
        }
        if (!isEmpty(readMapping(port)) || EmulatedController.hasGameProfile(port.index)) {
            port.unpreparableLoadCount = loadCount
            return
        }

        port.unpreparableLoadCount = null
        port.prepared = true
        applyMapping(port, getOriginalDevice(port.index), model)
    }

    private fun isEmpty(mapping: String): Boolean {
        return mapping.lines().all {
            it.isBlank() || it.startsWith("[") || it.startsWith("Device =")
        }
    }

    /**
     * Makes Select toggle fast forward, since GameCube controllers don't have this button. This is
     * only done once, so that the user can change or remove the hotkey.
     */
    private fun assignFastForward() {
        val assigned = BooleanSetting.MAIN_GCC_FAST_FORWARD_ASSIGNED
        if (!assigned.boolean) {
            val expression = ports.flatMap { port ->
                listOf(ORIGINAL_ID, COPY_ID).map { id -> "`${getDevice(id, port.index)}:Select`" }
            }.joinToString(" | ")
            Hotkeys.setDefaultFastForwardControl(expression)
            assigned.setBoolean(NativeConfig.LAYER_BASE, true)
            NativeConfig.save(NativeConfig.LAYER_BASE)
        }
    }

    private fun isPortTypeSetByGame(port: Port): Boolean {
        return port.portType.isOverridden && !port.portTypeOverridden
    }

    private fun releaseAfterDelay(port: Port) {
        val now = SystemClock.elapsedRealtime()
        val lostSince = port.lostSince ?: now.also { port.lostSince = it }
        val remaining = RELEASE_DELAY_MS - (now - lostSince)
        if (remaining <= 0) {
            release(port)
        } else {
            handler.removeCallbacks(syncRunnable)
            handler.postDelayed(syncRunnable, remaining)
        }
    }

    private fun release(port: Port) {
        // If the mappings have been reloaded from disk in the meantime, there is nothing to undo.
        if (port.hasVirtualPadMapping) {
            port.controller.loadSavedSettings()
        }
        forget(port)
    }

    private fun forget(port: Port) {
        port.held = false
        port.prepared = false
        port.lostSince = null
        port.automaticMapping = null
        if (port.portTypeOverridden) {
            port.portType.delete(NativeConfig.LAYER_CURRENT)
            port.portTypeOverridden = false
        }
    }

    private fun readMapping(port: Port): String {
        val file = File(NativeLibrary.GetCacheDirectory(), "gcc_mapping.ini")
        // Dolphin adds to the file if it exists
        file.delete()
        port.controller.saveProfile(file.path)
        return if (file.exists()) file.readText() else ""
    }

    private fun loadMapping(port: Port, mapping: String) {
        val file = File(NativeLibrary.GetCacheDirectory(), "gcc_mapping.ini")
        // Keeps the controller plugged in while GCC is restarting, but a controller which is only
        // prepared has to stay unplugged.
        val lines = mapping.trimEnd().lines().filterNot { it.startsWith(ALWAYS_CONNECTED_KEY) }
        val option = if (port.prepared) emptyList() else listOf("$ALWAYS_CONNECTED_KEY = True")
        file.writeText((lines + option).joinToString("\n", postfix = "\n"))
        port.controller.loadProfile(file.path)
    }

    /** Uses the mapping which the user made for the virtual gamepad, or else the default one. */
    private fun applyMapping(port: Port, device: String, model: String) {
        port.held = true
        port.loadCount = EmulatedController.getGcPadLoadCount()
        applyAutomaticMapping(port, device, model)
        if (port.customMapping.exists()) {
            loadMapping(port, port.customMapping.readText())
            port.controller.setDefaultDevice(device)
            port.controller.updateReferences()
        }
    }

    /** @param model The connected gamepad whose controls are used, which can be another one. */
    private fun applyAutomaticMapping(port: Port, device: String, model: String?) {
        loadMapping(port, createMapping(device, model))
        port.automaticMapping = readMapping(port)
    }

    private fun saveCustomMapping(port: Port) {
        val mapping = readMapping(port)
        if (mapping != port.automaticMapping) {
            port.customMapping.parentFile?.mkdirs()
            port.customMapping.writeText(mapping)
        } else {
            port.customMapping.delete()
        }
    }

    private fun createMapping(device: String, model: String?): String {
        val coreDevice = model?.let { ControllerInterface.getDevice(it) }
        val inputs = coreDevice?.getInputs()?.map { it.getName() }?.toSet() ?: emptySet()
        val outputs = coreDevice?.getOutputs()?.map { it.getName() }?.toSet() ?: emptySet()

        // Any of the given controls which exist. All of them have the same effect.
        fun anyOf(available: Set<String>, vararg names: String) =
            names.filter { it in available }.joinToString(" | ") { "`$it`" }

        fun input(vararg names: String) = anyOf(inputs, *names)

        // The right stick normally is Z/RZ, but without dedicated trigger axes, Z/RZ are triggers.
        val hasTriggerAxes = "Axis 17+" in inputs || "Axis 23+" in inputs
        val stickIsZ = hasTriggerAxes && "Axis 11-" in inputs && "Axis 14-" in inputs
        val cStickX = if (stickIsZ) 11 else 12
        val cStickY = if (stickIsZ) 14 else 13

        val triggerL = arrayOf("Axis 17+", "Axis 23+", "Button L2")
        val triggerR = arrayOf("Axis 18+", "Axis 22+", "Button R2")

        return listOf(
            "Device" to device,
            "Buttons/A" to input("Button A"),
            "Buttons/B" to input("Button B"),
            "Buttons/X" to input("Button X"),
            "Buttons/Y" to input("Button Y"),
            "Buttons/Z" to input("Button R1"),
            "Buttons/Start" to input("Start"),
            "Main Stick/Up" to input("Axis 1-"),
            "Main Stick/Down" to input("Axis 1+"),
            "Main Stick/Left" to input("Axis 0-"),
            "Main Stick/Right" to input("Axis 0+"),
            "Main Stick/Modifier" to input("Button L3"),
            "Main Stick/Calibration" to "100.00",
            "C-Stick/Up" to input("Axis $cStickY-"),
            "C-Stick/Down" to input("Axis $cStickY+"),
            "C-Stick/Left" to input("Axis $cStickX-"),
            "C-Stick/Right" to input("Axis $cStickX+"),
            "C-Stick/Modifier" to input("Button R3"),
            "C-Stick/Calibration" to "100.00",
            "Triggers/L" to input(*triggerL),
            "Triggers/R" to input(*triggerR),
            "Triggers/L-Analog" to input(*triggerL),
            "Triggers/R-Analog" to input(*triggerR),
            "D-Pad/Up" to input("Axis 16-", "Up"),
            "D-Pad/Down" to input("Axis 16+", "Down"),
            "D-Pad/Left" to input("Axis 15-", "Left"),
            "D-Pad/Right" to input("Axis 15+", "Right"),
            "Rumble/Motor" to anyOf(outputs, "Motor 0", "Motor 1")
        ).joinToString("\n", "[Profile]\n", "\n") { (key, value) -> "$key = $value" }
    }
}
