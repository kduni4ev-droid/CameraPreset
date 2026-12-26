package com.kduni4ev.camerapreset

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kduni4ev.camerapreset.ui.CameraScreen
import com.kduni4ev.camerapreset.ui.theme.CameraPresetTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CameraPresetTheme {
                CameraScreen()
            }
        }
    }
}
