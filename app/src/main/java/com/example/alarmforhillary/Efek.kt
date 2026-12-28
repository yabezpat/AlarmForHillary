package com.example.alarmforhillary

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import kotlin.math.sin
import kotlin.random.Random

val DAFTAR_EFEK = listOf("Tanpa efek", "Salju ❄️", "Gelembung 🫧", "Sakura 🌸", "Kunang-kunang ✨",
    "Hati 💖", "Hujan 🌧️", "Bintang jatuh ⭐", "Daun gugur 🍃")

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
    when (efekAktif) {
        1 -> Salju()
        2 -> Gelembung()
        3 -> Jatuh(listOf(Color(0xFFFFB7CB), Color(0xFFF78FB0)), daun = false)
        4 -> KunangKunang()
        5 -> HatiMelayang()
        6 -> Hujan()
        7 -> BintangJatuh()
        8 -> Jatuh(listOf(Color(0xFF8DAA6A), Color(0xFFC4A45A)), daun = true)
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
    val daftar = acak(28)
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
            val y = (a[1] + waktu / (11000f + 7000f * a[3])) % 1f * (size.height + 4 * s) - 2 * s
            val x = a[0] * size.width + sin(waktu / 900f + i) * s * 2.5f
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
    val daftar = acak(24)
    Canvas(Modifier.fillMaxSize()) {
        daftar.forEachIndexed { i, a ->
            val pusat = Offset(
                a[0] * size.width + sin(waktu / (1800f + 900f * a[2]) + i) * size.width * 0.05f,
                a[1] * size.height + sin(waktu / (2300f + 900f * a[3]) + i * 2) * size.width * 0.05f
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
    Canvas(Modifier.fillMaxSize()) {
        for (k in 0 until 3) { // 3 bintang bergantian, ada jeda di antaranya
            val umur = waktu + k * 1700L
            val t = (umur % 5000) / 1100f
            if (t > 1f) continue
            val r = Random(umur / 5000 * 31 + k)
            val mulai = Offset(size.width * (0.4f + 0.6f * r.nextFloat()), size.height * 0.45f * r.nextFloat())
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