package ir.sina.alightmotiontgs

import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieDrawable
import ir.sina.tgsstudio.document.LayerRef
import ir.sina.tgsstudio.document.LottieDocument
import ir.sina.tgsstudio.document.json.JsonObj
import ir.sina.tgsstudio.editor.Creator
import ir.sina.tgsstudio.editor.EditorSession
import ir.sina.tgsstudio.editor.EffectKind
import ir.sina.tgsstudio.editor.EffectParams
import ir.sina.tgsstudio.editor.KeyframeOps
import ir.sina.tgsstudio.editor.LayerTarget
import ir.sina.tgsstudio.editor.Target
import ir.sina.tgsstudio.export.Exporter
import ir.sina.tgsstudio.export.Validator
import ir.sina.tgsstudio.parser.TgsCodec
import ir.sina.tgsstudio.renderer.Bezier
import ir.sina.tgsstudio.renderer.PropEval
import ir.sina.tgsstudio.renderer.Rgba

private val Ink = Color(0xFF10151D)
private val Panel = Color(0xFF19222D)
private val Accent = Color(0xFF25D6B2)
private val Muted = Color(0xFF9BA9B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(16, 21, 29)
        window.navigationBarColor = android.graphics.Color.rgb(16, 21, 29)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Ink, surface = Panel)) { MotionApp() } }
    }
}

