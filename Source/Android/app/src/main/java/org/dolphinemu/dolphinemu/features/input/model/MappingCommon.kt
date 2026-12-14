// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.features.input.model

object MappingCommon {
    external fun getExpressionForControl(
        control: String,
        device: String,
        defaultDevice: String
    ): String

    /**
     * Saves the mappings of all emulated controllers.
     *
     * @param skippedGcPads For each GameCube port, whether to leave its saved mapping as it is.
     */
    external fun save(skippedGcPads: BooleanArray)
}
