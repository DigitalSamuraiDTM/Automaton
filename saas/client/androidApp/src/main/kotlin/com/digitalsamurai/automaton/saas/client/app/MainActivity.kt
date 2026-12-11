package com.digitalsamurai.automaton.saas.client.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf

class MainActivity : ComponentActivity() {
    private val deepLink = mutableStateOf<String?>(null)

    /** Отображает общее приложение с URL из launcher или внешнего web link. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deepLink.value = intent?.dataString
        setContent {
            App(initialDeepLink = deepLink.value)
        }
    }

    /** Передаёт в общий каркас web link, полученный во время работы Activity. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLink.value = intent.dataString
    }
}