@Composable
private fun MotionApp() {
    val context = LocalContext.current
    var session by remember { mutableStateOf<EditorSession?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("یک پروژه بساز یا فایل TGS وارد کن.") }
    var projectName by remember { mutableStateOf("My Motion") }
    var widthText by remember { mutableStateOf("512") }
    var heightText by remember { mutableStateOf("512") }
    var fpsText by remember { mutableStateOf("30") }
    var showNew by remember { mutableStateOf(false) }
    var showText by remember { mutableStateOf(false) }
    var textValue by remember { mutableStateOf("Hello") }
    var textSize by remember { mutableStateOf("96") }
    var showEffects by remember { mutableStateOf(false) }
    var playhead by remember { mutableFloatStateOf(0f) }
    var exportBytes by remember { mutableStateOf<ByteArray?>(null) }
    var exportMime by remember { mutableStateOf("application/x-tgsticker") }
    var exportName by remember { mutableStateOf("animation.tgs") }

    fun refresh(message: String? = null) {
        revision++
        session?.let { playhead = it.frame.toFloat() }
        if (message != null) status = message
    }
    fun openNewProject() {
        val w = widthText.toIntOrNull()?.coerceIn(16, 4096) ?: 512
        val h = heightText.toIntOrNull()?.coerceIn(16, 4096) ?: 512
        val fps = fpsText.toDoubleOrNull()?.coerceIn(1.0, 120.0) ?: 30.0
        val doc = Creator.blankDocument(projectName.ifBlank { "My Motion" }, w, h, fps)
        session = EditorSession(doc)
        revision++
        playhead = 0f
        status = "پروژه جدید ساخته شد: ${w}×${h} • ${fps} FPS"
    }

    val importTgs = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("فایل قابل خواندن نیست")
            val doc = TgsCodec.read(bytes)
            session = EditorSession(doc)
            refresh("TGS وارد شد: ${doc.layers.size} لایه • ${doc.width}×${doc.height}")
        }.onFailure { status = "خطای ورود: ${it.message}" }
    }
    val importSvg = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val s = session
        if (uri != null && s != null) runCatching {
            val svg = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("SVG قابل خواندن نیست")
            val result = s.addSvg(svg, s.selection.singleOrNull())
            refresh(if (result?.groups?.isNotEmpty() == true) "SVG به پروژه اضافه شد." else "در SVG مسیر قابل واردکردن پیدا نشد.")
        }.onFailure { status = "خطای SVG: ${it.message}" }
    }
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
        if (uri != null) runCatching {
            val bytes = exportBytes ?: error("داده خروجی موجود نیست")
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("ذخیره فایل ناموفق بود")
            status = "فایل ذخیره شد: ${bytes.size} بایت"
        }.onFailure { status = "خطای خروجی: ${it.message}" }
    }

    if (session == null) {
        Column(Modifier.fillMaxSize().background(Ink).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Spacer(Modifier.height(24.dp))
            Text("SINA MOTION", color = Accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text("Alight Motion TGS", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("ویرایشگر موشن مستقل با موتور TGS Studio", color = Muted)
            Spacer(Modifier.height(20.dp))
            Button(onClick = { showNew = true }, modifier = Modifier.fillMaxWidth()) { Text("＋  پروژه جدید") }
            OutlinedButton(onClick = { importTgs.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("ورود پروژه TGS") }
            Text(status, color = Muted)
        }
        if (showNew) AlertDialog(
            onDismissRequest = { showNew = false },
            title = { Text("پروژه جدید") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(projectName, { projectName = it }, label = { Text("نام پروژه") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(widthText, { widthText = it.filter(Char::isDigit) }, label = { Text("عرض") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(heightText, { heightText = it.filter(Char::isDigit) }, label = { Text("ارتفاع") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(fpsText, { fpsText = it }, label = { Text("FPS") }, singleLine = true)
                }
            },
            confirmButton = { TextButton(onClick = { openNewProject(); showNew = false }) { Text("ساخت") } },
            dismissButton = { TextButton(onClick = { showNew = false }) { Text("انصراف") } }
        )
        return
    }

    val s = session ?: return
    val doc = s.doc
    val layers = doc.layers
    val selected = s.selection.singleOrNull()
    val selectedLayer = selected?.let { s.index.layer(it.layer) }
    val selectedRef = selected?.layer
    val selectedRaw = selectedRef?.let { s.index.layerRaw(it) }
    val ks = selectedRaw?.obj("ks")
    val position = ks?.obj("p")?.let { PropEval.values(it, s.frame) } ?: doubleArrayOf(0.0, 0.0)
    val scale = ks?.obj("s")?.let { PropEval.values(it, s.frame) } ?: doubleArrayOf(100.0, 100.0)
    val rotation = ks?.obj("r")?.let { PropEval.number(it, s.frame, 0.0) } ?: 0.0
    val opacity = ks?.obj("o")?.let { PropEval.number(it, s.frame, 100.0) } ?: 100.0
    val animationJson = remember(revision, doc) { TgsCodec.toJson(doc) }

    if (showText) AlertDialog(
        onDismissRequest = { showText = false },
        title = { Text("افزودن متن برداری") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(textValue, { textValue = it }, label = { Text("متن") })
                OutlinedTextField(textSize, { textSize = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("اندازه") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val size = textSize.toFloatOrNull()?.coerceIn(8f, 400f) ?: 96f
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.textSize = size }
                val path = Path()
                paint.getTextPath(textValue, 0, textValue.length, 0f, 0f, path)
                val measure = PathMeasure(path, false)
                val contours = mutableListOf<Bezier>()
                do {
                    val length = measure.length
                    val count = (length / 5f).toInt().coerceIn(2, 400)
                    val vertices = DoubleArray(count * 2)
                    val zero = DoubleArray(count * 2)
                    val point = FloatArray(2)
                    for (i in 0 until count) {
                        measure.getPosTan(length * i / (count - 1), point, null)
                        vertices[i * 2] = point[0].toDouble()
                        vertices[i * 2 + 1] = point[1].toDouble()
                    }
                    if (count > 1) contours += Bezier(false, vertices, zero, zero.copyOf())
                } while (measure.nextContour())
                if (contours.isNotEmpty()) s.addOutlinedText(contours, 1.0, Rgba(0.12, 0.82, 0.68, 1.0), sourceText = textValue, fontSize = size.toDouble())
                refresh("متن به مسیرهای برداری تبدیل شد.")
                showText = false
            }) { Text("افزودن") }
        },
        dismissButton = { TextButton(onClick = { showText = false }) { Text("انصراف") } }
    )
    if (showEffects) AlertDialog(
        onDismissRequest = { showEffects = false },
        title = { Text("افکت‌ها") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(EffectKind.FADE_IN, EffectKind.FADE_OUT, EffectKind.ZOOM_IN, EffectKind.ZOOM_OUT, EffectKind.SHAKE, EffectKind.BOUNCE, EffectKind.PULSE, EffectKind.ROTATE, EffectKind.SLIDE_IN, EffectKind.FLOAT, EffectKind.JELLY, EffectKind.TADA, EffectKind.GLOW, EffectKind.FAKE_3D, EffectKind.RASTER_EXTRUDE).forEach { kind ->
                    OutlinedButton(onClick = {
                        if (s.selection.isNotEmpty()) {
                            val result = s.applyEffect(kind, EffectParams(startFrame = s.frame, durationFrames = (doc.frameRate * 0.7).coerceAtLeast(1.0)))
                            refresh("افکت ${kind.title}: ${result.applied} مورد اعمال شد.")
                        } else status = "ابتدا یک لایه انتخاب کن."
                        showEffects = false
                    }, modifier = Modifier.fillMaxWidth()) { Text(kind.title) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showEffects = false }) { Text("بستن") } }
    )

    Column(Modifier.fillMaxSize().background(Ink)) {
        Row(Modifier.fillMaxWidth().background(Panel).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("‹", color = Accent, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 4.dp))
            Column(Modifier.weight(1f)) {
                Text(doc.name ?: "Untitled", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                Text("${doc.width}×${doc.height} • ${doc.frameRate} FPS", color = Muted, style = MaterialTheme.typography.labelSmall)
            }
            TextButton(onClick = { s.undo(); refresh("Undo") }, enabled = s.history.canUndo) { Text("↶") }
            TextButton(onClick = { s.redo(); refresh("Redo") }, enabled = s.history.canRedo) { Text("↷") }
            TextButton(onClick = { exportBytes = Exporter.tgs(doc); exportName = "animation.tgs"; exportMime = "application/x-tgsticker"; saveFile.launch(exportName) }) { Text("TGS") }
        }
        Row(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.width(54.dp).fillMaxHeight().background(Panel).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolButton("▣", "Rectangle") { s.addRect(doc.width / 2.0, doc.height / 2.0, doc.width * .42, doc.height * .28); refresh("مستطیل اضافه شد.") }
                ToolButton("◯", "Ellipse") { s.addEllipse(doc.width / 2.0, doc.height / 2.0, doc.width * .35, doc.height * .35); refresh("بیضی اضافه شد.") }
                ToolButton("☆", "Star") { s.addStar(doc.width / 2.0, doc.height / 2.0, doc.width * .2); refresh("ستاره اضافه شد.") }
                ToolButton("T", "Text") { showText = true }
                ToolButton("SVG", "Import SVG") { importSvg.launch(arrayOf("image/svg+xml", "text/xml", "*/*")) }
                ToolButton("FX", "Effects") { showEffects = true }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(10.dp).background(Color(0xFF252F3B), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                        factory = { ctx -> LottieAnimationView(ctx).apply { setAnimationFromJson(animationJson, null); repeatCount = LottieDrawable.INFINITE; playAnimation() } },
                        update = { view -> view.setAnimationFromJson(animationJson, null); view.progress = (s.frame / doc.outPoint.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f); view.repeatCount = LottieDrawable.INFINITE }
                    )
                    Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                        val b = s.selectionBox()
                        if (b != null) {
                            val sx = size.width / doc.width.coerceAtLeast(1)
                            val sy = size.height / doc.height.coerceAtLeast(1)
                            drawRect(Color(0xFF20E3C2), Offset(b.minX.toFloat() * sx, b.minY.toFloat() * sy), Size(b.width.toFloat() * sx, b.height.toFloat() * sy), style = Stroke(1.5.dp.toPx()))
                        }
                    }
                    Box(Modifier.fillMaxSize().padding(10.dp).pointerInput(s, revision) {
                        detectTapGestures { p ->
                            val x = p.x / size.width * doc.width
                            val y = p.y / size.height * doc.height
                            s.tap(x.toDouble(), y.toDouble(), (doc.width / size.width * 14).toDouble(), false)
                            refresh()
                        }
                    }.pointerInput(s, revision) {
                        detectDragGestures(onDragStart = { s.beginGesture("Move selection") }, onDragEnd = { s.endGesture(); refresh() }, onDragCancel = { s.cancelGesture(); refresh() }) { change, drag ->
                            change.consume()
                            s.dragBy((drag.x / size.width * doc.width).toDouble(), (drag.y / size.height * doc.height).toDouble())
                            refresh()
                        }
                    })
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { s.duplicateSelection(); refresh("Duplicate") }) { Text("Duplicate") }
                    TextButton(onClick = { s.deleteSelection(); refresh("Delete") }) { Text("Delete") }
                    TextButton(onClick = { s.alignSelection("center", "middle"); refresh("Center") }) { Text("Center") }
                    TextButton(onClick = { s.alignSelectionToSelection("center", null); refresh("Align") }) { Text("Align") }
                    TextButton(onClick = { s.splitLayer(selectedRef ?: return@TextButton); refresh("Split") }, enabled = selectedRef != null) { Text("Split") }
                }
                Surface(color = Panel, modifier = Modifier.fillMaxWidth().height(42.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Text("Layers", color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(10.dp))
                        Text("${layers.size} layers", color = Muted, style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { s.clearSelection(); refresh() }) { Text("Deselect") }
                    }
                }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 150.dp).background(Panel)) {
                    itemsIndexed(layers) { index, layer ->
                        val ref = LayerRef(null, index)
                        val active = selectedRef == ref
                        Row(Modifier.fillMaxWidth().background(if (active) Color(0xFF263D46) else Panel).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (layer.hidden) "◌" else "◉", color = Accent, modifier = Modifier.padding(end = 8.dp))
                            Text(layer.name.ifBlank { "Layer ${index + 1}" }, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1)
                            TextButton(onClick = { s.select(listOf(LayerTarget(ref))); refresh() }) { Text(if (active) "●" else "Select") }
                        }
                    }
                }
                Surface(color = Panel, modifier = Modifier.fillMaxWidth().padding(top = 1.dp)) {
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Timeline", color = Color.White, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text("${"%.2f".format(s.frame / doc.frameRate)} s", color = Muted)
                            TextButton(onClick = {
                                val raw = selectedRef?.let { s.index.layerRaw(it) }
                                val prop = raw?.obj("ks")?.obj("p")
                                if (prop != null) s.edit("Add position keyframe") { KeyframeOps.addAt(prop, s.frame) }
                                refresh("Keyframe در موقعیت فعلی ثبت شد.")
                            }, enabled = selectedRef != null) { Text("◆ Key") }
                        }
                        Slider(value = playhead.coerceIn(0f, doc.durationFrames.toFloat().coerceAtLeast(1f)), onValueChange = { playhead = it; s.frame = it.toDouble(); refresh() }, valueRange = 0f..doc.durationFrames.toFloat().coerceAtLeast(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { s.frame = (s.frame - 1).coerceAtLeast(doc.inPoint); refresh() }) { Text("◀|") }
                            TextButton(onClick = { s.frame = (s.frame + 1).coerceAtMost(doc.outPoint); refresh() }) { Text("|▶") }
                            TextButton(onClick = { s.frame = doc.inPoint; refresh() }) { Text("Start") }
                            TextButton(onClick = { s.frame = doc.outPoint; refresh() }) { Text("End") }
                        }
                    }
                }
            }
        }
        Surface(color = Panel, modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp, max = 188.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Properties / Transform", color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text(selectedLayer?.name ?: "No selection", color = Muted, style = MaterialTheme.typography.labelSmall)
                }
                if (selectedRef != null) {
                    TransformField("Position X", position.getOrElse(0) { 0.0 }.toString()) { v -> s.setPosition(selected!!, v, position.getOrElse(1) { 0.0 }); refresh() }
                    TransformField("Position Y", position.getOrElse(1) { 0.0 }.toString()) { v -> s.setPosition(selected!!, position.getOrElse(0) { 0.0 }, v); refresh() }
                    TransformField("Scale X", scale.getOrElse(0) { 100.0 }.toString()) { v -> s.setScale(selected!!, v, scale.getOrElse(1) { 100.0 }); refresh() }
                    TransformField("Scale Y", scale.getOrElse(1) { 100.0 }.toString()) { v -> s.setScale(selected!!, scale.getOrElse(0) { 100.0 }, v); refresh() }
                    TransformField("Rotation", rotation.toString()) { v -> s.setRotation(selected!!, v); refresh() }
                    TransformField("Opacity", opacity.toString()) { v -> s.setOpacity(selected!!, v); refresh() }
                } else Text("برای ویرایش، یک لایه را انتخاب کن.", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
        Text(status, color = Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().background(Ink).padding(horizontal = 10.dp, vertical = 4.dp), maxLines = 1)
    }
}

@Composable
private fun ToolButton(label: String, description: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(2.dp), modifier = Modifier.size(48.dp)) {
        Text(label, color = Accent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun TransformField(label: String, value: String, onApply: (Double) -> Unit) {
    var text by remember(label, value) { mutableStateOf(value) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
        OutlinedTextField(text, { text = it }, modifier = Modifier.width(104.dp), singleLine = true)
        TextButton(onClick = { text.toDoubleOrNull()?.let(onApply) }) { Text("Set") }
    }
}
