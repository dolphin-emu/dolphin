package org.dolphinemu.dolphinemu.fragments

import android.app.Activity
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import android.view.LayoutInflater
import android.view.ViewGroup
import android.os.Bundle
import android.view.View
import com.google.android.material.bottomsheet.BottomSheetBehavior
import org.dolphinemu.dolphinemu.features.settings.model.BooleanSetting
import android.widget.CompoundButton
import org.dolphinemu.dolphinemu.databinding.FragmentGridOptionsTvBinding
import org.dolphinemu.dolphinemu.features.settings.model.NativeConfig
import org.dolphinemu.dolphinemu.ui.main.MainView

class GridOptionDialogFragment : BottomSheetDialogFragment() {

    private lateinit var mView: MainView

    private var _mBindingTv: FragmentGridOptionsTvBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val mBindingTv get() = _mBindingTv!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        mView = (activity as MainView)

        _mBindingTv = FragmentGridOptionsTvBinding.inflate(inflater, container, false)
        return mBindingTv.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // Ensure the dialog is expanded in landscape by default
        BottomSheetBehavior.from<View>(view.parent as View).state =
            BottomSheetBehavior.STATE_EXPANDED

        setUpCoverButtonsTv()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _mBindingTv = null
    }

    // TODO: Remove this when leanback is removed
    private fun setUpCoverButtonsTv() {
        mBindingTv.switchDownloadCovers.isChecked =
            BooleanSetting.MAIN_USE_GAME_COVERS.boolean
        mBindingTv.rootDownloadCovers.setOnClickListener {
            mBindingTv.switchDownloadCovers.isChecked = !mBindingTv.switchDownloadCovers.isChecked
        }
        mBindingTv.switchDownloadCovers.setOnCheckedChangeListener { _: CompoundButton, _: Boolean ->
            BooleanSetting.MAIN_USE_GAME_COVERS.setBoolean(
                NativeConfig.LAYER_BASE,
                mBindingTv.switchDownloadCovers.isChecked
            )
            (mView as Activity).recreate()
        }
    }
}
