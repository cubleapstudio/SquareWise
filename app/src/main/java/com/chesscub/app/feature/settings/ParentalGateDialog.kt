package com.chesscub.app.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/**
 * Google Play Families Policy compliant Parental Gate protecting IAPs and external/parent screens.
 */
@Composable
fun ParentalGateDialog(
    onPassed: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (a, b) = remember {
        val first = Random.nextInt(4, 10)
        val second = Random.nextInt(3, 9)
        first to second
    }
    var answerText by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Grown-Ups Only",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column {
                Text("Please solve this quick math check to continue:")
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "What is $a × $b ?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = answerText,
                    onValueChange = {
                        answerText = it.filter { ch -> ch.isDigit() }
                        showError = false
                    },
                    label = { Text("Answer") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = showError,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parental_gate_input"),
                )
                if (showError) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Not quite — try again!",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (answerText.trim().toIntOrNull() == a * b) {
                        onPassed()
                    } else {
                        showError = true
                    }
                },
                modifier = Modifier.testTag("parental_gate_confirm"),
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
