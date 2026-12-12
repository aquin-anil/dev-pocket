package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.security.configureAppCheck
import com.example.navigation.DevPocketApp
import com.example.ui.components.attemptAutoSignIn
import com.example.ui.theme.DevPocketTheme
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val mainViewModel: MainViewModel = viewModel()
            val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            val credentialManager = remember { CredentialManager.create(this@MainActivity) }

            LaunchedEffect(Unit) {
                attemptAutoSignIn(
                    context = this@MainActivity,
                    credentialManager = credentialManager,
                    onAuthSuccess = {},
                    onUnauthenticated = {},
                    scope = scope
                )
            }

            DevPocketTheme(
                themeMode = prefs.themeMode,
                accentColor = prefs.accentColor
            ) {
                DevPocketApp(mainViewModel = mainViewModel)
            }
        }
    }
}
