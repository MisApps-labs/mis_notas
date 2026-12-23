// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.ui.draw.drawBehind
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.automirrored.rounded.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.rounded.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.core.content.FileProvider
import com.ferlagod.misnotas.R
import com.ferlagod.misnotas.data.attachment.AttachmentStore
import com.ferlagod.misnotas.data.local.entity.FolderEntity
import com.ferlagod.misnotas.data.local.entity.NoteEntity
import com.ferlagod.misnotas.ui.components.HintCard
import com.ferlagod.misnotas.ui.components.ColorPalette
import com.ferlagod.misnotas.ui.components.FolderPickerDialog
import com.ferlagod.misnotas.ui.components.ZoomableImageDialog
import com.ferlagod.misnotas.data.local.model.SyncStatus
import com.ferlagod.misnotas.ui.markdown.ImageSizing
import com.ferlagod.misnotas.ui.markdown.InlineKind
import com.ferlagod.misnotas.ui.markdown.InlineMarkdown
import com.ferlagod.misnotas.ui.markdown.NoteImage
import com.ferlagod.misnotas.ui.markdown.rememberImageModel
import com.ferlagod.misnotas.ui.markdown.InlineToken
import com.ferlagod.misnotas.ui.markdown.LinePrefix
import com.ferlagod.misnotas.ui.markdown.LivePreviewTransformation
import com.ferlagod.misnotas.ui.markdown.MarkdownColors
import com.ferlagod.misnotas.ui.markdown.MarkdownDocumentCache
import com.ferlagod.misnotas.ui.markdown.activeInlineKinds
import com.ferlagod.misnotas.ui.markdown.applyLink
import com.ferlagod.misnotas.ui.markdown.applyPendingStyles
import com.ferlagod.misnotas.ui.markdown.clearLinePrefix
import com.ferlagod.misnotas.ui.markdown.lineBlockAt
import com.ferlagod.misnotas.ui.markdown.linkAt
import com.ferlagod.misnotas.ui.markdown.newlineBeforeBlock
import com.ferlagod.misnotas.ui.markdown.normalizeMarkdown
import com.ferlagod.misnotas.ui.markdown.reconcileEdit
import com.ferlagod.misnotas.ui.markdown.removeLink
import com.ferlagod.misnotas.ui.markdown.toggleInlineStyle
import com.ferlagod.misnotas.ui.markdown.toggleTaskBox
import com.ferlagod.misnotas.ui.markdown.MarkdownReader
import com.ferlagod.misnotas.ui.markdown.TextEdit
import com.ferlagod.misnotas.ui.markdown.capitalizeListItemStart
import com.ferlagod.misnotas.ui.markdown.continueList
import com.ferlagod.misnotas.ui.markdown.indentLines
import com.ferlagod.misnotas.ui.markdown.startsSentence
import com.ferlagod.misnotas.ui.markdown.insertAtCursor
import com.ferlagod.misnotas.ui.markdown.markdownPlainText
import com.ferlagod.misnotas.ui.markdown.toggleLinePrefix
import com.ferlagod.misnotas.ui.markdown.toggleTaskLine
import com.ferlagod.misnotas.ui.markdown.toggleWrap
import com.ferlagod.misnotas.ui.theme.AccentOrange
import com.ferlagod.misnotas.ui.theme.AccentRed
import com.ferlagod.misnotas.ui.theme.NoteColor
import com.ferlagod.misnotas.ui.theme.getAccentColor
import com.ferlagod.misnotas.ui.theme.isAppInDarkTheme
import com.ferlagod.misnotas.ui.theme.toEditorBackground
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Historial de deshacer/rehacer del cuerpo de la nota. Agrupa lo escrito seguido en un solo paso
 * (se corta tras una pausa, un espacio o un salto de línea), como los editores de texto habituales.
 */
private class EditHistory {
    private val undoStack = ArrayDeque<TextFieldValue>()
    private val redoStack = ArrayDeque<TextFieldValue>()
    private var lastRecord = 0L

    /** Cambia con cada operación para que la interfaz se recomponga. */
    var version by mutableIntStateOf(0)
        private set

    val canUndo get() = version >= 0 && undoStack.isNotEmpty()
    val canRedo get() = version >= 0 && redoStack.isNotEmpty()

    fun record(before: TextFieldValue, after: TextFieldValue, force: Boolean = false) {
        if (before.text == after.text) return
        val now = SystemClock.uptimeMillis()
        val delta = after.text.length - before.text.length
        val boundary = force || undoStack.isEmpty() || now - lastRecord > 1200 || delta !in -1..1 ||
            after.text.getOrNull(after.selection.start - 1)?.isWhitespace() == true
        if (boundary) {
            // Sin la composición del teclado: restaurarla después confundiría al IME.
            undoStack.addLast(before.copy(composition = null))
            if (undoStack.size > MAX) undoStack.removeFirst()
        }
        lastRecord = now
        redoStack.clear()
        version++
    }

    fun undo(current: TextFieldValue): TextFieldValue? {
        val previous = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(current.copy(composition = null))
        lastRecord = 0
        version++
        return previous
    }

    fun redo(current: TextFieldValue): TextFieldValue? {
        val next = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(current.copy(composition = null))
        lastRecord = 0
        version++
        return next
    }

    private companion object {
        const val MAX = 200
    }
}

