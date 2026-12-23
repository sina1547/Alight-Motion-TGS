package app.absentmotion

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import ir.sina.tgsstudio.interop.NativeTgsEngine
import ir.sina.tgsstudio.interop.NativeTgsFrameRenderer
import ir.sina.tgsstudio.interop.NativeTgsProjectStore
import ir.sina.tgsstudio.interop.NativeTgsSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

class NativeTgsEditorActivity : ComponentActivity() {
    private val nativeStore by lazy { NativeTgsProjectStore(File(filesDir, "native-tgs-projects")) }
    private var session by mutableStateOf<NativeTgsSession?>(null)
    private var loadError by mutableStateOf<String?>(null)
    private var projectId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectId = savedInstanceState?.getString(STATE_PROJECT_ID)
        setContent {
            MaterialTheme {
                NativeTgsEditorScreen(
                    session = session,
                    error = loadError,
                    onSave = { saveNativeDocument() },
                    onClose = { finish() },
                )
            }
        }
        lifecycleScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val id = projectId
                    if (id != null) {
                        nativeStore.load(id) ?: error("The saved native TGS document is missing.")
                    } else {
                        val sharedUri = if (Build.VERSION.SDK_INT >= 33) {
                            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                        }
                        val uri = intent.data ?: sharedUri ?: error("No TGS document was supplied.")
                        val bytes = contentResolver.openInputStream(uri)?.use { input ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(16 * 1024)
                            var total = 0L
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= NativeTgsEngine.MAX_TGS_BYTES) { "TGS document exceeds the native import limit." }
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } ?: error("TGS document could not be read.")
                        val opened = NativeTgsEngine.open(bytes)
                        val newId = UUID.randomUUID().toString().replace("-", "")
                        nativeStore.save(newId, opened)
                        projectId = newId
                        opened
                    }
                }
            }.onSuccess { session = it }
                .onFailure { loadError = it.message ?: "Unable to open this TGS document." }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(STATE_PROJECT_ID, projectId)
        super.onSaveInstanceState(outState)
    }

    private fun saveNativeDocument() {
        val current = session ?: return
        val id = projectId ?: return
        lifecycleScope.launch {
            runCatching { withContext(Dispatchers.IO) { nativeStore.save(id, current) } }
                .onFailure { loadError = "Save failed: ${it.message}" }
        }
    }

    companion object {
        private const val STATE_PROJECT_ID = "native_tgs_project_id"
        fun intent(context: Context, uri: Uri): Intent =
            Intent(context, NativeTgsEditorActivity::class.java)
                .setData(uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

@Composable
private fun NativeTgsEditorScreen(
    session: NativeTgsSession?,
    error: String?,
    onSave: () -> Unit,
    onClose: () -> Unit,
) {
    var selectedLayer by remember(session) { mutableIntStateOf(0) }
    var frame by remember(session) { mutableFloatStateOf(session?.inPoint?.toFloat() ?: 0f) }
    var revision by remember(session) { mutableIntStateOf(0) }
    var opacity by remember(session, selectedLayer) { mutableFloatStateOf(100f) }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF151922)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("TGS Motion · Native Editor", color = Color.White, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) { Text("Close") }
            Button(onClick = onSave, enabled = session != null) { Text("Save TGS") }
        }
        if (error != null) {
            Text(error, color = Color(0xFFFF8A80))
        } else if (session == null) {
            Text("Opening native TGS document…", color = Color.White)
        } else {
            val current = session
            val minFrame = current.inPoint.toFloat()
            val maxFrame = current.outPoint.toFloat().coerceAtLeast(minFrame + 1f)
            val renderer = remember(current, revision) { current.createFrameRenderer() }
            DisposableEffect(renderer) { onDispose { renderer.close() } }
            var preview by remember(renderer, frame) { mutableStateOf<android.graphics.Bitmap?>(null) }
            LaunchedEffect(renderer, frame) {
                preview = withContext(Dispatchers.Default) { renderer.render(frame.toDouble()) }
            }
            Text(
                "${current.width} × ${current.height}   ·   ${current.frameRate.toInt()} FPS   ·   ${current.layerCount} layers",
                color = Color(0xFFB8C5D8),
            )
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxWidth().weight(1f).background(Color(0xFF0B0E13)),
                contentAlignment = Alignment.Center,
            ) {
                preview?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "TGS frame preview",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
            Text("Frame ${frame.toInt()} / ${maxFrame.toInt()}", color = Color.White)
            Slider(
                value = frame.coerceIn(minFrame, maxFrame),
                onValueChange = { frame = it },
                valueRange = minFrame..maxFrame,
            )
            Text("Layers", color = Color.White)
            LazyRow(
                modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp, max = 64.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(current.layerNames) { index, name ->
                    TextButton(onClick = {
                        selectedLayer = index
                        opacity = 100f
                    }) {
                        Text(if (selectedLayer == index) "• ${name}" else name, color = if (selectedLayer == index) Color(0xFF80CBC4) else Color.White)
                    }
                }
            }
            if (selectedLayer in 0 until current.layerCount) {
                Text("Layer opacity: ${opacity.toInt()}%", color = Color.White)
                Slider(
                    value = opacity,
                    onValueChange = { opacity = it },
                    onValueChangeFinished = {
                        current.setLayerOpacity(selectedLayer, opacity.toDouble())
                        revision++
                        onSave()
                    },
                    valueRange = 0f..100f,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        current.setLayerVisible(selectedLayer, false)
                        revision++
                        onSave()
                    }) { Text("Hide") }
                    Button(onClick = {
                        current.setLayerVisible(selectedLayer, true)
                        revision++
                        onSave()
                    }) { Text("Show") }
                    Button(onClick = {
                        current.setLayerRotation(selectedLayer, 15.0)
                        revision++
                        onSave()
                    }) { Text("Rotate 15°") }
                }
            }
        }
    }
}
