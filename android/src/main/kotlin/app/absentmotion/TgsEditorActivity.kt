package app.absentmotion

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import app.absentmotion.tgs.TgsCodec
import app.absentmotion.tgs.TgsDocument
import app.absentmotion.tgs.json.JsonBool
import app.absentmotion.tgs.json.JsonObj
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * First native TGS workspace: edits the lossless Lottie layer tree and exports a valid
 * Telegram gzip document. Unsupported Lottie properties remain untouched in the JSON tree.
 */
class TgsEditorActivity : ComponentActivity() {
    private var document by mutableStateOf<TgsDocument?>(null)
    private var failure by mutableStateOf<String?>(null)
    private var changed by mutableStateOf(0)

    private val exportDocument = registerForActivityResult(ActivityResultContracts.CreateDocument("application/x-tgsticker")) { target ->
        val current = document ?: return@registerForActivityResult
        if (target != null) lifecycleScope.launch {
            runCatching {
                val bytes = withContext(Dispatchers.Default) { TgsCodec.writeTgs(current) }
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(target, "wt")?.use { it.write(bytes) }
                        ?: error("Cannot open the selected export location")
                }
            }.onSuccess { failure = "TGS exported successfully" }
                .onFailure { failure = it.message ?: "TGS export failed" }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val source = intent.data
        if (source == null) failure = "No TGS file was selected" else load(source)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val current = document
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("TGS Studio", style = MaterialTheme.typography.headlineSmall)
                            TextButton(onClick = { finish() }) { Text("Close") }
                        }
                        if (current == null) {
                            Text(failure ?: "Opening TGS…")
                        } else {
                            OutlinedTextField(
                                value = current.name.orEmpty(),
                                onValueChange = { current.name = it; changed++ },
                                label = { Text("Animation name") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                            Text("${current.width} × ${current.height} px  •  ${current.frameRate} FPS  •  ${"%.2f".format(current.durationSeconds)} s")
                            Text("Layers: ${current.layerCount}", style = MaterialTheme.typography.titleMedium)
                            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(current.layers.items.toList(), key = { index, item ->
                                    (item as? JsonObj)?.int("ind")?.toString() ?: "layer-$index"
                                }) { index, item ->
                                    val layer = item as? JsonObj
                                    if (layer != null) {
                                        Column(Modifier.fillMaxWidth().padding(8.dp)) {
                                            OutlinedTextField(
                                                value = layer.string("nm") ?: "Layer ${index + 1}",
                                                onValueChange = { layer.putString("nm", it); changed++ },
                                                label = { Text("Layer name") },
                                                modifier = Modifier.fillMaxWidth(),
                                                singleLine = true,
                                            )
                                            val type = when (layer.int("ty")) {
                                                0 -> "Precomposition"
                                                1 -> "Solid"
                                                2 -> "Image"
                                                3 -> "Null"
                                                4 -> "Shape"
                                                5 -> "Text"
                                                6 -> "Audio"
                                                else -> "Lottie layer"
                                            }
                                            Text("$type  •  index ${layer.int("ind") ?: index + 1}")
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                TextButton(onClick = {
                                                    if (index > 0) {
                                                        current.layers.items.add(index - 1, current.layers.items.removeAt(index))
                                                        changed++
                                                    }
                                                }, enabled = index > 0) { Text("Move up") }
                                                TextButton(onClick = {
                                                    if (index < current.layers.items.lastIndex) {
                                                        current.layers.items.add(index + 1, current.layers.items.removeAt(index))
                                                        changed++
                                                    }
                                                }, enabled = index < current.layers.items.lastIndex) { Text("Move down") }
                                                TextButton(onClick = {
                                                    layer["hd"] = JsonBool(layer["hd"] != JsonBool(true))
                                                    changed++
                                                }) { Text(if (layer["hd"] == JsonBool(true)) "Show" else "Hide") }
                                                TextButton(onClick = {
                                                    current.removeLayer(index)
                                                    changed++
                                                }) { Text("Delete") }
                                            }
                                        }
                                    } else {
                                        Text("Unsupported layer entry at ${index + 1}")
                                    }
                                }
                            }
                            Button(onClick = {
                                exportDocument.launch((current.name?.takeIf { it.isNotBlank() } ?: "telegram-sticker") + ".tgs")
                            }, modifier = Modifier.fillMaxWidth()) { Text("Export TGS") }
                            Text("Edits: $changed", style = MaterialTheme.typography.labelSmall)
                        }
                        failure?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                    }
                }
            }
        }
    }

    private fun load(uri: Uri) {
        lifecycleScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use(TgsCodec::read)
                        ?: error("Cannot read the selected file")
                }
            }.onSuccess { document = it }
                .onFailure { failure = it.message ?: "The selected file is not a valid TGS/Lottie document" }
        }
    }
}
