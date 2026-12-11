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
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import ir.sina.tgsstudio.data.AppPrefs
import ir.sina.tgsstudio.data.ProjectStore
import ir.sina.tgsstudio.editor.EditorSession
import ir.sina.tgsstudio.parser.TgsCodec
import ir.sina.tgsstudio.ui.EditorScreen
import ir.sina.tgsstudio.ui.EditorState
import ir.sina.tgsstudio.ui.Lang
import ir.sina.tgsstudio.ui.StudioTextSettings
import ir.sina.tgsstudio.ui.StudioTheme
import ir.sina.tgsstudio.ui.WithLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_TGS_IMPORT_BYTES = 64 * 1024 * 1024

class TgsEditorActivity : ComponentActivity() {
    private var editorState by mutableStateOf<EditorState?>(null)
    private var failure by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = AppPrefs(this)
        val store = ProjectStore(this)
        val lang = prefs.language()
        StudioTextSettings.configure(prefs.uiFontScale, prefs.uiFontFamily)

        setContent {
            var theme by remember { mutableStateOf(prefs.themeSetting) }
            var accent by remember { mutableStateOf(prefs.themeAccent) }
            StudioTheme(theme, accent) {
                val current = editorState
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (current == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            val message = failure
                            if (message == null) {
                                CircularProgressIndicator()
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(24.dp),
                                ) {
                                    Text(message, color = MaterialTheme.colorScheme.error)
                                    TextButton(onClick = { finish() }) { Text(if (lang == Lang.FA) "بستن" else "Close") }
                                }
                            }
                        }
                    } else {
                        WithLanguage(lang) {
                            EditorScreen(current, store, lang) { finish() }
                        }
                    }
                }
            }
        }

        val source = intent.data
        if (source == null) {
            failure = if (lang == Lang.FA) "فایل TGS برای بازکردن دریافت نشد." else "No TGS file was provided."
        } else {
            loadTgs(source, store, prefs, lang)
        }
    }

    private fun loadTgs(uri: Uri, store: ProjectStore, prefs: AppPrefs, lang: Lang) {
        lifecycleScope.launch {
            runCatching {
                val displayName = withContext(Dispatchers.IO) {
                    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    } ?: "Imported.tgs"
                }
                val bytes = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(64 * 1024)
                        var total = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= MAX_TGS_IMPORT_BYTES) { "TGS file exceeds the 64 MB import limit." }
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    } ?: error("Cannot read the selected TGS file.")
                }
                val document = withContext(Dispatchers.Default) { TgsCodec.read(bytes) }
                val name = displayName.substringBeforeLast('.').takeIf { it.isNotBlank() } ?: "Imported TGS"
                document.name = name
                val info = withContext(Dispatchers.IO) { store.create(document, name) }
                EditorState(info.id, info.name, EditorSession(document), prefs)
            }.onSuccess { editorState = it }
                .onFailure {
                    failure = it.message ?: if (lang == Lang.FA) "بازکردن فایل TGS ناموفق بود." else "Could not open the TGS file."
                }
        }
    }
}
