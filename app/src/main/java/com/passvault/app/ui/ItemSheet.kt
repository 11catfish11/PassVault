@file:OptIn(ExperimentalMaterial3Api::class)

package com.passvault.app.ui

import android.text.format.DateUtils
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.passvault.app.data.Categorizer
import com.passvault.app.data.Category
import com.passvault.app.data.VaultItem
import com.passvault.app.ui.theme.Amber
import com.passvault.app.util.Passwords
import kotlin.math.roundToInt

@Composable
fun DetailSheet(
    item: VaultItem,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleStar: () -> Unit,
    onCopy: (label: String, value: String) -> Unit,
) {
    var revealed by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(item.category, size = 44.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title.ifBlank { "Untitled" },
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (item.automatic) {
                            "Auto-filed in ${item.category.label}"
                        } else {
                            "Filed in ${item.category.label} by hand"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onToggleStar, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (item.favorite) {
                            Icons.Rounded.Star
                        } else {
                            Icons.Rounded.StarBorder
                        },
                        contentDescription = if (item.favorite) "Remove the star" else "Star this login",
                        tint = if (item.favorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            DetailRow(
                label = "Email or username",
                value = item.username.ifBlank { "—" },
                trailing = {
                    if (item.username.isNotBlank()) {
                        IconButton(onClick = { onCopy("Username", item.username) }) {
                            Icon(Icons.Rounded.ContentCopy, "Copy the username", Modifier.size(19.dp))
                        }
                    }
                },
            )

            DetailRow(
                label = "Password",
                value = when {
                    item.password.isEmpty() -> "No password saved"
                    revealed -> item.password
                    else -> "••••••••••"
                },
                monospace = item.password.isNotEmpty(),
                trailing = {
                    if (item.password.isNotEmpty()) {
                        IconButton(onClick = { revealed = !revealed }) {
                            Icon(
                                imageVector = if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (revealed) "Hide the password" else "Show the password",
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        IconButton(onClick = { onCopy("Password", item.password) }) {
                            Icon(Icons.Rounded.ContentCopy, "Copy the password", Modifier.size(19.dp))
                        }
                    }
                },
            )

            if (item.url.isNotBlank()) {
                DetailRow(
                    label = "Website",
                    value = item.url,
                    trailing = {
                        IconButton(onClick = { onCopy("Website", item.url) }) {
                            Icon(Icons.Rounded.ContentCopy, "Copy the website", Modifier.size(19.dp))
                        }
                    },
                )
            }

            if (item.notes.isNotBlank()) {
                DetailRow(label = "Notes", value = item.notes)
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Changed " + DateUtils.getRelativeTimeSpanString(
                    item.updatedAt,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS,
                ).toString().lowercase(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onCopy("Password", item.password) },
                    enabled = item.password.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy password")
                }
                OutlinedButton(onClick = onEdit, modifier = Modifier.height(50.dp)) {
                    Text("Edit")
                }
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.size(50.dp),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Delete this login",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
fun EditorSheet(
    existing: VaultItem,
    isNew: Boolean,
    defaultLength: Int,
    onDismiss: () -> Unit,
    onSave: (VaultItem) -> Unit,
) {
    var title by remember { mutableStateOf(existing.title) }
    var username by remember { mutableStateOf(existing.username) }
    var password by remember { mutableStateOf(existing.password) }
    var url by remember { mutableStateOf(existing.url) }
    var notes by remember { mutableStateOf(existing.notes) }
    var manual by remember { mutableStateOf(if (existing.automatic) null else existing.category) }
    var revealed by remember { mutableStateOf(false) }
    var suggesting by remember { mutableStateOf(false) }

    val detected = remember(title, username, url, notes) {
        Categorizer.classify(title, username, url, notes)
    }
    val shown = manual ?: detected
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = if (isNew) "New login" else "Edit login",
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Type the site and the password. The folder is picked for you.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Site or app") },
                placeholder = { Text("Netflix, Barclays, GitHub…") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Folder",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(10.dp))
                CategoryPicker(
                    shown = shown,
                    automatic = manual == null,
                    onPick = { manual = it },
                )
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Email or username") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = if (revealed) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next,
                ),
                trailingIcon = {
                    Row {
                        IconButton(onClick = { revealed = !revealed }) {
                            Icon(
                                imageVector = if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (revealed) "Hide the password" else "Show the password",
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        IconButton(onClick = { suggesting = !suggesting }) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Suggest a password",
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            if (password.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                StrengthMeter(Passwords.strengthOf(password))
            }

            if (suggesting) {
                Spacer(Modifier.height(10.dp))
                PasswordSuggestion(
                    startLength = defaultLength,
                    onUse = {
                        password = it
                        revealed = true
                        suggesting = false
                    },
                )
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("Website") },
                placeholder = { Text("example.com") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                minLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    onSave(
                        existing.copy(
                            title = title.trim(),
                            username = username.trim(),
                            password = password,
                            url = url.trim(),
                            notes = notes.trim(),
                            category = shown,
                            automatic = manual == null,
                        ),
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(if (isNew) "Save login" else "Save changes")
            }
        }
    }
}

@Composable
private fun CategoryPicker(
    shown: Category,
    automatic: Boolean,
    onPick: (Category?) -> Unit,
) {
    var open by remember { mutableStateOf(false) }

    Box {
        AssistChip(
            onClick = { open = true },
            label = {
                Crossfade(
                    targetState = shown,
                    animationSpec = tween(200),
                    label = "folder-label",
                ) { category ->
                    Text(if (automatic) "${category.label} · auto" else category.label)
                }
            },
            leadingIcon = {
                Icon(
                    imageVector = shown.icon,
                    contentDescription = null,
                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                    tint = shown.accent,
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = "Change the folder",
                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                )
            },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Pick it automatically") },
                onClick = {
                    onPick(null)
                    open = false
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
            )
            HorizontalDivider()
            Category.entries.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category.label) },
                    onClick = {
                        onPick(category)
                        open = false
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = category.icon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = category.accent,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun PasswordSuggestion(startLength: Int, onUse: (String) -> Unit) {
    var length by remember { mutableStateOf(startLength.toFloat()) }
    var upper by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(true) }
    var shuffle by remember { mutableStateOf(0) }

    val suggestion = remember(length, upper, digits, symbols, shuffle) {
        Passwords.generate(length.roundToInt(), upper, digits, symbols)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(14.dp),
    ) {
        Text(
            text = suggestion,
            style = MaterialTheme.typography.bodyLarge,
            fontFamily = FontFamily.Monospace,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${length.roundToInt()} characters · nothing is stored until you save",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = length,
            onValueChange = { length = it },
            valueRange = 10f..32f,
            steps = 21,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = upper,
                onClick = { upper = !upper },
                label = { Text("A–Z") },
            )
            FilterChip(
                selected = digits,
                onClick = { digits = !digits },
                label = { Text("0–9") },
            )
            FilterChip(
                selected = symbols,
                onClick = { symbols = !symbols },
                label = { Text("!@#") },
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { shuffle += 1 }) {
                Text("Another")
            }
            Button(onClick = { onUse(suggestion) }) {
                Text("Use this")
            }
        }
    }
}

@Composable
private fun StrengthMeter(strength: Passwords.Strength) {
    val color = when (strength) {
        Passwords.Strength.Strong, Passwords.Strength.Good -> MaterialTheme.colorScheme.primary
        Passwords.Strength.Fair -> Amber
        else -> MaterialTheme.colorScheme.error
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(4) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(
                            if (index < strength.filled) {
                                color
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ),
                )
            }
        }
        if (strength.hint.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${strength.label} · ${strength.hint}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    monospace: Boolean = false,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = if (monospace) FontFamily.Monospace else null,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
    }
}
