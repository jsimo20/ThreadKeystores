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

        setContent {
            ThreadKeystoresTheme {
                ThreadApp(activity = this)
            }
        }
    }
}
