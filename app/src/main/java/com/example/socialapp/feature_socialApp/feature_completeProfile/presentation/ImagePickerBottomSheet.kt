package com.example.socialapp.feature_socialApp.feature_completeProfile.presentation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import com.example.socialapp.databinding.BottomSheetDialogBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class ImagePickerBottomSheet : BottomSheetDialogFragment() {

    private var _binding : BottomSheetDialogBinding? = null
    val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = BottomSheetDialogBinding.inflate(inflater,container,false)
        return binding.root

    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnTakeAPhoto.setOnClickListener {
            parentFragmentManager.setFragmentResult(
                "MyResult", bundleOf(
                    "options" to "camera"
                )

            )
            dismiss()
        }

        binding.btnChooseFromGallery.setOnClickListener {
            parentFragmentManager.setFragmentResult(
                "MyResult", bundleOf(
                    "options" to "gallery"
                )
            )
            dismiss()
        }




    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}