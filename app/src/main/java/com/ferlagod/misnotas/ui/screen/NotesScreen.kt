// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.ui.screen

import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridItemScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ferlagod.misnotas.R
import com.ferlagod.misnotas.data.attachment.AttachmentStore
import com.ferlagod.misnotas.data.local.entity.FolderEntity
import com.ferlagod.misnotas.data.local.entity.NoteEntity
import com.ferlagod.misnotas.data.local.pref.AppSettings
import com.ferlagod.misnotas.data.local.pref.SortOrder
import com.ferlagod.misnotas.ui.components.ColorPalette
import com.ferlagod.misnotas.ui.components.EmptyState
import com.ferlagod.misnotas.ui.components.HintCard
import com.ferlagod.misnotas.ui.components.FolderPickerDialog
import com.ferlagod.misnotas.ui.markdown.markdownPreview
import com.ferlagod.misnotas.ui.markdown.taskProgress
import com.ferlagod.misnotas.ui.theme.AccentGreen
import com.ferlagod.misnotas.ui.theme.AccentOrange
import com.ferlagod.misnotas.ui.theme.AccentRed
import com.ferlagod.misnotas.ui.theme.NoteColor
import com.ferlagod.misnotas.ui.theme.getAccentColor
import com.ferlagod.misnotas.ui.theme.isAppInDarkTheme
import com.ferlagod.misnotas.ui.theme.toCardBackground
import com.ferlagod.misnotas.ui.theme.toCardBorder
import com.ferlagod.misnotas.ui.viewmodel.NotesFilter
import com.ferlagod.misnotas.util.SearchQuery
import com.ferlagod.misnotas.util.Tags
import com.ferlagod.misnotas.util.TextSearch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Acciones de la pantalla de notas, agrupadas para no tener veinte parámetros sueltos. */
class NotesActions(
    val onSearchQueryChange: (String) -> Unit,
    val onToggleLayout: () -> Unit,
    val onSortOrderChange: (SortOrder) -> Unit,
    val onSetArchived: (Collection<String>, Boolean) -> Unit,
    val onSaveSearch: (String) -> Unit = {},
    /** Nuevo orden manual de las notas de esta vista (tras arrastrar una). */
    val onReorder: (List<String>) -> Unit = {},
    val onBack: () -> Unit,
    val onOpenNote: (noteId: String?) -> Unit,
    val onTogglePin: (NoteEntity) -> Unit,
    val onTrash: (Collection<String>) -> Unit,
    val onRestore: (Collection<String>) -> Unit,
    val onDeletePermanently: (Collection<String>) -> Unit,
    val onEmptyTrash: () -> Unit,
    val onSetPinned: (Collection<String>, Boolean) -> Unit,
    val onSetColor: (Collection<String>, NoteColor) -> Unit,
    val onMove: (Collection<String>, String?) -> Unit
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotesScreen(
    notes: List<NoteEntity>,
    folders: List<FolderEntity>,
    foldersMap: Map<String, FolderEntity>,
    currentFilter: NotesFilter,
    searchQuery: String,
    isGridLayout: Boolean,
    sortOrder: SortOrder,
    autoPurgeTrash: Boolean,
    snackbarHostState: SnackbarHostState,
    actions: NotesActions,
    /** Nota abierta en el panel lateral (pantallas anchas), para resaltarla en la lista. */
    activeNoteId: String? = null,
    /** Mostrar (una sola vez) el aviso de que una pulsación larga selecciona varias notas. */
    showMultiSelectHint: Boolean = false,
    onDismissMultiSelectHint: () -> Unit = {},
    /** Búsquedas ya guardadas (para no ofrecer guardar dos veces la misma). */
    savedSearches: List<String> = emptyList()
) {
    val isDark = isAppInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val isTrashView = currentFilter is NotesFilter.Trash
    val haptics = LocalHapticFeedback.current

    var selectedIds by rememberSaveable { mutableStateOf(setOf<String>()) }
    val selectionMode = selectedIds.isNotEmpty()
    // Si una nota seleccionada desaparece (sincronización, papelera…), sale de la selección.
    LaunchedEffect(notes) {
        val visible = notes.mapTo(HashSet()) { it.id }
        if (!visible.containsAll(selectedIds)) selectedIds = selectedIds intersect visible
    }

    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var showDeleteSelectedConfirm by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }
    // Al seleccionar por primera vez, el aviso ya no hace falta.
    LaunchedEffect(selectionMode) { if (selectionMode) onDismissMultiSelectHint() }

    val filterTitle = when (currentFilter) {
        is NotesFilter.All -> stringResource(R.string.all_notes)
        is NotesFilter.Pinned -> stringResource(R.string.pinned)
        is NotesFilter.Trash -> stringResource(R.string.trash)
        is NotesFilter.Archive -> stringResource(R.string.archive)
        // El nombre se toma de la carpeta actual por si se ha renombrado o sincronizado.
        is NotesFilter.Folder -> foldersMap[currentFilter.folderId]?.name ?: currentFilter.folderName
        is NotesFilter.Tag -> "#" + currentFilter.tag
    }

    val searchTerms = remember(searchQuery) { SearchQuery.parse(searchQuery).highlights }
    // Orden manual: mantener pulsada una nota y arrastrarla. Mientras dura el arrastre la lista
    // se reordena aquí; al soltar se guarda el orden.
    val manualMode = sortOrder == SortOrder.MANUAL && !isTrashView && searchQuery.isBlank()
    var dragOrder by remember { mutableStateOf<List<String>?>(null) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragPointer by remember { mutableStateOf(Offset.Zero) }
    var dragGrab by remember { mutableStateOf(Offset.Zero) }
    var dragDistance by remember { mutableFloatStateOf(0f) }
    val shownNotes = dragOrder?.let { order ->
        val byId = notes.associateBy { it.id }
        order.mapNotNull { byId[it] } + notes.filter { it.id !in order }
    } ?: notes
    val pinnedNotes = if (isTrashView) emptyList() else shownNotes.filter { it.isPinned }
    val otherNotes = if (isTrashView) shownNotes else shownNotes.filter { !it.isPinned }
    val showSections = pinnedNotes.isNotEmpty() && otherNotes.isNotEmpty()

    fun toggleSelection(id: String) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .padding(top = 8.dp, bottom = 8.dp, start = 8.dp, end = 8.dp)
            ) {
                AnimatedContent(
                    targetState = selectionMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "topbar"
                ) { selecting ->
                    if (selecting) {
                        SelectionBar(
                            count = selectedIds.size,
                            isTrashView = isTrashView,
                            allPinned = notes.filter { it.id in selectedIds }.all { it.isPinned },
                            onClose = { selectedIds = emptySet() },
                            onSelectAll = { selectedIds = notes.mapTo(HashSet()) { it.id } },
                            onPin = { pinned ->
                                actions.onSetPinned(selectedIds, pinned)
                                selectedIds = emptySet()
                            },
                            onColor = { showColorDialog = true },
                            onMove = { showMoveDialog = true },
                            isArchiveView = currentFilter is NotesFilter.Archive,
                            onArchive = { archived ->
                                actions.onSetArchived(selectedIds, archived)
                                selectedIds = emptySet()
                            },
                            onTrash = {
                                actions.onTrash(selectedIds)
                                selectedIds = emptySet()
                            },
                            onRestore = {
                                actions.onRestore(selectedIds)
                                selectedIds = emptySet()
                            },
                            onDeleteForever = { showDeleteSelectedConfirm = true }
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = actions.onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back_to_folders),
                                    tint = primary
                                )
                            }
                            Text(
                                text = filterTitle,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (!isTrashView) {
                                Box {
                                    IconButton(onClick = { showSortMenu = true }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = stringResource(R.string.sort_by),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    SortMenu(
                                        expanded = showSortMenu,
                                        current = sortOrder,
                                        onDismiss = { showSortMenu = false },
                                        onSelect = {
                                            actions.onSortOrderChange(it)
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                            IconButton(onClick = actions.onToggleLayout) {
                                Icon(
                                    imageVector = if (isGridLayout) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                    contentDescription = stringResource(R.string.cd_toggle_layout),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                SearchField(
                    query = searchQuery,
                    hint = if (isTrashView) stringResource(R.string.search_trash_hint) else stringResource(R.string.search_notes_hint),
                    onQueryChange = actions.onSearchQueryChange,
                    isSaved = searchQuery.trim() in savedSearches,
                    onSave = if (isTrashView) null else { { actions.onSaveSearch(searchQuery) } }
                )

                if (isTrashView) {
                    Spacer(modifier = Modifier.height(10.dp))
                    TrashBanner(
                        count = notes.size,
                        autoPurge = autoPurgeTrash,
                        onEmpty = { showEmptyTrashConfirm = true }
                    )
                }
            }
        },
        floatingActionButton = {
            if (!isTrashView && !selectionMode) {
                FloatingActionButton(
                    onClick = { actions.onOpenNote(null) },
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_new_note),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (notes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                when {
                    searchQuery.isNotBlank() -> EmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = stringResource(R.string.no_results, searchQuery.trim())
                    )
                    isTrashView -> EmptyState(
                        icon = Icons.Rounded.DeleteOutline,
                        title = stringResource(R.string.trash_empty)
                    )
                    currentFilter is NotesFilter.Archive -> EmptyState(
                        icon = Icons.Rounded.Archive,
                        title = stringResource(R.string.no_archived_title),
                        message = stringResource(R.string.no_archived_message)
                    )
                    currentFilter is NotesFilter.Pinned -> EmptyState(
                        icon = Icons.Rounded.PushPin,
                        title = stringResource(R.string.no_pinned_title),
                        message = stringResource(R.string.no_pinned_message)
                    )
                    else -> EmptyState(
                        icon = Icons.Rounded.StickyNote2,
                        title = stringResource(R.string.no_notes),
                        message = stringResource(R.string.no_notes_message)
                    )
                }
            }
        } else {
            val gridState = rememberLazyStaggeredGridState()
            val dragSlop = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.toPx() }
            fun dragModifier(note: NoteEntity): Modifier = if (!manualMode || selectionMode) Modifier else Modifier
                .zIndex(if (draggingId == note.id) 1f else 0f)
                .pointerInput(note.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { start ->
                            val info = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == note.id } ?: return@detectDragGesturesAfterLongPress
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            draggingId = note.id
                            dragOrder = notes.map { it.id }
                            dragGrab = start
                            dragPointer = Offset(info.offset.x.toFloat(), info.offset.y.toFloat()) + start
                            dragDistance = 0f
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            dragPointer += amount
                            dragDistance += amount.getDistance()
                            val order = dragOrder ?: return@detectDragGesturesAfterLongPress
                            val target = gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                info.key != note.id && info.key is String && (info.key as String) in order &&
                                    dragPointer.x in info.offset.x.toFloat()..(info.offset.x + info.size.width).toFloat() &&
                                    dragPointer.y in info.offset.y.toFloat()..(info.offset.y + info.size.height).toFloat()
                            } ?: return@detectDragGesturesAfterLongPress
                            val targetNote = notes.firstOrNull { it.id == target.key } ?: return@detectDragGesturesAfterLongPress
                            // Las fijadas y las demás se ordenan cada una en su sección.
                            if (targetNote.isPinned == note.isPinned) {
                                dragOrder = com.ferlagod.misnotas.util.ManualOrder.moveTo(order, note.id, targetNote.id)
                            }
                        },
                        onDragEnd = {
                            val order = dragOrder
                            if (dragDistance < dragSlop) {
                                // Pulsación larga sin arrastrar: selecciona, como en el resto de órdenes.
                                toggleSelection(note.id)
                            } else if (order != null) {
                                actions.onReorder(order)
                            }
                            draggingId = null
                            dragOrder = null
                        },
                        onDragCancel = { draggingId = null; dragOrder = null }
                    )
                }
                .graphicsLayer {
                    if (draggingId == note.id) {
                        val info = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == note.id }
                        if (info != null) {
                            translationX = dragPointer.x - dragGrab.x - info.offset.x
                            translationY = dragPointer.y - dragGrab.y - info.offset.y
                        }
                        shadowElevation = 8.dp.toPx()
                        scaleX = 1.03f
                        scaleY = 1.03f
                    }
                }
            LazyVerticalStaggeredGrid(
                columns = if (isGridLayout) StaggeredGridCells.Adaptive(160.dp) else StaggeredGridCells.Fixed(1),
                state = gridState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing = 10.dp
            ) {
                if (showMultiSelectHint && !isTrashView && !selectionMode) {
                    item(key = "hint_multi_select", span = StaggeredGridItemSpan.FullLine) {
                        HintCard(
                            text = stringResource(R.string.hint_multi_select),
                            icon = Icons.Rounded.TouchApp,
                            onDismiss = onDismissMultiSelectHint,
                            modifier = Modifier.animateItem()
                        )
                    }
                }
                if (pinnedNotes.isNotEmpty()) {
                    if (showSections) {
                        item(key = "header_pinned", span = StaggeredGridItemSpan.FullLine) {
                            SectionHeader(title = stringResource(R.string.section_pinned))
                        }
                    }
                    items(pinnedNotes, key = { it.id }) { note ->
                        NoteCardItem(note, foldersMap, isDark, isTrashView, selectedIds, searchTerms, actions, ::toggleSelection, note.id == activeNoteId, dragModifier(note), longPressSelects = !manualMode) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            toggleSelection(note.id)
                        }
                    }
                }
                if (otherNotes.isNotEmpty()) {
                    if (showSections) {
                        item(key = "header_others", span = StaggeredGridItemSpan.FullLine) {
                            SectionHeader(title = stringResource(R.string.section_others))
                        }
                    }
                    items(otherNotes, key = { it.id }) { note ->
                        NoteCardItem(note, foldersMap, isDark, isTrashView, selectedIds, searchTerms, actions, ::toggleSelection, note.id == activeNoteId, dragModifier(note), longPressSelects = !manualMode) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            toggleSelection(note.id)
                        }
                    }
                }
            }
        }
    }

    if (showEmptyTrashConfirm) {
        ConfirmDestructiveDialog(
            title = stringResource(R.string.empty_trash_title),
            message = stringResource(R.string.empty_trash_message),
            confirmLabel = stringResource(R.string.empty_trash),
            onDismiss = { showEmptyTrashConfirm = false },
            onConfirm = {
                actions.onEmptyTrash()
                showEmptyTrashConfirm = false
            }
        )
    }

    if (showDeleteSelectedConfirm) {
        ConfirmDestructiveDialog(
            title = pluralStringResource(R.plurals.delete_forever_title, selectedIds.size, selectedIds.size),
            message = stringResource(R.string.delete_forever_message),
            confirmLabel = stringResource(R.string.delete),
            onDismiss = { showDeleteSelectedConfirm = false },
            onConfirm = {
                actions.onDeletePermanently(selectedIds)
                selectedIds = emptySet()
                showDeleteSelectedConfirm = false
            }
        )
    }

    if (showMoveDialog) {
        val commonFolder = notes.filter { it.id in selectedIds }.map { it.folderId }.distinct().singleOrNull()
        FolderPickerDialog(
            title = stringResource(R.string.move_to_folder),
            folders = folders,
            selectedId = commonFolder,
            onDismiss = { showMoveDialog = false },
            onSelect = { folderId ->
                actions.onMove(selectedIds, folderId)
                selectedIds = emptySet()
                showMoveDialog = false
            }
        )
    }

    if (showColorDialog) {
        val commonColor = notes.filter { it.id in selectedIds }.map { NoteColor.fromKey(it.color) }.distinct().singleOrNull()
        AlertDialog(
            onDismissRequest = { showColorDialog = false },
            title = { Text(stringResource(R.string.note_color), fontWeight = FontWeight.Bold) },
            text = {
                ColorPalette(
                    selected = commonColor,
                    onSelect = { color ->
                        actions.onSetColor(selectedIds, color)
                        selectedIds = emptySet()
                        showColorDialog = false
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { showColorDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LazyStaggeredGridItemScope.NoteCardItem(
    note: NoteEntity,
    foldersMap: Map<String, FolderEntity>,
    isDark: Boolean,
    isTrashView: Boolean,
    selectedIds: Set<String>,
    searchTerms: List<String>,
    actions: NotesActions,
    onToggleSelection: (String) -> Unit,
    isActive: Boolean,
    dragModifier: Modifier = Modifier,
    longPressSelects: Boolean = true,
    onLongPress: () -> Unit
) {
    val selectionMode = selectedIds.isNotEmpty()
    NoteCard(
        note = note,
        folder = note.folderId?.let { foldersMap[it] },
        isDark = isDark,
        isTrashView = isTrashView,
        isSelected = note.id in selectedIds,
        isActive = isActive,
        searchTerms = searchTerms,
        onClick = {
            when {
                selectionMode -> onToggleSelection(note.id)
                isTrashView -> onToggleSelection(note.id)
                else -> actions.onOpenNote(note.id)
            }
        },
        onLongClick = onLongPress,
        onTogglePin = { actions.onTogglePin(note) },
        onDelete = { actions.onTrash(listOf(note.id)) },
        onRestore = { actions.onRestore(listOf(note.id)) },
        onDeletePermanently = { actions.onDeletePermanently(listOf(note.id)) },
        longPressEnabled = longPressSelects,
        modifier = Modifier.animateItem().then(dragModifier)
    )
}

@Composable
private fun SelectionBar(
    count: Int,
    isTrashView: Boolean,
    allPinned: Boolean,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onPin: (Boolean) -> Unit,
    onColor: () -> Unit,
    onMove: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
    isArchiveView: Boolean = false,
    onArchive: (Boolean) -> Unit = {}
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_selection))
        }
        Text(
            text = pluralStringResource(R.plurals.selected_count, count, count),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        IconButton(onClick = onSelectAll) {
            Icon(Icons.Rounded.SelectAll, contentDescription = stringResource(R.string.select_all))
        }
        if (isTrashView) {
            IconButton(onClick = onRestore) {
                Icon(Icons.Rounded.RestoreFromTrash, contentDescription = stringResource(R.string.restore), tint = AccentGreen)
            }
            IconButton(onClick = onDeleteForever) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = stringResource(R.string.delete_forever), tint = AccentRed)
            }
        } else {
            IconButton(onClick = { onPin(!allPinned) }) {
                Icon(
                    Icons.Rounded.PushPin,
                    contentDescription = stringResource(if (allPinned) R.string.unpin else R.string.pin),
                    tint = if (allPinned) AccentOrange else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onColor) {
                Icon(Icons.Rounded.Palette, contentDescription = stringResource(R.string.note_color))
            }
            IconButton(onClick = onMove) {
                Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = stringResource(R.string.move_to_folder))
            }
            IconButton(onClick = { onArchive(!isArchiveView) }) {
                Icon(
                    if (isArchiveView) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    contentDescription = stringResource(if (isArchiveView) R.string.unarchive_action else R.string.archive_action)
                )
            }
            IconButton(onClick = onTrash) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.move_to_trash), tint = AccentRed)
            }
        }
    }
}

