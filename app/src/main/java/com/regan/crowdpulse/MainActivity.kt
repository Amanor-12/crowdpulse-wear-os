package com.regan.crowdpulse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.regan.crowdpulse.ui.CrowdPulseRoute
import com.regan.crowdpulse.ui.theme.CrowdPulseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CrowdPulseTheme {
                CrowdPulseRoute()
            }
        }
    }
}
