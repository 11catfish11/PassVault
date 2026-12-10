package com.passvault.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.passvault.app.ui.VaultRoot

/**
 * A [FragmentActivity] rather than a plain ComponentActivity because the vault is
 * opened with [androidx.biometric.BiometricPrompt], which needs the Fragment host.
 */
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keeps the vault out of screenshots and out of the recent-apps picture.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE,
        )

        enableEdgeToEdge()
        setContent {
            VaultRoot()
        }
    }
}
