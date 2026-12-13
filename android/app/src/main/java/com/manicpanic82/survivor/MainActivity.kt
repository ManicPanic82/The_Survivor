package com.manicpanic82.survivor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.manicpanic82.survivor.ui.SurvivorApp
import com.manicpanic82.survivor.ui.theme.SurvivorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SurvivorTheme {
                SurvivorApp()
            }
        }
    }
}
