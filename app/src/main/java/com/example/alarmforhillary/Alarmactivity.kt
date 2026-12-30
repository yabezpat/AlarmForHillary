package com.example.alarmforhillary

import androidx.compose.foundation.clickable
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.common.InputImage
import androidx.camera.core.ImageAnalysis
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.io.File
import kotlin.random.Random
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.aspectRatio
import com.google.mlkit.vision.face.FaceLandmark

val KALIMAT_KETIK = listOf(
    "HILLARY SUDAH BANGUN DAN SIAP BERAKTIVITAS",
    "HILLARY TIDAK AKAN TIDUR LIMA MENIT LAGI",
    "HELLO WORLD HILLARY SIAP BERSINAR",
    "BERSIAPLAH TEKDUS UNER, HILLARY IS COMING",
    "MINUM DULU BARU LANJUT BUKA HP",
    "BATMAN BILANG, SEMANGAT YA MY QUEEN"
)
val KALIMAT_UCAP = listOf(
    "Hello World, Hileri sudah bangun",
    "Hileri is ready, lesgo",
    "Semangat-semangat, lesgo lesgo",
    "Dadah kasur",
    "Aku lolos tekdus uner"
)

class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        muatTema(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Tombol Back diabaikan
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { /* tidak melakukan apa-apa */ }
        })

        setContent { AlarmTheme {
            Box {
                AlarmScreen(this@AlarmActivity)
            }
        } }
    }

    override fun onResume() {
        super.onResume()
        // Screen pinning: hanya aktif jika pengguna menyalakan "Sematkan layar" di Pengaturan HP
        if (AlarmState.ringing.value) {
            try { startLockTask() } catch (_: Exception) { }
        }
    }
}

@Composable
fun AlarmScreen(activity: ComponentActivity) {
    val ringing by AlarmState.ringing.collectAsState()
    val stage by AlarmState.stage.collectAsState()
    var selesai by remember { mutableStateOf(false) }
    var pindah by remember { mutableStateOf(false) } // layar memutih menuju halaman akhir
    val putih by animateFloatAsState(if (pindah && !selesai) 1f else 0f, tween(900), label = "putih")

    LaunchedEffect(ringing) {
        if (ringing) {
            selesai = false
            pindah = false
        } else if (!selesai) {
            try { activity.stopLockTask() } catch (_: Exception) { }
            activity.finishAndRemoveTask()
        }
    }

    val aktif = AlarmState.aktif
    val santai = aktif?.santai == true
    val sekarang = java.time.LocalTime.now()
    val jam = "%02d:%02d".format(aktif?.hour ?: sekarang.hour, aktif?.minute ?: sekarang.minute)

    fun keQuiz() {
        AlarmState.quizIndex = Random.nextInt(QuizData.items.size)
        AlarmState.stage.value = Stage.QUIZ
        AlarmService.sendSong(activity, if (santai) 2 else 3)
    }

    fun tuntas() {
        selesai = true
        AlarmService.sendStop(activity)
    }

    LaunchedEffect(pindah) {
        if (pindah && !selesai) {
            delay(1000)
            tuntas()
        }
    }

    // latar dan efek di belakang; dimatikan saat surat tahun baru dibaca
    Box(Modifier.fillMaxSize().background(if (selesai && !hariTahunBaru()) Muda else Malam)) {
        if (!(selesai && hariTahunBaru())) EfekTema()
    }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, if (selesai) Alignment.CenterVertically else Alignment.Top)
    ) {
        if (selesai) {
            LaunchedEffect(Unit) { try { activity.stopLockTask() } catch (_: Exception) { } }
            Penutup { activity.finishAndRemoveTask() }
        } else {
            Text(aktif?.nama ?: "Alarm", color = Kuning, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            val ringkas = stage == Stage.SCAN // saat misi foto, judul diperkecil
            Text(jam, color = Color.White, fontWeight = FontWeight.ExtraBold,
                style = if (ringkas) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.displayLarge)
            if (!ringkas) Text("Yok Cemangatt Leri", color = Color.White)
            if (stage != Stage.RING) {
                val ke = if (santai) 1 else when (stage) { Stage.TYPING -> 1; Stage.SCAN -> 2; Stage.VOICE -> 3; else -> 4 }
                val total = if (santai) 1 else 4
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 1..total) Box(Modifier.size(if (i == ke) 28.dp else 10.dp, 10.dp)
                        .background(if (i <= ke) Kuning else Color.Gray, CircleShape))
                }
                Text(if (ke == total) "Misi terakhir!" else "Misi ke $ke! Sisa ${total - ke} lagi", color = Color.White)
            }
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (stage) {
                        Stage.RING -> RingStage { if (santai) { keQuiz() } else { AlarmState.stage.value = Stage.TYPING } }
                        // urutan: ketik, selfie, suara, lalu amplop berisi kuis
                        Stage.TYPING -> TypingStage {
                            AlarmState.stage.value = Stage.SCAN
                            AlarmService.sendSong(activity, 2)
                        }
                        Stage.SCAN -> SelfieStage {
                            AlarmState.stage.value = Stage.VOICE
                            AlarmService.sendSong(activity, 2, duck = true)
                        }
                        Stage.VOICE -> VoiceStage { keQuiz() }
                        Stage.QUIZ -> QuizStage { pindah = true }
                    }
                }
            }
            TombolDarurat { AlarmService.sendStop(activity) }
        }
    }
    if (selesai && hariTahunBaru()) KembangApi()
    if (putih > 0f) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = putih)))
}

