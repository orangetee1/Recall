package com.orangetee.recall

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.orangetee.recall.ui.RecallNavHost
import com.orangetee.recall.ui.theme.RecallTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RecallTheme {
                RecallNavHost((application as RecallApplication).container)
            }
        }
    }
}
