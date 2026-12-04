// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import com.ferlagod.misnotas.R
import com.ferlagod.misnotas.data.local.AppDatabase
import com.ferlagod.misnotas.data.local.entity.NoteEntity
import com.ferlagod.misnotas.data.local.pref.AppSettings
import com.ferlagod.misnotas.data.local.pref.ThemeMode
import com.ferlagod.misnotas.ui.theme.MisNotasTheme
import com.ferlagod.misnotas.util.AppLock
import com.ferlagod.misnotas.util.LanguageManager
import kotlinx.coroutines.launch

/**
 * Se abre al colocar el widget de una nota: lista las notas para elegir cuál muestra.
 * Con el bloqueo de la app activado pide antes la huella o el PIN.
 */
class NoteWidgetConfigActivity : ComponentActivity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var unlocked by mutableStateOf(false)

    private val confirmCredential = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) unlocked = true else finish()
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguageManager.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Si se sale sin elegir, el sistema no coloca el widget.
        setResult(Activity.RESULT_CANCELED)
        widgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val settings = AppSettings.getInstance(this).state.value
        if (settings.appLock && AppLock.isAvailable(this)) {
            val intent = AppLock.authenticate(
                this,
                getString(R.string.app_lock_prompt_title),
                getString(R.string.app_lock_prompt_subtitle)
            ) { ok -> if (ok) unlocked = true else finish() }
            if (intent != null) confirmCredential.launch(intent)
        } else {
            unlocked = true
        }

        setContent {
            val dark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            MisNotasTheme(darkTheme = dark, amoled = settings.amoled) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var notes by remember { mutableStateOf<List<NoteEntity>>(emptyList()) }
                    LaunchedEffect(unlocked) {
                        if (unlocked) {
                            notes = AppDatabase.getInstance(this@NoteWidgetConfigActivity).noteDao().getWidgetNotes(500)
                        }
                    }
                    Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
                        Text(
                            stringResource(R.string.note_widget_pick),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(20.dp)
                        )
                        if (unlocked) {
                            val untitled = stringResource(R.string.untitled)
                            LazyColumn {
                                items(notes, key = { it.id }) { note ->
                                    Text(
                                        text = (if (note.isPinned) "📌 " else "") + (if (note.isLocked) "🔒 " else "") +
                                            note.title.ifBlank { untitled },
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { pick(note.id) }
                                            .padding(horizontal = 20.dp, vertical = 14.dp)
                                    )
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun pick(noteId: String) {
        NoteWidgetStore.set(this, widgetId, noteId)
        lifecycleScope.launch {
            runCatching {
                val glanceId = GlanceAppWidgetManager(this@NoteWidgetConfigActivity).getGlanceIdBy(widgetId)
                NoteWidget().update(this@NoteWidgetConfigActivity, glanceId)
            }
            setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
            finish()
        }
    }
}
