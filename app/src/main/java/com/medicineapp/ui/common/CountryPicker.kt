package com.medicineapp.ui.common

import android.app.AlertDialog
import android.content.Context
import android.widget.ArrayAdapter
import com.medicineapp.R
import com.medicineapp.util.CountryDto

val COUNTRIES: List<CountryDto> = listOf(
    CountryDto("SA", "🇸🇦", "+966", "السعودية",  listOf(9),     listOf("XXX XXX XXX")),
    CountryDto("AE", "🇦🇪", "+971", "الإمارات",  listOf(9),     listOf("XX XXX XXXX")),
    CountryDto("QA", "🇶🇦", "+974", "قطر",        listOf(8),     listOf("XXXX XXXX")),
    CountryDto("KW", "🇰🇼", "+965", "الكويت",    listOf(8),     listOf("XXXX XXXX")),
    CountryDto("BH", "🇧🇭", "+973", "البحرين",   listOf(8),     listOf("XXXX XXXX")),
    CountryDto("OM", "🇴🇲", "+968", "عُمان",     listOf(8),     listOf("XXXX XXXX")),
    CountryDto("YE", "🇾🇪", "+967", "اليمن",     listOf(9),     listOf("XXX XXX XXX")),
    CountryDto("JO", "🇯🇴", "+962", "الأردن",    listOf(9),     listOf("X XXXX XXXX")),
    CountryDto("SY", "🇸🇾", "+963", "سوريا",     listOf(9),     listOf("XXX XXX XXX")),
    CountryDto("LB", "🇱🇧", "+961", "لبنان",     listOf(7, 8),  listOf("X XXX XXX", "XX XXX XXX")),
    CountryDto("IQ", "🇮🇶", "+964", "العراق",    listOf(10),    listOf("XXX XXX XXXX")),
    CountryDto("EG", "🇪🇬", "+20",  "مصر",       listOf(10),    listOf("XXX XXXX XXXX")),
    CountryDto("MA", "🇲🇦", "+212", "المغرب",    listOf(9),     listOf("XXX XXX XXX")),
    CountryDto("DZ", "🇩🇿", "+213", "الجزائر",  listOf(9),     listOf("XXX XXX XXX")),
    CountryDto("TN", "🇹🇳", "+216", "تونس",      listOf(8),     listOf("XX XXX XXX")),
    CountryDto("LY", "🇱🇾", "+218", "ليبيا",     listOf(9),     listOf("XX XXX XXXX")),
    CountryDto("SD", "🇸🇩", "+249", "السودان",   listOf(9),     listOf("XX XXX XXXX")),
    CountryDto("PS", "🇵🇸", "+970", "فلسطين",   listOf(9),     listOf("XXX XXX XXX")),
    CountryDto("TR", "🇹🇷", "+90",  "تركيا",     listOf(10),    listOf("XXX XXX XX XX")),
    CountryDto("US", "🇺🇸", "+1",   "أمريكا",    listOf(10),    listOf("XXX XXX XXXX")),
    CountryDto("GB", "🇬🇧", "+44",  "بريطانيا",  listOf(10),    listOf("XXXX XXX XXX")),
    CountryDto("DE", "🇩🇪", "+49",  "ألمانيا",   listOf(10, 11),listOf("XXXX XXXXXX", "XXXXX XXXXXX")),
    CountryDto("FR", "🇫🇷", "+33",  "فرنسا",     listOf(9),     listOf("X XX XX XX XX")),
    CountryDto("RU", "🇷🇺", "+7",   "روسيا",     listOf(10),    listOf("XXX XXX XX XX")),
    CountryDto("IN", "🇮🇳", "+91",  "الهند",     listOf(10),    listOf("XXXXX XXXXX")),
    CountryDto("PK", "🇵🇰", "+92",  "باكستان",   listOf(10),    listOf("XXX XXXXXXX")),
    CountryDto("ID", "🇮🇩", "+62",  "إندونيسيا", listOf(9,10,11,12), listOf("XXX XXXX XXX","XXX XXXX XXXX","XXX XXXXX XXXX")),
    CountryDto("BD", "🇧🇩", "+880", "بنغلاديش",  listOf(10),    listOf("XXXX XXXXXX")),
    CountryDto("CN", "🇨🇳", "+86",  "الصين",     listOf(11),    listOf("XXX XXXX XXXX")),
    CountryDto("JP", "🇯🇵", "+81",  "اليابان",   listOf(10, 11),listOf("XXX XXXX XXXX")),
)

fun showCountryPicker(context: Context, onSelected: (CountryDto) -> Unit) {
    val items = COUNTRIES.map { "${it.flag} ${it.name} (${it.dialCode})" }.toTypedArray()
    AlertDialog.Builder(context)
        .setTitle(R.string.select_country)
        .setAdapter(ArrayAdapter(context, android.R.layout.simple_list_item_1, items)) { _, pos ->
            onSelected(COUNTRIES[pos])
        }
        .show()
}

fun countryForPhone(phone: String): CountryDto? =
    COUNTRIES.firstOrNull { phone.startsWith(it.dialCode) }
