package com.passvault.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.passvault.app.ui.VaultRoot
import com.passvault.app.ui.theme.PassVaultTheme

/**
 * A [FragmentActivity] rather than a plain ComponentActivity because the vault is
 * opened with [androidx.biometric.BiometricPrompt], which needs the Fragment host.
 */
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PassVaultTheme {
                VaultRoot()
            }
        }
    }
}
