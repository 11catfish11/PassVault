@file:OptIn(ExperimentalMaterial3Api::class)

package com.passvault.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.passvault.app.BuildConfig
import com.passvault.app.data.CrashLog
import com.passvault.app.data.Settings
import com.passvault.app.data.SortOrder
import com.passvault.app.data.ThemeMode
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class Action { Save, Restore }

@Composable
fun SettingsScreen(
    settings: Settings,
    logins: Int,
    starred: Int,
    bytes: Long,
    unreadable: Boolean,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState,
    onTheme: (ThemeMode) -> Unit,
    onSort: (SortOrder) -> Unit,
    onAutoLock: (Int) -> Unit,
    onClipboard: (Int) -> Unit,
    onDefaultLength: (Int) -> Unit,
    onBackup: suspend (Uri, CharArray) -> BackupResult,
    onRestore: suspend (Uri, CharArray) -> BackupResult,
    onErase: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val crashLog = remember(context) { CrashLog(context) }
    var crash by remember { mutableStateOf(crashLog.read()) }

    // The file is picked first and the passphrase asked after, so nothing has to
    // be held while the phone's own file picker is in front of the app.
    var picked by remember { mutableStateOf<Uri?>(null) }
    var asking by remember { mutableStateOf<Action?>(null) }
    var erasing by remember { mutableStateOf(false) }

    val createFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) {
            picked = uri
            asking = Action.Save
        }
    }

    val readFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            picked = uri
            asking = Action.Restore
        }
    }

    fun start(action: Action) {
        val opened = runCatching {
            when (action) {
                Action.Save -> createFile.launch("PassVault-${stamp()}.backup")
                Action.Restore -> readFile.launch(arrayOf("*/*"))
            }
        }
        if (opened.isFailure) {
            scope.launch {
                snackbarHostState.showSnackbar("This phone has no file picker to open")
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item {
            Column(
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
            ) {
                Text(text = "Settings", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME} · on this phone only",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (unreadable) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "The vault on this phone can't be read",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "The key that sealed it is gone, which happens after a reset or a move to a new phone. Restore a backup below to bring the logins back.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { start(Action.Restore) }) {
                            Text("Restore a backup")
                        }
                    }
                }
            }
        }

        item { GroupTitle("Look and feel") }
        item {
            ChoiceRow(
                icon = Icons.Rounded.Palette,
                title = "Theme",
                current = settings.theme,
                options = ThemeMode.entries,
                label = { it.label },
                onPick = onTheme,
            )
        }
        item {
            ChoiceRow(
                icon = Icons.Rounded.Sort,
                title = "Order of the vault",
                current = settings.sort,
                options = SortOrder.entries,
                label = { it.label },
                onPick = onSort,
            )
        }

        item { GroupTitle("Security") }
        item {
            ChoiceRow(
                icon = Icons.Rounded.Timer,
                title = "Lock after leaving",
                current = settings.autoLockSeconds,
                options = listOf(0, 30, 60, 300, 900),
                label = ::autoLockLabel,
                onPick = onAutoLock,
            )
        }
        item {
            ChoiceRow(
                icon = Icons.Rounded.ContentPaste,
                title = "Take passwords off the clipboard",
                current = settings.clipboardSeconds,
                options = listOf(15, 30, 60, 0),
                label = ::clipboardLabel,
                onPick = onClipboard,
            )
        }

        item { GroupTitle("Passwords") }
        item {
            LengthRow(length = settings.defaultLength, onLength = onDefaultLength)
        }

        item { GroupTitle("Backup") }
        item {
            SettingRow(
                icon = Icons.Rounded.Backup,
                title = "Save a backup",
                value = when (val last = settings.lastBackupAt) {
                    0L -> "Never yet · a file you can keep anywhere"
                    else -> "Last on " + SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(last))
                },
                onClick = { start(Action.Save) },
            )
        }
        item {
            SettingRow(
                icon = Icons.Rounded.Restore,
                title = "Restore a backup",
                value = "Replaces every login on this phone",
                onClick = { start(Action.Restore) },
            )
        }

        item { GroupTitle("This vault") }
        item {
            SettingRow(
                icon = Icons.Rounded.Lock,
                title = "Logins saved",
                value = when {
                    logins == 0 -> "Nothing yet"
                    logins == 1 -> "1 login"
                    else -> "$logins logins"
                },
            )
        }
        item {
            SettingRow(
                icon = Icons.Rounded.Star,
                title = "Starred",
                value = if (starred == 0) "None" else "$starred of $logins",
            )
        }
        item {
            SettingRow(
                icon = Icons.Rounded.Storage,
                title = "The vault file",
                value = sizeOf(bytes),
            )
        }

        crash?.let { trace ->
            item { GroupTitle("What went wrong") }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "The last crash, word for word",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(Modifier.height(6.dp))
                        SelectionContainer {
                            Text(
                                text = trace.take(1500),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = {
                                crashLog.clear()
                                crash = null
                            },
                        ) {
                            Text("Clear it")
                        }
                    }
                }
            }
        }

        item { GroupTitle("Danger zone") }
        item {
            SettingRow(
                icon = Icons.Rounded.Delete,
                title = "Erase the vault",
                value = "Removes every login from this phone",
                tint = MaterialTheme.colorScheme.error,
                onClick = { erasing = true },
            )
        }
    }

    asking?.let { chosen ->
        PassphraseDialog(
            saving = chosen == Action.Save,
            onDismiss = { asking = null },
            onConfirm = { passphrase ->
                asking = null
                val uri = picked
                if (uri == null) {
                    return@PassphraseDialog
                }
                scope.launch {
                    val result = when (chosen) {
                        Action.Save -> onBackup(uri, passphrase)
                        Action.Restore -> onRestore(uri, passphrase)
                    }
                    val message = when {
                        result is BackupResult.Done && chosen == Action.Save ->
                            "Backup saved · ${result.count} logins"
                        result is BackupResult.Done ->
                            "Restored ${result.count} logins"
                        result is BackupResult.WrongPassphrase ->
                            "That passphrase does not open this backup"
                        result is BackupResult.Failed -> result.reason
                        else -> "Done"
                    }
                    snackbarHostState.showSnackbar(message)
                }
            },
        )
    }

    if (erasing) {
        AlertDialog(
            onDismissRequest = { erasing = false },
            title = { Text("Erase every login?") },
            text = { Text("The vault on this phone is removed for good. Save a backup first if you might want it back.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        erasing = false
                        onErase()
                        scope.launch { snackbarHostState.showSnackbar("The vault is empty") }
                    },
                ) {
                    Text("Erase", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { erasing = false }) {
                    Text("Keep it")
                }
            },
        )
    }
}

