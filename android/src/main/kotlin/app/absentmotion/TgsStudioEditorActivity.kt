package app.absentmotion

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import ir.sina.tgsstudio.data.AppPrefs
import ir.sina.tgsstudio.data.ProjectInfo
import ir.sina.tgsstudio.data.ProjectStore
import ir.sina.tgsstudio.document.LottieDocument
import ir.sina.tgsstudio.editor.EditorSession
import ir.sina.tgsstudio.parser.TgsCodec
import ir.sina.tgsstudio.ui.EditorScreen
import ir.sina.tgsstudio.ui.EditorState
import ir.sina.tgsstudio.ui.StudioTextSettings
import ir.sina.tgsstudio.ui.StudioTheme
import ir.sina.tgsstudio.ui.WithLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Opens Telegram stickers in the real TGS Studio editor while keeping AbsentMotion
 * as the host application and home experience.
 */
class TgsStudioEditorActivity : ComponentActivity() {
    private lateinit var projectStore: ProjectStore
    private lateinit var prefs: AppPrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectStore = ProjectStore(applicationContext)
        prefs = AppPrefs(applicationContext)
        StudioTextSettings.configure(prefs.uiFontScale, prefs.uiFontFamily)
        val source = intent.data

        setContent {
            var editor by remember { mutableStateOf<EditorState?>(null) }
            var failure by remember { mutableStateOf<String?>(null) }

            StudioTheme(prefs.themeSetting, prefs.themeAccent) {
                LaunchedEffect(source) {
                    if (source == null) {
                        failure = "No TGS file was selected."
                    } else {
                        runCatching {
                            val loaded = withContext(Dispatchers.IO) {
                                val name = displayName(source)
                                val doc = contentResolver.openInputStream(source)?.use { TgsCodec.read(it) }
                                    ?: error("The selected TGS file cannot be opened.")
                                val projectName = name.substringBeforeLast('.').takeIf { it.isNotBlank() }
                                    ?: doc.name?.takeIf { it.isNotBlank() } ?: "Telegram Sticker"
                                doc.name = projectName
                                val info = projectStore.create(doc, projectName)
                                info to doc
                            }
                            editor = EditorState(
                                loaded.first.id,
                                loaded.first.name,
                                EditorSession(loaded.second),
                                prefs,
                            )
                        }.onFailure { error ->
                            failure = error.message ?: "Could not open this TGS file."
                        }
                    }
                }

                WithLanguage(prefs.language()) {
                    val current = editor
                    if (current != null) {
                        EditorScreen(current, projectStore, prefs.language()) { finish() }
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (failure == null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(androidx.compose.ui.unit.dp(12))) {
                                    CircularProgressIndicator()
                                    Text("Opening TGS in TGS Studio…")
                                }
                            } else {
                                Text(failure.orEmpty(), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun displayName(uri: Uri): String {
        val queried = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
        return queried ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Telegram Sticker.tgs"
    }
}
