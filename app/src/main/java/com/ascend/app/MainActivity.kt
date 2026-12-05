package com.ascend.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.ascend.app.ui.AppRoot
import com.ascend.app.ui.AppViewModel
import com.ascend.app.ui.theme.AscendTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            AscendTheme { AppRoot(vm) }
        }
    }

    override fun onResume() {
        super.onResume()
        // Pull fresh watch + screen-time data every time the app comes to the front.
        vm.refresh()
    }
}
