package com.lunarentertainment.lunartuya

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lunarentertainment.lunartuya.data.googlehome.GoogleHomeGateway
import com.lunarentertainment.lunartuya.ui.LunarTuyaApp
import com.lunarentertainment.lunartuya.ui.theme.LunarTuyaTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var googleHomeGateway: GoogleHomeGateway

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        googleHomeGateway.registerActivity(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            LunarTuyaTheme {
                LunarTuyaApp()
            }
        }
    }
}
