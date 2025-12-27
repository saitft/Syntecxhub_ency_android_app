package com.syntecxhub.encryptedchat.ui

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.widget.EditText
import androidx.fragment.app.DialogFragment

class NewChatDialogFragment(
    private val onContactNameEntered: (String) -> Unit
) : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val editText = EditText(requireContext()).apply {
            hint = "Enter contact name"
        }

        return AlertDialog.Builder(requireContext())
            .setTitle("New Chat")
            .setView(editText)
            .setPositiveButton("Create") { _, _ ->
                val contactName = editText.text.toString().trim()
                if (contactName.isNotEmpty()) {
                    onContactNameEntered(contactName)
                }
            }
            .setNegativeButton("Cancel", null)
            .create()
    }
}
