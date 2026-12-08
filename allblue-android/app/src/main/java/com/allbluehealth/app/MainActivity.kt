package com.allbluehealth.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.allbluehealth.app.ui.AllblueApp
import com.allbluehealth.app.ui.theme.AllblueTheme

class MainActivity : ComponentActivity() {
    private val pendingInvite = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureInviteIntent(intent)
        setContent {
            AllblueTheme {
                AllblueApp(
                    pendingInvite = pendingInvite.value,
                    onInviteConsumed = { pendingInvite.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureInviteIntent(intent)
    }

    private fun captureInviteIntent(intent: Intent?) {
        val data = intent?.data ?: return
        val code = data.getQueryParameter("code")
            ?: data.lastPathSegment?.takeIf { !it.equals("invite", ignoreCase = true) }
        if (!code.isNullOrBlank()) {
            pendingInvite.value = data.toString()
        }
    }
}
