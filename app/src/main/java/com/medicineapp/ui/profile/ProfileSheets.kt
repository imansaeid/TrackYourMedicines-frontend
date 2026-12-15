package com.medicineapp.ui.profile

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.os.bundleOf
import androidx.fragment.app.viewModels
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.medicineapp.R
import com.medicineapp.databinding.SheetEditHealthListBinding
import com.medicineapp.databinding.SheetEditPersonalBinding
import com.medicineapp.ui.common.HealthChipPicker
import com.medicineapp.ui.common.setLoading
import com.medicineapp.ui.common.show
import com.medicineapp.util.HealthOptions
import com.medicineapp.util.Validators
import com.medicineapp.util.collectWhileStarted
import com.medicineapp.util.hideKeyboard

private data class Country(val flag: String, val name: String, val dial: String)
private val COUNTRIES = listOf(
    Country("🇸🇦", "السعودية", "+966"), Country("🇦🇪", "الإمارات", "+971"),
    Country("🇶🇦", "قطر", "+974"), Country("🇰🇼", "الكويت", "+965"),
    Country("🇧🇭", "البحرين", "+973"), Country("🇴🇲", "عُمان", "+968"),
    Country("🇾🇪", "اليمن", "+967"), Country("🇯🇴", "الأردن", "+962"),
    Country("🇸🇾", "سوريا", "+963"), Country("🇱🇧", "لبنان", "+961"),
    Country("🇮🇶", "العراق", "+964"), Country("🇪🇬", "مصر", "+20"),
    Country("🇲🇦", "المغرب", "+212"), Country("🇩🇿", "الجزائر", "+213"),
    Country("🇹🇳", "تونس", "+216"), Country("🇱🇾", "ليبيا", "+218"),
    Country("🇸🇩", "السودان", "+249"), Country("🇵🇸", "فلسطين", "+970"),
    Country("🇹🇷", "تركيا", "+90"), Country("🇺🇸", "أمريكا", "+1"),
    Country("🇬🇧", "بريطانيا", "+44"), Country("🇩🇪", "ألمانيا", "+49"),
    Country("🇫🇷", "فرنسا", "+33"), Country("🇷🇺", "روسيا", "+7"),
    Country("🇮🇳", "الهند", "+91"), Country("🇵🇰", "باكستان", "+92"),
    Country("🇮🇩", "إندونيسيا", "+62"), Country("🇧🇩", "بنغلاديش", "+880"),
    Country("🇨🇳", "الصين", "+86"), Country("🇯🇵", "اليابان", "+81")
)

/** Name, email, phone, sex, birth year, height and weight. */
class EditPersonalSheet : BottomSheetDialogFragment() {
    private var _b: SheetEditPersonalBinding? = null
    private val b get() = _b!!
    private val vm: ProfileViewModel by viewModels({ requireParentFragment() })
    private var startCount = -1
    private var birthYear = 0
    private var selectedCountry = COUNTRIES[0]

    override fun getTheme() = R.style.ThemeOverlay_MediTrack_BottomSheet

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = SheetEditPersonalBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        vm.clearSheetError()
        val s = vm.state.value
        startCount = s.savedCount
        b.etName.setText(s.name)
        b.etEmail.setText(s.email)
        val existingPhone = s.phone.orEmpty()
        val matchedCountry = COUNTRIES.firstOrNull { existingPhone.startsWith(it.dial) }
        if (matchedCountry != null) {
            selectedCountry = matchedCountry
            b.etPhone.setText(existingPhone.removePrefix(matchedCountry.dial).trimStart())
        } else {
            b.etPhone.setText(existingPhone)
        }
        updateCountryButton()
        b.btnCountryCode.setOnClickListener { showCountryPicker() }
        when (s.gender) {
            "female" -> b.genderGroup.check(R.id.btnFemale)
            "male" -> b.genderGroup.check(R.id.btnMale)
        }
        birthYear = s.birthYear
        b.etBirthYear.setSimpleItems(vm.birthYears.map { it.toString() }.toTypedArray())
        if (birthYear > 0) showYear()
        b.etBirthYear.setOnItemClickListener { _, _, pos, _ -> birthYear = vm.birthYears[pos]; showYear() }
        if (s.heightCm > 0) b.etHeight.setText(s.heightCm.toString())
        if (s.weightKg > 0) b.etWeight.setText(s.weightKg.toString().removeSuffix(".0"))

