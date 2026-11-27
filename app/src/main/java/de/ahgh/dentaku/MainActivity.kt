package de.ahgh.dentaku

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import de.ahgh.dentaku.ui.CalculatorScreen
import de.ahgh.dentaku.ui.DentakuTheme

class MainActivity : ComponentActivity() {
    private val vm: CalcViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val settings by vm.controller.settings.collectAsState()
            val dark = settings.isDark(isSystemInDarkTheme())
            // Statusleisten-Symbole passend zum gewählten (nicht nur System-)Modus
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            DentakuTheme(dark = dark, palette = settings.palette) {
                CalculatorScreen(vm, settings, dark)
            }
        }
    }
}
