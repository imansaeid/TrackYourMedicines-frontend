// Ready-to-use code for the phone country picker with per-country digit grouping.
// Put this file in: app/src/main/java/com/medicineapp/util/PhoneMask.kt
//
// Backend: GET api/countries/?lang=ar|en|tr  returns for every country:
//   {"iso":"TR","flag":"🇹🇷","dial_code":"+90","name":"Türkiye","digits":[10],"masks":["XXX XXX XX XX"]}
//
// ── 1) Add to ApiService.kt ─────────────────────────────────────────────
//   @GET("api/countries/")
//   suspend fun countries(@Query("lang") lang: String): Response<List<CountryDto>>
//
// ── 2) In EditPersonalSheet (ProfileSheets.kt) and in the register screen ─
//   • Delete the hard-coded COUNTRIES list.
//   • Load the list once:   val list = api.countries(appLang).body().orEmpty()   (appLang = "ar"/"en"/"tr")
//   • Make the watcher once:   val phoneMask = PhoneMaskWatcher(b.etPhone)
//                               b.etPhone.addTextChangedListener(phoneMask)
//   • When a country is chosen:   phoneMask.setCountry(country)   (also call it for the first/default country)
//   • Picker rows:   "${c.flag} ${c.name} (${c.dialCode})"
//   • Error check:   b.phoneLayout.error = if (phoneMask.isEmpty() || phoneMask.isComplete()) null else getString(R.string.error_phone)
//   • Send to the backend (register and PUT api/profile/update/):
//        "phone_country_code" = selectedCountry.dialCode     e.g. "+90"
//        "phone_number"       = phoneMask.digits()           e.g. "5313792686"  (no spaces, no country code)
//     To remove the phone send "phone_number": "".

package com.medicineapp.util

import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.widget.EditText
import com.google.gson.annotations.SerializedName

data class CountryDto(
    val iso: String,
    val flag: String,
    @SerializedName("dial_code") val dialCode: String,
    val name: String,
    val digits: List<Int>,
    val masks: List<String>,
)

/**
 * Formats the phone field while the user types, using the chosen country's mask.
 * Turkey "XXX XXX XX XX":  5313792686 -> "531 379 26 86", and typing stops at 10 digits.
 */
class PhoneMaskWatcher(private val field: EditText) : TextWatcher {
    private var masks: List<String> = listOf("XXXXXXXXXXXXXXX")
    private var allowed: List<Int> = (7..15).toList()
    private var busy = false

    init {
        field.inputType = InputType.TYPE_CLASS_PHONE
    }

    fun setCountry(country: CountryDto) {
        masks = country.masks.sortedBy { mask -> mask.count { it == 'X' } }
        allowed = country.digits
        field.hint = masks.last()                       // shows e.g. "XXX XXX XX XX"
        field.filters = arrayOf(InputFilter.LengthFilter(masks.last().length))
        afterTextChanged(field.text)                    // re-format what is already typed
    }

    /** Only the digits, without spaces: this is what goes to the backend. */
    fun digits(): String = field.text.filter { it.isDigit() }.toString()

    fun isEmpty(): Boolean = digits().isEmpty()

    /** True when the number has exactly an allowed length for the country. */
    fun isComplete(): Boolean = digits().length in allowed

    override fun afterTextChanged(s: Editable?) {
        if (busy || s == null) return
        busy = true
        // Digits only, no local leading 0 (0531... -> 531...), never more than the country allows.
        val maxDigits = masks.last().count { it == 'X' }
        val d = s.filter { it.isDigit() }.toString().trimStart('0').take(maxDigits)
        // Shortest mask that still fits what was typed (Lebanon: 7 or 8 digits).
        val mask = masks.firstOrNull { m -> m.count { it == 'X' } >= d.length } ?: masks.last()
        val out = StringBuilder()
        var i = 0
        for (c in mask) {
            if (i >= d.length) break
            if (c == 'X') out.append(d[i++]) else out.append(c)
        }
        if (out.toString() != s.toString()) {
            s.replace(0, s.length, out)
        }
        busy = false
    }

    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
}