/* ===================== Tahap 0: layar alarm berbunyi ===================== */
@Composable
fun RingStage(onStart: () -> Unit) {
    val ctx = LocalContext.current
    val foto = remember {
        listOf("alarm", "alarm1", "alarm2", "alarm3", "alarm4", "alarm5", "alarm6", "alarm7", "alarm8", "alarm9") // nama foto tanpa .jpg
            .map { ctx.resources.getIdentifier(it, "drawable", ctx.packageName) }
            .filter { it != 0 }
            .randomOrNull() ?: R.drawable.foto6
    }
    Image(
        painter = painterResource(foto),
        contentDescription = null,
        modifier = Modifier.fillMaxWidth().height(320.dp),
        contentScale = ContentScale.Fit
    )
    Button(onClick = onStart) { Text("MULAI MISI") }
}

/* ===================== Misi 1: ketik kalimat ===================== */
@Composable
fun TypingStage(onDone: () -> Unit) {
    val kalimat = remember { KALIMAT_KETIK.random() } // diacak tiap alarm
    var ketik by remember { mutableStateOf("") }
    var selesai by remember { mutableStateOf(false) }
    LaunchedEffect(selesai) {
        if (selesai) {
            delay(1800) // beri waktu untuk serpihan dan "Yeyyy!"
            onDone()
        }
    }
    val progres = hurufBenar(kalimat, ketik).toFloat() / rapikan(kalimat).length.coerceAtLeast(1)

    Text("Ketik kalimat ini!", style = MaterialTheme.typography.titleLarge)
    KucingJalan(progres, selesai)
    Text(warnaKetikan(kalimat, ketik), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    NoPasteField(kalimat, { selesai = true }, onKetik = { ketik = it })
    if (selesai) Text("Yeyyy!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
}

/* ===================== Misi 4: amplop berisi kuis ===================== */
@Composable
fun QuizStage(onDone: () -> Unit) {
    val quiz = QuizData.items[AlarmState.quizIndex.coerceIn(0, QuizData.items.lastIndex)]
    val manis = remember { KALIMAT_MANIS.random() }
    var answer by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    var correct by remember { mutableStateOf(false) }
    var bolehLanjut by remember { mutableStateOf(false) }

    LaunchedEffect(correct) {
        if (correct) {
            delay(1800) // tunggu amplop selesai terbuka
            bolehLanjut = true
        }
    }

    Text("Buka amplopnya!", style = MaterialTheme.typography.titleLarge)
    Amplop(correct, manis)
    if (!correct) {
        Text(quiz.question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center)
        OutlinedTextField(
            value = answer,
            onValueChange = { answer = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Jawab di sini beb...") }
        )
        Button(onClick = {
            if (quiz.answers.any { it.equals(answer.trim(), ignoreCase = true) }) {
                correct = true
            } else {
                feedback = quiz.wrongText
                answer = ""
            }
        }) { Text("JAWAB") }
        if (feedback.isNotEmpty()) {
            Text(feedback, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
    }
    if (bolehLanjut) Button(onClick = onDone) { Text("Lanjut") }
}

/* ===================== Misi 3: selfie, harus melek dulu ===================== */
private const val AMBANG_MELEK = 0.85f // 0.8f lebih longgar, 0.9f lebih ketat

@Composable
fun SelfieStage(onDone: () -> Unit) {
    var done by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var melek by remember { mutableStateOf<Boolean?>(null) } // null = muka belum kelihatan

    Text("Selfie yuks! Tenang, nda bakal terkirim ji ke HP ku hasil selfienya",
        style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
    Text("Buka mata lebar-lebar. Jangan lupa senyum maniez", textAlign = TextAlign.Center)
    PermissionGate(android.Manifest.permission.CAMERA) {
        SelfieCamera(
            melek = melek,
            onMata = { melek = it },
            onStatus = { status = it },
            onCaptured = {
                if (!done) {
                    done = true
                    onDone()
                }
            }
        )
    }
    if (status.isNotEmpty()) Text(status, textAlign = TextAlign.Center)
    Cadangan(onDone)
}

@Composable
fun SelfieCamera(melek: Boolean?, onMata: (Boolean?) -> Unit, onStatus: (String) -> Unit, onCaptured: () -> Unit) {
    val activity = LocalActivity.current as ComponentActivity
    val previewView = remember {
        PreviewView(activity).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
    }
    val analisis = remember {
        ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
    }
    val detektor = remember {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .build()
        )
    }

    var wajah by remember { mutableStateOf<Wajah?>(null) }
    var kilat by remember { mutableStateOf(false) }
    val terangKilat by animateFloatAsState(if (kilat) 0.9f else 0f, tween(120), label = "kilat",
        finishedListener = { if (it > 0f) kilat = false })

    DisposableEffect(Unit) {
        pantauMata(analisis, detektor, ContextCompat.getMainExecutor(activity), onMata, { wajah = it }, onStatus)
        val providerFuture = ProcessCameraProvider.getInstance(activity)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }
                provider.unbindAll()
                provider.bindToLifecycle(activity, CameraSelector.DEFAULT_FRONT_CAMERA, preview, imageCapture, analisis)
            } catch (_: Exception) {
                onStatus("Kameranya bermasalah, pakai tombol cadangan yaa.")
            }
        }, ContextCompat.getMainExecutor(activity))

        onDispose {
            analisis.clearAnalyzer()
            try { providerFuture.get().unbindAll() } catch (_: Exception) { }
            detektor.close()
        }
    }

    // ngantuk lebih dari 1 detik = bukan lagi "melek di percobaan pertama"
    var pernahNgantuk by remember { mutableStateOf(false) }
    LaunchedEffect(melek) {
        if (melek == false) {
            delay(1000)
            pernahNgantuk = true
        }
    }

    // kamera + bingkai tema + tombol jepret
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Biru).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.fillMaxWidth(0.82f).aspectRatio(RASIO_BINGKAI).clip(RoundedCornerShape(22.dp))) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize().clipToBounds())
            BingkaiTema(wajah, Modifier.fillMaxSize())
            if (terangKilat > 0f) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = terangKilat)))
        }
        TombolJepret(aktif = melek == true) {
            kilat = true
            val file = File(activity.cacheDir, "selfie_${System.currentTimeMillis()}.jpg")
            val options = ImageCapture.OutputFileOptions.Builder(file).build()
            imageCapture.takePicture(
                options,
                ContextCompat.getMainExecutor(activity),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                        file.delete()
                        onStatus("Cantikkk nyaa!")
                        onCaptured()
                    }
                    override fun onError(exception: ImageCaptureException) {
                        onStatus("Gagal mengambil foto, ayok coba lagi.")
                    }
                }
            )
        }
    }
    Text(
        when {
            melek == null -> "Mukanya belum kelihatan, beb"
            melek == false -> "Wallah beb, ngantuk bangett"
            pernahNgantuk -> "Nah gitu dong, harus melek"
            else -> "Dah melek aja beb"
        },
        style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center
    )
}

