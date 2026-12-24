package com.sirmamay.kernethalasv2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sirmamay.kernethalasv2.ui.GuidedCombatScreen
import com.sirmamay.kernethalasv2.ui.GuidedCombatViewModel
import com.sirmamay.kernethalasv2.ui.KerGuideTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KerGuideTheme {
                val vm: GuidedCombatViewModel = viewModel()
                GuidedCombatScreen(vm = vm)
            }
        }
    }
}