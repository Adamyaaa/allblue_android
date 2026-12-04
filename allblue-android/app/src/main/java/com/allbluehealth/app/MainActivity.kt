package com.allbluehealth.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.allbluehealth.app.ui.AllblueApp
import com.allbluehealth.app.ui.theme.AllblueTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AllblueTheme {
                AllblueApp()
            }
        }
    }
}
