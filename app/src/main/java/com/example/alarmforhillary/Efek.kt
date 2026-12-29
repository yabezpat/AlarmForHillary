package com.example.alarmforhillary

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import kotlin.math.sin
import kotlin.random.Random

val DAFTAR_EFEK = listOf("Tanpa efek", "Salju ❄️", "Gelembung 🫧", "Sakura 🌸", "Kunang-kunang ✨",
    "Hati 💖", "Hujan 🌧️", "Bintang jatuh ⭐", "Daun gugur 🍃",
    "Kupu-kupu 🦋", "Burung senja 🌅")

// nomor mengikuti urutan DAFTAR_EFEK
var efekAktif by mutableStateOf(2)

fun pakaiEfek(c: Context, i: Int) {
    efekAktif = i
    c.getSharedPreferences("efek", Context.MODE_PRIVATE).edit().putInt("i", i).apply()
}

fun muatEfek(c: Context) {
    efekAktif = c.getSharedPreferences("efek", Context.MODE_PRIVATE).getInt("i", 2)
}

@Composable
fun EfekTema() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { muatEfek(ctx) }
    // dibuat transparan supaya tulisan tetap terbaca, lebih samar lagi saat mengerjakan misi
    val bunyi by AlarmState.ringing.collectAsState()
    Box(Modifier.fillMaxSize().graphicsLayer(alpha = if (bunyi) 0.35f else if (modeLihat) 1f else 0.65f)) {
        LatarTema()
        when (efekAktif) {
            1 -> Salju()
            2 -> Gelembung()
            3 -> Jatuh(listOf(Color(0xFFFFB7CB), Color(0xFFF78FB0)), daun = false)
            4 -> KunangKunang()
            5 -> HatiMelayang()
            6 -> Hujan()
            7 -> BintangJatuh()
            8 -> Jatuh(listOf(Color(0xFF8DAA6A), Color(0xFFC4A45A)), daun = true)
            9 -> KupuKupu()
            10 -> BurungSenja()
        }
    }
}

@Composable
fun Gelembung() {
    var waktu by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val mulai = withFrameMillis { it }
        while (true) waktu = withFrameMillis { it - mulai }
    }
    // satu gelembung per lajur, supaya kiri dan kanan seimbang
    val daftar = remember {
        val jumlah = 22
        List(jumlah) { i ->
            val lajur = (i * 13) % jumlah
            val x = (lajur + Random.nextFloat()) / jumlah
            val awal = (i + Random.nextFloat()) / jumlah
            Triple(x, awal, Random.nextFloat())
        }
    }

    Canvas(Modifier.fillMaxSize()) {
        val biru = Color(0xFF6FB7FF)
        daftar.forEachIndexed { i, (x, awal, besar) ->
            val r = size.width * (0.012f + 0.045f * besar)
            val lama = 9000f + 7000f * (1f - besar)
            val naik = (awal + waktu / lama) % 1f
            val pusat = Offset(
                size.width * x + sin(waktu / 700f + i) * r * 0.8f,
                size.height + r - naik * (size.height + 2 * r)
            )
            drawCircle(biru.copy(alpha = 0.12f), r, pusat)
            drawCircle(biru.copy(alpha = 0.55f), r, pusat, style = Stroke(3f))
            drawCircle(Color.White.copy(alpha = 0.8f), r * 0.18f, pusat + Offset(-r * 0.38f, -r * 0.38f))
        }
    }
}

/** Waktu berjalan dalam milidetik, dipakai semua efek di bawah. */
@Composable
private fun waktuJalan(): State<Long> {
    val waktu = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val mulai = withFrameMillis { it }
        while (true) waktu.longValue = withFrameMillis { it - mulai }
    }
    return waktu
}

/** Empat angka acak (0..1) untuk tiap partikel. */
@Composable
private fun acak(jumlah: Int) = remember { List(jumlah) { FloatArray(4) { Random.nextFloat() } } }

