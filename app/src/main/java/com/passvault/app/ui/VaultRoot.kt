package com.passvault.app.ui

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.passvault.app.data.VaultItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Holds the three pieces the app is made of: the lock, the list, and whichever
 * sheet is open over it. Copying always goes through [copy], so every password put
 * on the clipboard is taken back off it again.
 */
@Composable
fun VaultRoot(viewModel: VaultViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val locked by viewModel.locked.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var editor by remember { mutableStateOf<VaultItem?>(null) }
    var detail by remember { mutableStateOf<VaultItem?>(null) }
    var pendingDelete by remember { mutableStateOf<VaultItem?>(null) }

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.lock()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    fun copy(label: String, value: String) {
        if (value.isEmpty()) return
        clipboard.setText(AnnotatedString(value))
        scope.launch {
            snackbarHostState.showSnackbar("$label copied — taken back in 30 seconds")
        }
        scope.launch {
            delay(30_000)
            if (clipboard.getText()?.text == value) {
                clipboard.setText(AnnotatedString(""))
            }
        }
    }

    if (locked) {
        LockScreen(onUnlock = viewModel::unlock)
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editor = viewModel.draft() },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New password") },
            )
        },
    ) { inner ->
        VaultScreen(
            state = state,
            modifier = Modifier.padding(inner),
            onSearch = viewModel::search,
            onFilter = viewModel::filter,
            onAdd = { editor = viewModel.draft() },
            onOpen = { detail = it },
            onCopy = ::copy,
            onLock = viewModel::lock,
        )
    }

    editor?.let { draft ->
        EditorSheet(
            existing = draft,
            isNew = viewModel.isNew(draft),
            onDismiss = { editor = null },
            onSave = { saved ->
                val category = viewModel.save(saved)
                editor = null
                detail = null
                scope.launch {
                    snackbarHostState.showSnackbar("Saved in ${category.label}")
                }
            },
        )
    }

    detail?.let { open ->
        val current = state.items.firstOrNull { it.id == open.id }
        if (current != null) {
            DetailSheet(
                item = current,
                onDismiss = { detail = null },
                onEdit = {
                    detail = null
                    editor = current
                },
                onDelete = { pendingDelete = current },
                onCopy = ::copy,
            )
        }
    }

    pendingDelete?.let { doomed ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${doomed.title}?") },
            text = { Text("It leaves the vault on this phone. You can undo right after.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        detail = null
                        val removed = viewModel.delete(doomed.id)
                        if (removed != null) {
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "${removed.title} deleted",
                                    actionLabel = "Undo",
                                    withDismissAction = true,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.restore(removed)
                                }
                            }
                        }
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Keep it")
                }
            },
        )
    }
}

@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    val context = LocalContext.current
    var note by remember { mutableStateOf<String?>(null) }

    val unlock: () -> Unit = {
        val activity = context.findActivity()
        val allowed = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

        if (activity == null ||
            BiometricManager.from(activity).canAuthenticate(allowed) != BiometricManager.BIOMETRIC_SUCCESS
        ) {
            // No screen lock on this phone: never trap someone out of their own vault.
            note = "Add a screen lock in Settings so this vault can ask for it."
            onUnlock()
        } else {
            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        onUnlock()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        note = errString.toString()
                    }
                },
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock PassVault")
                .setSubtitle("Confirm it's you to open your passwords")
                .setAllowedAuthenticators(allowed)
                .build()
            prompt.authenticate(info)
        }
    }

    LaunchedEffect(Unit) { unlock() }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Text("PassVault", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Your passwords stay on this phone, sealed with a key it keeps.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = unlock,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text("Unlock")
            }
            note?.let { message ->
                Spacer(Modifier.height(16.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun Context.findActivity(): FragmentActivity? {
    var current: Context? = this
    while (current != null) {
        if (current is FragmentActivity) return current
        current = (current as? ContextWrapper)?.baseContext
    }
    return null
}
