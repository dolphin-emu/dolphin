
// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.activities

import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.nononsenseapps.filepicker.AbstractFilePickerFragment
import com.nononsenseapps.filepicker.FilePickerActivity
import org.dolphinemu.dolphinemu.fragments.CustomFilePickerFragment
import java.io.File

class CustomFilePickerActivity : FilePickerActivity() {
    private var extensions: HashSet<String>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Android 15+ enforces edge-to-edge for apps targeting API 35+.
        // Keep the file picker content inside the system bars and display cutouts.
        if (Build.VERSION.SDK_INT >= 35) {
            val contentView = findViewById<View>(android.R.id.content)

            // Preserve the original padding to avoid accumulating insets.
            val initialPaddingLeft = contentView.paddingLeft
            val initialPaddingTop = contentView.paddingTop
            val initialPaddingRight = contentView.paddingRight
            val initialPaddingBottom = contentView.paddingBottom

            ViewCompat.setOnApplyWindowInsetsListener(contentView) { view, insets ->
                val systemBarInsets = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.displayCutout()
                )

                view.setPadding(
                    initialPaddingLeft + systemBarInsets.left,
                    initialPaddingTop + systemBarInsets.top,
                    initialPaddingRight + systemBarInsets.right,
                    initialPaddingBottom + systemBarInsets.bottom
                )

                // Allow child views to receive the insets as well.
                insets
            }

            ViewCompat.requestApplyInsets(contentView)
        }

        if (intent != null) {
            extensions = intent.getSerializableExtra(EXTRA_EXTENSIONS) as HashSet<String>?
        }
    }

    override fun getFragment(
        startPath: String?,
        mode: Int,
        allowMultiple: Boolean,
        allowCreateDir: Boolean,
        allowExistingFile: Boolean,
        singleClick: Boolean
    ): AbstractFilePickerFragment<File> {
        val fragment = CustomFilePickerFragment()

        // startPath is allowed to be null. In that case, default folder should be SD-card and not "/"
        fragment.setArgs(
            startPath ?: Environment.getExternalStorageDirectory().path,
            mode,
            allowMultiple,
            allowCreateDir,
            allowExistingFile,
            singleClick
        )

        fragment.setExtensions(extensions)
        return fragment
    }

    companion object {
        const val EXTRA_EXTENSIONS = "dolphinemu.org.filepicker.extensions"
    }
}
