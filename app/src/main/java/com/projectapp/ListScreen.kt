@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.projectapp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.delay

@Composable
fun ProjectListScreen(store: Store, onOpen: (Long) -> Unit) {
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var showNew by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Project?>(null) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val all = store.projects
    val activeCount = all.count { !it.done }
    val doneCount = all.size - activeCount
    val shown = when (filter) {
        1 -> all.filter { !it.done }
        2 -> all.filter { it.done }
        else -> all.toList()
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTopAppBar(
                title = { Text("My projects", fontWeight = FontWeight.SemiBold) },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNew = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("New project") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 100.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "filters") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val labels = listOf("All  ${all.size}", "Active  $activeCount", "Done  $doneCount")
                    labels.forEachIndexed { i, label ->
                        FilterChip(
                            selected = filter == i,
                            onClick = { filter = i },
                            label = { Text(label) },
                            leadingIcon = if (filter == i) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.padding(0.dp)) }
                            } else null,
                        )
                    }
                }
            }
            if (shown.isEmpty()) {
                item(key = "empty") {
                    when {
                        all.isEmpty() -> EmptyState(
                            Icons.AutoMirrored.Filled.List,
                            "No projects yet",
                            "Tap “New project” to create your first one.",
                        )
                        filter == 2 -> EmptyState(Icons.Filled.Check, "Nothing finished yet", "Projects you mark as done appear here.")
                        else -> EmptyState(Icons.Filled.Check, "All done!", "Every project is finished.")
                    }
                }
            }
            items(shown, key = { it.id }) { p ->
                ProjectCard(
                    project = p,
                    onClick = { onOpen(p.id) },
                    onToggleDone = { store.update(p.id) { it.copy(done = !it.done) } },
                    onDelete = { pendingDelete = p },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    if (showNew) {
        NewProjectDialog(
            onDismiss = { showNew = false },
            onCreate = { name ->
                showNew = false
                val p = store.create(name)
                onOpen(p.id)
            },
        )
    }

    pendingDelete?.let { p ->
        ConfirmDialog(
            title = "Delete project?",
            text = "“${p.name.ifBlank { "Untitled project" }}” and all its tasks and notes will be removed.",
            confirm = "Delete",
            onConfirm = {
                store.delete(p.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun ProjectCard(
    project: Project,
    onClick: () -> Unit,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = c.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusCircle(done = project.done, onClick = onToggleDone)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        project.name.ifBlank { "Untitled project" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (project.done) TextDecoration.LineThrough else null,
                        color = if (project.done) c.onSurfaceVariant else c.onSurface,
                    )
                    if (project.description.isNotBlank()) {
                        Text(
                            project.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = c.onSurfaceVariant)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (project.done) "Mark as in progress" else "Mark as done") },
                            leadingIcon = { Icon(Icons.Filled.Check, contentDescription = null) },
                            onClick = {
                                menu = false
                                onToggleDone()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                            onClick = {
                                menu = false
                                onDelete()
                            },
                        )
                    }
                }
            }

            if (project.attributes.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    Modifier.padding(start = 40.dp, end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    project.attributes.take(4).forEach { AttributePill(it) }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.padding(start = 40.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (project.tasks.isNotEmpty()) {
                    LinearProgressIndicator(
                        progress = { project.progress },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (project.done || project.progress >= 1f) c.tertiary else c.primary,
                        trackColor = c.surfaceVariant,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "${project.doneTasks}/${project.tasks.size} tasks",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.onSurfaceVariant,
                    )
                } else {
                    Text(
                        if (project.done) "Done" else "In progress",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (project.done) c.tertiary else c.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (project.notes.isNotEmpty()) {
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (project.notes.size == 1) "1 note" else "${project.notes.size} notes",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun NewProjectDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val submit = { onCreate(name.trim().ifEmpty { "Untitled project" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New project") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Project name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus),
            )
            LaunchedEffect(Unit) {
                delay(150)
                runCatching { focus.requestFocus() }
            }
        },
        confirmButton = { Button(onClick = submit) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
