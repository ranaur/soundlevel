package com.example.soundlevel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.soundlevel.ui.SoundLevelScreen
import com.example.soundlevel.ui.theme.SoundLevelTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SoundLevelTheme {
                SoundLevelScreen()
            }
        }
    }
}