/** Membaca peluang mata terbuka dari setiap frame kamera (diproses di HP, tanpa internet). */
@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
fun pantauMata(
    analisis: ImageAnalysis,
    detektor: FaceDetector,
    executor: java.util.concurrent.Executor,
    onMata: (Boolean?) -> Unit,
    onWajah: (Wajah?) -> Unit,
    onStatus: (String) -> Unit
) {
    var skor = 0f
    var terakhirMelek = 0L
    analisis.setAnalyzer(executor) { frame ->
        val gambar = frame.image
        if (gambar == null) {
            frame.close()
        } else {
            val putar = frame.imageInfo.rotationDegrees
            val lebar = (if (putar % 180 == 0) frame.width else frame.height).toFloat()
            val tinggi = (if (putar % 180 == 0) frame.height else frame.width).toFloat()
            detektor.process(InputImage.fromMediaImage(gambar, frame.imageInfo.rotationDegrees))
                .addOnSuccessListener { daftar ->
                    val wajah = daftar.maxByOrNull { it.boundingBox.width() }
                    if (wajah == null) {
                        skor = 0f
                        onMata(null)
                        onWajah(null)
                    } else {
                        val kotak = wajah.boundingBox
                        val hidung = wajah.getLandmark(FaceLandmark.NOSE_BASE)?.position
                        onWajah(Wajah(lebar, tinggi, kotak.exactCenterX(), kotak.top.toFloat(), kotak.width().toFloat(),
                            hidung?.x ?: kotak.exactCenterX(),
                            (hidung?.y ?: (kotak.top + kotak.height() * 0.62f)) - kotak.height() * 0.04f, wajah.headEulerAngleZ))
                        val p = minOf(wajah.leftEyeOpenProbability ?: 0f, wajah.rightEyeOpenProbability ?: 0f)
                        skor = if (skor == 0f) p else skor * 0.6f + p * 0.4f // diratakan supaya tidak kedip-kedip
                        val sekarang = System.currentTimeMillis()
                        if (skor > AMBANG_MELEK) terakhirMelek = sekarang
                        // tahan 2 detik, karena mata turun saat melihat tombol
                        onMata(sekarang - terakhirMelek < 2000)
                    }
                }
                .addOnFailureListener { onStatus("Deteksi mata gagal, pakai tombol cadangan yaa.") }
                .addOnCompleteListener { frame.close() }
        }
    }
}

