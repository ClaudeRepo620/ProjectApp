@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.projectapp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private const val TAB_DETAILS = 0
private const val TAB_TASKS = 1
private const val TAB_NOTES = 2

@Composable
fun ProjectScreen(store: Store, projectId: Long, onBack: () -> Unit) {
    val project = store.find(projectId) ?: return
    var tab by rememberSaveable { mutableIntStateOf(TAB_DETAILS) }
    var editingNoteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var writingNewNote by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }

    // ----- Full-screen note editor -----
    if (writingNewNote || editingNoteId != null) {
        val existing = editingNoteId?.let { id -> project.notes.firstOrNull { it.id == id } }
        NoteEditorScreen(
            initial = existing?.text ?: "",
            isNew = existing == null,
            onSave = { raw ->
                val text = raw.trim()
                store.update(projectId) { p ->
                    when {
                        existing == null && text.isNotEmpty() ->
                            p.copy(notes = listOf(Note(Ids.next(), text, System.currentTimeMillis())) + p.notes)
                        existing != null && text.isEmpty() ->
                            p.copy(notes = p.notes.filterNot { it.id == existing.id })
                        existing != null ->
                            p.copy(notes = p.notes.map { if (it.id == existing.id) it.copy(text = text) else it })
                        else -> p
                    }
                }
                writingNewNote = false
                editingNoteId = null
                tab = TAB_NOTES
            },
            onDelete = existing?.let { e ->
                {
                    store.update(projectId) { p -> p.copy(notes = p.notes.filterNot { it.id == e.id }) }
                    editingNoteId = null
                }
            },
            onClose = {
                writingNewNote = false
                editingNoteId = null
            },
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        project.name.ifBlank { "Untitled project" },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text("Delete project") },
                                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                                onClick = {
                                    menu = false
                                    confirmDelete = true
                                },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            if (tab == TAB_NOTES) {
                ExtendedFloatingActionButton(
                    onClick = { writingNewNote = true },
                    icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                    text = { Text("New note") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
        ) {
            TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                val taskLabel = if (project.tasks.isEmpty()) "Tasks" else "Tasks ${project.doneTasks}/${project.tasks.size}"
                val noteLabel = if (project.notes.isEmpty()) "Notes" else "Notes ${project.notes.size}"
                listOf("Details", taskLabel, noteLabel).forEachIndexed { i, label ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label, maxLines = 1) })
                }
            }
            when (tab) {
                TAB_DETAILS -> DetailsTab(store, project)
                TAB_TASKS -> TasksTab(store, project)
                else -> NotesTab(project, onOpen = { editingNoteId = it })
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete project?",
            text = "This removes the project with all its tasks and notes.",
            confirm = "Delete",
            onConfirm = {
                confirmDelete = false
                store.delete(projectId)
                onBack()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

// =====================================================================
// Details tab
// =====================================================================

@Composable
private fun ColumnScope.DetailsTab(store: Store, project: Project) {
    val id = project.id
    val c = MaterialTheme.colorScheme
    var editAttribute by remember { mutableStateOf<Attribute?>(null) }
    var addAttribute by remember { mutableStateOf(false) }

    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedTextField(
            value = project.name,
            onValueChange = { v -> store.update(id) { it.copy(name = v) } },
            label = { Text("Project name") },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = SmallCardShape,
            modifier = Modifier.fillMaxWidth(),
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Status", style = MaterialTheme.typography.labelLarge, color = c.onSurfaceVariant)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !project.done,
                    onClick = { store.update(id) { it.copy(done = false) } },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text("In progress") }
                SegmentedButton(
                    selected = project.done,
                    onClick = { store.update(id) { it.copy(done = true) } },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = c.tertiaryContainer,
                        activeContentColor = c.onTertiaryContainer,
                    ),
                ) { Text("Done") }
            }
        }

        OutlinedTextField(
            value = project.description,
            onValueChange = { v -> store.update(id) { it.copy(description = v) } },
            label = { Text("Description") },
            placeholder = { Text("What is this project about?") },
            minLines = 3,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = SmallCardShape,
            modifier = Modifier.fillMaxWidth(),
        )

        SectionHeader("Attributes") {
            TextButton(onClick = { addAttribute = true }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Add")
            }
        }
        if (project.attributes.isEmpty()) {
            Text(
                "Add details like Client, Due date or Priority.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant,
            )
        } else {
            Card(
                shape = CardShape,
                colors = CardDefaults.cardColors(containerColor = c.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                project.attributes.forEachIndexed { i, a ->
                    if (i > 0) HorizontalDivider(color = c.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { editAttribute = a }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            a.key.ifBlank { "—" },
                            style = MaterialTheme.typography.labelLarge,
                            color = c.onSurfaceVariant,
                            modifier = Modifier.width(120.dp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(a.value, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Edit",
                            tint = c.outline,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }

        Text(
            "Created ${formatDate(project.created)}",
            style = MaterialTheme.typography.labelMedium,
            color = c.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }

    if (addAttribute || editAttribute != null) {
        val existing = editAttribute
        AttributeDialog(
            initial = existing,
            onDismiss = {
                addAttribute = false
                editAttribute = null
            },
            onSave = { key, value ->
                store.update(id) { p ->
                    if (existing == null) {
                        p.copy(attributes = p.attributes + Attribute(Ids.next(), key, value))
                    } else {
                        p.copy(attributes = p.attributes.map { if (it.id == existing.id) it.copy(key = key, value = value) else it })
                    }
                }
                addAttribute = false
                editAttribute = null
            },
            onDelete = existing?.let { e ->
                {
                    store.update(id) { p -> p.copy(attributes = p.attributes.filterNot { it.id == e.id }) }
                    editAttribute = null
                }
            },
        )
    }
}

@Composable
private fun AttributeDialog(
    initial: Attribute?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var key by remember { mutableStateOf(initial?.key ?: "") }
    var value by remember { mutableStateOf(initial?.value ?: "") }
    val focus = remember { FocusRequester() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add attribute" else "Edit attribute") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("Name") },
                    placeholder = { Text("e.g. Priority") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus),
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Value") },
                    placeholder = { Text("e.g. High") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            LaunchedEffect(Unit) {
                if (initial == null) {
                    delay(150)
                    runCatching { focus.requestFocus() }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(key.trim(), value.trim()) },
                enabled = key.isNotBlank() || value.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

// =====================================================================
// Tasks tab
// =====================================================================

@Composable
private fun ColumnScope.TasksTab(store: Store, project: Project) {
    val id = project.id
    val c = MaterialTheme.colorScheme
    var input by rememberSaveable { mutableStateOf("") }
    var editTask by remember { mutableStateOf<TaskItem?>(null) }
    val ordered = project.tasks.filter { !it.done } + project.tasks.filter { it.done }

    val addTask = {
        val text = input.trim()
        if (text.isNotEmpty()) {
            store.update(id) { it.copy(tasks = it.tasks + TaskItem(Ids.next(), text, false)) }
            input = ""
        }
    }

    LazyColumn(
        Modifier
            .weight(1f)
            .fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (project.tasks.isEmpty()) {
            item(key = "empty") {
                EmptyState(Icons.AutoMirrored.Filled.List, "No tasks yet", "Type a task below and tap +.")
            }
        } else {
            item(key = "progress") { ProgressCard(project) }
        }
        items(ordered, key = { it.id }) { t ->
            TaskRow(
                task = t,
                onToggle = {
                    store.update(id) { p -> p.copy(tasks = p.tasks.map { if (it.id == t.id) it.copy(done = !it.done) else it }) }
                },
                onEdit = { editTask = t },
                onDelete = {
                    store.update(id) { p -> p.copy(tasks = p.tasks.filterNot { it.id == t.id }) }
                },
                modifier = Modifier.animateItem(),
            )
        }
    }

    Surface(color = c.surfaceContainer) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Add a task…") },
                singleLine = true,
                shape = SmallCardShape,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { addTask() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = c.surfaceContainerLowest,
                    unfocusedContainerColor = c.surfaceContainerLowest,
                    focusedBorderColor = c.primary,
                    unfocusedBorderColor = c.outlineVariant,
                ),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(onClick = addTask, enabled = input.isNotBlank()) {
                Icon(Icons.Filled.Add, contentDescription = "Add task")
            }
        }
    }

    editTask?.let { t ->
        TaskDialog(
            initial = t.text,
            onDismiss = { editTask = null },
            onSave = { text ->
                store.update(id) { p -> p.copy(tasks = p.tasks.map { if (it.id == t.id) it.copy(text = text) else it }) }
                editTask = null
            },
        )
    }
}

@Composable
private fun ProgressCard(project: Project) {
    val c = MaterialTheme.colorScheme
    val complete = project.progress >= 1f
    Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (complete) c.tertiaryContainer else c.primaryContainer,
            contentColor = if (complete) c.onTertiaryContainer else c.onPrimaryContainer,
        ),
        modifier = Modifier.padding(bottom = 8.dp),
    ) {
        Column(Modifier.padding(16.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (complete) "All tasks done!" else "Progress",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text("${(project.progress * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { project.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (complete) c.tertiary else c.primary,
                trackColor = c.surfaceContainerLowest,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "${project.doneTasks} of ${project.tasks.size} tasks completed",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun TaskRow(
    task: TaskItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = SmallCardShape,
        colors = CardDefaults.cardColors(containerColor = c.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = task.done,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = c.tertiary),
            )
            Text(
                task.text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (task.done) c.onSurfaceVariant else c.onSurface,
                textDecoration = if (task.done) TextDecoration.LineThrough else null,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onEdit)
                    .padding(vertical = 14.dp),
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete task", tint = c.outline)
            }
        }
    }
}

@Composable
private fun TaskDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit task") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(onClick = { onSave(text.trim()) }, enabled = text.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// =====================================================================
// Notes tab
// =====================================================================

@Composable
private fun ColumnScope.NotesTab(project: Project, onOpen: (Long) -> Unit) {
    LazyColumn(
        Modifier
            .weight(1f)
            .fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (project.notes.isEmpty()) {
            item(key = "empty") {
                EmptyState(Icons.Filled.Create, "No notes yet", "Tap “New note” to write one.")
            }
        }
        items(project.notes, key = { it.id }) { note ->
            NoteCard(note, onClick = { onOpen(note.id) }, modifier = Modifier.animateItem())
        }
    }
}

@Composable
private fun NoteCard(note: Note, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalNoteColors.current
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = colors.background, contentColor = colors.text),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(formatDateTime(note.time), style = MaterialTheme.typography.labelMedium, color = colors.meta)
            Spacer(Modifier.height(6.dp))
            Text(note.text, style = MaterialTheme.typography.bodyLarge, color = colors.text)
        }
    }
}

/** Full-screen editor: the text field sits above the keyboard so what you type is always visible. */
@Composable
private fun NoteEditorScreen(
    initial: String,
    isNew: Boolean,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)?,
    onClose: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(initial) }
    var confirmDelete by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val finish: () -> Unit = { if (text != initial) onSave(text) else onClose() }
    val c = MaterialTheme.colorScheme

    BackHandler { finish() }

    Scaffold(
        containerColor = c.background,
        topBar = {
            TopAppBar(
                title = { Text(if (isNew) "New note" else "Edit note", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = finish) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (onDelete != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete note")
                        }
                    }
                    Button(
                        onClick = { onSave(text) },
                        enabled = text.isNotBlank(),
                        modifier = Modifier.padding(end = 8.dp),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = c.background),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            val noteColors = LocalNoteColors.current
            TextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Write your note…") },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = noteColors.text),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = CardShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = noteColors.background,
                    unfocusedContainerColor = noteColors.background,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = c.primary,
                    focusedTextColor = noteColors.text,
                    unfocusedTextColor = noteColors.text,
                    focusedPlaceholderColor = noteColors.meta,
                    unfocusedPlaceholderColor = noteColors.meta,
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(focus),
            )
        }
    }

    LaunchedEffect(Unit) {
        delay(200)
        runCatching { focus.requestFocus() }
    }

    if (confirmDelete && onDelete != null) {
        ConfirmDialog(
            title = "Delete note?",
            text = "This note will be removed.",
            confirm = "Delete",
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