@Composable
private fun GroupTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 6.dp),
    )
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    value: String,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: (() -> Unit)? = null,
) {
    val base = Modifier.fillMaxWidth()
    val clickable = if (onClick == null) base else base.clickable { onClick() }

    Row(
        modifier = clickable.padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = tint)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (value.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

@Composable
private fun <T> ChoiceRow(
    icon: ImageVector,
    title: String,
    current: T,
    options: List<T>,
    label: (T) -> String,
    onPick: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }

    Box {
        SettingRow(
            icon = icon,
            title = title,
            value = label(current),
            onClick = { open = true },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(label(option)) },
                    onClick = {
                        onPick(option)
                        open = false
                    },
                    trailingIcon = {
                        if (option == current) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun LengthRow(length: Int, onLength: (Int) -> Unit) {
    var shown by remember(length) { mutableStateOf(length.toFloat()) }

    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Password,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(16.dp))
            Text(
                text = "Suggested length",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = shown.roundToInt().toString(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = shown,
            onValueChange = { shown = it },
            onValueChangeFinished = { onLength(shown.roundToInt()) },
            valueRange = 10f..32f,
            steps = 21,
        )
    }
}

@Composable
private fun PassphraseDialog(
    saving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (CharArray) -> Unit,
) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var reveal by remember { mutableStateOf(false) }

    val longEnough = first.length >= 8
    val matching = !saving || first == second

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (saving) "Lock the backup" else "Open the backup") },
        text = {
            Column {
                Text(
                    text = if (saving) {
                        "This passphrase seals the file. Nothing else opens it, not even PassVault, so keep it somewhere you trust."
                    } else {
                        "Type the passphrase that was given to this backup when it was saved."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = first,
                    onValueChange = { first = it },
                    label = { Text("Passphrase") },
                    singleLine = true,
                    visualTransformation = if (reveal) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { reveal = !reveal }) {
                            Icon(
                                imageVector = if (reveal) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (reveal) "Hide it" else "Show it",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (saving) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = second,
                        onValueChange = { second = it },
                        label = { Text("Type it again") },
                        singleLine = true,
                        visualTransformation = if (reveal) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        isError = second.isNotEmpty() && first != second,
                        supportingText = {
                            if (second.isNotEmpty() && first != second) {
                                Text("The two do not match")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (!longEnough) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Eight characters or more.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(first.toCharArray()) },
                enabled = longEnough && matching,
            ) {
                Text(if (saving) "Save" else "Open")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

private fun autoLockLabel(seconds: Int): String = when (seconds) {
    0 -> "As soon as I leave"
    30 -> "After 30 seconds"
    60 -> "After a minute"
    300 -> "After 5 minutes"
    else -> "After 15 minutes"
}

private fun clipboardLabel(seconds: Int): String = when (seconds) {
    0 -> "Never"
    60 -> "After a minute"
    else -> "After $seconds seconds"
}

private fun sizeOf(bytes: Long): String = when {
    bytes <= 0L -> "Empty"
    bytes < 1024L -> "$bytes bytes"
    else -> "${bytes / 1024L} KB"
}

private fun stamp(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
