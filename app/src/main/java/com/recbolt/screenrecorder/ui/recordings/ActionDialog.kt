// File: app/src/main/java/com/recbolt/screenrecorder/ui/recordings/ActionDialog.kt
package com.recbolt.screenrecorder.ui.recordings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun ActionDialog(
    title: String,
    confirmButtonText: String,
    onConfirm: (String?) -> Unit,
    onDismiss: () -> Unit,
    showTextField: Boolean = false,
    initialTextFieldValue: String = ""
) {
    var textValue by remember { mutableStateOf(initialTextFieldValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            if (showTextField) {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    label = { Text("New name") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(if (showTextField) textValue else null)
                }
            ) {
                Text(confirmButtonText)
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}