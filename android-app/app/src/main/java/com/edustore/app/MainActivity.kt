package com.edustore.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edustore.app.core.designsystem.EduStoreTheme
import com.edustore.app.ui.EduStoreViewModel
import com.edustore.app.ui.navigation.EduStoreNavHost
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: EduStoreViewModel = hiltViewModel()
            val darkMode by vm.darkMode.collectAsStateWithLifecycle()
            EduStoreTheme(darkTheme = darkMode) {
                EduStoreNavHost(viewModel = vm)
            }
        }
    }
}