        b.btnSave.button.setOnClickListener { save() }
        collectWhileStarted(vm.state) { st ->
            b.btnSave.setLoading(st.saving, R.string.action_save)
            b.error.show(st.sheetErrorText ?: st.sheetErrorRes?.let(::getString))
            if (st.savedCount > startCount) dismiss()
        }
    }

    private fun showYear() {
        b.etBirthYear.setText(birthYear.toString(), false)
        b.birthYearLayout.helperText = getString(R.string.age_years, java.time.Year.now().value - birthYear)
    }

    private fun save() {
        b.root.hideKeyboard()
        val name = b.etName.text.toString()
        val email = b.etEmail.text.toString()
        val localNumber = b.etPhone.text.toString().trimStart('0')
        val phone = if (localNumber.isBlank()) "" else "${selectedCountry.dial}$localNumber"
        val height = b.etHeight.text.toString().toIntOrNull() ?: 0
        val weight = b.etWeight.text.toString().replace(',', '.').toFloatOrNull() ?: 0f
        b.nameLayout.error = if (name.isBlank()) getString(R.string.error_required) else null
        b.emailLayout.error = if (!Validators.isEmail(email)) getString(R.string.error_email) else null
        b.phoneLayout.error = if (!Validators.isPhoneOrEmpty(phone)) getString(R.string.error_phone) else null
        b.heightLayout.error = if (b.etHeight.text.isNullOrBlank() || height in 50..250) null else getString(R.string.error_height)
        b.weightLayout.error = if (b.etWeight.text.isNullOrBlank() || weight in 20f..300f) null else getString(R.string.error_weight)
        if (listOf(b.nameLayout, b.emailLayout, b.phoneLayout, b.heightLayout, b.weightLayout).any { it.error != null }) return
        val gender = when (b.genderGroup.checkedButtonId) { R.id.btnFemale -> "female"; R.id.btnMale -> "male"; else -> "" }
        vm.savePersonal(name, email, phone, gender, birthYear, height, weight)
    }

    private fun updateCountryButton() {
        b.btnCountryCode.text = "${selectedCountry.flag} ${selectedCountry.dial}"
    }

    private fun showCountryPicker() {
        val items = COUNTRIES.map { "${it.flag} ${it.name} (${it.dial})" }.toTypedArray()
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, items)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.select_country)
            .setAdapter(adapter) { _, pos ->
                selectedCountry = COUNTRIES[pos]
                updateCountryButton()
            }
            .show()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }

    companion object { const val TAG = "edit_personal" }
}

/** Chronic conditions or drug allergies, with the same chips as registration. */
class EditHealthListSheet : BottomSheetDialogFragment() {
    private var _b: SheetEditHealthListBinding? = null
    private val b get() = _b!!
    private val vm: ProfileViewModel by viewModels({ requireParentFragment() })
    private var startCount = -1

    private val kind get() = HealthList.valueOf(requireArguments().getString(ARG_KIND)!!)
    private val options get() = if (kind == HealthList.CONDITIONS) HealthOptions.conditions else HealthOptions.allergies

    private lateinit var selected: MutableSet<String>
    private lateinit var custom: MutableSet<String>

    override fun getTheme() = R.style.ThemeOverlay_MediTrack_BottomSheet

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = SheetEditHealthListBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        vm.clearSheetError()
        val s = vm.state.value
        startCount = s.savedCount
        val conditions = kind == HealthList.CONDITIONS
        b.title.setText(if (conditions) R.string.register_conditions_title else R.string.register_allergies_title)
        b.subtitle.setText(if (conditions) R.string.register_conditions_subtitle else R.string.register_allergies_subtitle)
        b.otherLayout.hint = getString(if (conditions) R.string.add_other_condition_hint else R.string.add_other_allergy_hint)

        val split = HealthChipPicker.split(if (conditions) s.conditions else s.allergies, options)
        selected = split.first
        custom = split.second
        HealthChipPicker.setup(requireContext(), b.chips, b.otherLayout, b.etOther, options, selected, custom)

        b.btnSave.button.setOnClickListener {
            b.root.hideKeyboard()
            // a name still typed in the box counts too
            b.etOther.text?.toString()?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }?.let { custom += it }
            vm.saveList(kind, (selected + custom).toList())
        }
        collectWhileStarted(vm.state) { st ->
            b.btnSave.setLoading(st.saving, R.string.action_save)
            b.error.show(st.sheetErrorText ?: st.sheetErrorRes?.let(::getString))
            if (st.savedCount > startCount) dismiss()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }

    companion object {
        const val TAG = "edit_health_list"
        private const val ARG_KIND = "kind"
        fun newInstance(kind: HealthList) = EditHealthListSheet().apply { arguments = bundleOf(ARG_KIND to kind.name) }
    }
}
