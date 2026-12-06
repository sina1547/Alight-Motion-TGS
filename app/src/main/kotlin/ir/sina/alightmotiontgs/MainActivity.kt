package ir.sina.alightmotiontgs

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieDrawable
import ir.sina.tgsstudio.document.LottieDocument
import ir.sina.tgsstudio.export.Validator
import ir.sina.tgsstudio.parser.TgsCodec

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { TgsTransferScreen() } }
    }
}

@Composable
private fun TgsTransferScreen() {
    val context = LocalContext.current
    var document by remember { mutableStateOf<LottieDocument?>(null) }
    var json by remember { mutableStateOf<String?>(null) }
    var sourceName by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("یک فایل TGS وارد کنید.") }
    var pendingExport by remember { mutableStateOf<ByteArray?>(null) }
    var validation by remember { mutableStateOf<List<String>>(emptyList()) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val bytes = uri.let { contextUri ->
                    // The content resolver is supplied by the activity through the current Android context.
                    context.contentResolver.openInputStream(contextUri)?.use { it.readBytes() }
                        ?: error("فایل قابل خواندن نیست")
                }
                val parsed = TgsCodec.read(bytes)
                document = parsed
                json = TgsCodec.toJson(parsed)
                sourceName = uri.lastPathSegment ?: "animation.tgs"
                val issues = Validator.validate(parsed)
                validation = issues.map { "${it.severity}: ${it.code} ${it.detail}".trim() }
                status = "فایل وارد شد؛ ${parsed.layers.size} لایه، ${parsed.width}×${parsed.height}، ${"%.2f".format(parsed.durationSeconds)} ثانیه"
            }.onFailure { status = "خطا در ورود فایل: ${it.message}" }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/x-tgsticker")) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val bytes = pendingExport ?: error("خروجی آماده نیست")
                appContext().contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: error("فایل خروجی ایجاد نشد")
                status = "خروجی TGS ذخیره شد؛ ${bytes.size} بایت"
            }.onFailure { status = "خطا در ذخیره خروجی: ${it.message}" }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Alight Motion TGS", style = MaterialTheme.typography.headlineSmall)
            Text("نسخه مستقل با موتور مشترک TGS Studio", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { importLauncher.launch(arrayOf("*/*")) }) { Text("ورود TGS") }
                Button(
                    enabled = document != null && validation.none { it.startsWith("ERROR") },
                    onClick = {
                        document?.let { pendingExport = TgsCodec.writeTgs(it) }
                        exportLauncher.launch((sourceName?.substringBeforeLast('.', "animation") ?: "animation") + ".tgs")
                    }
                ) { Text("خروجی TGS") }
            }
            Text(status, style = MaterialTheme.typography.bodyMedium)
            document?.let { doc ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(sourceName ?: "پروژه واردشده", style = MaterialTheme.typography.titleMedium)
                        Text("ابعاد: ${doc.width} × ${doc.height}")
                        Text("نرخ فریم: ${doc.frameRate}")
                        Text("مدت: ${"%.3f".format(doc.durationSeconds)} ثانیه")
                        Text("لایه‌ها: ${doc.stats().layers} | شکل‌ها: ${doc.stats().shapeItems} | Keyframeها: ${doc.stats().keyframes}")
                    }
                }
                json?.let { animationJson ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        AndroidView(
                            modifier = Modifier.fillMaxWidth().height(300.dp).padding(8.dp),
                            factory = { context ->
                                LottieAnimationView(context).apply {
                                    setAnimationFromJson(animationJson, null)
                                    repeatCount = LottieDrawable.INFINITE
                                    playAnimation()
                                }
                            },
                            update = { view ->
                                view.setAnimationFromJson(animationJson, null)
                                view.repeatCount = LottieAnimationView.INFINITE
                                view.playAnimation()
                            }
                        )
                    }
                }
                if (validation.isNotEmpty()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("اعتبارسنجی خروجی تلگرام", style = MaterialTheme.typography.titleMedium)
                            validation.take(12).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                } else {
                    Text("ساختار فایل از بررسی اولیه عبور کرد.")
                }
            }
        }
    }
}

