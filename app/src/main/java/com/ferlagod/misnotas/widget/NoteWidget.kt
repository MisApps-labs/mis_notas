// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import com.ferlagod.misnotas.MainActivity
import com.ferlagod.misnotas.R
import com.ferlagod.misnotas.data.local.AppDatabase
import com.ferlagod.misnotas.data.local.model.SyncStatus
import com.ferlagod.misnotas.data.local.pref.AppSettings
import com.ferlagod.misnotas.data.local.pref.AuthPreferences
import com.ferlagod.misnotas.data.sync.SyncWorker
import com.ferlagod.misnotas.ui.markdown.markdownPreview
import com.ferlagod.misnotas.ui.markdown.toggleTaskLine
import com.ferlagod.misnotas.util.LanguageManager

/**
 * Widget de una sola nota (p. ej. la lista de la compra): muestra su texto y sus tareas se
 * marcan desde la pantalla de inicio. La nota se elige al colocar el widget.
 *
 * Privacidad: con el bloqueo de la app activado, la cuenta bloqueada o la nota bloqueada no
 * enseña el contenido.
 */
class NoteWidget : GlanceAppWidget() {

    /** Una línea de la nota tal como se pinta: tarea (con su línea en el texto) o texto. */
    private data class Line(val text: String, val taskLine: Int? = null, val checked: Boolean = false, val heading: Boolean = false)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val res = LanguageManager.localizedContext(context)
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val noteId = NoteWidgetStore.noteFor(context, widgetId)
        val note = noteId?.let { AppDatabase.getInstance(context).noteDao().getNoteById(it) }
        val auth = AuthPreferences.getInstance(context)
        val hidden = AppSettings.getInstance(context).state.value.appLock ||
            (auth.hasCredentials() && !auth.isKeyUnlocked()) || note?.isLocked == true
        val message = when {
            note == null || note.isDeleted -> res.getString(R.string.note_widget_missing)
            hidden -> res.getString(R.string.widget_locked)
            else -> null
        }
        val title = note?.title?.ifBlank { res.getString(R.string.untitled) }.orEmpty()
        val lines = if (message != null || note == null) emptyList() else parse(note.content)
        provideContent {
            GlanceTheme { Content(context, noteId, if (hidden) "" else title, lines, message) }
        }
    }

    private fun parse(markdown: String): List<Line> = markdown.lines().mapIndexedNotNull { index, raw ->
        val task = TASK.find(raw)
        when {
            task != null -> Line(
                text = "  ".repeat(task.groupValues[1].length / 2) + markdownPreview(task.groupValues[3], maxLines = 1).trim(),
                taskLine = index,
                checked = task.groupValues[2].isNotBlank()
            )
            raw.isBlank() -> null
            else -> Line(markdownPreview(raw, maxLines = 1).trim(), heading = raw.startsWith("#")).takeIf { it.text.isNotBlank() }
        }
    }

    @Composable
    private fun Content(context: Context, noteId: String?, title: String, lines: List<Line>, message: String?) {
        val open = if (noteId != null) actionStartActivity(MainActivity.openNoteIntent(context, noteId))
        else actionStartActivity(android.content.Intent(context, MainActivity::class.java))
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(20.dp)
                .padding(12.dp)
        ) {
            if (title.isNotEmpty()) {
                Text(
                    title,
                    maxLines = 1,
                    style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GlanceTheme.colors.primary),
                    modifier = GlanceModifier.fillMaxWidth().clickable(open)
                )
                Spacer(GlanceModifier.height(6.dp))
            }
            if (message != null) {
                Text(
                    message,
                    style = TextStyle(fontSize = 13.sp, color = GlanceTheme.colors.onSurfaceVariant),
                    modifier = GlanceModifier.padding(8.dp).clickable(open)
                )
                return@Column
            }
            LazyColumn {
                itemsIndexed(lines) { _, line ->
                    if (line.taskLine != null && noteId != null) {
                        CheckBox(
                            checked = line.checked,
                            onCheckedChange = actionRunCallback<ToggleTaskAction>(
                                actionParametersOf(ToggleTaskAction.NOTE to noteId, ToggleTaskAction.LINE to line.taskLine)
                            ),
                            text = line.text,
                            style = TextStyle(
                                fontSize = 14.sp,
                                color = if (line.checked) GlanceTheme.colors.onSurfaceVariant else GlanceTheme.colors.onSurface,
                                textDecoration = if (line.checked) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            modifier = GlanceModifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            line.text,
                            maxLines = 3,
                            style = TextStyle(
                                fontSize = if (line.heading) 14.sp else 13.sp,
                                fontWeight = if (line.heading) FontWeight.Bold else FontWeight.Normal,
                                color = GlanceTheme.colors.onSurface
                            ),
                            modifier = GlanceModifier.fillMaxWidth().padding(vertical = 3.dp).clickable(open)
                        )
                    }
                }
            }
        }
    }

    companion object {
        private val TASK = Regex("""^(\s*)[-*+] \[( |x|X)] (.*)$""")

        suspend fun updateAll(context: Context) {
            runCatching { NoteWidget().updateAll(context) }
        }
    }
}

/** Marca o desmarca una tarea de la nota desde el widget y la deja lista para sincronizar. */
class ToggleTaskAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val noteId = parameters[NOTE] ?: return
        val line = parameters[LINE] ?: return
        val dao = AppDatabase.getInstance(context).noteDao()
        val note = dao.getNoteById(noteId) ?: return
        if (note.isDeleted || note.isLocked) return
        val updated = toggleTaskLine(note.content, line)
        if (updated != note.content) {
            dao.upsertNote(
                note.copy(
                    content = updated,
                    updatedAt = System.currentTimeMillis(),
                    syncStatus = if (note.syncStatus == SyncStatus.PENDING_DELETE) note.syncStatus else SyncStatus.PENDING_UPLOAD
                )
            )
            SyncWorker.syncNow(context)
        }
        NoteWidget().update(context, glanceId)
        NotesWidget.requestUpdate(context)
    }

    companion object {
        val NOTE = ActionParameters.Key<String>("note_id")
        val LINE = ActionParameters.Key<Int>("line")
    }
}

/** Qué nota muestra cada widget (por su id de AppWidget). */
object NoteWidgetStore {
    private const val PREFS = "note_widgets"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun noteFor(context: Context, widgetId: Int): String? = prefs(context).getString("w_$widgetId", null)

    fun set(context: Context, widgetId: Int, noteId: String) = prefs(context).edit().putString("w_$widgetId", noteId).apply()

    fun remove(context: Context, widgetIds: IntArray) = prefs(context).edit().apply {
        widgetIds.forEach { remove("w_$it") }
    }.apply()
}

class NoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoteWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        NoteWidgetStore.remove(context, appWidgetIds)
    }
}
