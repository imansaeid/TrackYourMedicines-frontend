package com.medicineapp.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.medicineapp.MediTrackApp
import com.medicineapp.R
import com.medicineapp.data.models.ForgotPasswordRequest
import com.medicineapp.data.models.VerifyCodeRequest
import com.medicineapp.databinding.FragmentForgotCodeBinding
import com.medicineapp.ui.common.setLoading
import com.medicineapp.util.hideKeyboard
import com.medicineapp.util.snack
import kotlinx.coroutines.launch

class ForgotCodeFragment : Fragment() {

    private var _b: FragmentForgotCodeBinding? = null
    private val b get() = _b!!
    private val email: String get() = arguments?.getString("email").orEmpty()

    override fun onCreateView(inflater: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentForgotCodeBinding.inflate(inflater, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.tvCodeHint.text = getString(R.string.forgot_code_sent_to, email)
        b.btnVerify.button.setText(R.string.action_continue)
        b.etCode.doAfterTextChanged { b.codeLayout.error = null }
        b.etCode.setOnEditorActionListener { _, id, _ -> if (id == EditorInfo.IME_ACTION_SEND) { verify(); true } else false }
        b.btnVerify.button.setOnClickListener { verify() }
        b.btnResend.setOnClickListener { resend() }
    }

    private fun verify() {
        val code = b.etCode.text.toString().trim()
        if (code.length < 4) { b.codeLayout.error = getString(R.string.forgot_code_invalid); return }
        view?.hideKeyboard()
        b.btnVerify.setLoading(true, R.string.action_continue)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val resp = MediTrackApp.graph.network.api.verifyCode(VerifyCodeRequest(email, code))
                if (resp.isSuccessful) {
                    findNavController().navigate(R.id.toForgotNewPassword, bundleOf("email" to email, "code" to code))
                } else {
                    b.codeLayout.error = getString(R.string.forgot_code_invalid)
                }
            } catch (_: Exception) {
                b.codeLayout.error = getString(R.string.error_generic)
            }
            b.btnVerify.setLoading(false, R.string.action_continue)
        }
    }

    private fun resend() {
        viewLifecycleOwner.lifecycleScope.launch {
            try { MediTrackApp.graph.network.api.forgotPassword(ForgotPasswordRequest(email)) } catch (_: Exception) {}
            snack(R.string.forgot_password_sent)
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
