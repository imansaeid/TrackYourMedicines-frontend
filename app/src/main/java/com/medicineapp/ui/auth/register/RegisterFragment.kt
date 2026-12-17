package com.medicineapp.ui.auth.register

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.medicineapp.ui.common.COUNTRIES
import com.medicineapp.ui.common.HealthChipPicker
import com.medicineapp.ui.common.showCountryPicker
import com.medicineapp.util.CountryDto
import com.medicineapp.util.PhoneMaskWatcher
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.medicineapp.R
import com.medicineapp.databinding.FragmentRegisterBinding
import com.medicineapp.ui.common.setLoading
import com.medicineapp.ui.common.show
import com.medicineapp.util.HealthOption
import com.medicineapp.util.HealthOptions
import com.medicineapp.util.Validators
import com.medicineapp.util.collectWhileStarted
import com.medicineapp.util.hideKeyboard
import com.medicineapp.util.activitySnack

class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!
    private val vm: RegisterViewModel by viewModels()

    private val totalSteps = 4
    private lateinit var phoneMask: PhoneMaskWatcher

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        setupAccountStep()
        setupAboutStep()
        setupChipStep(
            group = binding.step3.chips, otherLayout = binding.step3.otherLayout, otherInput = binding.step3.etOther,
            options = HealthOptions.conditions, selected = vm.conditions, custom = vm.customConditions
        )
        setupChipStep(
            group = binding.step4.chips, otherLayout = binding.step4.otherLayout, otherInput = binding.step4.etOther,
            options = HealthOptions.allergies, selected = vm.allergies, custom = vm.customAllergies
        )
        binding.step4.safetySwitch.isChecked = vm.safetyActive
        binding.step4.safetySwitch.setOnCheckedChangeListener { _, checked -> vm.safetyActive = checked }

        binding.btnContinue.button.setOnClickListener {
            binding.root.hideKeyboard()
            vm.next()
        }
        binding.btnBack.setOnClickListener { goBack() }
        binding.btnGoLogin.setOnClickListener { findNavController().navigate(R.id.toLogin) }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goBack()
        })

        var shownStep = 0
        collectWhileStarted(vm.state) { s ->
            if (s.step != shownStep) {
                binding.flipper.displayedChild = s.step - 1
                shownStep = s.step
            }
            binding.stepLabel.text = getString(R.string.register_step, s.step, totalSteps)
            binding.progress.setProgressCompat(s.step, true)
            binding.signInRow.visibility = if (s.step == 1) View.VISIBLE else View.GONE
            binding.btnContinue.setLoading(
                s.loading, if (s.step == totalSteps) R.string.register_create else R.string.action_continue
            )
            binding.btnBack.isEnabled = !s.loading

            with(binding.step1) {
                nameLayout.error = s.accountErrors.name?.let(::getString)
                emailLayout.error = s.accountErrors.email?.let(::getString)
                phoneLayout.error = s.accountErrors.phone?.let(::getString)
                passwordLayout.error = s.accountErrors.password?.let(::getString)
                confirmLayout.error = s.accountErrors.confirm?.let(::getString)
            }
            binding.step2.genderError.visibility = if (s.genderError) View.VISIBLE else View.GONE
            binding.step2.birthYearLayout.error = if (s.birthYearError) getString(R.string.error_birth_year) else null
            binding.error.show(s.errorRes?.let(::getString) ?: s.serverError)
        }

        collectWhileStarted(vm.events) { event ->
            when (event) {
                is RegisterEvent.Done -> {
                    val message = getString(R.string.register_welcome, event.name.substringBefore(' '))
                    findNavController().navigate(R.id.toHome)
                    activitySnack(message)
                }
                RegisterEvent.GoToLogin -> findNavController().navigate(R.id.toLogin)
            }
        }
    }

    private fun goBack() {
        if (!vm.back()) findNavController().navigateUp().let { handled ->
            if (!handled) findNavController().navigate(R.id.toLogin)
        }
    }

    // ── Step 1: account ───────────────────────────────
    private fun setupAccountStep() = with(binding.step1) {
        phoneMask = PhoneMaskWatcher(etPhone)
        etPhone.addTextChangedListener(phoneMask)
        val defaultCountry = COUNTRIES.firstOrNull { it.dialCode == vm.phoneDialCode } ?: COUNTRIES[18]
        phoneMask.setCountry(defaultCountry)
        etPhone.hint = ""
        updateCountryButton(defaultCountry)
        btnCountryCode.setOnClickListener {
            showCountryPicker(requireContext()) { country ->
                vm.phoneDialCode = country.dialCode
                phoneMask.setCountry(country)
                etPhone.hint = ""
                updateCountryButton(country)
            }
        }
        etName.setText(vm.name); etEmail.setText(vm.email)
        etPassword.setText(vm.password); etConfirm.setText(vm.confirm)
        etName.doAfterTextChanged { vm.name = it.toString(); nameLayout.error = null }
        etEmail.doAfterTextChanged { vm.email = it.toString(); emailLayout.error = null }
        etPhone.doAfterTextChanged {
            val digits = phoneMask.digits()
            vm.phone = if (digits.isBlank()) "" else "${vm.phoneDialCode}$digits"
            phoneLayout.error = null
        }
        updatePasswordRules(vm.password)
        etPassword.doAfterTextChanged {
            vm.password = it.toString()
            passwordLayout.error = null
            updatePasswordRules(it.toString())
        }
        etConfirm.doAfterTextChanged { vm.confirm = it.toString(); confirmLayout.error = null }
        etConfirm.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { v.hideKeyboard(); vm.next(); true } else false
        }
    }

    private fun updateCountryButton(country: CountryDto) {
        binding.step1.btnCountryCode.text = "${country.flag} ${country.dialCode}"
    }

    private fun updatePasswordRules(password: String) = with(binding.step1) {
        val rules = Validators.passwordRules(password)
        val typed = password.isNotEmpty()
        applyRule(ruleLength, rules.length, typed)
        applyRule(ruleUpper, rules.upper, typed)
        applyRule(ruleLower, rules.lower, typed)
        applyRule(ruleSpecial, rules.special, typed)
    }

    private fun applyRule(view: TextView, met: Boolean, @Suppress("UNUSED_PARAMETER") hasInput: Boolean) {
        val colorRes = if (met) R.color.success_fg else R.color.text_secondary
        val prefix = if (met) "✓  " else "·  "
        val original = view.text.toString()
            .removePrefix("✓  ").removePrefix("·  ")
        view.text = "$prefix$original"
        view.setTextColor(ContextCompat.getColor(requireContext(), colorRes))
    }

    // ── Step 2: sex + birth year ──────────────────────
    private fun setupAboutStep() = with(binding.step2) {
        when (vm.gender) {
            "female" -> genderGroup.check(R.id.btnFemale)
            "male" -> genderGroup.check(R.id.btnMale)
        }
        genderGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                vm.gender = if (checkedId == R.id.btnFemale) "female" else "male"
                genderError.visibility = View.GONE
            } else if (genderGroup.checkedButtonId == View.NO_ID) {
                vm.gender = ""
            }
        }

        val labels = vm.birthYears.map { it.toString() }
        etBirthYear.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, labels))
        if (vm.birthYear != 0) showBirthYear(vm.birthYear)
        etBirthYear.setOnItemClickListener { _, _, position, _ ->
            vm.birthYear = vm.birthYears[position]
            showBirthYear(vm.birthYear)
        }
    }

    private fun showBirthYear(year: Int) = with(binding.step2) {
        etBirthYear.setText(year.toString(), false)
        birthYearLayout.error = null
        birthYearLayout.helperText = getString(R.string.age_years, vm.ageFor(year))
    }

    private fun setupChipStep(
        group: ChipGroup, otherLayout: TextInputLayout, otherInput: TextInputEditText,
        options: List<HealthOption>, selected: MutableSet<String>, custom: MutableSet<String>
    ) = HealthChipPicker.setup(requireContext(), group, otherLayout, otherInput, options, selected, custom)

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
