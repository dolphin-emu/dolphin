// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.features.settings.ui.viewholder

import android.app.Activity
import android.view.View
import android.widget.CompoundButton
import org.dolphinemu.dolphinemu.databinding.ListItemSettingSwitchBinding
import org.dolphinemu.dolphinemu.features.settings.model.BooleanSetting
import org.dolphinemu.dolphinemu.features.settings.model.StringSetting
import org.dolphinemu.dolphinemu.features.settings.model.view.SettingsItem
import org.dolphinemu.dolphinemu.features.settings.model.view.SwitchSetting
import org.dolphinemu.dolphinemu.features.settings.ui.SettingsAdapter
import org.dolphinemu.dolphinemu.utils.DirectoryInitialization
import org.dolphinemu.dolphinemu.utils.PermissionsHandler
import java.io.File
import java.util.*

class SwitchSettingViewHolder(
    private val binding: ListItemSettingSwitchBinding,
    adapter: SettingsAdapter
) : SettingViewHolder(binding.root, adapter) {
    private lateinit var setting: SwitchSetting

    override val item: SettingsItem
        get() = setting

    private var iplExists = false

    override fun bind(item: SettingsItem) {
        setting = item as SwitchSetting

        binding.textSettingName.text = item.name
        binding.textSettingDescription.text = item.description

        // Make sure we don't trigger any listener set earlier
        binding.settingSwitch.setOnCheckedChangeListener(null)

        binding.settingSwitch.isChecked = setting.isChecked
        binding.settingSwitch.isEnabled = setting.isEditable

        // Check for IPL to make sure user can skip.
        if (setting.setting === BooleanSetting.MAIN_SKIP_IPL) {
            iplExists = false
            // Respect the custom GameCube directory (Settings > Paths > GC Path).
            // An empty setting means the default User/GC, matching native ApplyGCPath().
            val customGcPath = StringSetting.MAIN_GC_PATH.string
            val gcDir = if (customGcPath.isNotEmpty()) {
                File(customGcPath)
            } else {
                File(DirectoryInitialization.getUserDirectory(), "GC")
            }
            val iplDirs = ArrayList(listOf("USA", "JAP", "EUR"))
            for (dir in iplDirs) {
                val iplFile = File(gcDir, dir + File.separator + "IPL.bin")
                if (iplFile.exists()) {
                    iplExists = true
                    break
                }
            }
            binding.settingSwitch.isEnabled = iplExists || !setting.isChecked
        }

        binding.settingSwitch.setOnCheckedChangeListener { _: CompoundButton?, isChecked: Boolean ->
            // If a user has skip IPL disabled previously and deleted their IPL file, we need to allow
            // them to skip it or else their game will appear broken. However, once this is enabled, we
            // need to disable the option again to prevent the same issue from occurring.
            if (setting.setting === BooleanSetting.MAIN_SKIP_IPL && !iplExists && isChecked) {
                binding.settingSwitch.isEnabled = false
            }

            if (setting.setting === BooleanSetting.MAIN_EMULATE_WII_SPEAK && isChecked) {
                if (!PermissionsHandler.hasRecordAudioPermission(itemView.context)) {
                    val currentActivity = adapter.fragmentActivity as Activity
                    PermissionsHandler.requestRecordAudioPermission(currentActivity)
                }
            }

            adapter.onBooleanClick(setting, binding.settingSwitch.isChecked)

            setStyle(binding.textSettingName, setting)
        }
        setStyle(binding.textSettingName, setting)
    }

    override fun onClick(clicked: View) {
        if (!setting.isEditable) {
            showNotRuntimeEditableError()
            return
        }

        if (setting.setting === BooleanSetting.MAIN_SKIP_IPL && !iplExists) {
            if (setting.isChecked) {
                showIplNotAvailableError()
                return
            }
        }

        binding.settingSwitch.toggle()
    }
}
