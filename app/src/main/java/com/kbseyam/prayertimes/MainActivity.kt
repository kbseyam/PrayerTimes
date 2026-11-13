package com.kbseyam.prayertimes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kbseyam.prayertimes.ui.theme.PrayerTimesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PrayerTimesTheme {
//                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding -> }
            }
        }
    }
}