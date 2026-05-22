package com.example.threadkeystores

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.threadkeystores.data.ThemeMode
import com.example.threadkeystores.data.ThemePreferenceStore
import com.example.threadkeystores.ui.theme.ThreadKeystoresTheme

class MainActivity : ComponentActivity() {

    lateinit var intentSenderLauncher: ActivityResultLauncher<IntentSenderRequest>
    var onIntentResult: ((ActivityResult) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        intentSenderLauncher = registerForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) { result ->
            onIntentResult?.invoke(result)
        }

        val themeStore = ThemePreferenceStore(this)

        setContent {
            var themeMode by remember { mutableStateOf(themeStore.get()) }
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            ThreadKeystoresTheme(darkTheme = darkTheme) {
                ThreadApp(
                    activity = this,
                    themeMode = themeMode,
                    onThemeModeChange = { newMode ->
                        themeMode = newMode
                        themeStore.set(newMode)
                    },
                )
            }
        }
    }
}
