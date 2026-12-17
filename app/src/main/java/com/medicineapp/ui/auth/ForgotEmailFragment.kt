package com.medicineapp.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.core.os.bundleOf
import androidx.navigation.fragment.findNavController
import com.medicineapp.MediTrackApp
import com.medicineapp.R
import com.medicineapp.data.models.ForgotPasswordRequest
import com.medicineapp.databinding.FragmentForgotEmailBinding
import com.medicineapp.ui.common.setLoading
import com.medicineapp.util.Validators
import com.medicineapp.util.hideKeyboard
import kotlinx.coroutines.launch

class ForgotEmailFragment : Fragment() {

    private var _b: FragmentForgotEmailBinding? = null
    private val b get() = _b!!

    override fun onCreateView(inflater: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentForgotEmailBinding.inflate(inflater, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.btnSend.button.setText(R.string.forgot_password_send)
        b.etEmail.doAfterTextChanged { b.emailLayout.error = null }
        b.etEmail.setOnEditorActionListener { _, id, _ -> if (id == EditorInfo.IME_ACTION_SEND) { send(); true } else false }
        b.btnSend.button.setOnClickListener { send() }
        b.btnBack.setOnClickListener { findNavController().navigateUp() }
    }

    private fun send() {
        val email = b.etEmail.text.toString().trim()
        if (!Validators.isEmail(email)) { b.emailLayout.error = getString(R.string.error_email); return }
        view?.hideKeyboard()
        b.btnSend.setLoading(true, R.string.forgot_password_send)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                MediTrackApp.graph.network.api.forgotPassword(ForgotPasswordRequest(email))
            } catch (_: Exception) {}
            b.btnSend.setLoading(false, R.string.forgot_password_send)
            findNavController().navigate(R.id.toForgotCode, bundleOf("email" to email))
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
