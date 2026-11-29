package com.pult.app.tools

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.pult.app.ui.InfoRow
import com.pult.app.ui.Mint
import com.pult.app.ui.PultCard
import com.pult.app.ui.SectionTitle
import com.pult.app.ui.ToolTopBar

@Composable
fun QrGeneratorScreen(onBack: () -> Unit) {
    var text by remember { mutableStateOf("https://github.com/trololoshkacol-pixel") }
    val bitmap = remember(text) {
        try {
            val hints = mapOf(EncodeHintType.MARGIN to 2, EncodeHintType.CHARACTER_SET to "UTF-8")
            val bits = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 512, 512, hints)
            val bmp = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
            for (x in 0 until 512) for (y in 0 until 512) {
                bmp.setPixel(x, y, if (bits[x, y]) 0xFF070B0A.toInt() else 0xFFFFFFFF.toInt())
            }
            bmp
        } catch (e: Exception) {
            null
        }
    }
    Scaffold(topBar = { ToolTopBar("QR-генератор", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                label = { Text("Текст, ссылка или Wi-Fi") }, modifier = Modifier.fillMaxWidth(), maxLines = 3
            )
            androidx.compose.foundation.layout.Spacer(Modifier.padding(12.dp))
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    if (bitmap != null) {
                        Image(bitmap.asImageBitmap(), contentDescription = "QR-код", modifier = Modifier.size(240.dp))
                    } else {
                        Text("Слишком длинный текст", color = Color(0xFFFF7B7B))
                    }
                }
            }
        }
    }
}

@Composable
fun ScannerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var code by remember { mutableStateOf("") }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(Manifest.permission.CAMERA)
    }
    val scanner = remember { BarcodeScanning.getClient() }
    Scaffold(topBar = { ToolTopBar("Сканер кодов", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            if (!granted) {
                PultCard {
                    Column(Modifier.padding(16.dp)) {
                        SectionTitle("КАМЕРА НЕ РАЗРЕШЕНА")
                        Text("Разреши доступ к камере, чтобы сканировать QR и штрихкоды.", color = Color.White)
                        Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text("РАЗРЕШИТЬ") }
                    }
                }
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val controller = LifecycleCameraController(ctx)
                        controller.bindToLifecycle(lifecycleOwner)
                        val analyzer = ImageAnalysis.Analyzer { proxy: ImageProxy ->
                            val media = proxy.image
                            if (media == null) {
                                proxy.close()
                            } else {
                                val image = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
                                scanner.process(image)
                                    .addOnSuccessListener { barcodes ->
                                        barcodes.firstOrNull()?.rawValue?.let { code = it }
                                    }
                                    .addOnCompleteListener { proxy.close() }
                            }
                        }
                        controller.setImageAnalysisAnalyzer(ContextCompat.getMainExecutor(ctx), analyzer)
                        previewView.controller = controller
                        previewView
                    }
                )
                PultCard {
                    Column(Modifier.padding(16.dp)) {
                        InfoRow("Распознано", code.ifBlank { "наведи камеру на код" })
                    }
                }
            }
        }
    }
}