@Composable
private fun SortMenu(
    expanded: Boolean,
    current: SortOrder,
    onDismiss: () -> Unit,
    onSelect: (SortOrder) -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.sort_by),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        SortOrder.entries.forEach { order ->
            DropdownMenuItem(
                text = { Text(stringResource(order.labelRes())) },
                leadingIcon = { RadioButton(selected = order == current, onClick = null) },
                onClick = { onSelect(order) }
            )
        }
    }
}

fun SortOrder.labelRes(): Int = when (this) {
    SortOrder.MODIFIED_DESC -> R.string.sort_modified_desc
    SortOrder.MODIFIED_ASC -> R.string.sort_modified_asc
    SortOrder.TITLE_ASC -> R.string.sort_title_asc
    SortOrder.TITLE_DESC -> R.string.sort_title_desc
    SortOrder.MANUAL -> R.string.sort_manual
}

@Composable
private fun SearchField(
    query: String,
    hint: String,
    onQueryChange: (String) -> Unit,
    isSaved: Boolean = false,
    onSave: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.weight(1f),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    innerTextField()
                }
            )
            if (query.isNotBlank() && onSave != null) {
                IconButton(onClick = onSave, enabled = !isSaved) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                        contentDescription = stringResource(if (isSaved) R.string.search_saved else R.string.save_search),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TrashBanner(count: Int, autoPurge: Boolean, onEmpty: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AccentRed.copy(alpha = 0.08f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pluralStringResource(R.plurals.trash_count, count, count),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (autoPurge) stringResource(R.string.trash_auto_purge_info, AppSettings.TRASH_RETENTION_DAYS)
                    else stringResource(R.string.trash_hint_select),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (count > 0) {
                TextButton(
                    onClick = onEmpty,
                    colors = ButtonDefaults.textButtonColors(contentColor = AccentRed)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.empty_action), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun ConfirmDestructiveDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = AccentRed, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 2.dp)
    )
}

/** Resalta en [text] las palabras buscadas. */
@Composable
private fun highlighted(text: String, terms: List<String>): AnnotatedString {
    val highlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    return remember(text, terms, highlight) {
        val ranges = TextSearch.matchRanges(text, terms)
        buildAnnotatedString {
            append(text)
            ranges.forEach { addStyle(SpanStyle(background = highlight, fontWeight = FontWeight.SemiBold), it.first, it.last + 1) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    note: NoteEntity,
    folder: FolderEntity?,
    isDark: Boolean,
    isTrashView: Boolean,
    isSelected: Boolean,
    searchTerms: List<String>,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit,
    onDeletePermanently: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    /** En orden manual la pulsación larga es para arrastrar (lo gestiona quien llama). */
    longPressEnabled: Boolean = true
) {
    val noteColor = NoteColor.fromKey(note.color)
    val cardBackground = noteColor.toCardBackground(isDark)
    val primary = MaterialTheme.colorScheme.primary
    val cardBorder by animateColorAsState(
        targetValue = if (isSelected || isActive) primary else noteColor.toCardBorder(isDark),
        label = "card_border"
    )

    var showCardMenu by remember { mutableStateOf(false) }
    // De una nota bloqueada solo se ve el título.
    val cardContent = if (note.isLocked) "" else note.content

    val formattedDate = remember(note.updatedAt) { formatNoteDate(note.updatedAt) }
    val (tasksDone, tasksTotal) = remember(cardContent) { taskProgress(cardContent) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
        border = BorderStroke(if (isSelected || isActive) 2.dp else 1.dp, cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = if (longPressEnabled) onLongClick else null
            )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = highlighted(note.title.ifBlank { "" }, searchTerms),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                when {
                    isSelected -> Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(22.dp)
                    )
                    !isTrashView -> Box {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (note.isPinned) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = stringResource(R.string.pinned),
                                    tint = AccentOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { showCardMenu = true },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.cd_more),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showCardMenu,
                            onDismissRequest = { showCardMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (note.isPinned) stringResource(R.string.unpin) else stringResource(R.string.pin)) },
                                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showCardMenu = false
                                    onTogglePin()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.select)) },
                                leadingIcon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showCardMenu = false
                                    onLongClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.delete_note), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showCardMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            // Miniatura de la primera imagen
            val context = LocalContext.current
            val firstImage = remember(cardContent) {
                AttachmentStore.firstReferencedId(cardContent)?.let { AttachmentStore.fileFor(context, it) }
                    ?: extractFirstDataUri(cardContent)
            }
            if (firstImage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                AsyncImage(
                    model = firstImage,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }

            val preview = remember(cardContent) { markdownPreview(cardContent).trim() }
            if (preview.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = highlighted(preview, searchTerms),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 20.sp
                )
            } else if (note.title.isBlank() && firstImage == null && !note.isLocked) {
                Text(
                    text = stringResource(R.string.empty_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }

            if (note.isLocked) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.note_locked_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val tags = remember(cardContent) { Tags.extract(cardContent) }
            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = tags.take(4).joinToString("  ") { "#$it" } + if (tags.size > 4) "  +${tags.size - 4}" else "",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (tasksTotal > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.TaskAlt,
                        contentDescription = null,
                        tint = if (tasksDone == tasksTotal) AccentGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    LinearProgressIndicator(
                        progress = { tasksDone.toFloat() / tasksTotal },
                        color = AccentGreen,
                        trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f),
                        drawStopIndicator = {},
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$tasksDone/$tasksTotal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (folder != null) {
                    val folderTint = NoteColor.fromKey(folder.color).let { c ->
                        if (c == NoteColor.DEFAULT) primary else c.getAccentColor(isDark)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = folderTint.copy(alpha = 0.15f),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = folderTint, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = folderTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }

            if (isTrashView && !isSelected) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onRestore,
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.restore), style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onDeletePermanently,
                        colors = ButtonDefaults.textButtonColors(contentColor = AccentRed),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.delete), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

/** "Hace 5 min", "Ayer"… para fechas recientes; fecha corta para el resto. */
private fun formatNoteDate(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    return if (diff in 0 until DateUtils.WEEK_IN_MILLIS) {
        DateUtils.getRelativeTimeSpanString(timestamp, now, DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString()
    } else {
        val locale = Locale.getDefault()
        SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "dMMMyyyy"), locale).format(Date(timestamp))
    }
}

private fun extractFirstDataUri(content: String): String? =
    Regex("data:image/[^;]+;base64,[A-Za-z0-9+/=]+").find(content)?.value
