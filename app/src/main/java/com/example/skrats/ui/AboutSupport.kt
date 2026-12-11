package com.example.skrats.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp

// Creator and donation details shown in the About / thank-you dialogs.
private const val CREATOR_NAME = "Ivan Estopa Perez"
private const val FACEBOOK_URL = "https://www.facebook.com/dako.oten.1234"
private const val GCASH_NUMBER = "09512480815"
private const val GCASH_DISPLAY = "0951 248 0815"

private const val COFFEE = "\u2615"

// Launch counter for the one-time thank-you dialog.
private const val PREFS_NAME = "skrats_prefs"
private const val KEY_LAUNCH_COUNT = "launch_count"
private const val KEY_THANKS_SHOWN = "thanks_shown"
private const val THANKS_AFTER_LAUNCHES = 5

/**
 * Records one app launch. Returns true exactly once in the app's lifetime:
 * on the launch that reaches [THANKS_AFTER_LAUNCHES].
 */
fun recordLaunchAndShouldThank(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val count = prefs.getInt(KEY_LAUNCH_COUNT, 0) + 1
    val alreadyShown = prefs.getBoolean(KEY_THANKS_SHOWN, false)
    val shouldThank = count >= THANKS_AFTER_LAUNCHES && !alreadyShown
    prefs.edit()
        .putInt(KEY_LAUNCH_COUNT, count)
        .putBoolean(KEY_THANKS_SHOWN, alreadyShown || shouldThank)
        .apply()
    return shouldThank
}

/**
 * Credit and donation info. Opened by long-pressing the Pen/Eraser label,
 * so the drawing UI gets no extra buttons.
 */
@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("About Skrats") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Skrats is free to use. Made by $CREATOR_NAME.")
                Text("If you like it and want to buy me a coffee $COFFEE, you can send a donation via GCash:")
                Text(GCASH_DISPLAY, style = MaterialTheme.typography.titleLarge)
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("GCash number", GCASH_NUMBER))
                        Toast.makeText(context, "GCash number copied", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Copy GCash number")
                }
                OutlinedButton(
                    onClick = { runCatching { uriHandler.openUri(FACEBOOK_URL) } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Visit my Facebook")
                }
                Text("Donations are optional. Thank you for using Skrats!")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

/**
 * Shown once, after the 5th launch. "Support" leads to the About dialog.
 */
@Composable
fun ThankYouDialog(onSupport: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enjoying Skrats?") },
        text = {
            Text("Skrats is free. If it helps you, you can support me with a coffee $COFFEE through GCash.")
        },
        confirmButton = {
            TextButton(onClick = onSupport) { Text("Support") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Maybe later") }
        }
    )
}
