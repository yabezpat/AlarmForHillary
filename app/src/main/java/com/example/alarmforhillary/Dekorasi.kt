package com.example.alarmforhillary

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/* ===================== Bentuk dasar ===================== */
private fun DrawScope.bulat(warna: Color, x: Float, y: Float, r: Float) = drawCircle(warna, r, Offset(x, y))

private fun DrawScope.persegi(warna: Color, x: Float, y: Float, l: Float, t: Float) =
    drawRect(warna, Offset(x, y), Size(l, t))

private fun DrawScope.garisHalus(warna: Color, x1: Float, y1: Float, x2: Float, y2: Float, tebal: Float = 5f) =
    drawLine(warna, Offset(x1, y1), Offset(x2, y2), tebal, StrokeCap.Round)

private fun DrawScope.poligon(warna: Color, a: Offset, b: Offset, c: Offset, d: Offset = c) = drawPath(Path().apply {
    moveTo(a.x, a.y)
    for (p in listOf(b, c, d)) lineTo(p.x, p.y)
    close()
}, warna)

private fun DrawScope.hati(warna: Color, x: Float, y: Float, s: Float) = drawPath(Path().apply {
    moveTo(x, y + 0.9f * s)
    cubicTo(x - 1.6f * s, y - 0.1f * s, x - 0.8f * s, y - 1.3f * s, x, y - 0.45f * s)
    cubicTo(x + 0.8f * s, y - 1.3f * s, x + 1.6f * s, y - 0.1f * s, x, y + 0.9f * s)
    close()
}, warna)

private fun DrawScope.bunga(warna: Color, x: Float, y: Float, r: Float, putar: Float = 0f) {
    for (i in 0 until 5) {
        val a = putar + i * 1.2566f
        bulat(warna, x + cos(a) * r * 0.65f, y + sin(a) * r * 0.65f, r * 0.5f)
    }
    bulat(Color(0xFFFFD54F), x, y, r * 0.35f)
}

private fun DrawScope.kupu(warna: Color, x: Float, y: Float, s: Float, kepak: Float) {
    for (k in listOf(-1f, 1f)) {
        bulat(warna, x + k * s * 0.6f * kepak, y - s * 0.3f, s * 0.6f * (0.5f + 0.5f * kepak))
        bulat(warna, x + k * s * 0.4f * kepak, y + s * 0.5f, s * 0.4f * (0.5f + 0.5f * kepak))
    }
    garisHalus(Color(0xFF4A3568), x, y - s * 0.6f, x, y + s * 0.8f)
}

/** Bukit bergelombang di bagian bawah layar. */
private fun DrawScope.bukit(warna: Color, tinggi: Float, gelombang: Float, geser: Float = 0f) {
    val w = size.width
    val h = size.height
    drawPath(Path().apply {
        moveTo(0f, h)
        for (i in 0..24) lineTo(w * i / 24, h - tinggi - sin(i * 0.45f + geser) * gelombang)
        lineTo(w, h)
        close()
    }, warna)
}

private fun DrawScope.awan(warna: Color, x: Float, y: Float, r: Float) {
    bulat(warna, x - r, y, r * 0.7f)
    bulat(warna, x, y - r * 0.35f, r)
    bulat(warna, x + r, y, r * 0.75f)
}

/** Rasi bintang: tiap daftar adalah satu garis sambung, titik = (x, y). */
private val RASI = listOf(
    listOf( // huruf H
        listOf(-10 to -12, -10 to 0, -10 to 12), listOf(10 to -12, 10 to 0, 10 to 12), listOf(-10 to 0, 10 to 0)),
    listOf( // kucing senyum
        listOf(-12 to 8, -13 to -2, -11 to -13, -5 to -7, 5 to -7, 11 to -13, 13 to -2, 12 to 8, 0 to 14, -12 to 8),
        listOf(-8 to 0, -5 to -3, -2 to 0), listOf(2 to 0, 5 to -3, 8 to 0),
        listOf(-4 to 5, -2 to 7, 0 to 5, 2 to 7, 4 to 5))
)

