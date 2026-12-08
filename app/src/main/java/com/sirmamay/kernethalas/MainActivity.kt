package com.sirmamay.kernethalas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sirmamay.kernethalas.ui.KerNethalasViewModel
import com.sirmamay.kernethalas.ui.MainScreen
import com.sirmamay.kernethalas.ui.theme.KerNethalasTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KerNethalasTheme {
                val vm: KerNethalasViewModel = viewModel()
                MainScreen(viewModel = vm)
            }
        }
    }
}