/** Kelopak sakura atau daun: jatuh pelan sambil berayun dan berputar. */
@Composable
private fun Jatuh(warna: List<Color>, daun: Boolean) {
    val waktu by waktuJalan()
    val jumlah = 20
    val daftar = acak(jumlah)
    val bentuk = remember(daun) {
        Path().apply {
            moveTo(0f, -1f)
            if (daun) {
                quadraticTo(0.9f, 0f, 0f, 1f)
                quadraticTo(-0.9f, 0f, 0f, -1f)
            } else { // kelopak dengan ujung bercelah
                cubicTo(1f, -0.9f, 0.9f, 0.5f, 0f, 1f)
                cubicTo(-0.9f, 0.5f, -1f, -0.9f, 0f, -1f)
                lineTo(0f, -0.65f)
            }
            close()
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        daftar.forEachIndexed { i, a ->
            val s = size.width * (0.016f + 0.018f * a[2])
            val y = ((i + a[1]) / jumlah + waktu / (12000f + 4000f * a[3])) % 1f * (size.height + 4 * s) - 2 * s
            val lajur = (i * 7) % jumlah
            val x = (lajur - 0.3f + 1.6f * a[0]) / jumlah * size.width + sin(waktu / 900f + i) * s * 2.5f
            withTransform({
                translate(x, y)
                rotate(waktu / 18f * (a[3] - 0.5f) + i * 40f, Offset.Zero)
                scale(s, s, Offset.Zero)
            }) { drawPath(bentuk, warna[i % warna.size].copy(alpha = 0.75f)) }
        }
    }
}

@Composable
private fun KunangKunang() {
    val waktu by waktuJalan()
    val daftar = acak(15)
    Canvas(Modifier.fillMaxSize()) {
        daftar.forEachIndexed { i, a ->
            val pusat = Offset(
                (i % 3 + 0.1f + 0.8f * a[0]) / 3 * size.width + sin(waktu / (1800f + 900f * a[2]) + i) * size.width * 0.06f,
                (i / 3 + 0.1f + 0.8f * a[1]) / 5 * size.height + sin(waktu / (2300f + 900f * a[3]) + i * 2) * size.width * 0.06f
            )
            val nyala = 0.5f + 0.5f * sin(waktu / (500f + 500f * a[2]) + i * 1.7f)
            val r = size.width * 0.007f
            drawCircle(Color(0xFFFFD54F).copy(alpha = 0.25f * nyala), r * 3.5f, pusat)
            drawCircle(Color(0xFFF5B800).copy(alpha = 0.3f + 0.7f * nyala), r, pusat)
        }
    }
}

@Composable
private fun HatiMelayang() {
    val waktu by waktuJalan()
    val daftar = acak(18)
    val hati = remember {
        Path().apply {
            moveTo(0f, 0.9f)
            cubicTo(-1.6f, -0.1f, -0.8f, -1.3f, 0f, -0.45f)
            cubicTo(0.8f, -1.3f, 1.6f, -0.1f, 0f, 0.9f)
            close()
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        daftar.forEachIndexed { i, a ->
            val s = size.width * (0.018f + 0.025f * a[2])
            val naik = (a[1] + waktu / (9000f + 7000f * a[3])) % 1f
            withTransform({
                translate(a[0] * size.width + sin(waktu / 800f + i) * s, size.height + 2 * s - naik * (size.height + 4 * s))
                scale(s, s, Offset.Zero)
            }) { drawPath(hati, Color(0xFFF2618C).copy(alpha = 0.55f)) }
        }
    }
}

@Composable
private fun Hujan() {
    val waktu by waktuJalan()
    val daftar = acak(70)
    Canvas(Modifier.fillMaxSize()) {
        daftar.forEach { a ->
            val panjang = size.height * (0.018f + 0.018f * a[2])
            val t = (a[1] + waktu / (1100f + 600f * a[3])) % 1f
            val awal = Offset(a[0] * size.width * 1.2f - t * size.width * 0.2f, t * (size.height + panjang) - panjang)
            drawLine(Color(0x806C93C7), awal, awal + Offset(-panjang * 0.25f, panjang), 3f, StrokeCap.Round)
        }
    }
}

@Composable
private fun BintangJatuh() {
    val waktu by waktuJalan()
    val kelip = acak(18)
    Canvas(Modifier.fillMaxSize()) {
        kelip.forEachIndexed { i, a -> // bintang kecil berkelip di latar
            val nyala = 0.5f + 0.5f * sin(waktu / (700f + 600f * a[2]) + i)
            drawCircle(Color(0xFFF5C542).copy(alpha = 0.2f + 0.6f * nyala), 2f + 3f * a[3],
                Offset((i % 3 + a[0]) / 3 * size.width, (i / 3 + a[1]) / 6 * size.height))
        }
        for (k in 0 until 4) { // kira-kira satu bintang jatuh tiap 1,3 detik
            val umur = waktu + k * 1300L
            val t = (umur % 5200) / 1100f
            if (t > 1f) continue
            val r = Random(umur / 5200 * 31 + k)
            val mulai = Offset(size.width * (0.35f + 0.65f * r.nextFloat()), size.height * 0.6f * r.nextFloat())
            val arah = Offset(-size.width * 0.55f, size.width * 0.35f)
            val kepala = mulai + arah * t
            val pudar = 1f - t
            for (i in 0 until 10) { // ekor
                drawLine(
                    Color(0xFFF5B800).copy(alpha = pudar * (1f - i / 10f)),
                    kepala - arah * (i * 0.025f), kepala - arah * ((i + 1) * 0.025f),
                    7f - i * 0.5f, StrokeCap.Round
                )
            }
            drawCircle(Color(0xFFFFE9A3).copy(alpha = pudar), 7f, kepala)
        }
    }
}

/** Enam kupu-kupu, masing-masing punya daerah terbang sendiri. */
@Composable
private fun KupuKupu() {
    val waktu by waktuJalan()
    val daftar = acak(6)
    val sayap = remember { // sayap kanan, sayap kiri hasil cermin
        Path().apply {
            moveTo(0f, 0f)
            cubicTo(0.4f, -1.2f, 1.5f, -1.1f, 1.1f, -0.2f)
            cubicTo(1f, 0f, 0.6f, 0.1f, 0f, 0f)
            cubicTo(0.8f, 0.1f, 1f, 0.9f, 0.5f, 0.9f)
            cubicTo(0.2f, 0.9f, 0f, 0.4f, 0f, 0f)
            close()
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val warna = listOf(Color(0xFF9B7BD4), Color(0xFFC39BE3), Color(0xFFD17BC0))
        daftar.forEachIndexed { i, a ->
            val s = size.width * (0.028f + 0.012f * a[2])
            val x = (i % 2 + 0.5f) / 2 * size.width + sin(waktu / (2600f + 1500f * a[0]) + i * 2) * size.width * 0.2f
            val y = (i / 2 + 0.5f) / 3 * size.height + sin(waktu / (1900f + 1200f * a[1]) + i) * size.height * 0.11f
            val kepak = 0.25f + 0.75f * kotlin.math.abs(sin(waktu / 130f + i * 1.3f))
            withTransform({
                translate(x, y)
                rotate(sin(waktu / 1500f + i) * 20f, Offset.Zero)
                scale(s, s, Offset.Zero)
            }) {
                for (sisi in listOf(-1f, 1f)) withTransform({ scale(sisi * kepak, 1f, Offset.Zero) }) {
                    drawPath(sayap, warna[i % warna.size])
                }
                drawLine(Color(0xFF4A3568), Offset(0f, -0.4f), Offset(0f, 0.5f), 0.14f, StrokeCap.Round)
            }
        }
    }
}

/** Matahari terbenam di bawah dan burung-burung yang terbang pulang. */
@Composable
private fun BurungSenja() {
    val waktu by waktuJalan()
    val daftar = acak(7)
    Canvas(Modifier.fillMaxSize()) {
        val matahari = Offset(size.width * 0.5f, size.height)
        val radius = size.width * 0.75f
        drawCircle(
            Brush.radialGradient(listOf(Color(0x99FF9E45), Color(0x44F2618C), Color.Transparent), matahari, radius),
            radius, matahari
        )
        drawCircle(Color(0x88FFB347), size.width * 0.16f, matahari)
        daftar.forEachIndexed { i, a ->
            val s = size.width * (0.018f + 0.016f * a[2])
            val t = (i / 7f + waktu / 16000f + 0.05f * a[0]) % 1f
            val x = t * (size.width + 4 * s) - 2 * s
            val y = size.height * (0.08f + 0.09f * ((i * 3) % 7) + 0.04f * a[1]) + sin(waktu / 900f + i) * s
            val kepak = sin(waktu / 220f + i * 2) * s * 0.55f
            val warna = Color(0xFF6B3A5B)
            val badan = Offset(x, y)
            for (sisi in listOf(-1f, 1f)) {
                val siku = badan + Offset(sisi * s * 0.6f, -kepak - s * 0.25f)
                drawLine(warna, badan, siku, 5f, StrokeCap.Round)
                drawLine(warna, siku, badan + Offset(sisi * s * 1.3f, -kepak * 0.3f), 4f, StrokeCap.Round)
            }
        }
    }
}