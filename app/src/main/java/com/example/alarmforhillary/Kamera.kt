package com.example.alarmforhillary

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import android.os.Build
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState

@Composable
fun LayarKamera(onTutup: () -> Unit) {
    BackHandler(onBack = onTutup)
    Column(
        Modifier.fillMaxSize().background(Malam).safeDrawingPadding().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onTutup, Modifier.align(Alignment.Start)) { Text("← Kembali", color = Kuning) }
        PermissionGate(android.Manifest.permission.CAMERA) {
            // HP lama (Android 9 ke bawah) butuh izin penyimpanan untuk masuk galeri
            if (Build.VERSION.SDK_INT < 29) PermissionGate(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) { IsiKamera() }
            else IsiKamera()
        }
    }
}

@Composable
private fun ColumnScope.IsiKamera() {
    val activity = LocalActivity.current as ComponentActivity
    val scope = rememberCoroutineScope()
    var pilihBingkai by remember { mutableIntStateOf(temaAktif) }
    var pilihEfek by remember { mutableIntStateOf(temaAktif) }
    var depan by remember { mutableStateOf(true) }
    var wajah by remember { mutableStateOf<Wajah?>(null) }
    var status by remember { mutableStateOf("") }
    var sibuk by remember { mutableStateOf(false) }
    val waktu = remember { floatArrayOf(0f) }

    val previewView = remember {
        PreviewView(activity).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val jepret = remember { ImageCapture.Builder().build() }
    var kilat by remember { mutableStateOf(false) } // kedip putih saat dijepret
    LaunchedEffect(kilat) {
        if (kilat) { delay(90); kilat = false }
    }

    DisposableEffect(depan) {
        val analisis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
        val detektor = FaceDetection.getClient(
            FaceDetectorOptions.Builder().setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL).build()
        )
        val utama = ContextCompat.getMainExecutor(activity)
        // overlay dibuat untuk kamera depan (dicerminkan), jadi kamera belakang dibalik lagi
        pantauMata(analisis, detektor, utama, {}, { w ->
            wajah = if (depan || w == null) w
            else w.copy(tengahX = w.lebarGambar - w.tengahX, hidungX = w.lebarGambar - w.hidungX, miring = -w.miring)
        }, { status = "Filter wajah lagi bermasalah." })

        val future = ProcessCameraProvider.getInstance(activity)
        var ditutup = false
        future.addListener({
            if (!ditutup) try {
                val provider = future.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val kamera = if (depan) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                provider.unbindAll()
                provider.bindToLifecycle(activity, kamera, preview, jepret, analisis)
            } catch (_: Exception) {
                status = "Kameranya bermasalah."
            }
        }, utama)

        onDispose {
            ditutup = true
            wajah = null
            analisis.clearAnalyzer()
            if (future.isDone) try { future.get().unbindAll() } catch (_: Exception) { }
            detektor.close()
        }
    }

    // kotak kamera mengikuti sisa tinggi layar, rasionya tetap
    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
        Box(Modifier.aspectRatio(RASIO_BINGKAI).clip(RoundedCornerShape(22.dp))) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize().clipToBounds())
            BingkaiTema(wajah, Modifier.fillMaxSize(), pilihBingkai, pilihEfek) { waktu[0] = it }
            if (kilat) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.75f)))
        }
    }
    BarisPilihan("Bingkai", DAFTAR_TEMA.map { it[0] as String }, pilihBingkai) { pilihBingkai = it }
    BarisPilihan("Efek", NAMA_FILTER, pilihEfek) { pilihEfek = it }
    if (status.isNotEmpty()) Text(status, color = Kuning)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TextButton(onClick = { depan = !depan }, Modifier.align(Alignment.CenterEnd)) { Text("🔄 Balik", color = Kuning) }
        TombolJepret(aktif = !sibuk) {
            sibuk = true
            kilat = true
            status = "Menyimpan..."
            // catat tampilan saat tombol ditekan
            val t = waktu[0]
            val muka = wajah
            val pakaiBingkai = pilihBingkai
            val pakaiEfek = pilihEfek
            val cermin = depan
            jepret.takePicture(ContextCompat.getMainExecutor(activity), object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    scope.launch {
                        val berhasil = withContext(Dispatchers.Default) {
                            runCatching {
                                val foto = image.use { olahFoto(it, cermin) }
                                tempelHiasan(foto, t, muka, pakaiBingkai, pakaiEfek)
                                simpanKeGaleri(activity, foto)
                            }.isSuccess
                        }
                        status = if (berhasil) "Tersimpan di galeri!" else "Gagal menyimpan, coba lagi."
                        sibuk = false
                    }
                }
                override fun onError(exception: ImageCaptureException) {
                    status = "Gagal mengambil foto, coba lagi."
                    sibuk = false
                }
            })
        }
    }
}

/** Satu baris chip yang bisa digeser; -1 berarti "Tanpa". */
@Composable
private fun BarisPilihan(judul: String, nama: List<String>, terpilih: Int, onPilih: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(judul, color = Kuning, modifier = Modifier.width(64.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (listOf("Polos") + nama).forEachIndexed { i, label ->
                val aktif = terpilih == i - 1
                FilterChip(
                    selected = aktif,
                    onClick = { onPilih(i - 1) },
                    label = { Text(label, color = if (aktif) Tinta else Kuning) }
                )
            }
        }
    }
}

/** Putar tegak, cerminkan untuk kamera depan, potong tengah sama seperti preview (sekali gambar saja). */
private fun olahFoto(image: ImageProxy, cermin: Boolean): Bitmap {
    val asli = image.toBitmap()
    val derajat = image.imageInfo.rotationDegrees
    val miring = derajat == 90 || derajat == 270
    val lebarTegak = if (miring) asli.height else asli.width
    val tinggiTegak = if (miring) asli.width else asli.height
    val lebar = minOf(lebarTegak, (tinggiTegak * RASIO_BINGKAI).toInt())
    val tinggi = minOf(tinggiTegak, (lebarTegak / RASIO_BINGKAI).toInt())
    val matriks = Matrix().apply {
        postTranslate(-asli.width / 2f, -asli.height / 2f)
        postRotate(derajat.toFloat())
        if (cermin) postScale(-1f, 1f)
        postTranslate(lebar / 2f, tinggi / 2f)
    }
    val hasil = Bitmap.createBitmap(lebar, tinggi, Bitmap.Config.ARGB_8888)
    android.graphics.Canvas(hasil).drawBitmap(asli, matriks, Paint(Paint.FILTER_BITMAP_FLAG))
    asli.recycle()
    return hasil
}

private fun tempelHiasan(
    foto: Bitmap,
    t: Float,
    wajah: Wajah?,
    indeksBingkai: Int,
    efek: Int
) {
    CanvasDrawScope().draw(
        Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(foto.asImageBitmap()),
        Size(foto.width.toFloat(), foto.height.toFloat())
    ) { gambarHiasan(t, wajah, indeksBingkai, efek) }
}

private fun simpanKeGaleri(c: Context, foto: Bitmap) {
    val data = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "Hillary_${System.currentTimeMillis()}.jpg")
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AlarmForHillary")
    }
    val uri = c.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, data)
        ?: error("galeri menolak")
    try {
        c.contentResolver.openOutputStream(uri)!!.use { check(foto.compress(Bitmap.CompressFormat.JPEG, 95, it)) }
    } catch (e: Exception) {
        c.contentResolver.delete(uri, null, null)
        throw e
    }
}