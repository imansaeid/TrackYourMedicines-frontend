package com.medicineapp.ui.scan

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.medicineapp.R
import com.medicineapp.databinding.SheetScanResultBinding

class ScanResultSheet : BottomSheetDialogFragment() {

    private var _b: SheetScanResultBinding? = null
    private val b get() = _b!!

    var onScanAgain: (() -> Unit)? = null
    var onAddMedicine: (() -> Unit)? = null

    override fun getTheme() = R.style.ThemeOverlay_MediTrack_BottomSheet

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = SheetScanResultBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val args = requireArguments()
        val name = args.getString(ARG_NAME).orEmpty()
        val strength = args.getString(ARG_STRENGTH)
        val form = args.getString(ARG_FORM)
        val ingredient = args.getString(ARG_INGREDIENT)
        val description = args.getString(ARG_DESC)

        b.tvName.text = name
        b.tvMedicineEmoji.text = formToEmoji(form)

        b.tvStrengthBadge.isVisible = !strength.isNullOrBlank()
        b.tvStrengthBadge.text = strength

        b.tvFormBadge.isVisible = !form.isNullOrBlank()
        b.tvFormBadge.text = form?.replaceFirstChar { it.uppercase() }

        b.rowIngredient.isVisible = !ingredient.isNullOrBlank()
        b.tvIngredient.text = ingredient

        b.rowDescription.isVisible = !description.isNullOrBlank()
        b.tvDescription.text = description

        b.btnScanAgain.setOnClickListener { dismiss(); onScanAgain?.invoke() }
        b.btnAddMedicine.setOnClickListener { dismiss(); onAddMedicine?.invoke() }
    }

    private fun formToEmoji(form: String?): String = when {
        form == null -> "💊"
        form.contains("syrup", true) || form.contains("liquid", true) ||
                form.contains("شراب", true) || form.contains("şurup", true) -> "🍶"
        form.contains("inject", true) || form.contains("حقن", true) ||
                form.contains("enjeksiyon", true) -> "💉"
        form.contains("cream", true) || form.contains("كريم", true) ||
                form.contains("krem", true) -> "🧴"
        form.contains("spray", true) || form.contains("بخاخ", true) ||
                form.contains("sprey", true) -> "💨"
        form.contains("drop", true) || form.contains("قطرة", true) ||
                form.contains("damla", true) -> "💧"
        else -> "💊"
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }

    companion object {
        const val TAG = "scan_result"
        private const val ARG_NAME = "name"
        private const val ARG_STRENGTH = "strength"
        private const val ARG_FORM = "form"
        private const val ARG_INGREDIENT = "ingredient"
        private const val ARG_DESC = "desc"

        fun newInstance(
            name: String, strength: String?, form: String?,
            ingredient: String?, description: String?
        ) = ScanResultSheet().apply {
            arguments = bundleOf(
                ARG_NAME to name,
                ARG_STRENGTH to strength,
                ARG_FORM to form,
                ARG_INGREDIENT to ingredient,
                ARG_DESC to description
            )
        }
    }
}