/* ===================== Misi 4: ucapkan kalimat ===================== */
@Composable
fun VoiceStage(onDone: () -> Unit) {
    val ucapan = remember { KALIMAT_UCAP.random() }
    val ctx = LocalContext.current
    var status by remember { mutableStateOf("Tekan tombolnya, terus ngomong: \"$ucapan\"") }
    var listening by remember { mutableStateOf(false) }
    var keras by remember { mutableStateOf(0f) } // 0..1, ikut volume suara
    val recognizer = remember { SpeechRecognizer.createSpeechRecognizer(ctx) }
    DisposableEffect(Unit) { onDispose { recognizer.destroy() } }

    Text("Next Mission, Ucapkan!", style = MaterialTheme.typography.titleLarge)
    Text("\"$ucapan\"", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineSmall)

    PermissionGate(android.Manifest.permission.RECORD_AUDIO) {
        TombolMic(listening, keras) {
            if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
                status = "Layanan pengenalan suara tidak tersedia di HP ini."
                return@TombolMic
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            }
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { status = "Mendengarkan... yokk teriak!\nSuaranya kerasin Queenn" }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) { keras = (rmsdB / 10f).coerceIn(0f, 1f) }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
                override fun onError(error: Int) {
                    listening = false
                    status = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            "Suaranya nda kedengaran, lebih keras lagii! (kode $error)"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Internetnya belum nyala beb. (kode $error)"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "Izin micnya belum dikasih beb. (kode $error)"
                        else -> "Suaranya asing, coba lagi beb. (kode $error)"
                    }
                }
                override fun onResults(results: Bundle?) {
                    listening = false
                    val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    if (list.any { matchesVoice(it, ucapan) }) {
                        status = "MANGTAFF!"
                        onDone()
                    } else {
                        status = "Terdengar: \"${list.firstOrNull() ?: "-"}\". Coba lagi, lebih semangattt!"
                    }
                }
            })
            listening = true
            recognizer.startListening(intent)
        }
        Text(if (listening) "MENDENGARKAN..." else "Ketuk mic untuk bicara", fontWeight = FontWeight.Bold)
    }
    Text(status, textAlign = TextAlign.Center)
    Cadangan(onDone)
}