/** Huruf y atau h dari garis tebal. */
private fun DrawScope.huruf(y: Boolean, warna: Color, cx: Float, cy: Float, s: Float) {
    fun g(x1: Float, y1: Float, x2: Float, y2: Float) =
        garisHalus(warna, cx + x1 * s, cy + y1 * s, cx + x2 * s, cy + y2 * s, s * 0.45f)
    if (y) {
        g(-0.8f, -0.7f, 0f, 0.4f)
        g(0.8f, -0.7f, -0.5f, 1.5f)
    } else {
        g(-0.7f, -1.4f, -0.7f, 1f)
        g(-0.7f, -0.2f, 0f, -0.6f)
        g(0f, -0.6f, 0.7f, -0.2f)
        g(0.7f, -0.2f, 0.7f, 1f)
    }
}

// true = tampilan pemandangan penuh tanpa tombol
var modeLihat by mutableStateOf(false)

/* ===================== Latar mengikuti tema ===================== */
@Composable
fun LatarTema() {
    var waktu by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val mulai = withFrameMillis { it }
        while (true) waktu = withFrameMillis { it - mulai }
    }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val u = w * 0.01f
        val d = waktu / 1000f
        when (temaAktif) {
            0 -> { // Natal: cemara berlampu dan rumah bersalju
                bukit(Color(0xCCDDEBF7), 9 * u, 3 * u)
                for ((i, x) in listOf(10f, 24f, 88f).withIndex()) {
                    val tt = (if (i == 1) 16 else 24) * u
                    val dasar = h - 9 * u
                    for (k in 0..2) poligon(Color(0xFF2F6B4F),
                        Offset(x * u, dasar - tt * (1f - k * 0.2f)),
                        Offset(x * u - (9 - k * 2) * u, dasar - tt * k * 0.27f),
                        Offset(x * u + (9 - k * 2) * u, dasar - tt * k * 0.27f))
                    for (k in 0..4) bulat(
                        (if (k % 2 == 0) Color(0xFFFFD54F) else Color(0xFFE5484D))
                            .copy(alpha = 0.5f + 0.5f * abs(sin(d * 2 + k + i))),
                        x * u + sin(k * 2.3f) * 3 * u, dasar - tt * (0.12f + 0.14f * k), u)
                }
                persegi(Color(0xFF9C4A3C), 55 * u, h - 22 * u, 18 * u, 13 * u)
                poligon(Color.White, Offset(52 * u, h - 22 * u), Offset(64 * u, h - 32 * u), Offset(76 * u, h - 22 * u))
                persegi(Color(0xFFFFD166), 59 * u, h - 18 * u, 5 * u, 5 * u)
            }
            1 -> { // Biru: ombak berlapis dan kapal kertas
                bukit(Color(0x664FA3E3), 15 * u, 2.5f * u, d)
                val x = (d * 5 % 130 - 15) * u
                val y = h - 15 * u + sin(d * 2) * u
                poligon(Color.White, Offset(x - 7 * u, y - 3 * u), Offset(x + 7 * u, y - 3 * u),
                    Offset(x + 4 * u, y + u), Offset(x - 4 * u, y + u))
                poligon(Color(0xFF9CCBF0), Offset(x, y - 12 * u), Offset(x, y - 3 * u), Offset(x + 6 * u, y - 3 * u))
                bukit(Color(0x881D6FB8), 9 * u, 2.5f * u, -d * 1.4f)
            }
            2 -> { // Lavender: ladang bergoyang dan bulan tipis
                drawArc(Color(0xFFB9A0E0), 40f, 220f, false, Offset(76 * u, 12 * u), Size(11 * u, 11 * u),
                    style = Stroke(1.2f * u, cap = StrokeCap.Round))
                bukit(Color(0x889C83C9), 8 * u, 2 * u)
                for (i in 0..24) {
                    val x = i * 4.2f * u
                    val tt = (9 + i * 7 % 8) * u
                    val goyang = sin(d * 1.5f + i * 0.6f) * 1.5f * u
                    garisHalus(Color(0xFF6F8F5B), x, h, x + goyang, h - tt)
                    for (k in 0..3) bulat(Color(0xFF8E5FC2), x + goyang * (1f - k * 0.1f), h - tt + k * 1.8f * u, 1.1f * u)
                }
            }
            3 -> { // Sakura: dahan berbunga dan perbukitan merah muda
                val cokelat = Color(0xFF7A4B45)
                garisHalus(cokelat, w, 8 * u, 72 * u, 17 * u, 2 * u)
                garisHalus(cokelat, 85 * u, 13 * u, 78 * u, 27 * u, 1.2f * u)
                for ((x, y) in listOf(72f to 17f, 82f to 13f, 78f to 27f, 92f to 9f, 87f to 18f))
                    bunga(Color(0xFFFF9EBB), x * u + sin(d + x) * 0.5f * u, y * u, 3.5f * u)
                bukit(Color(0x77F2A7BD), 16 * u, 6 * u, 1f)
                bukit(Color(0xAAE57F9F), 7 * u, 4 * u, 4f)
            }
            4 -> { // Malam: bulan sabit, awan, siluet kota
                bulat(Color(0xFFFFF2B0), 80 * u, 15 * u, 6 * u)
                bulat(Color(0xFF0F1733), 83 * u, 13 * u, 5.5f * u)
                awan(Color(0x556B78B8), (d * 3 % 140 - 20) * u, 24 * u, 6 * u)
                for (i in 0..8) {
                    val tt = (10 + i * 13 % 17) * u
                    persegi(Color(0xFF232E5E), i * 11.5f * u, h - tt, 10 * u, tt)
                    for (k in 0 until (tt / (4 * u)).toInt()) if ((i + k) % 3 != 0)
                        persegi(Color(0xFFF5C542), i * 11.5f * u + 3 * u, h - tt + k * 4 * u + u, 2 * u, 2 * u)
                }
            }
            5 -> { // Matcha: kebun teh dan cangkir beruap
                bukit(Color(0x88A3B585), 18 * u, 5 * u)
                bukit(Color(0xCC7E9A68), 10 * u, 4 * u, 2.5f)
                for (i in 0..15) bulat(Color(0xFF5F7A52), i * 6.8f * u, h - 5 * u, 3.5f * u)
                drawCircle(Color(0xFF5F7A52), 3 * u, Offset(84 * u, h - 17 * u), style = Stroke(1.3f * u))
                persegi(Color(0xFFFFFDF5), 72 * u, h - 22 * u, 12 * u, 11 * u)
                persegi(Color(0xFFA3B585), 73 * u, h - 21 * u, 10 * u, 2 * u)
                for (i in 0..2) {
                    val x = (74.5f + i * 3.5f) * u
                    val g = sin(d * 2 + i) * 1.5f * u
                    garisHalus(Color(0x99A3B585), x, h - 24 * u, x + g, h - 28 * u)
                    garisHalus(Color(0x66A3B585), x + g, h - 28 * u, x, h - 32 * u)
                }
            }
            7 -> { // Hati: balon hati di atas bukit merah muda
                bukit(Color(0x66FF8FB1), 14 * u, 5 * u, 2f)
                for ((i, x) in listOf(9f, 22f, 77f, 91f).withIndex()) {
                    val bx = x * u + sin(d + i) * 1.5f * u
                    val by = h - (24 + i * 7 % 13) * u + sin(d * 1.3f + i * 2) * 2 * u
                    garisHalus(Color(0x99A0526B), bx, by + 4 * u, x * u, h - 8 * u, 3f)
                    hati(if (i % 2 == 0) Color(0xFFE5486F) else Color(0xFFFF8FB1), bx, by, 5 * u)
                }
                bukit(Color(0xAAE5668A), 7 * u, 3 * u, 5f)
                for (i in 0..11) hati(Color(0xFFFFD6E0), (4 + i * 8.5f) * u, h - (3 + i % 3) * u, 1.4f * u)
            }
            8 -> { // Hujan: awan mendung, bukit basah, dan riak genangan
                for (i in 0..5) awan(if (i % 2 == 0) Color(0xAA8FA3B8) else Color(0x88A9BACB),
                    ((i * 27 + d * (1.5f + i % 3)) % 140 - 20) * u, (6 + i % 3 * 5) * u, (6 + i % 2 * 2) * u)
                bukit(Color(0x778AA6A0), 20 * u, 5 * u, 1f)
                bukit(Color(0xBB5F7F86), 11 * u, 3 * u, 3.5f)
                drawOval(Color(0xAA9DBBD3), Offset(8 * u, h - 9 * u), Size(84 * u, 8 * u))
                for (i in 0..3) {
                    val p = (d * 0.7f + i * 0.27f) % 1f
                    val cx = (22 + i * 19) * u
                    val cy = h - (5 + i % 2 * 2) * u
                    drawOval(Color.White.copy(alpha = 1f - p), Offset(cx - p * 7 * u, cy - p * 2 * u),
                        Size(p * 14 * u, p * 4 * u), style = Stroke(3f))
                }
            }
            9 -> { // Galaksi: pita Milky Way, bintang, dan siluet pegunungan
                val acak = Random(7) // benih tetap supaya bintang tidak berpindah
                fun pita(p: Float) = Offset(w * (-0.1f + 1.2f * p), h * (0.72f - 0.62f * p))
                for (i in 0..22) {
                    val pusat = pita(i / 22f) + Offset((acak.nextFloat() - 0.5f) * 14 * u, (acak.nextFloat() - 0.5f) * 14 * u)
                    val r = (14 + acak.nextFloat() * 12) * u
                    val warna = listOf(Color(0x447C6CE0), Color(0x333FA7D6), Color(0x33D279C8))[i % 3]
                    drawCircle(Brush.radialGradient(listOf(warna, Color.Transparent), pusat, r), r, pusat)
                }
                for (i in 0 until 260) { // bintang rapat di sepanjang pita
                    val geser = (acak.nextFloat() - acak.nextFloat()) * 22 * u
                    val pusat = pita(acak.nextFloat()) + Offset(geser * 0.7f, geser)
                    drawCircle(Color.White.copy(alpha = 0.3f + 0.6f * acak.nextFloat()), 1f + 2f * acak.nextFloat(), pusat)
                }
                for (i in 0 until 70) {
                    val pusat = Offset(acak.nextFloat() * w, acak.nextFloat() * h * 0.85f)
                    drawCircle(Color.White.copy(alpha = 0.35f + 0.35f * sin(d * 2 + i)), 2f + 2f * acak.nextFloat(), pusat)
                }
                poligon(Color(0xFF1B2350), Offset(0f, h), Offset(30 * u, h - 28 * u), Offset(64 * u, h))
                poligon(Color(0xFF151C42), Offset(36 * u, h), Offset(74 * u, h - 22 * u), Offset(w, h - 8 * u), Offset(w, h))
                bukit(Color(0xFF0A0F26), 5 * u, 2 * u)
            }
            else -> { // Senja: awan jingga dan siluet gunung
                if (efekAktif != 10) { // efek burung sudah punya matahari sendiri
                    bulat(Color(0x55FF9E45), w / 2, h - 16 * u, 22 * u)
                    bulat(Color(0xAAFFB347), w / 2, h - 16 * u, 13 * u)
                }
                awan(Color(0x66F5A23C), (d * 2 % 140 - 20) * u, 20 * u, 6 * u)
                awan(Color(0x55F2618C), ((d * 3 + 70) % 140 - 20) * u, 34 * u, 4.5f * u)
                poligon(Color(0x997A4A7A), Offset(0f, h), Offset(24 * u, h - 30 * u), Offset(52 * u, h))
                poligon(Color(0x997A4A7A), Offset(40 * u, h), Offset(76 * u, h - 24 * u), Offset(w, h - 6 * u), Offset(w, h))
                bukit(Color(0xCC3B1E4F), 6 * u, 2.5f * u)
            }
        }
    }
}

