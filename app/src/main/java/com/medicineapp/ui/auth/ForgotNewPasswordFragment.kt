package com.medicineapp.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.medicineapp.MediTrackApp
import com.medicineapp.R
import com.medicineapp.data.models.ResetPasswordRequest
import com.medicineapp.databinding.FragmentForgotNewPasswordBinding
import com.medicineapp.ui.common.setLoading
import com.medicineapp.util.hideKeyboard
import com.medicineapp.util.snack
import kotlinx.coroutines.launch

class ForgotNewPasswordFragment : Fragment() {

    private var _b: FragmentForgotNewPasswordBinding? = null
    private val b get() = _b!!
    private val email: String get() = arguments?.getString("email").orEmpty()
    private val code: String get() = arguments?.getString("code").orEmpty()

    override fun onCreateView(inflater: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentForgotNewPasswordBinding.inflate(inflater, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.btnReset.button.setText(R.string.forgot_reset_button)
        b.etNewPassword.doAfterTextChanged { b.newPasswordLayout.error = null }
        b.etConfirm.doAfterTextChanged { b.confirmLayout.error = null }
        b.etConfirm.setOnEditorActionListener { _, id, _ -> if (id == EditorInfo.IME_ACTION_SEND) { reset(); true } else false }
        b.btnReset.button.setOnClickListener { reset() }
    }

    private fun reset() {
        val pw = b.etNewPassword.text.toString()
        val confirm = b.etConfirm.text.toString()
        if (pw.length < 8) { b.newPasswordLayout.error = getString(R.string.error_password_short); return }
        if (pw != confirm) { b.confirmLayout.error = getString(R.string.error_password_match); return }
        view?.hideKeyboard()
        b.btnReset.setLoading(true, R.string.forgot_reset_button)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val resp = MediTrackApp.graph.network.api.resetPassword(
                    ResetPasswordRequest(email, code, pw, confirm)
                )
                if (resp.isSuccessful) {
                    snack(R.string.forgot_reset_success)
                    findNavController().navigate(R.id.toLoginFromForgot)
                } else {
                    b.newPasswordLayout.error = getString(R.string.error_generic)
                }
            } catch (_: Exception) {
                b.newPasswordLayout.error = getString(R.string.error_generic)
            }
            b.btnReset.setLoading(false, R.string.forgot_reset_button)
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
