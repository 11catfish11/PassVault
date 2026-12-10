@file:OptIn(ExperimentalMaterial3Api::class)

package com.passvault.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.passvault.app.data.Category
import com.passvault.app.data.SortOrder
import com.passvault.app.data.VaultItem

@Composable
fun VaultScreen(
    state: VaultState,
    sort: SortOrder,
    modifier: Modifier = Modifier,
    onSearch: (String) -> Unit,
    onFilter: (Category?) -> Unit,
    onStarredOnly: (Boolean) -> Unit,
    onSort: (SortOrder) -> Unit,
    onAdd: () -> Unit,
    onOpen: (VaultItem) -> Unit,
    onCopy: (label: String, value: String) -> Unit,
    onLock: () -> Unit,
) {
    val filter = state.filter
    LaunchedEffect(state.items.size, filter) {
        if (filter != null && state.countOf(filter) == 0) onFilter(null)
    }

    Column(modifier = modifier.fillMaxSize()) {
        Header(
            saved = state.items.size,
            starred = state.starred,
            sort = sort,
            onSort = onSort,
            onLock = onLock,
        )

        if (state.unreadable) {
            UnreadableNote()
        }

        OutlinedTextField(
            value = state.query,
            onValueChange = onSearch,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            placeholder = { Text("Search logins") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { onSearch("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = CircleShape,
        )

        FilterRow(
            folders = state.foldersInUse,
            selected = filter,
            starredOnly = state.starredOnly,
            starred = state.starred,
            countOf = state::countOf,
            onFilter = onFilter,
            onStarredOnly = onStarredOnly,
        )

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }

                state.items.isEmpty() -> EmptyVault(onAdd = onAdd)

                state.filtered.isEmpty() -> NoMatches(
                    query = state.search,
                    starredOnly = state.starredOnly,
                    onClear = {
                        onSearch("")
                        onFilter(null)
                        onStarredOnly(false)
                    },
                )

                else -> VaultList(
                    sections = state.sections(sort),
                    onOpen = onOpen,
                    onCopy = onCopy,
                )
            }
        }
    }
}

@Composable
private fun Header(
    saved: Int,
    starred: Int,
    sort: SortOrder,
    onSort: (SortOrder) -> Unit,
    onLock: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = "Vault", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = summaryOf(saved, starred),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SortButton(sort = sort, onSort = onSort)
        IconButton(onClick = onLock, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Lock the vault",
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun summaryOf(saved: Int, starred: Int): String = when {
    saved == 0 -> "Add one and it files itself"
    saved == 1 -> "1 login · filed automatically"
    starred == 0 -> "$saved logins · filed automatically"
    else -> "$saved logins · $starred starred"
}

@Composable
private fun SortButton(sort: SortOrder, onSort: (SortOrder) -> Unit) {
    var open by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Rounded.Sort,
                contentDescription = "Sort: ${sort.label}",
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SortOrder.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        onSort(option)
                        open = false
                    },
                    trailingIcon = {
                        if (option == sort) {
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
private fun FilterRow(
    folders: List<Category>,
    selected: Category?,
    starredOnly: Boolean,
    starred: Int,
    countOf: (Category) -> Int,
    onFilter: (Category?) -> Unit,
    onStarredOnly: (Boolean) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "all") {
            FilterChip(
                selected = selected == null && !starredOnly,
                onClick = {
                    onFilter(null)
                    onStarredOnly(false)
                },
                label = { Text("All") },
            )
        }
        item(key = "starred") {
            FilterChip(
                selected = starredOnly,
                onClick = { onStarredOnly(!starredOnly) },
                label = { Text(if (starred > 0) "Starred $starred" else "Starred") },
                leadingIcon = {
                    Icon(
                        imageVector = if (starredOnly) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                        tint = if (starredOnly) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                },
            )
        }
        items(folders, key = { it.name }) { category ->
            FilterChip(
                selected = selected == category,
                onClick = { onFilter(if (selected == category) null else category) },
                label = { Text("${category.label} ${countOf(category)}") },
                leadingIcon = {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                        tint = category.accent,
                    )
                },
            )
        }
    }
}

@Composable
private fun VaultList(
    sections: List<CategorySection>,
    onOpen: (VaultItem) -> Unit,
    onCopy: (label: String, value: String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 120.dp),
    ) {
        sections.forEach { section ->
            val category = section.category
            item(key = "group-${category?.name ?: "flat"}") {
                Column {
                    if (category != null) {
                        SectionHeader(category = category, count = section.items.size)
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            section.items.forEachIndexed { index, item ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 68.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                    )
                                }
                                ItemRow(
                                    item = item,
                                    showCategory = category == null,
                                    onClick = { onOpen(item) },
                                    onCopy = { onCopy("Password", item.password) },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(category: Category, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(category.accent),
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = category.label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
    }
}

@Composable
private fun ItemRow(
    item: VaultItem,
    showCategory: Boolean,
    onClick: () -> Unit,
    onCopy: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryTile(item.category, size = 42.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.title.ifBlank { "Untitled" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (item.favorite) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Starred",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = if (showCategory) {
                    "${item.subtitle} · ${item.category.label}"
                } else {
                    item.subtitle
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = onCopy,
            enabled = item.password.isNotEmpty(),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy the password for ${item.title}",
                modifier = Modifier.size(19.dp),
                tint = if (item.password.isEmpty()) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
fun CategoryBadge(category: Category, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(category.accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = category.icon,
            contentDescription = null,
            modifier = Modifier.size(size * 0.5f),
            tint = category.accent,
        )
    }
}

@Composable
private fun CategoryTile(category: Category, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(category.accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = category.icon,
            contentDescription = null,
            modifier = Modifier.size(size * 0.48f),
            tint = category.accent,
        )
    }
}

@Composable
private fun EmptyVault(onAdd: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                modifier = Modifier.size(34.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Nothing saved yet",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Type the site and the password. PassVault reads them and files the login under the right category — you never make folders.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAdd, modifier = Modifier.height(48.dp)) {
            Text("Add your first password")
        }
    }
}

@Composable
private fun NoMatches(query: String, starredOnly: Boolean, onClear: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = when {
                query.isNotEmpty() -> "Nothing matches “$query”"
                starredOnly -> "Nothing starred yet"
                else -> "Nothing here"
            },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (starredOnly) {
                "Open a login and tap the star to keep it here."
            } else {
                "Search looks at titles, usernames, sites, notes and categories."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onClear) {
            Text("Show everything")
        }
    }
}

@Composable
private fun UnreadableNote() {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
    ) {
        Text(
            text = "This phone can't open the vault saved before. Restore a backup, or start again, from Settings.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
        )
    }
}