/* ===================== Kejutan mengikuti efek ===================== */
@Composable
fun Kejutan() {
    val maju = remember { Animatable(0f) }
    var muncul by remember { mutableStateOf(false) } // false = melintas, true = muncul di tempat
    var kolom by remember { mutableFloatStateOf(0.25f) }
    var benih by remember { mutableIntStateOf(0) } // acakan baru tiap kejutan

    LaunchedEffect(efekAktif) {
        maju.snapTo(0f)
        while (true) {
            val (minimal, maksimal) = when (efekAktif) {
                1 -> 5333L to 10000L   // Salju
                2 -> 3333L to 6666L    // Gelembung
                3 -> 5333L to 10000L   // Sakura
                4 -> 6000L to 9500L   // Kunang-kunang
                5 -> 6000L to 9500L   // Hati
                6 -> 6000L to 9500L   // Hujan
                7 -> 6000L to 9500L   // Bintang
                8 -> 5333L to 10000L   // Daun
                9 -> 5333L to 10000L   // Kupu-kupu
                else -> 6000L to 9500L // Burung
            }
            delay(Random.nextLong(minimal, maksimal + 1))
            muncul = Random.nextBoolean()
            kolom = 0.12f + 0.76f * Random.nextFloat()
            benih = Random.nextInt(1_000_000)
            maju.snapTo(0f)
            maju.animateTo(1f, tween(if (muncul) 4500 else 7000, easing = LinearEasing))
        }
    }

    Canvas(Modifier.fillMaxSize()) {
        val t = maju.value
        if (t <= 0f || t >= 1f) return@Canvas
        val w = size.width
        val h = size.height
        val u = w * 0.01f
        val ayun = sin(t * 14f)
        val x = w * kolom + ayun * 4 * u
        val turun = -15 * u + t * (h + 30 * u)
        val naik = h - turun
        val lintas = -15 * u + t * (w + 30 * u)
        val pudar = minOf(1f, t * 5f, (1f - t) * 5f)
        fun c(hex: Long, a: Float = 1f) = Color(hex).copy(alpha = a * if (muncul) pudar else 1f)
        // posisi, arah, dan sisi diacak ulang tiap kejutan
        val nasib = Random(benih)
        val tinggi = nasib.nextFloat()
        val balik = nasib.nextBoolean()
        val sisi = nasib.nextInt(3) // 0 = bawah, 1 = kiri, 2 = kanan
        val tengah = h * (0.18f + 0.52f * tinggi)

        fun cermin(gambar: DrawScope.() -> Unit) =
            withTransform({ if (balik) scale(-1f, 1f, Offset(w / 2, 0f)) }, gambar)

        // gambar dibuat dengan titik (0, 0) di tepi layar, arah atas = masuk ke layar
        fun mengintip(gambar: DrawScope.() -> Unit) = withTransform({
            val y = h * (0.25f + 0.55f * tinggi)
            when (sisi) {
                1 -> { translate(0f, y); rotate(90f, Offset.Zero) }
                2 -> { translate(w, y); rotate(-90f, Offset.Zero) }
                else -> translate(w * kolom, h)
            }
        }, gambar)

        when (efekAktif) {
            1 -> if (!muncul) { // kado
                persegi(c(0xFFD1495B), x - 5 * u, turun - 4 * u, 10 * u, 9 * u)
                persegi(c(0xFFFFD166), x - u, turun - 4 * u, 2 * u, 9 * u)
                for (k in listOf(-2f, 2f)) bulat(c(0xFFFFD166), x + k * u, turun - 5 * u, 1.8f * u)
            } else mengintip { // boneka salju mengintip
                val y = -pudar * 14 * u
                bulat(c(0xFFCFE3F5), 0f, y + 9 * u, 9 * u)
                bulat(c(0xFFEAF4FF), 0f, y - 3 * u, 6 * u)
                for (k in listOf(-2f, 2f)) bulat(c(0xFF222222), k * u, y - 4 * u, 0.8f * u)
                poligon(c(0xFFF28C38), Offset(0f, y - 3 * u), Offset(6 * u, y - 2 * u), Offset(0f, y - u))
            }
            2 -> if (!muncul) { // gelembung berisi hati, pecah di akhir
                if (t < 0.8f) {
                    val y = h + 10 * u - t * h
                    bulat(c(0xFF6FB7FF, 0.25f), x, y, 10 * u)
                    hati(c(0xFFF2618C), x, y, 4 * u)
                } else for (i in 0 until 8) {
                    val a = i * 0.785f
                    val r = (t - 0.8f) * 100 * u
                    hati(c(0xFFF2618C, (1f - t) * 5f), x + cos(a) * r, h + 10 * u - 0.8f * h + sin(a) * r, 2 * u)
                }
            } else cermin { // ikan kecil lewat
                val y = tengah + ayun * 2 * u
                drawOval(c(0xFFF5A23C), Offset(lintas - 6 * u, y - 3.5f * u), Size(12 * u, 7 * u))
                poligon(c(0xFFF5A23C), Offset(lintas - 5 * u, y), Offset(lintas - 10 * u, y - 4 * u),
                    Offset(lintas - 10 * u, y + 4 * u))
                bulat(c(0xFF222222), lintas + 3 * u, y - u, 0.8f * u)
            }
            3 -> if (!muncul) bunga(c(0xFFFF8FB1), x, turun, 8 * u, t * 9f)
            else cermin { // pesawat kertas
                val y = tengah - t * 15 * u + ayun * 3 * u
                poligon(c(0xFF7FA8D9), Offset(lintas + 9 * u, y), Offset(lintas - 7 * u, y - 5 * u),
                    Offset(lintas - 3 * u, y))
                poligon(c(0xFF5B86BD), Offset(lintas + 9 * u, y), Offset(lintas - 3 * u, y),
                    Offset(lintas - 5 * u, y + 5 * u))
            }
            4 -> if (!muncul) { // lampion naik
                bulat(c(0xFFFFB347, 0.25f), x, naik, 11 * u)
                persegi(c(0xFFF28C38), x - 4.5f * u, naik - 6 * u, 9 * u, 11 * u)
                persegi(c(0xFFFFE9A3), x - 3 * u, naik + 3 * u, 6 * u, 2 * u)
            } else { // kunang-kunang membentuk hati, atau huruf y dan h berdampingan
                val titik = if (nasib.nextBoolean()) List(20) { i ->
                    val a = i * 0.314f
                    val s = sin(a)
                    Offset(16 * s * s * s * 1.5f * u,
                        -(13 * cos(a) - 5 * cos(2 * a) - 2 * cos(3 * a) - cos(4 * a)) * 1.5f * u)
                } else {
                    fun garis(geser: Float, x1: Float, y1: Float, x2: Float, y2: Float, n: Int) = List(n) { i ->
                        val p = i / (n - 1f)
                        Offset(geser + (x1 + (x2 - x1) * p) * 10 * u, (y1 + (y2 - y1) * p) * 10 * u)
                    }
                    val kiri = -13 * u // h
                    val kanan = 13 * u // y
                    garis(kanan, -0.8f, -0.7f, 0f, 0.4f, 5) + garis(kanan, 0.8f, -0.7f, -0.5f, 1.5f, 8) +
                            garis(kiri, -0.7f, -1.4f, -0.7f, 1f, 9) + garis(kiri, -0.7f, -0.2f, 0f, -0.6f, 3) +
                            garis(kiri, 0f, -0.6f, 0.7f, -0.2f, 3) + garis(kiri, 0.7f, -0.2f, 0.7f, 1f, 5)
                }
                val pusat = Offset(w * (0.28f + 0.44f * (kolom - 0.12f) / 0.76f), tengah)
                val rapat = minOf(1f, t * 2.5f)
                titik.forEachIndexed { i, p ->
                    val awal = Offset(Random(i).nextFloat() * w, Random(i + 50).nextFloat() * h)
                    val kini = awal + (pusat + p - awal) * rapat
                    bulat(c(0xFFF5B800), kini.x, kini.y, 1.3f * u)
                }
            }
            5 -> if (!muncul) { // amplop cinta
                persegi(c(0xFFFFF1F5), x - 7 * u, naik - 5 * u, 14 * u, 10 * u)
                garisHalus(c(0xFFF2618C), x - 7 * u, naik - 5 * u, x, naik + u)
                garisHalus(c(0xFFF2618C), x + 7 * u, naik - 5 * u, x, naik + u)
                hati(c(0xFFD1495B), x, naik + u, 2 * u)
            } else { // dua hati (kadang huruf y dan h) datang dari arah acak, bertemu, lalu meletup
                val pakaiHuruf = nasib.nextInt(3) == 0
                val temu = Offset(w * (0.2f + 0.6f * (kolom - 0.12f) / 0.76f), tengah)
                // huruf: h datang dari kiri, y dari kanan, supaya terbaca "hy"
                val datang = if (pakaiHuruf) 3.14f + (nasib.nextFloat() - 0.5f) else nasib.nextFloat() * 6.28f
                if (t < 0.65f) for (k in 0..1) {
                    // sisi kedua datang dari arah yang kurang lebih berlawanan
                    val sudut = datang + k * 3.14f + (nasib.nextFloat() - 0.5f) * 1.4f
                    val arah = Offset(cos(sudut), sin(sudut))
                    val p = t / 0.65f
                    val sisa = 1f - p
                    val liuk = sin(p * (7f + nasib.nextFloat() * 8f) + nasib.nextFloat() * 6.28f) * 14 * u * sisa
                    val pos = temu + arah * (sisa * w * 0.9f + 3 * u) + Offset(-arah.y, arah.x) * liuk
                    if (pakaiHuruf) huruf(k == 1, c(0xFFF2618C), pos.x, pos.y, 5 * u)
                    else hati(c(0xFFF2618C), pos.x, pos.y, 4 * u)
                } else {
                    val l = t - 0.65f
                    hati(c(0xFFD1495B), temu.x, temu.y, (4 + 16 * l) * u)
                    for (i in 0 until 14) {
                        val sudut = i * 0.449f
                        val r = l * (50 + i % 3 * 20) * u
                        hati(c(0xFFF2A7BD), temu.x + cos(sudut) * r, temu.y + sin(sudut) * r, 1.6f * u)
                    }
                }
            }
            6 -> if (!muncul) { // payung
                drawArc(c(0xFFD1495B), 180f, 180f, true, Offset(x - 9 * u, turun - 8 * u), Size(18 * u, 16 * u))
                garisHalus(c(0xFF555555), x, turun, x, turun + 10 * u)
                garisHalus(c(0xFF555555), x, turun + 10 * u, x + 3 * u, turun + 9 * u)
            } else { // pelangi lembut bertumpu pada dua awan
                val besar = w * (0.24f + 0.16f * nasib.nextFloat())
                val cx = besar * 0.9f + (w - besar * 1.8f) * (kolom - 0.12f) / 0.76f
                val cy = h * (0.3f + 0.5f * tinggi)
                val tebal = 1.6f * u
                listOf(0xFFF4A6A6, 0xFFF7C59F, 0xFFF6E3A1, 0xFFB5DDB0, 0xFFA9CBEA, 0xFFC7B4E3)
                    .forEachIndexed { i, hex ->
                        val r = besar - i * tebal
                        drawArc(c(hex, 0.55f), 180f, 180f, false, Offset(cx - r, cy - r), Size(2 * r, 2 * r),
                            style = Stroke(tebal * 1.15f))
                    }
                for (k in listOf(-1f, 1f)) {
                    val kaki = cx + k * (besar - 2.5f * tebal)
                    awan(c(0xFFB9CBDD), kaki, cy + 1.5f * u, 6.5f * u)
                    awan(c(0xFFF4F8FC), kaki, cy, 6.5f * u)
                }
            }
            7 -> if (!muncul) cermin { // komet besar
                val kx = w + 10 * u - t * w * 1.3f
                val ky = h * (0.05f + 0.45f * tinggi) + t * h * 0.35f
                for (i in 12 downTo 1) bulat(c(0xFFF5C542, 1f - i / 13f), kx + i * 3 * u, ky - i * 1.7f * u,
                    (3.5f - i * 0.22f) * u)
                bulat(c(0xFFFFF2B0), kx, ky, 4 * u)
            } else { // rasi acak: H, atau kucing senyum
                val pilih = nasib.nextInt(RASI.size)
                val cx = w * (0.2f + 0.6f * (kolom - 0.12f) / 0.76f)
                RASI[pilih].forEach { garis ->
                    val p = garis.map {
                        Offset(
                            cx + it.first * 1.3f * u,
                            tengah + it.second * 1.3f * u
                        )
                    }
                    for (i in 1 until p.size) drawLine(c(0xFFF5C542, 0.6f), p[i - 1], p[i], 3f)
                    p.forEach { drawCircle(c(0xFFFFF2B0), 1.2f * u, it) }
                }
            }
            8 -> if (!muncul) { // semanggi empat daun
                for (i in 0 until 4) {
                    val a = t * 8f + i * 1.571f
                    hati(c(0xFF4E9A62), x + cos(a) * 4 * u, turun + sin(a) * 4 * u, 2.8f * u)
                }
            } else mengintip { // kucing mengintip
                val y = -pudar * 9 * u + 2 * u
                val bulu = c(0xFFF0A35E)
                for (k in listOf(-1f, 1f)) poligon(bulu, Offset(k * 8 * u, y - 3 * u),
                    Offset(k * 7 * u, y - 12 * u), Offset(k * 2 * u, y - 7 * u))
                bulat(bulu, 0f, y, 9 * u)
                for (k in listOf(-1f, 1f)) bulat(c(0xFF222222), k * 3.5f * u, y - u, 1.3f * u)
                bulat(c(0xFFD1495B), 0f, y + 2 * u, u)
            }
            9 -> if (!muncul) kupu(c(0xFFF5B800), x + ayun * 6 * u, turun, 6 * u, abs(sin(t * 60f)))
            else { // bunga mekar dihinggapi kupu-kupu
                val y = h * (0.35f + 0.5f * tinggi)
                garisHalus(c(0xFF6F8F5B), w * kolom, h, w * kolom, y, 1.2f * u)
                bunga(c(0xFFD17BC0), w * kolom, y, pudar * 8 * u)
                val datang = maxOf(0f, 0.5f - t) * 2
                kupu(c(0xFF9B7BD4), w * kolom + datang * 30 * u, y - 6 * u - datang * 30 * u, 4 * u,
                    0.3f + 0.7f * abs(sin(t * 30f)))
            }
            10 -> if (!muncul) cermin { // balon udara
                val y = tengah + ayun * 2 * u
                bulat(c(0xFFD1495B), lintas, y - 5 * u, 8 * u)
                drawOval(c(0xFFFFD166), Offset(lintas - 3 * u, y - 13 * u), Size(6 * u, 16 * u))
                for (k in listOf(-1f, 1f)) garisHalus(c(0xFF6B3A5B), lintas + k * 5 * u, y + u, lintas + k * 2 * u, y + 7 * u, 3f)
                persegi(c(0xFF7A5236), lintas - 2.5f * u, y + 7 * u, 5 * u, 4 * u)
            } else { // bintang pertama
                val bx = w * kolom
                val by = h * (0.08f + 0.4f * tinggi)
                val r = (4 + 1.5f * sin(t * 25f)) * u
                bulat(c(0xFFFFE9A3, 0.35f), bx, by, r)
                garisHalus(c(0xFFF5B800), bx - r, by, bx + r, by)
                garisHalus(c(0xFFF5B800), bx, by - r, bx, by + r)
            }
        }
    }
}
//oke