private fun TextFieldValue.apply(edit: TextEdit) =
    TextFieldValue(edit.text, TextRange(edit.selectionStart, edit.selectionEnd))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    noteId: String?,
    folderId: String?,
    initialPinned: Boolean,
    existingNote: NoteEntity?,
    noteLoaded: Boolean,
    folders: List<FolderEntity>,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSaveNote: (id: String, title: String, content: String, folderId: String?, color: NoteColor, isPinned: Boolean, sync: Boolean, closing: Boolean) -> Unit,
    onDeleteNote: (String) -> Unit,
    /** Archiva o desarchiva la nota. */
    onSetArchived: (id: String, archived: Boolean) -> Unit = { _, _ -> },
    /** Bloquea o desbloquea la nota. */
    onSetLocked: (id: String, locked: Boolean) -> Unit = { _, _ -> },
    onDuplicateNote: suspend (String) -> String?,
    onOpenNote: (String) -> Unit,
    onAddImage: suspend (Uri) -> String,
    /** Adjunta un fichero cualquiera y devuelve su enlace Markdown. */
    onAddFile: suspend (Uri) -> String = { throw UnsupportedOperationException() },
    /** Historial de versiones de la nota y cómo restaurar una. */
    observeRevisions: (String) -> kotlinx.coroutines.flow.Flow<List<com.ferlagod.misnotas.data.local.entity.NoteRevisionEntity>> =
        { kotlinx.coroutines.flow.flowOf(emptyList()) },
    onRestoreRevision: (noteId: String, revisionId: Long, onReady: (com.ferlagod.misnotas.data.local.entity.NoteRevisionEntity) -> Unit) -> Unit = { _, _, _ -> },
    onDeleteRevision: (Long) -> Unit = {},
    /** Abre la nota de un enlace `[[título]]` (la crea si no existe). */
    onOpenNoteLink: (String) -> Unit = {},
    /** Notas que enlazan a esta. */
    observeBacklinks: (String) -> kotlinx.coroutines.flow.Flow<List<NoteEntity>> = { kotlinx.coroutines.flow.flowOf(emptyList()) },
    /** Notas que se pueden enlazar desde la barra de formato y plantillas disponibles. */
    linkableNotes: List<NoteEntity> = emptyList(),
    templates: List<NoteEntity> = emptyList(),
    /** Etiquetas existentes, para el autocompletado al escribir `#`. */
    knownTags: List<String> = emptyList(),
    /** Recordatorios (id de nota -> instante) y cómo cambiar el de esta nota (null = quitarlo). */
    reminders: Map<String, Long> = emptyMap(),
    reminderRepeats: Map<String, Int> = emptyMap(),
    onSetReminder: (noteId: String, triggerAt: Long?, repeat: Int) -> Unit = { _, _, _ -> },
    /**
     * Otro dispositivo mandó la nota a la papelera mientras estaba abierta. Con [keepEdits]
     * el editor tenía cambios y la nota se restaura para no perderlos; si no, el editor se cierra.
     */
    onTrashedElsewhere: (id: String, keepEdits: Boolean) -> Unit = { _, _ -> },
    /** Versión en vivo de la nota (cambia si la sincronización trae cambios de otro dispositivo). */
    liveNote: NoteEntity? = null,
    /** Avisa de la versión de la nota que tiene el editor, para detectar cambios simultáneos. */
    onBaseLoaded: (id: String, title: String, content: String, folderId: String?, color: NoteColor, isPinned: Boolean) -> Unit =
        { _, _, _, _, _, _ -> },
    /** Nota recién creada (con id ya asignado o sin él): el cursor va directo al texto. */
    isNewNote: Boolean = noteId == null,
    /** Mostrar (una sola vez) el aviso de que las notas se abren en modo lectura. */
    showReadModeHint: Boolean = false,
    onDismissReadModeHint: () -> Unit = {}
) {
    val isDark = isAppInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val imageAlt = stringResource(R.string.image_alt)
    val imageAddFailed = stringResource(R.string.image_add_failed)
    val copiedMessage = stringResource(R.string.copied_to_clipboard)

    // Id estable: una nota nueva conserva el mismo id en todos los guardados.
    val stableId = rememberSaveable { noteId ?: UUID.randomUUID().toString() }
    val reminderAt = reminders[stableId]
    val reminderRepeat = reminderRepeats[stableId] ?: 0

    var title by rememberSaveable { mutableStateOf("") }
    var textValue by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var selectedColor by rememberSaveable { mutableStateOf(NoteColor.DEFAULT) }
    var isPinned by rememberSaveable { mutableStateOf(initialPinned) }
    var selectedFolderId by rememberSaveable { mutableStateOf(folderId) }
    var updatedAt by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }

    // true cuando el contenido inicial ya se ha cargado (para no guardar una nota vacía encima).
    var loaded by rememberSaveable { mutableStateOf(noteId == null) }
    var deleted by remember { mutableStateOf(false) }
    // Tras el primer guardado de una nota nueva ya se puede borrar, duplicar, etc.
    var dirty by remember { mutableStateOf(false) }

    // Las notas existentes se abren en modo lectura; las nuevas, directamente para escribir.
    var isReadingMode by rememberSaveable { mutableStateOf(!isNewNote) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showReminder by remember { mutableStateOf(false) }
    var showNoteLinkPicker by remember { mutableStateOf(false) }
    var showTemplatePicker by remember { mutableStateOf(false) }
    // Buscar y reemplazar dentro de la nota.
    var showFind by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var showReplace by remember { mutableStateOf(false) }
    var findIndex by remember { mutableIntStateOf(0) }
    val notificationPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { /* Si se niega, el recordatorio se guarda igual pero no podrá avisar. */ }
    var viewerImage by remember { mutableStateOf<Any?>(null) }
    /** Imagen cuyo tamaño se está cambiando (tramo que ocupa en el Markdown). */
    var imageResize by remember { mutableStateOf<ImageResizeState?>(null) }

    val history = remember { EditHistory() }
    val bodyFocus = remember { FocusRequester() }
    val bodyBringIntoView = remember { BringIntoViewRequester() }
    val editorScroll = rememberScrollState()
    /** Posición del cuerpo dentro del contenido desplazable (debajo del título y los chips). */
    var bodyTopInContent by remember { mutableFloatStateOf(0f) }
    var editorContentCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    var bodyFocused by remember { mutableStateOf(false) }

    // Versión de la nota tal como se cargó (o se recibió de otro dispositivo sin haberla tocado).
    var baseTitle by rememberSaveable { mutableStateOf("") }
    var baseContent by rememberSaveable { mutableStateOf("") }

    // Editor visual: el texto es Markdown pero se ve con formato y sin marcadores.
    val markdownColors = MarkdownColors(
        accent = primary,
        text = MaterialTheme.colorScheme.onSurface,
        muted = MaterialTheme.colorScheme.onSurfaceVariant,
        codeBackground = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
        rule = MaterialTheme.colorScheme.outlineVariant
    )
    val docCache = remember(markdownColors, imageAlt) { MarkdownDocumentCache(imageAlt, markdownColors) }
    val livePreview = remember(docCache) { LivePreviewTransformation(docCache) }
    /** Ver el Markdown tal cual (sin ocultar marcadores), para cuando el formato despista. */
    var rawMarkdown by rememberSaveable { mutableStateOf(false) }
    /** Posición en el texto que se ve (con formato se ocultan marcadores) de una posición del Markdown. */
    fun toDisplay(offset: Int): Int = if (rawMarkdown) offset else docCache.get(textValue.text).mapping.toDisplay(offset)
    var bodyLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    /** Formatos activados sin selección: se aplican a lo próximo que se escriba. */
    var pendingStyles by remember { mutableStateOf(emptySet<InlineKind>()) }
    var showHeadingMenu by remember { mutableStateOf(false) }
    var linkDialog by remember { mutableStateOf<LinkDialogState?>(null) }

    fun persistChanges(sync: Boolean, closing: Boolean = false) {
        if (!loaded || deleted) return
        onSaveNote(stableId, title, normalizeMarkdown(textValue.text), selectedFolderId, selectedColor, isPinned, sync, closing)
    }

    // Carga inicial (solo una vez: una sincronización posterior no pisa lo que se está escribiendo)
    LaunchedEffect(existingNote, noteLoaded) {
        if (loaded) return@LaunchedEffect
        if (existingNote != null) {
            title = existingNote.title
            selectedColor = NoteColor.fromKey(existingNote.color)
            isPinned = existingNote.isPinned
            selectedFolderId = existingNote.folderId
            updatedAt = existingNote.updatedAt
            textValue = TextFieldValue(existingNote.content)
            baseTitle = existingNote.title
            baseContent = existingNote.content
            onBaseLoaded(stableId, existingNote.title, existingNote.content, selectedFolderId, selectedColor, isPinned)
            loaded = true
        } else if (noteLoaded) {
            loaded = true
        }
    }

    // Llega una versión nueva de otro dispositivo: si aquí no se ha tocado el texto, se muestra.
    // Si ya se había editado, se conserva lo escrito y la otra versión queda como copia "(conflicto)".
    LaunchedEffect(liveNote) {
        val note = liveNote ?: return@LaunchedEffect
        if (note.isDeleted && existingNote?.isDeleted != true) {
            // Otro dispositivo la mandó a la papelera. Si aquí se ha escrito algo, gana lo escrito:
            // la nota se restaura y se sigue guardando. Si no, se cierra el editor con un aviso.
            val edited = title.trim() != baseTitle.trim() || textValue.text.trimEnd() != baseContent.trimEnd()
            if (loaded && edited) {
                persistChanges(sync = false)
                onTrashedElsewhere(stableId, true)
            } else {
                deleted = true
                onTrashedElsewhere(stableId, false)
                onBack()
            }
            return@LaunchedEffect
        }
        if (!loaded || deleted || note.syncStatus != SyncStatus.SYNCED) return@LaunchedEffect
        if (note.title == baseTitle && note.content == baseContent) return@LaunchedEffect
        if (title.trim() != baseTitle.trim() || textValue.text.trimEnd() != baseContent.trimEnd()) return@LaunchedEffect
        baseTitle = note.title
        baseContent = note.content
        // Carpeta, color y fijado no se adoptan aquí: al guardar, el ViewModel solo aplica los
        // que el usuario cambie en el editor, así que los recibidos no se pisan.
        onBaseLoaded(stableId, note.title, note.content, selectedFolderId, selectedColor, isPinned)
        title = note.title
        val refreshed = TextFieldValue(note.content, TextRange(textValue.selection.start.coerceAtMost(note.content.length)))
        history.record(textValue, refreshed, force = true)
        textValue = refreshed
        updatedAt = note.updatedAt
    }

    // Nota nueva: el cursor va directo al cuerpo para escribir sin un toque extra.
    LaunchedEffect(Unit) {
        if (isNewNote) {
            delay(150)
            runCatching { bodyFocus.requestFocus() }
        }
    }

    // Al abrirse el teclado (o al mover el cursor) la línea donde se escribe queda a la vista y
    // no tapada por el teclado y la barra de formato. Se espera a que la animación del teclado
    // se asiente: cada fotograma cambia su altura y relanza el efecto.
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    val cursorMargin = with(LocalDensity.current) { 32.dp.toPx() }
    LaunchedEffect(imeBottom, textValue.selection, bodyFocused, isReadingMode) {
        if (!bodyFocused || isReadingMode) return@LaunchedEffect
        delay(80)
        val layout = bodyLayout ?: return@LaunchedEffect
        val displayLength = layout.layoutInput.text.length
        val display = toDisplay(textValue.selection.end).coerceIn(0, displayLength)
        val cursor = layout.getCursorRect(display)
        // Si todo lo que hay hasta el cursor cabe en pantalla, se deja a la vista también lo de
        // encima (título, carpeta, color): si no, el título se sale al abrirse el teclado.
        if (bodyTopInContent + cursor.bottom + cursorMargin <= editorScroll.viewportSize) {
            editorScroll.animateScrollTo(0)
            return@LaunchedEffect
        }
        bodyBringIntoView.bringIntoView(
            Rect(cursor.left, cursor.top - cursorMargin, cursor.right, cursor.bottom + cursorMargin)
        )
    }

    val findMatches = remember(textValue.text, findQuery, showFind) {
        if (showFind) com.ferlagod.misnotas.util.FindInText.matches(textValue.text, findQuery) else emptyList()
    }
    if (findMatches.isNotEmpty() && findIndex >= findMatches.size) findIndex = findMatches.size - 1
    // Lleva a la vista la coincidencia actual.
    LaunchedEffect(findMatches, findIndex, showFind) {
        if (!showFind || findMatches.isEmpty()) return@LaunchedEffect
        delay(60)
        val layout = bodyLayout ?: return@LaunchedEffect
        val match = findMatches.getOrNull(findIndex) ?: return@LaunchedEffect
        val displayLength = layout.layoutInput.text.length
        val start = toDisplay(match.first).coerceIn(0, displayLength)
        val end = toDisplay(match.last + 1).coerceIn(start, displayLength)
        val box = if (end > start) layout.getPathForRange(start, end).getBounds() else layout.getCursorRect(start)
        bodyBringIntoView.bringIntoView(Rect(box.left, box.top - cursorMargin * 2, box.right, box.bottom + cursorMargin * 2))
    }

    fun close() {
        persistChanges(sync = true, closing = true)
        onBack()
    }

    // Autoguardado local mientras se escribe
    LaunchedEffect(title, textValue.text, selectedColor, isPinned, selectedFolderId, loaded) {
        if (!loaded) return@LaunchedEffect
        delay(1000)
        persistChanges(sync = false)
        if (title.isNotBlank() || textValue.text.isNotBlank()) {
            if (dirty || existingNote == null) updatedAt = System.currentTimeMillis()
            dirty = true
        }
    }

    // Guardar al salir con el gesto/botón "atrás" del sistema y al pasar a segundo plano
    BackHandler { close() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { persistChanges(sync = true) }
    // Al cerrar el editor sin pasar por "atrás" (p. ej. cambiar de nota en el panel lateral
    // de un plegable) se guarda también lo escrito en el último segundo.
    DisposableEffect(Unit) { onDispose { persistChanges(sync = true) } }

    fun updateBody(newValue: TextFieldValue, forceHistory: Boolean = false) {
        history.record(textValue, newValue, forceHistory)
        textValue = newValue
    }

    fun applyEdit(edit: TextEdit) = updateBody(textValue.apply(edit), forceHistory = true)

    fun onBodyChange(newValue: TextFieldValue) {
        val old = textValue
        if (newValue.text == old.text) {
            // Solo se movió el cursor (o cambió la composición del teclado).
            if (newValue.selection != old.selection) pendingStyles = emptySet()
            textValue = newValue
            return
        }
        if (newValue.selection.collapsed) {
            val cursor = newValue.selection.start
            val presentation = docCache.get(old.text).presentation
            // 1. Que borrar o sustituir texto no deje marcadores sueltos a la vista.
            //    (Viendo el Markdown tal cual los marcadores se ven, así que se editan a mano.)
            if (!rawMarkdown) reconcileEdit(old.text, newValue.text, cursor, presentation)?.let {
                updateBody(newValue.apply(it))
                return
            }
            // 2. Intro al principio de un título o elemento de lista: abre una línea encima.
            if (!rawMarkdown) newlineBeforeBlock(old.text, newValue.text, cursor, presentation)?.let {
                updateBody(newValue.apply(it))
                return
            }
            // 3. Negrita/cursiva… activadas sin selección: lo que se escribe lleva ese formato.
            applyPendingStyles(old.text, newValue.text, cursor, pendingStyles)?.let { (edit, shift) ->
                val insertStart = cursor - (newValue.text.length - old.text.length)
                val composition = newValue.composition
                    ?.takeIf { it.min >= insertStart }
                    ?.let { TextRange(it.start + shift, it.end + shift) }
                pendingStyles = emptySet()
                updateBody(TextFieldValue(edit.text, TextRange(edit.selectionStart), composition))
                return
            }
            // 4. Intro en una lista: continúa la lista.
            continueList(old.text, newValue.text, cursor)?.let {
                updateBody(newValue.apply(it))
                return
            }
            // 5. Primera letra de un elemento de lista: en mayúscula, como al empezar una frase.
            //    Se cierra la composición para que el teclado no vuelva a escribir la minúscula.
            capitalizeListItemStart(old.text, newValue.text, cursor)?.let {
                updateBody(TextFieldValue(it.text, TextRange(it.selectionStart)))
                return
            }
        }
        updateBody(newValue)
    }

    fun toggleInline(kind: InlineKind) {
        val sel = textValue.selection
        val presentation = docCache.get(textValue.text).presentation
        val edit = toggleInlineStyle(textValue.text, sel.min, sel.max, kind, presentation)
        if (edit != null) {
            pendingStyles = emptySet()
            if (edit.text == textValue.text) {
                textValue = textValue.copy(selection = TextRange(edit.selectionStart, edit.selectionEnd))
            } else {
                applyEdit(edit)
            }
        } else {
            pendingStyles = if (kind in pendingStyles) pendingStyles - kind else pendingStyles + kind
        }
        runCatching { bodyFocus.requestFocus() }
    }

    fun setHeading(prefix: LinePrefix?) {
        val sel = textValue.selection
        val current = lineBlockAt(textValue.text, sel.min)
        applyEdit(
            when {
                prefix == null -> clearLinePrefix(textValue.text, sel.min, sel.max)
                current == prefix -> clearLinePrefix(textValue.text, sel.min, sel.max)
                else -> toggleLinePrefix(textValue.text, sel.min, sel.max, prefix)
            }
        )
    }

    fun openLinkDialog() {
        val sel = textValue.selection
        val presentation = docCache.get(textValue.text).presentation
        val existing = linkAt(presentation, sel.min)
        linkDialog = if (existing != null) {
            LinkDialogState(
                label = textValue.text.substring(existing.contentStart, existing.contentEnd),
                url = existing.url.orEmpty(),
                existing = existing
            )
        } else {
            LinkDialogState(label = textValue.text.substring(sel.min, sel.max), url = "", existing = null)
        }
    }

    /** Abre el diálogo de tamaño para la imagen Markdown del tramo [start, end) del texto. */
    fun openImageResize(start: Int, end: Int) {
        val text = textValue.text
        if (start < 0 || end > text.length || start >= end) return
        val token = InlineMarkdown.parse(text, start, end).firstOrNull { it.kind == InlineKind.IMAGE }
        val snippet = if (token != null) text.substring(token.start, token.end) else text.substring(start, end)
        val source = token?.url ?: Regex("""!\[.*?]\((.*?)\)""").find(snippet)?.groupValues?.get(1) ?: return
        val exactStart = token?.start ?: start
        imageResize = ImageResizeState(exactStart, snippet, source)
    }

    /** Toque en la casilla de una tarea (la marca o desmarca) o en una imagen (cambia su tamaño). */
    fun onBodyTap(position: Offset): Boolean {
        if (rawMarkdown) return false
        val layout = bodyLayout ?: return false
        if (layout.lineCount == 0) return false
        val tappedLine = layout.getLineForVerticalPosition(position.y)
        if (position.y < layout.getLineTop(tappedLine) || position.y > layout.getLineBottom(tappedLine)) {
            return false
        }
        val rendered = docCache.get(textValue.text)
        val displayLength = layout.layoutInput.text.length
        val offset = layout.getOffsetForPosition(position)
        for (token in rendered.presentation.inlineTokens) {
            if (token.kind != InlineKind.IMAGE) continue
            val dStart = rendered.mapping.toDisplay(token.start)
            val dEnd = rendered.mapping.toDisplay(token.end)
            if (dEnd <= dStart || dEnd > displayLength) continue
            val first = layout.getBoundingBox(dStart)
            val last = layout.getBoundingBox(dEnd - 1)
            val top = minOf(first.top, last.top)
            val bottom = maxOf(first.bottom, last.bottom)
            val insideVertical = position.y in top..bottom
            val insideHorizontal = if (first.top == last.top) {
                position.x in first.left..last.right
            } else {
                offset in dStart until dEnd &&
                    position.x in layout.getLineLeft(tappedLine)..layout.getLineRight(tappedLine)
            }
            if (insideVertical && insideHorizontal && (offset in dStart until dEnd || offset == dEnd)) {
                openImageResize(token.start, token.end)
                return true
            }
        }
        val slop = 12f * context.resources.displayMetrics.density
        for (box in rendered.presentation.tasks) {
            val displayOffset = rendered.mapping.toDisplay(box.markerStart)
            if (displayOffset >= layout.layoutInput.text.length) continue
            val rect = layout.getBoundingBox(displayOffset)
            if (position.x in (rect.left - slop)..(rect.right + slop) && position.y in rect.top..rect.bottom) {
                updateBody(TextFieldValue(toggleTaskBox(textValue.text, box), textValue.selection), forceHistory = true)
                return true
            }
        }
        return false
    }

    fun linePrefix(prefix: LinePrefix) {
        val sel = textValue.selection
        applyEdit(toggleLinePrefix(textValue.text, sel.min, sel.max, prefix))
    }

    fun wrap(prefix: String, suffix: String = prefix) {
        val sel = textValue.selection
        applyEdit(toggleWrap(textValue.text, sel.min, sel.max, prefix, suffix))
    }

    fun insert(snippet: String) {
        val sel = textValue.selection
        applyEdit(insertAtCursor(textValue.text, sel.min, sel.max, snippet))
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val references = mutableListOf<String>()
            for (uri in uris) {
                try {
                    references += onAddImage(uri)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.w("NoteEditor", "No se pudo añadir la imagen $uri", e)
                    Toast.makeText(context, imageAddFailed, Toast.LENGTH_SHORT).show()
                }
            }
            if (references.isNotEmpty()) {
                val before = textValue.text.substring(0, textValue.selection.min)
                val lead = if (before.isEmpty() || before.endsWith("\n")) "" else "\n"
                insert(lead + references.joinToString("\n") { "![$imageAlt]($it)" } + "\n")
            }
        }
    }

    // Dictado: el reconocimiento de voz del sistema devuelve el texto y se escribe en el cursor.
    val dictationUnavailable = stringResource(R.string.dictation_unavailable)
    val dictationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (result.resultCode == android.app.Activity.RESULT_OK && !spoken.isNullOrBlank()) {
            val before = textValue.text.substring(0, textValue.selection.min)
            val lead = if (before.isEmpty() || before.last().isWhitespace()) "" else " "
            val phrase = if (startsSentence(before)) spoken.replaceFirstChar { it.uppercase() } else spoken
            insert(lead + phrase)
        }
    }
    fun startDictation() {
        val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
        try {
            dictationLauncher.launch(intent)
        } catch (_: android.content.ActivityNotFoundException) {
            Toast.makeText(context, dictationUnavailable, Toast.LENGTH_LONG).show()
        }
    }

    // Exportar la nota: a Markdown (fichero .md) o a PDF (impresión del sistema → «Guardar como PDF»).
    var showExport by remember { mutableStateOf(false) }
    val untitled = stringResource(R.string.untitled)
    val lockUnavailable = stringResource(R.string.app_lock_unavailable)
    val exportDone = stringResource(R.string.export_note_done)
    val exportFailed = stringResource(R.string.backup_failed)
    val exportMdLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val body = com.ferlagod.misnotas.data.backup.MarkdownFile.write(title, normalizeMarkdown(textValue.text), isPinned, selectedColor.key, updatedAt)
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(body.toByteArray(Charsets.UTF_8)) } ?: error("sin flujo")
        }.isSuccess
        Toast.makeText(context, if (ok) exportDone else exportFailed, Toast.LENGTH_SHORT).show()
    }
    // El WebView tiene que vivir hasta que la impresión termina de leerlo.
    val printWebView = remember { arrayOfNulls<android.webkit.WebView>(1) }
    fun exportPdf() {
        val jobName = title.ifBlank { untitled }
        val html = com.ferlagod.misnotas.ui.markdown.NoteHtml.render(title, textValue.text) { address ->
            when {
                address.startsWith(com.ferlagod.misnotas.data.attachment.AttachmentStore.SCHEME) ->
                    "file://" + com.ferlagod.misnotas.data.attachment.AttachmentStore.fileFor(
                        context, address.removePrefix(com.ferlagod.misnotas.data.attachment.AttachmentStore.SCHEME)
                    ).absolutePath
                address.startsWith("https://") || address.startsWith("http://") || address.startsWith("data:image/") -> address
                else -> null
            }
        }
        val webView = android.webkit.WebView(context)
        @Suppress("SetJavaScriptEnabled")
        webView.settings.javaScriptEnabled = false
        webView.settings.allowFileAccess = true
        webView.webViewClient = object : android.webkit.WebViewClient() {
            override fun onPageFinished(view: android.webkit.WebView, url: String?) {
                val printManager = context.getSystemService(android.print.PrintManager::class.java) ?: return
                printManager.print(jobName, view.createPrintDocumentAdapter(jobName), android.print.PrintAttributes.Builder().build())
            }
        }
        printWebView[0] = webView
        webView.loadDataWithBaseURL("file:///", html, "text/html", "utf-8", null)
    }

    val fileTooLarge = stringResource(R.string.attachment_too_large, (AttachmentStore.MAX_FILE_BYTES / (1024 * 1024)).toInt())
    val filePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            try {
                val link = onAddFile(uri)
                val before = textValue.text.substring(0, textValue.selection.min)
                val lead = if (before.isEmpty() || before.endsWith("\n")) "" else "\n"
                insert(lead + link + "\n")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("NoteEditor", "No se pudo adjuntar $uri", e)
                Toast.makeText(context, if (e.javaClass.simpleName == "AttachmentTooLargeException") fileTooLarge else imageAddFailed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val editorBackground = selectedColor.toEditorBackground(isDark)
    val findHighlight = com.ferlagod.misnotas.ui.theme.AccentOrange
    val plainBody = remember(textValue.text) { markdownPlainText(textValue.text) }
    val wordCount = remember(plainBody) {
        if (plainBody.isBlank()) 0
        else plainBody.trim().split(Regex("\\s+")).size
    }
    val charCount = plainBody.length
    val readingMinutes = (wordCount + 199) / 200
    val currentFolder = remember(selectedFolderId, folders) { folders.firstOrNull { it.id == selectedFolderId } }
    val canManage = existingNote != null || dirty

    Scaffold(
        topBar = {
            Column {
            TopAppBar(
                title = {
                    val formattedDate = remember(updatedAt) {
                        val locale = Locale.getDefault()
                        SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "dMMMjmm"), locale).format(Date(updatedAt))
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.edited_at, formattedDate),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (reminderAt != null) {
                            Text(
                                text = "🔔 " + formatReminder(reminderAt) +
                                    (if (reminderRepeat != 0) " · " + stringResource(repeatLabel(reminderRepeat)) else ""),
                                style = MaterialTheme.typography.labelMedium,
                                color = primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { showReminder = true }
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { close() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = primary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        // Quien ya usa el lápiz ha aprendido lo que explica el aviso.
                        if (isReadingMode) onDismissReadModeHint()
                        isReadingMode = !isReadingMode
                    }) {
                        Icon(
                            imageVector = if (isReadingMode) Icons.Rounded.Edit else Icons.Rounded.Visibility,
                            contentDescription = if (isReadingMode) stringResource(R.string.cd_edit_mode) else stringResource(R.string.cd_read_mode),
                            tint = if (isReadingMode) primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { isPinned = !isPinned }) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = stringResource(if (isPinned) R.string.unpin else R.string.cd_pin_note),
                            tint = if (isPinned) AccentOrange else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_more))
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.note_color)) },
                                leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    showColorPicker = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.move_to_folder)) },
                                leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    showFolderPicker = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(if (rawMarkdown) R.string.view_formatted else R.string.view_raw_markdown)) },
                                leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    rawMarkdown = !rawMarkdown
                                    if (rawMarkdown) isReadingMode = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.find_in_note)) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                enabled = textValue.text.isNotBlank(),
                                onClick = {
                                    showMenu = false
                                    isReadingMode = false
                                    showFind = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.share)) },
                                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                enabled = title.isNotBlank() || textValue.text.isNotBlank(),
                                onClick = {
                                    showMenu = false
                                    shareNote(context, title, textValue.text)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.export_note)) },
                                leadingIcon = { Icon(Icons.Rounded.FileDownload, contentDescription = null) },
                                enabled = title.isNotBlank() || textValue.text.isNotBlank(),
                                onClick = {
                                    showMenu = false
                                    showExport = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.copy_text)) },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                enabled = title.isNotBlank() || textValue.text.isNotBlank(),
                                onClick = {
                                    showMenu = false
                                    copyNote(context, title, textValue.text)
                                    Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
                                }
                            )
                            if (canManage) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.duplicate)) },
                                    leadingIcon = { Icon(Icons.Rounded.FileCopy, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        persistChanges(sync = false)
                                        coroutineScope.launch {
                                            onDuplicateNote(stableId)?.let(onOpenNote)
                                        }
                                    }
                                )
                                if (com.ferlagod.misnotas.ui.markdown.TaskEditing.hasCheckedToMove(textValue.text)) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.task_move_checked_end)) },
                                        leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            val sorted = com.ferlagod.misnotas.ui.markdown.TaskEditing.moveCheckedToEnd(textValue.text)
                                            updateBody(TextFieldValue(sorted, TextRange(textValue.selection.start.coerceAtMost(sorted.length))), forceHistory = true)
                                        }
                                    )
                                }
                                if (templates.any { it.id != stableId }) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.use_template)) },
                                        leadingIcon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            showTemplatePicker = true
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(if (reminderAt != null) R.string.reminder_edit else R.string.reminder_add)) },
                                    leadingIcon = { Icon(Icons.Rounded.Alarm, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        persistChanges(sync = false)
                                        showReminder = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.history_title)) },
                                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        persistChanges(sync = false)
                                        showHistory = true
                                    }
                                )
                                val locked = liveNote?.isLocked ?: existingNote?.isLocked ?: false
                                DropdownMenuItem(
                                    text = { Text(stringResource(if (locked) R.string.unlock_note else R.string.lock_note)) },
                                    leadingIcon = { Icon(if (locked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        if (!locked && !com.ferlagod.misnotas.util.AppLock.isAvailable(context)) {
                                            Toast.makeText(context, lockUnavailable, Toast.LENGTH_LONG).show()
                                        } else {
                                            persistChanges(sync = false)
                                            onSetLocked(stableId, !locked)
                                        }
                                    }
                                )
                                val archived = liveNote?.isArchived ?: existingNote?.isArchived ?: false
                                DropdownMenuItem(
                                    text = { Text(stringResource(if (archived) R.string.unarchive_action else R.string.archive_action)) },
                                    leadingIcon = { Icon(if (archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        persistChanges(sync = false)
                                        onSetArchived(stableId, !archived)
                                        // Al archivar, la nota sale de la vista actual: se cierra como en Keep.
                                        if (!archived) close()
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.move_to_trash), color = AccentRed) },
                                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = AccentRed) },
                                    onClick = {
                                        showMenu = false
                                        showDeleteConfirm = true
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = editorBackground)
            )
            AnimatedVisibility(visible = showFind) {
                FindBar(
                    query = findQuery,
                    onQueryChange = { findQuery = it; findIndex = 0 },
                    replacement = replaceText,
                    onReplacementChange = { replaceText = it },
                    showReplace = showReplace,
                    onToggleReplace = { showReplace = !showReplace },
                    position = if (findMatches.isEmpty()) 0 else findIndex + 1,
                    total = findMatches.size,
                    onPrevious = { if (findMatches.isNotEmpty()) findIndex = (findIndex - 1 + findMatches.size) % findMatches.size },
                    onNext = { if (findMatches.isNotEmpty()) findIndex = (findIndex + 1) % findMatches.size },
                    onReplace = {
                        findMatches.getOrNull(findIndex)?.let { range ->
                            val text = textValue.text
                            val updated = text.replaceRange(range.first, range.last + 1, replaceText)
                            applyEdit(TextEdit(updated, range.first + replaceText.length))
                        }
                    },
                    onReplaceAll = {
                        val updated = com.ferlagod.misnotas.util.FindInText.replaceAll(textValue.text, findQuery, replaceText)
                        if (updated != textValue.text) applyEdit(TextEdit(updated, textValue.selection.start.coerceAtMost(updated.length)))
                    },
                    onClose = { showFind = false; findQuery = ""; showReplace = false },
                    background = editorBackground
                )
            }
            }
        },
        bottomBar = {
            AnimatedVisibility(visible = !isReadingMode) {
                Column {
                val autoQuery = remember(textValue.text, textValue.selection, bodyFocused) {
                    if (!bodyFocused || !textValue.selection.collapsed) null
                    else com.ferlagod.misnotas.ui.markdown.Autocomplete.queryAt(textValue.text, textValue.selection.start)
                }
                val suggestions = remember(autoQuery, linkableNotes, knownTags) {
                    when (autoQuery?.kind) {
                        null -> emptyList()
                        com.ferlagod.misnotas.ui.markdown.Autocomplete.Kind.NOTE -> com.ferlagod.misnotas.ui.markdown.Autocomplete.filter(
                            linkableNotes.filter { it.id != stableId && it.title.isNotBlank() }.map { it.title },
                            autoQuery.text, com.ferlagod.misnotas.util.TextSearch::normalize
                        )
                        com.ferlagod.misnotas.ui.markdown.Autocomplete.Kind.TAG -> com.ferlagod.misnotas.ui.markdown.Autocomplete.filter(
                            knownTags, autoQuery.text, com.ferlagod.misnotas.util.TextSearch::normalize
                        )
                    }
                }
                if (autoQuery != null && suggestions.isNotEmpty()) {
                    SuggestionBar(
                        suggestions = suggestions,
                        prefix = if (autoQuery.kind == com.ferlagod.misnotas.ui.markdown.Autocomplete.Kind.TAG) "#" else "",
                        onPick = { value ->
                            val edit = com.ferlagod.misnotas.ui.markdown.Autocomplete.apply(textValue.text, textValue.selection.start, autoQuery, value)
                            applyEdit(edit)
                        }
                    )
                }
                val sel = textValue.selection
                val presentation = docCache.get(textValue.text).presentation
                val activeInline = activeInlineKinds(presentation, sel.min, sel.max) + pendingStyles
                val activeBlock = lineBlockAt(textValue.text, sel.min)
                FormattingToolbar(
                    canUndo = history.canUndo,
                    canRedo = history.canRedo,
                    activeInline = activeInline,
                    activeBlock = activeBlock,
                    showHeadingMenu = showHeadingMenu,
                    onHeadingMenu = { showHeadingMenu = it },
                    onUndo = { history.undo(textValue)?.let { textValue = it } },
                    onRedo = { history.redo(textValue)?.let { textValue = it } },
                    onHeading = { setHeading(it) },
                    onInline = { toggleInline(it) },
                    onBullet = { linePrefix(LinePrefix.BULLET) },
                    onNumbered = { linePrefix(LinePrefix.NUMBERED) },
                    onTask = { linePrefix(LinePrefix.TASK) },
                    onQuote = { linePrefix(LinePrefix.QUOTE) },
                    onIndent = { applyEdit(indentLines(textValue.text, textValue.selection.min, textValue.selection.max, outdent = false)) },
                    onOutdent = { applyEdit(indentLines(textValue.text, textValue.selection.min, textValue.selection.max, outdent = true)) },
                    onCode = {
                        if (textValue.selection.collapsed || !textValue.text.substring(textValue.selection.min, textValue.selection.max).contains('\n')) toggleInline(InlineKind.CODE)
                        else wrap("```\n", "\n```")
                    },
                    onLink = { openLinkDialog() },
                    onRule = { insert(if (textValue.text.substring(0, textValue.selection.min).let { it.isEmpty() || it.endsWith("\n") }) "---\n" else "\n---\n") },
                    onImage = {
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onFile = { filePickerLauncher.launch(arrayOf("*/*")) },
                    onNoteLink = { showNoteLinkPicker = true },
                    onDictate = { startDictation() }
                )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = editorBackground
    ) { paddingValues ->
        // En pantallas anchas (plegables abiertos, tablets) el texto no pasa de un ancho cómodo de lectura.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(editorScroll)
                .onGloballyPositioned { editorContentCoords = it }
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = READABLE_MAX_WIDTH)
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetaChip(
                    icon = Icons.Rounded.Folder,
                    tint = currentFolder?.let { f ->
                        NoteColor.fromKey(f.color).takeIf { it != NoteColor.DEFAULT }?.getAccentColor(isDark)
                    } ?: primary,
                    label = currentFolder?.name ?: stringResource(R.string.no_folder),
                    onClick = { showFolderPicker = true },
                    modifier = Modifier.weight(1f, fill = false)
                )
                MetaChip(
                    icon = Icons.Rounded.Palette,
                    tint = if (selectedColor == NoteColor.DEFAULT) MaterialTheme.colorScheme.onSurfaceVariant else selectedColor.getAccentColor(isDark),
                    label = stringResource(R.string.note_color),
                    onClick = { showColorPicker = true }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            BasicTextField(
                value = title,
                onValueChange = { title = it.replace("\n", " ") },
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                readOnly = isReadingMode,
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { innerTextField ->
                    if (title.isEmpty()) {
                        Text(
                            text = stringResource(R.string.title_hint),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                    }
                    innerTextField()
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedVisibility(visible = isReadingMode && showReadModeHint && textValue.text.isNotBlank()) {
                HintCard(
                    text = stringResource(R.string.hint_read_mode),
                    icon = Icons.Rounded.Visibility,
                    onDismiss = onDismissReadModeHint,
                    modifier = Modifier.padding(bottom = 14.dp)
                )
            }

            Crossfade(targetState = isReadingMode, label = "editor_mode_crossfade") { reading ->
                if (reading) {
                    if (textValue.text.isBlank()) {
                        Text(
                            text = stringResource(R.string.empty_note),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 200.dp)
                                .clickable { isReadingMode = false }
                        )
                    } else {
                        MarkdownReader(
                            markdownText = textValue.text,
                            primaryBlue = primary,
                            onToggleChecklist = { lineIndex ->
                                updateBody(TextFieldValue(toggleTaskLine(textValue.text, lineIndex)), forceHistory = true)
                            },
                            onTaskAction = { action, line ->
                                val result = com.ferlagod.misnotas.ui.markdown.TaskEditing.apply(textValue.text, line, action)
                                if (result != null) {
                                    updateBody(TextFieldValue(result.first), forceHistory = true)
                                }
                                result?.second?.takeIf { action == com.ferlagod.misnotas.ui.markdown.TaskAction.MOVE_UP || action == com.ferlagod.misnotas.ui.markdown.TaskAction.MOVE_DOWN }
                            },
                            onImageClick = { viewerImage = it },
                            onImageLongClick = { start, end, _ -> openImageResize(start, end) },
                            onOpenNoteLink = { target ->
                                persistChanges(sync = false)
                                onOpenNoteLink(target)
                            }
                        )
                        val backlinks by remember(stableId) { observeBacklinks(stableId) }.collectAsState(initial = emptyList())
                        if (backlinks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(24.dp))
                            HorizontalDivider(thickness = 0.5.dp)
                            Text(
                                stringResource(R.string.backlinks),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                            )
                            val untitledLabel = stringResource(R.string.untitled)
                            backlinks.forEach { link ->
                                Text(
                                    "↩ " + link.title.ifBlank { untitledLabel },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { persistChanges(sync = false); onOpenNote(link.id) }
                                        .padding(vertical = 6.dp)
                                )
                            }
                        }
                    }
                } else {
                    BasicTextField(
                        value = textValue,
                        onValueChange = ::onBodyChange,
                        visualTransformation = if (rawMarkdown) androidx.compose.ui.text.input.VisualTransformation.None else livePreview,
                        onTextLayout = { bodyLayout = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 24.sp,
                            fontFamily = if (rawMarkdown) androidx.compose.ui.text.font.FontFamily.Monospace else MaterialTheme.typography.bodyLarge.fontFamily
                        ),
                        cursorBrush = SolidColor(primary),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 350.dp)
                            .focusRequester(bodyFocus)
                            .bringIntoViewRequester(bodyBringIntoView)
                            .drawBehind {
                                val layout = bodyLayout ?: return@drawBehind
                                if (!showFind || findMatches.isEmpty()) return@drawBehind
                                val displayLength = layout.layoutInput.text.length
                                findMatches.forEachIndexed { i, range ->
                                    val start = toDisplay(range.first).coerceIn(0, displayLength)
                                    val end = toDisplay(range.last + 1).coerceIn(start, displayLength)
                                    if (end > start) {
                                        drawPath(layout.getPathForRange(start, end), findHighlight.copy(alpha = if (i == findIndex) 0.55f else 0.22f))
                                    }
                                }
                            }
                            .onGloballyPositioned { field ->
                                editorContentCoords?.takeIf { it.isAttached }?.let { content ->
                                    bodyTopInContent = content.localPositionOf(field, Offset.Zero).y
                                }
                            }
                            .onFocusChanged { bodyFocused = it.isFocused }
                            .pointerInput(Unit) {
                                // Se observa el toque sin consumirlo: el cursor se coloca igual.
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    val up = waitForUpOrCancellation(pass = PointerEventPass.Initial) ?: return@awaitEachGesture
                                    if ((up.position - down.position).getDistance() < viewConfiguration.touchSlop) {
                                        onBodyTap(up.position)
                                    }
                                }
                            },
                        decorationBox = { innerTextField ->
                            if (textValue.text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.note_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    lineHeight = 24.sp
                                )
                            }
                            innerTextField()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(
                    R.string.word_count_separator,
                    pluralStringResource(R.plurals.word_count, wordCount, wordCount),
                    pluralStringResource(R.plurals.char_count, charCount, charCount)
                ) + if (wordCount >= 200) "  •  " + pluralStringResource(R.plurals.reading_minutes, readingMinutes, readingMinutes) else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            title = stringResource(R.string.move_to_folder),
            folders = folders,
            selectedId = selectedFolderId,
            onDismiss = { showFolderPicker = false },
            onSelect = {
                selectedFolderId = it
                showFolderPicker = false
            }
        )
    }

    if (showColorPicker) {
        AlertDialog(
            onDismissRequest = { showColorPicker = false },
            title = { Text(stringResource(R.string.note_color), fontWeight = FontWeight.Bold) },
            text = {
                ColorPalette(
                    selected = selectedColor,
                    onSelect = {
                        selectedColor = it
                        showColorPicker = false
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { showColorPicker = false }) { Text(stringResource(R.string.close)) }
            }
        )
    }

    if (showExport) {
        AlertDialog(
            onDismissRequest = { showExport = false },
            title = { Text(stringResource(R.string.export_note), fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    TextButton(onClick = {
                        showExport = false
                        persistChanges(sync = false)
                        exportMdLauncher.launch(com.ferlagod.misnotas.data.backup.MarkdownFile.safeFileName(title.ifBlank { untitled }) + ".md")
                    }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.export_markdown)) }
                    TextButton(onClick = {
                        showExport = false
                        exportPdf()
                    }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.export_pdf)) }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExport = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showNoteLinkPicker) {
        NotePickerDialog(
            title = stringResource(R.string.fmt_note_link),
            notes = linkableNotes.filter { it.id != stableId && it.title.isNotBlank() },
            onPick = { note ->
                showNoteLinkPicker = false
                insert(com.ferlagod.misnotas.ui.markdown.NoteLinks.linkTo(note.title))
            },
            onDismiss = { showNoteLinkPicker = false }
        )
    }

    if (showTemplatePicker) {
        NotePickerDialog(
            title = stringResource(R.string.use_template),
            notes = templates.filter { it.id != stableId },
            onPick = { template ->
                showTemplatePicker = false
                val filled = com.ferlagod.misnotas.util.Templates.fill(template.content)
                if (title.isBlank()) title = com.ferlagod.misnotas.util.Templates.fill(template.title)
                if (textValue.text.isBlank()) {
                    val newValue = TextFieldValue(filled, TextRange(filled.length))
                    history.record(textValue, newValue, force = true)
                    textValue = newValue
                } else {
                    insert(filled)
                }
                isReadingMode = false
                persistChanges(sync = false)
            },
            onDismiss = { showTemplatePicker = false }
        )
    }

    if (showReminder) {
        ReminderDialog(
            current = reminderAt,
            currentRepeat = reminderRepeat,
            onConfirm = { at, repeat ->
                showReminder = false
                onSetReminder(stableId, at, repeat)
                if (at != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                    !com.ferlagod.misnotas.reminder.Reminders.canNotify(context)
                ) {
                    notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onDismiss = { showReminder = false }
        )
    }

    if (showHistory) {
        val revisions by remember(stableId) { observeRevisions(stableId) }.collectAsState(initial = emptyList())
        HistoryDialog(
            revisions = revisions,
            onRestore = { rev ->
                onRestoreRevision(stableId, rev.id) { restored ->
                    showHistory = false
                    val newValue = TextFieldValue(restored.content, TextRange(restored.content.length))
                    history.record(textValue, newValue, force = true)
                    title = restored.title
                    textValue = newValue
                    persistChanges(sync = true)
                }
            },
            onDelete = { onDeleteRevision(it.id) },
            onDismiss = { showHistory = false }
        )
    }

    if (showDeleteConfirm) {
        ConfirmDestructiveDialog(
            title = stringResource(R.string.move_to_trash_title),
            message = stringResource(R.string.move_to_trash_message),
            confirmLabel = stringResource(R.string.move_to_trash),
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                // Guardar antes los últimos cambios para que queden en la papelera
                persistChanges(sync = false)
                deleted = true
                onDeleteNote(stableId)
                showDeleteConfirm = false
                onBack()
            }
        )
    }

    viewerImage?.let { model ->
        ZoomableImageDialog(model = model, onDismiss = { viewerImage = null })
    }

    imageResize?.let { state ->
        val fullModel = rememberImageModel(state.source)
        ImageSizeDialog(
            source = state.source,
            onDismiss = { imageResize = null },
            onViewFullscreen = {
                imageResize = null
                if (fullModel != null) viewerImage = fullModel
            },
            onDelete = {
                imageResize = null
                val text = textValue.text
                val start = if (text.startsWith(state.snippet, state.start)) state.start else text.indexOf(state.snippet)
                if (start >= 0) {
                    var removeStart = start
                    var removeEnd = start + state.snippet.length
                    if ((removeStart == 0 || text[removeStart - 1] == '\n') &&
                        removeEnd < text.length && text[removeEnd] == '\n'
                    ) {
                        removeEnd++
                    } else if (removeEnd == text.length && removeStart > 0 && text[removeStart - 1] == '\n') {
                        removeStart--
                    }
                    val updated = text.removeRange(removeStart, removeEnd)
                    applyEdit(TextEdit(updated, removeStart.coerceAtMost(updated.length)))
                }
            },
            onConfirm = { percent ->
                imageResize = null
                val text = textValue.text
                // Por si el texto cambió mientras el diálogo estaba abierto (p. ej. una sincronización).
                val start = if (text.startsWith(state.snippet, state.start)) state.start else text.indexOf(state.snippet)
                if (start >= 0) {
                    val resized = ImageSizing.resizeAt(text, start, start + state.snippet.length, percent)
                    if (resized != text) {
                        val cursor = textValue.selection.start.coerceAtMost(resized.length)
                        updateBody(TextFieldValue(resized, TextRange(cursor)), forceHistory = true)
                    }
                }
            }
        )
    }

    linkDialog?.let { state ->
        LinkDialog(
            state = state,
            onDismiss = { linkDialog = null },
            onRemove = state.existing?.let { link ->
                {
                    applyEdit(removeLink(textValue.text, link))
                    linkDialog = null
                }
            },
            onConfirm = { label, url ->
                val sel = textValue.selection
                applyEdit(applyLink(textValue.text, sel.min, sel.max, label, url, state.existing))
                linkDialog = null
                runCatching { bodyFocus.requestFocus() }
            }
        )
    }
}

/** Imagen cuyo tamaño se cambia: dónde empieza, su Markdown completo y su dirección. */
private data class ImageResizeState(val start: Int, val snippet: String, val source: String)

/**
 * Diálogo para cambiar el ancho de una imagen de la nota, con vista previa. El 100 % la adapta
 * al ancho de la pantalla (el tamaño inicial de todas las imágenes).
 */
@Composable
private fun ImageSizeDialog(
    source: String,
    onDismiss: () -> Unit,
    onViewFullscreen: () -> Unit,
    onDelete: () -> Unit,
    onConfirm: (percent: Int) -> Unit
) {
    val model = rememberImageModel(source)
    var percent by remember { mutableIntStateOf(ImageSizing.widthPercent(source)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.image_size_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (model != null) {
                    NoteImage(
                        model = model,
                        contentDescription = null,
                        widthPercent = percent,
                        maxHeightFraction = 0.35f,
                        onClick = onViewFullscreen
                    )
                }
                Text(
                    text = if (percent >= ImageSizing.DEFAULT_PERCENT) stringResource(R.string.image_size_fit) else "$percent %",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Slider(
                    value = percent.toFloat(),
                    onValueChange = { percent = (it / 5f).roundToInt() * 5 },
                    valueRange = ImageSizing.MIN_PERCENT.toFloat()..ImageSizing.DEFAULT_PERCENT.toFloat(),
                    steps = (ImageSizing.DEFAULT_PERCENT - ImageSizing.MIN_PERCENT) / 5 - 1
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(25, 50, 75, 100).forEach { preset ->
                        TextButton(onClick = { percent = preset }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                            Text(
                                text = "$preset %",
                                fontWeight = if (percent == preset) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    if (model != null) {
                        TextButton(onClick = onViewFullscreen, contentPadding = PaddingValues(horizontal = 4.dp)) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.image_view_fullscreen))
                        }
                    }
                    TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = AccentRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.image_delete), color = AccentRed)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(percent) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/** Datos del diálogo de enlace: texto, dirección y el enlace que se edita (si ya existía). */
private data class LinkDialogState(val label: String, val url: String, val existing: InlineToken?)

@Composable
private fun LinkDialog(
    state: LinkDialogState,
    onDismiss: () -> Unit,
    onRemove: (() -> Unit)?,
    onConfirm: (label: String, url: String) -> Unit
) {
    var label by remember { mutableStateOf(state.label) }
    var url by remember { mutableStateOf(state.url) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fmt_link), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.replace("\n", " ") },
                    label = { Text(stringResource(R.string.link_text)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it.trim() },
                    label = { Text(stringResource(R.string.link_url)) },
                    placeholder = { Text("https://") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
                if (onRemove != null) {
                    TextButton(onClick = onRemove) { Text(stringResource(R.string.link_remove), color = AccentRed) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(label, url) }, enabled = url.isNotBlank()) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/** Ancho máximo del texto de la nota, para que las líneas no sean incómodas de leer. */
val READABLE_MAX_WIDTH = 760.dp

private fun noteAsPlainText(title: String, content: String): String =
    listOf(title.trim(), markdownPlainText(content).trim()).filter { it.isNotEmpty() }.joinToString("\n\n")

private fun shareNote(context: Context, title: String, content: String) {
    val body = noteAsPlainText(title, content)
    val uris = AttachmentStore.referencedIds(content)
        .mapNotNull { id ->
            AttachmentStore.fileFor(context, id).takeIf { it.exists() && it.length() > 0L }
        }
        .mapNotNull { file ->
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }.getOrNull()
        }
    if (body.isBlank() && uris.isEmpty()) return

    val send = when (uris.size) {
        0 -> Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
        }
        1 -> Intent(Intent.ACTION_SEND).apply {
            type = if (AttachmentStore.fileNames(content).isEmpty()) "image/*" else "*/*"
            putExtra(Intent.EXTRA_STREAM, uris.first())
            clipData = ClipData.newRawUri(null, uris.first())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        else -> Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = if (AttachmentStore.fileNames(content).isEmpty()) "image/*" else "*/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            val clip = ClipData.newRawUri(null, uris.first()).apply {
                for (uri in uris.drop(1)) addItem(ClipData.Item(uri))
            }
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }.apply {
        if (title.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, title.trim())
        if (body.isNotBlank()) putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(send, null))
}

private fun copyNote(context: Context, title: String, content: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(title.ifBlank { "Mis Notas" }, noteAsPlainText(title, content)))
}

@Composable
private fun MetaChip(
    icon: ImageVector,
    tint: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FormattingToolbar(
    canUndo: Boolean,
    canRedo: Boolean,
    activeInline: Set<InlineKind>,
    activeBlock: LinePrefix?,
    showHeadingMenu: Boolean,
    onHeadingMenu: (Boolean) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onHeading: (LinePrefix?) -> Unit,
    onInline: (InlineKind) -> Unit,
    onBullet: () -> Unit,
    onNumbered: () -> Unit,
    onTask: () -> Unit,
    onQuote: () -> Unit,
    onIndent: () -> Unit,
    onOutdent: () -> Unit,
    onCode: () -> Unit,
    onLink: () -> Unit,
    onRule: () -> Unit,
    onImage: () -> Unit,
    onFile: () -> Unit,
    onNoteLink: () -> Unit,
    onDictate: () -> Unit = {}
) {
    val primary = MaterialTheme.colorScheme.primary
    val isHeading = activeBlock == LinePrefix.HEADING1 || activeBlock == LinePrefix.HEADING2 || activeBlock == LinePrefix.HEADING3
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolbarButton(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.undo), primary, onUndo, enabled = canUndo)
            ToolbarButton(Icons.AutoMirrored.Rounded.Redo, stringResource(R.string.redo), primary, onRedo, enabled = canRedo)
            ToolbarDivider()
            Box {
                ToolbarButton(Icons.Rounded.Title, stringResource(R.string.fmt_heading), primary, { onHeadingMenu(true) }, active = isHeading)
                DropdownMenu(expanded = showHeadingMenu, onDismissRequest = { onHeadingMenu(false) }) {
                    HeadingMenuItem(stringResource(R.string.fmt_heading_1), 22.sp, activeBlock == LinePrefix.HEADING1) {
                        onHeadingMenu(false); onHeading(LinePrefix.HEADING1)
                    }
                    HeadingMenuItem(stringResource(R.string.fmt_heading_2), 19.sp, activeBlock == LinePrefix.HEADING2) {
                        onHeadingMenu(false); onHeading(LinePrefix.HEADING2)
                    }
                    HeadingMenuItem(stringResource(R.string.fmt_heading_3), 17.sp, activeBlock == LinePrefix.HEADING3) {
                        onHeadingMenu(false); onHeading(LinePrefix.HEADING3)
                    }
                    HeadingMenuItem(stringResource(R.string.fmt_normal_text), 15.sp, !isHeading, bold = false) {
                        onHeadingMenu(false); onHeading(null)
                    }
                }
            }
            ToolbarButton(Icons.Rounded.FormatBold, stringResource(R.string.fmt_bold), primary, { onInline(InlineKind.BOLD) }, active = InlineKind.BOLD in activeInline)
            ToolbarButton(Icons.Rounded.FormatItalic, stringResource(R.string.fmt_italic), primary, { onInline(InlineKind.ITALIC) }, active = InlineKind.ITALIC in activeInline)
            ToolbarButton(Icons.Rounded.FormatStrikethrough, stringResource(R.string.fmt_strike), primary, { onInline(InlineKind.STRIKE) }, active = InlineKind.STRIKE in activeInline)
            ToolbarDivider()
            ToolbarButton(Icons.Rounded.CheckBox, stringResource(R.string.fmt_task), primary, onTask, active = activeBlock == LinePrefix.TASK)
            ToolbarButton(Icons.AutoMirrored.Rounded.FormatListBulleted, stringResource(R.string.fmt_bullet), primary, onBullet, active = activeBlock == LinePrefix.BULLET)
            ToolbarButton(Icons.Rounded.FormatListNumbered, stringResource(R.string.fmt_numbered), primary, onNumbered, active = activeBlock == LinePrefix.NUMBERED)
            ToolbarButton(Icons.Rounded.FormatQuote, stringResource(R.string.fmt_quote), primary, onQuote, active = activeBlock == LinePrefix.QUOTE)
            ToolbarButton(Icons.AutoMirrored.Rounded.FormatIndentDecrease, stringResource(R.string.fmt_outdent), primary, onOutdent)
            ToolbarButton(Icons.AutoMirrored.Rounded.FormatIndentIncrease, stringResource(R.string.fmt_indent), primary, onIndent)
            ToolbarDivider()
            ToolbarButton(Icons.Rounded.Mic, stringResource(R.string.fmt_dictate), primary, onDictate)
            ToolbarButton(Icons.Rounded.Image, stringResource(R.string.fmt_image), primary, onImage)
            ToolbarButton(Icons.Rounded.AttachFile, stringResource(R.string.fmt_file), primary, onFile)
            ToolbarButton(Icons.Rounded.Link, stringResource(R.string.fmt_link), primary, onLink, active = InlineKind.LINK in activeInline)
            ToolbarButton(Icons.Rounded.DataObject, stringResource(R.string.fmt_note_link), primary, onNoteLink)
            ToolbarButton(Icons.Rounded.Code, stringResource(R.string.fmt_code), primary, onCode, active = InlineKind.CODE in activeInline)
            ToolbarButton(Icons.Rounded.HorizontalRule, stringResource(R.string.fmt_rule), primary, onRule)
        }
    }
}

/** Barra de buscar y reemplazar dentro de la nota, debajo de la barra superior. */
@Composable
private fun FindBar(
    query: String,
    onQueryChange: (String) -> Unit,
    replacement: String,
    onReplacementChange: (String) -> Unit,
    showReplace: Boolean,
    onToggleReplace: () -> Unit,
    position: Int,
    total: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onReplace: () -> Unit,
    onReplaceAll: () -> Unit,
    onClose: () -> Unit,
    background: Color
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Surface(color = background, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.find_in_note)) },
                    suffix = { if (query.isNotEmpty()) Text("$position/$total", style = MaterialTheme.typography.labelMedium) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onNext() }),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focus)
                )
                IconButton(onClick = onPrevious, enabled = total > 0) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(R.string.find_previous))
                }
                IconButton(onClick = onNext, enabled = total > 0) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(R.string.find_next))
                }
                IconButton(onClick = onToggleReplace) {
                    Icon(
                        Icons.Rounded.FindReplace,
                        contentDescription = stringResource(R.string.find_replace),
                        tint = if (showReplace) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
                }
            }
            if (showReplace) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = replacement,
                        onValueChange = onReplacementChange,
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.find_replace_with)) },
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onReplace, enabled = total > 0) { Text(stringResource(R.string.find_replace)) }
                    TextButton(onClick = onReplaceAll, enabled = total > 0) { Text(stringResource(R.string.find_replace_all)) }
                }
            }
        }
    }
}

/** Sugerencias del autocompletado (notas para `[[` o etiquetas para `#`), encima de la barra de formato. */
@Composable
private fun SuggestionBar(suggestions: List<String>, prefix: String, onPick: (String) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (value in suggestions) {
                androidx.compose.material3.SuggestionChip(
                    onClick = { onPick(value) },
                    label = { Text(prefix + value, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }
    }
}

@Composable
private fun ToolbarDivider() {
    VerticalDivider(modifier = Modifier
        .height(24.dp)
        .padding(horizontal = 4.dp))
}

@Composable
private fun HeadingMenuItem(label: String, size: androidx.compose.ui.unit.TextUnit, selected: Boolean, bold: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                fontSize = size,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        },
        onClick = onClick
    )
}

@Composable
private fun ToolbarButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    active: Boolean = false
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(44.dp)
            .padding(2.dp)
            .background(if (active) tint.copy(alpha = 0.16f) else Color.Transparent, RoundedCornerShape(10.dp))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.size(22.dp)
        )
    }
}
