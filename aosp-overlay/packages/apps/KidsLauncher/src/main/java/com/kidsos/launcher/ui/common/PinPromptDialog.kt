package com.kidsos.launcher.ui.common

import android.content.Context
import android.view.LayoutInflater
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.kidsos.launcher.R
import com.kidsos.launcher.data.security.PinHasher

/**
 * Material 3 bottom-sheet PIN keypad preserving existing PBKDF2 verification/setup logic.
 */
object PinPromptDialog {

    fun verifyOrSetup(
        context: Context,
        roleLabel: String,
        hasExistingPin: () -> Boolean,
        onSaveNewPin: (String) -> Unit,
        onVerifyPin: (String) -> Boolean,
        onSuccess: () -> Unit,
        onCancelled: (() -> Unit)? = null
    ) {
        if (!hasExistingPin()) {
            showSetupDialog(context, roleLabel, onSaveNewPin, onSuccess, onCancelled)
        } else {
            showKeypadSheet(
                context = context,
                title = "$roleLabel verification",
                subtitle = "Enter your $roleLabel PIN",
                isSetup = false,
                onSaveNewPin = onSaveNewPin,
                onVerifyPin = onVerifyPin,
                onSuccess = onSuccess,
                onCancelled = onCancelled
            )
        }
    }

    fun showSetupDialog(
        context: Context,
        roleLabel: String,
        onSaveNewPin: (String) -> Unit,
        onSuccess: () -> Unit,
        onCancelled: (() -> Unit)? = null
    ) {
        showKeypadSheet(
            context = context,
            title = "Set $roleLabel PIN",
            subtitle = "Create a 4–12 digit PIN (stored as a salted PBKDF2 hash)",
            isSetup = true,
            onSaveNewPin = onSaveNewPin,
            onVerifyPin = { false },
            onSuccess = onSuccess,
            onCancelled = onCancelled
        )
    }

    private fun showKeypadSheet(
        context: Context,
        title: String,
        subtitle: String,
        isSetup: Boolean,
        onSaveNewPin: (String) -> Unit,
        onVerifyPin: (String) -> Boolean,
        onSuccess: () -> Unit,
        onCancelled: (() -> Unit)?
    ) {
        val sheet = BottomSheetDialog(context)
        val view = LayoutInflater.from(context).inflate(R.layout.bottom_sheet_pin_keypad, null)
        sheet.setContentView(view)
        sheet.setCancelable(true)
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        sheet.behavior.skipCollapsed = true

        val tvTitle = view.findViewById<TextView>(R.id.tvPinTitle)
        val tvSubtitle = view.findViewById<TextView>(R.id.tvPinSubtitle)
        val tvDots = view.findViewById<TextView>(R.id.tvPinDots)
        val tvError = view.findViewById<TextView>(R.id.tvPinError)

        tvTitle.text = title
        tvSubtitle.text = subtitle

        var currentInput = ""
        var firstPinForSetup: String? = null
        var succeeded = false

        fun updateDots() {
            tvDots.text = if (currentInput.isEmpty()) "○ ○ ○ ○" else "•".repeat(currentInput.length)
        }
        updateDots()

        val digitIds = listOf(
            R.id.key0 to "0", R.id.key1 to "1", R.id.key2 to "2", R.id.key3 to "3",
            R.id.key4 to "4", R.id.key5 to "5", R.id.key6 to "6", R.id.key7 to "7",
            R.id.key8 to "8", R.id.key9 to "9"
        )
        for ((id, digit) in digitIds) {
            view.findViewById<MaterialButton>(id).setOnClickListener {
                if (currentInput.length < 12) {
                    currentInput += digit
                    tvError.text = ""
                    updateDots()
                }
            }
        }

        view.findViewById<MaterialButton>(R.id.keyBackspace).setOnClickListener {
            if (currentInput.isNotEmpty()) {
                currentInput = currentInput.dropLast(1)
                tvError.text = ""
                updateDots()
            }
        }

        view.findViewById<MaterialButton>(R.id.keyConfirm).setOnClickListener {
            if (isSetup) {
                val first = firstPinForSetup
                if (first == null) {
                    if (!PinHasher.isValidPinFormat(currentInput)) {
                        tvError.text = "Enter 4 to 12 digits"
                        return@setOnClickListener
                    }
                    firstPinForSetup = currentInput
                    currentInput = ""
                    tvTitle.text = "Confirm PIN"
                    tvSubtitle.text = "Re-enter your new PIN"
                    updateDots()
                } else {
                    if (currentInput != first) {
                        firstPinForSetup = null
                        currentInput = ""
                        tvTitle.text = title
                        tvSubtitle.text = subtitle
                        tvError.text = "PINs did not match. Try again."
                        updateDots()
                        return@setOnClickListener
                    }
                    onSaveNewPin(currentInput)
                    succeeded = true
                    sheet.dismiss()
                    onSuccess()
                }
            } else {
                if (onVerifyPin(currentInput)) {
                    succeeded = true
                    sheet.dismiss()
                    onSuccess()
                } else {
                    currentInput = ""
                    tvError.text = "Incorrect PIN"
                    updateDots()
                }
            }
        }

        view.findViewById<MaterialButton>(R.id.btnPinCancel).setOnClickListener {
            sheet.dismiss()
        }

        sheet.setOnDismissListener {
            if (!succeeded) {
                onCancelled?.invoke()
            }
        }

        sheet.show()
    }
}
