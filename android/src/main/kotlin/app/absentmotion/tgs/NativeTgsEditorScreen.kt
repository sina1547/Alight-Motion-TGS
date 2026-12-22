package app.absentmotion.tgs

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.sina.tgsstudio.interop.NativeTgsFrameRenderer
import ir.sina.tgsstudio.interop.NativeTgsSession
import ir.sina.tgsstudio.renderer.PropEval
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NativeTgsEditorScreen(
    session: NativeTgsSession,
    title: String,
    onEdited: () -> Unit,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedIndex by remember(session) { mutableIntStateOf(0) }
    var frame by remember(session) { mutableFloatStateOf(session.document.inPoint.toFloat()) }
    var renderRevision by remember(session) { mutableIntStateOf(0) }
    var renderer by remember(session) { mutableStateOf<NativeTgsFrameRenderer?>(null) }
    var preview by remember(session) { mutableStateOf<Bitmap?>(null) }

    DisposableEffect(renderer) {
        val active = renderer
        onDispose { active?.close() }
    }

    LaunchedEffect(session, renderRevision) {
        renderer = null
        preview = null
        renderer = withContext(Dispatchers.Default) {
            session.createFrameRenderer(context.contentResolver)
        }
    }

    LaunchedEffect(renderer, frame) {
        val active = renderer ?: return@LaunchedEffect
        preview = withContext(Dispatchers.Default) { active.render(frame.toDouble(), null) }
    }

    BackHandler(onBack = onExit)

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/x-tgsticker"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    val bytes = withContext(Dispatchers.Default) { session.exportTgs() }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                            ?: error("Cannot open the selected export destination.")
                    }
                }
                result.exceptionOrNull()?.let {
                    Toast.makeText(context, it.message ?: "TGS export failed", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val layers = session.document.layers
    val selected = layers.getOrNull(selectedIndex)
    val transform = selected?.raw?.obj("ks")
    val position = PropEval.values(transform?.obj("p"), frame.toDouble()) ?: doubleArrayOf(0.0, 0.0)
    val scale = PropEval.values(transform?.obj("s"), frame.toDouble()) ?: doubleArrayOf(100.0, 100.0)
    val rotation = PropEval.number(transform?.obj("r"), frame.toDouble(), 0.0)
    val opacity = PropEval.number(transform?.obj("o"), frame.toDouble(), 100.0)
    val minFrame = session.document.inPoint.toFloat()
    val maxFrame = session.document.outPoint.toFloat().coerceAtLeast(minFrame + 1f)

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onExit) { Text("Back") }
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                TextButton(onClick = { session.editor.undo(); renderRevision++; onEdited() }) { Text("Undo") }
                TextButton(onClick = { session.editor.redo(); renderRevision++; onEdited() }) { Text("Redo") }
                Button(onClick = {
                    val fileName = title.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "Telegram-Sticker" } + ".tgs"
                    exportLauncher.launch(fileName)
                }) { Text("Export TGS") }
            }

            Card(Modifier.fillMaxWidth().height(230.dp)) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                    preview?.let {
                        Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    } ?: Text("Rendering TGS…")
                }
            }

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Timeline", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.weight(1f))
                    Text("Frame ${frame.toInt()} / ${session.document.outPoint.toInt()}")
                }
                Slider(
                    value = frame.coerceIn(minFrame, maxFrame),
                    onValueChange = { frame = it },
                    onValueChangeFinished = { session.setFrame(frame.toDouble()); renderRevision++ },
                    valueRange = minFrame..maxFrame,
                )
            }

            Text("Layers", style = MaterialTheme.typography.titleMedium)
            if (layers.isEmpty()) {
                Text("This TGS document has no layers.")
            } else {
                layers.forEachIndexed { index, layer ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { selectedIndex = index }, modifier = Modifier.weight(1f)) {
                            Text(
                                if (index == selectedIndex) "• ${layer.name.ifBlank { "Layer ${index + 1}" }}" else layer.name.ifBlank { "Layer ${index + 1}" },
                                maxLines = 1,
                            )
                        }
                        Checkbox(
                            checked = !layer.hidden,
                            onCheckedChange = {
                                session.setLayerVisible(index, it)
                                renderRevision++
                                onEdited()
                            },
                        )
                    }
                }
            }

            if (selected != null) {
                Text(selected.name.ifBlank { "Layer ${selectedIndex + 1}" }, style = MaterialTheme.typography.titleMedium)
                NativeTgsValueSlider("Position X", position.getOrElse(0) { 0.0 }, 0f..session.width.toFloat().coerceAtLeast(1f)) {
                    session.setLayerPosition(selectedIndex, it, position.getOrElse(1) { 0.0 })
                    renderRevision++
                    onEdited()
                }
                NativeTgsValueSlider("Position Y", position.getOrElse(1) { 0.0 }, 0f..session.height.toFloat().coerceAtLeast(1f)) {
                    session.setLayerPosition(selectedIndex, position.getOrElse(0) { 0.0 }, it)
                    renderRevision++
                    onEdited()
                }
                NativeTgsValueSlider("Scale X", scale.getOrElse(0) { 100.0 }, 0f..300f) {
                    session.setLayerScale(selectedIndex, it, scale.getOrElse(1) { 100.0 })
                    renderRevision++
                    onEdited()
                }
                NativeTgsValueSlider("Scale Y", scale.getOrElse(1) { 100.0 }, 0f..300f) {
                    session.setLayerScale(selectedIndex, scale.getOrElse(0) { 100.0 }, it)
                    renderRevision++
                    onEdited()
                }
                NativeTgsValueSlider("Rotation", rotation, -180f..180f) {
                    session.setLayerRotation(selectedIndex, it)
                    renderRevision++
                    onEdited()
                }
                NativeTgsValueSlider("Opacity", opacity, 0f..100f) {
                    session.setLayerOpacity(selectedIndex, it)
                    renderRevision++
                    onEdited()
                }
            }
        }
    }
}

@Composable
private fun NativeTgsValueSlider(
    label: String,
    initial: Double,
    range: ClosedFloatingPointRange<Float>,
    onCommit: (Double) -> Unit,
) {
    var value by remember(label, initial) { mutableFloatStateOf(initial.toFloat().coerceIn(range.start, range.endInclusive)) }
    LaunchedEffect(initial) { value = initial.toFloat().coerceIn(range.start, range.endInclusive) }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.weight(1f))
            Text(String.format(Locale.US, "%.1f", value), style = MaterialTheme.typography.labelMedium)
        }
        Slider(
            value = value,
            onValueChange = { value = it },
            onValueChangeFinished = { onCommit(value.toDouble()) },
            valueRange = range,
        )
    }
}
