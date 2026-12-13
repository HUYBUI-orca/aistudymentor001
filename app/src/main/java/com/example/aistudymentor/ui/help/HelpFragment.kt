package com.assignment.aistudymentor.ui.help

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.assignment.aistudymentor.R
import com.assignment.aistudymentor.databinding.FragmentHelpBinding

class HelpFragment : Fragment(R.layout.fragment_help) {

    private var _b: FragmentHelpBinding? = null
    private val b get() = _b!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _b = FragmentHelpBinding.bind(view)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}