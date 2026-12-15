package com.medicineapp.ui.auth

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.medicineapp.R
import com.medicineapp.MediTrackApp
import com.medicineapp.data.models.ForgotPasswordRequest
import com.medicineapp.databinding.FragmentLoginBinding
import com.medicineapp.ui.common.ServerDialog
import com.medicineapp.ui.common.setLoading
import com.medicineapp.ui.common.show
import com.medicineapp.util.LocaleHelper
import com.medicineapp.util.Validators
import com.medicineapp.util.collectWhileStarted
import com.medicineapp.util.hideKeyboard
import com.medicineapp.util.snack
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val viewModel: LoginViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnLogin.button.setText(R.string.login_button)
        binding.btnLogin.button.setOnClickListener { submit() }
        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { submit(); true } else false
        }
        binding.btnGoRegister.setOnClickListener { findNavController().navigate(R.id.toRegister) }
        binding.btnServer.setOnClickListener {
            ServerDialog.show(requireContext()) { snack(R.string.server_saved) }
        }
        binding.btnForgotPassword.setOnClickListener {
            showForgotPasswordDialog()
        }
        binding.btnLanguage.text = LocaleHelper.current().uppercase()
        binding.btnLanguage.setOnClickListener {
            val langs = LocaleHelper.supported
            val next = langs[(langs.indexOf(LocaleHelper.current()) + 1) % langs.size]
            LocaleHelper.set(next)
        }

        collectWhileStarted(viewModel.state) { state ->
            binding.btnLogin.setLoading(state.loading, R.string.login_button)
            binding.emailLayout.error = state.emailError?.let(::getString)
            binding.passwordLayout.error = state.passwordError?.let(::getString)
            binding.error.show(state.errorRes?.let(::getString) ?: state.serverError)
        }
        collectWhileStarted(viewModel.loggedIn) {
            findNavController().navigate(R.id.toHome)
        }
    }

    private fun showForgotPasswordDialog() {
        val emailInput = EditText(requireContext()).apply {
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS or android.text.InputType.TYPE_CLASS_TEXT
            hint = getString(R.string.field_email)
            setText(binding.etEmail.text)
            setPadding(48, 32, 48, 8)
        }
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.forgot_password_title)
            .setMessage(R.string.forgot_password_enter_email)
            .setView(emailInput)
            .setPositiveButton(R.string.forgot_password_send, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val email = emailInput.text.toString().trim()
            if (!Validators.isEmail(email)) {
                emailInput.error = getString(R.string.error_email)
                return@setOnClickListener
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    MediTrackApp.graph.network.api.forgotPassword(ForgotPasswordRequest(email))
                } catch (_: Exception) {}
                dialog.dismiss()
                snack(R.string.forgot_password_sent)
            }
        }
    }

    private fun submit() {
        binding.root.hideKeyboard()
        viewModel.login(binding.etEmail.text.toString(), binding.etPassword.text.toString())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