/** Tombol mic bulat. Saat mendengarkan, lingkarannya berdenyut dan membesar ikut suara. */
@Composable
private fun TombolMic(mendengar: Boolean, keras: Float, onKlik: () -> Unit) {
    val warna = MaterialTheme.colorScheme.primary
    val isi = MaterialTheme.colorScheme.onPrimary
    var waktu by remember { mutableStateOf(0L) }
    LaunchedEffect(mendengar) {
        waktu = 0L
        val mulai = androidx.compose.runtime.withFrameMillis { it }
        while (mendengar) waktu = androidx.compose.runtime.withFrameMillis { it - mulai }
    }
    val volume by androidx.compose.animation.core.animateFloatAsState(if (mendengar) keras else 0f, label = "volume")
    androidx.compose.foundation.Canvas(
        Modifier.size(180.dp).clip(androidx.compose.foundation.shape.CircleShape)
            .clickable(enabled = !mendengar, onClickLabel = "Mulai bicara", onClick = onKlik)
    ) {
        val u = size.width / 100f
        if (mendengar) for (i in 0..1) { // gelombang menyebar
            val p = (waktu / 1400f + i * 0.5f) % 1f
            drawCircle(warna.copy(alpha = 0.35f * (1f - p)), (30f + 20f * p) * u)
        }
        drawCircle(warna.copy(alpha = 0.25f), (34f + 14f * volume) * u)
        drawCircle(warna, 30f * u)
        // gambar mic
        val garis = androidx.compose.ui.graphics.drawscope.Stroke(3f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        fun titik(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(x * u, y * u)
        drawRoundRect(isi, titik(43f, 33f), androidx.compose.ui.geometry.Size(14f * u, 24f * u),
            androidx.compose.ui.geometry.CornerRadius(7f * u))
        drawArc(isi, 0f, 180f, false, titik(37f, 39f),
            androidx.compose.ui.geometry.Size(26f * u, 24f * u), style = garis)
        drawLine(isi, titik(50f, 63f), titik(50f, 69f), 3f * u, androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(isi, titik(43f, 69f), titik(57f, 69f), 3f * u, androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

/* ===================== Bantuan ===================== */

/** Toleran terhadap variasi ejaan hasil speech-to-text ("les go", "let's go", dll). */
fun matchesVoice(heard: String, target: String): Boolean {
    // samakan ejaan yang sering beda di hasil pengenalan suara
    fun norm(s: String) = s.lowercase().filter { it.isLetter() }
        .replace("hillary", "hileri").replace("hilary", "hileri")
        .replace("letsgo", "lesgo").replace("unair", "uner").replace("halo", "hello")
    return similarity(norm(heard), norm(target)) >= 0.75
}

fun similarity(a: String, b: String): Double {
    val dp = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        var prev = dp[0]
        dp[0] = i
        for (j in 1..b.length) {
            val tmp = dp[j]
            dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
            prev = tmp
        }
    }
    return 1.0 - dp[b.length].toDouble() / maxOf(a.length, b.length, 1)
}

@Composable
fun PermissionGate(permission: String, content: @Composable () -> Unit) {
    val ctx: Context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, permission) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    if (granted) {
        content()
    } else {
        Text("Misi ini butuh izin.", textAlign = TextAlign.Center)
        Button(onClick = { launcher.launch(permission) }) { Text("BERI IZIN") }
    }
}