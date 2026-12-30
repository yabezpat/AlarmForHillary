package com.example.alarmforhillary

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Posisi wajah dalam ukuran gambar analisis kamera (sudah diputar tegak). */
data class Wajah(
    val lebarGambar: Float, val tinggiGambar: Float,
    val tengahX: Float, val atas: Float, val lebar: Float,
    val hidungX: Float, val hidungY: Float
)

/* Semua gambar memakai bidang 324 x 452 (sama dengan desain), mulai dari titik (18, 18). */
const val RASIO_BINGKAI = 324f / 452f

@Composable
fun BingkaiTema(
    wajah: Wajah?,
    modifier: Modifier,
    bingkai: Boolean = true,
    rusa: Boolean = temaAktif == 0,
    indeksBingkai: Int = temaAktif,
    onWaktu: (Float) -> Unit = {}
) {
    var t by remember { mutableFloatStateOf(0f) }
    val catatWaktu by rememberUpdatedState(onWaktu)
    LaunchedEffect(Unit) {
        val mulai = withFrameMillis { it }
        while (true) {
            t = withFrameMillis { (it - mulai) / 1000f }
            catatWaktu(t)
        }
    }
    Canvas(modifier) {
        gambarHiasan(t, wajah, bingkai, rusa, indeksBingkai)
    }
}

fun DrawScope.gambarHiasan(
    t: Float,
    wajah: Wajah?,
    bingkai: Boolean,
    rusa: Boolean,
    indeksBingkai: Int = temaAktif
) {
    val k = size.width / 324f
    withTransform({
        scale(k, k, Offset.Zero)
        translate(-18f, -18f)
    }) {
        if (bingkai) {
            when (indeksBingkai) {
                0 -> saljuNatal(t)
                1 -> biru(t)
                2 -> lavender(t)
                3 -> sakura(t)
                4 -> malam(t)
                5 -> matcha(t)
                6 -> senja(t)
                7 -> hati(t)
                8 -> hujan(t)
                9 -> galaksi(t)
            }
        }
        if (rusa && wajah != null) {
            filterRusa(wajah, k, size.width, size.height)
        }
    }
}

private fun DrawScope.bulat(warna: Color, x: Float, y: Float, r: Float) = drawCircle(warna, r, Offset(x, y))

private fun DrawScope.garis(warna: Color, x1: Float, y1: Float, x2: Float, y2: Float, tebal: Float) =
    drawLine(warna, Offset(x1, y1), Offset(x2, y2), tebal, StrokeCap.Round)

private fun DrawScope.bintang(x: Float, y: Float, r: Float, terang: Float) {
    val i = r * 0.25f
    drawPath(Path().apply {
        moveTo(x, y - r); lineTo(x + i, y - i); lineTo(x + r, y); lineTo(x + i, y + i)
        lineTo(x, y + r); lineTo(x - i, y + i); lineTo(x - r, y); lineTo(x - i, y - i); close()
    }, Color(0xFFF5C542).copy(alpha = terang))
}

private fun kelip(t: Float, i: Int) = 0.35f + 0.65f * abs(sin(t * 2f + i * 1.3f))

private fun DrawScope.saljuNatal(t: Float) {
    for (i in 0 until 22) { // salju di pinggir
        val x = if (i % 2 == 0) 22f + (i * 17) % 50 else 290f + (i * 13) % 48
        val y = 18f + (i * 67 + t * (30f + i % 4 * 8f)) % 452f
        bulat(Color.White.copy(alpha = 0.8f), x + sin(t + i) * 5f, y, 3f + i % 3)
    }
}

private fun DrawScope.filterRusa(wajah: Wajah, k: Float, lebar: Float, tinggi: Float) {
    // ubah koordinat analisis ke layar (FILL_CENTER), lalu dicerminkan seperti preview kamera depan
    val skala = maxOf(lebar / wajah.lebarGambar, tinggi / wajah.tinggiGambar)
    val geserX = (wajah.lebarGambar * skala - lebar) / 2f
    val geserY = (wajah.tinggiGambar * skala - tinggi) / 2f
    fun x(v: Float) = (lebar - (v * skala - geserX)) / k + 18f
    fun y(v: Float) = (v * skala - geserY) / k + 18f
    val s = wajah.lebar * skala / k / 168f // 1 = sebesar wajah di desain

    val cx = x(wajah.tengahX)
    val atas = y(wajah.atas)
    val tanduk = Color(0xFF9A6430)
    for (sisi in listOf(-1f, 1f)) {
        fun px(v: Float) = cx + sisi * v * s
        fun py(v: Float) = atas + (v - 106f) * s
        drawPath(Path().apply {
            moveTo(px(62f), py(128f))
            quadraticTo(px(106f), py(108f), px(102f), py(44f))
        }, tanduk, style = Stroke(13f * s, cap = StrokeCap.Round))
        garis(tanduk, px(92f), py(100f), px(136f), py(88f), 13f * s)
        garis(tanduk, px(102f), py(72f), px(74f), py(48f), 13f * s)
    }
    val hx = x(wajah.hidungX)
    val hy = y(wajah.hidungY)
    bulat(Color(0xFFE5484D), hx, hy, 13f * s)
    bulat(Color.White, hx - 4f * s, hy - 4f * s, 3.5f * s)
}

private fun DrawScope.biru(t: Float) {
    val tempat = listOf(48f, 84f, 318f, 300f, 40f, 322f)
    tempat.forEachIndexed { i, x ->
        val y = 440f - (i * 83f + t * (28f + i * 5f)) % 420f
        drawCircle(Color(0xFF8FD0FF), 10f + (i * 5) % 15, Offset(x + sin(t * 1.5f + i) * 6f, y), style = Stroke(5f))
    }
    val geser = sin(t * 1.6f) * 22f
    drawPath(Path().apply {
        moveTo(-44f + geser, 430f)
        var x = -44f + geser
        repeat(3) {
            quadraticTo(x + 45f, 405f, x + 90f, 430f)
            quadraticTo(x + 135f, 455f, x + 180f, 430f)
            x += 180f
        }
        lineTo(x, 480f); lineTo(-44f + geser, 480f); close()
    }, Color(0xDD4FA3E3))
}

private fun DrawScope.lavender(t: Float) {
    val ungu = Color(0xFFC39BE3)
    val pink = Color(0xFFD17BC0)
    listOf(
        Triple(52f, 64f, 1.2f), Triple(312f, 96f, 0.95f), Triple(46f, 392f, 0.9f),
        Triple(310f, 402f, 1.25f), Triple(330f, 270f, 0.6f)
    ).forEachIndexed { i, (x, y, s) ->
        val warna = if (i == 1 || i == 2) pink else ungu
        val kepak = 0.3f + 0.7f * abs(sin(t * 4f + i))
        withTransform({
            translate(x + sin(t + i) * 4f, y + cos(t * 1.3f + i) * 5f)
            scale(s, s, Offset.Zero)
        }) {
            for (sisi in listOf(-1f, 1f)) {
                bulat(warna, sisi * 13f * kepak, -6f, 14f * (0.5f + kepak / 2))
                bulat(warna, sisi * 9f * kepak, 10f, 9f * (0.5f + kepak / 2))
            }
            garis(Color(0xFF4A3568), 0f, -16f, 0f, 20f, 4f)
        }
    }
}

private fun DrawScope.bunga(x: Float, y: Float, r: Float) {
    for (a in 0 until 5) bulat(Color(0xFFFF9EBB), x + r * cos(a * 1.2566f), y + r * sin(a * 1.2566f), r * 0.75f)
    bulat(Color(0xFFFFD54F), x, y, r * 0.5f)
}

private fun DrawScope.sakura(t: Float) {
    val dahan = Color(0xFF7A4A42)
    drawPath(Path().apply {
        moveTo(366f, 30f); quadraticTo(310f, 40f, 270f, 30f)
        moveTo(330f, 38f); quadraticTo(318f, 80f, 332f, 120f)
    }, dahan, style = Stroke(8f, cap = StrokeCap.Round))
    bunga(316f, 40f, 17f); bunga(274f, 30f, 14f); bunga(330f, 92f, 15f); bunga(332f, 128f, 11f)
    drawPath(Path().apply { moveTo(-6f, 420f); quadraticTo(50f, 400f, 96f, 428f) }, dahan,
        style = Stroke(8f, cap = StrokeCap.Round))
    bunga(34f, 408f, 17f); bunga(84f, 426f, 14f)
    listOf(44f, 30f, 326f, 314f).forEachIndexed { i, x -> // kelopak gugur di pinggir
        val y = 30f + (i * 110f + t * 35f) % 430f
        withTransform({ rotate(t * 60f + i * 50f, Offset(x, y)) }) {
            drawOval(Color(0xFFFFC2D6), Offset(x - 7f, y - 11f), Size(14f, 22f))
        }
    }
}

private fun DrawScope.malam(t: Float) {
    drawPath(Path().apply { // bulan sabit
        moveTo(66f, 28f)
        cubicTo(36f, 36f, 26f, 72f, 40f, 96f)
        cubicTo(55f, 120f, 90f, 122f, 104f, 96f)
        cubicTo(60f, 100f, 46f, 62f, 66f, 28f)
        close()
    }, Color(0xFFFFE9A3))
    listOf(
        Triple(300f, 50f, 24f), Triple(268f, 28f, 11f), Triple(334f, 118f, 13f), Triple(40f, 390f, 16f),
        Triple(318f, 400f, 22f), Triple(30f, 210f, 9f), Triple(330f, 250f, 8f)
    ).forEachIndexed { i, (x, y, r) -> bintang(x, y, r, kelip(t, i)) }
}

private fun DrawScope.daunTeh(x: Float, y: Float, sudut: Float) = withTransform({
    translate(x, y)
    rotate(sudut, Offset.Zero)
}) {
    drawPath(Path().apply {
        moveTo(-28f, 0f); quadraticTo(0f, -22f, 28f, 0f); quadraticTo(0f, 22f, -28f, 0f); close()
    }, Color(0xFFA9BD87))
}

private fun DrawScope.matcha(t: Float) {
    val goyang = sin(t * 1.5f) * 6f
    daunTeh(34f, 40f, 25f + goyang); daunTeh(74f, 74f, -15f - goyang); daunTeh(30f, 100f, 60f + goyang)
    daunTeh(322f, 36f, -25f - goyang); daunTeh(336f, 82f, 40f + goyang); daunTeh(36f, 400f, -30f + goyang)
    val krem = Color(0xFFFFFDF5)
    drawPath(Path().apply {
        moveTo(272f, 386f); lineTo(336f, 386f)
        quadraticTo(334f, 428f, 304f, 428f); quadraticTo(274f, 428f, 272f, 386f); close()
    }, krem)
    drawPath(Path().apply { moveTo(334f, 392f); quadraticTo(358f, 398f, 330f, 414f) }, krem,
        style = Stroke(6f, cap = StrokeCap.Round))
    listOf(292f, 316f).forEachIndexed { i, x -> // uap naik
        val p = (t * 0.5f + i * 0.5f) % 1f
        val y = 374f - p * 24f
        drawPath(Path().apply { moveTo(x, y); quadraticTo(x - 10f, y - 14f, x, y - 28f) },
            Color.White.copy(alpha = 1f - p), style = Stroke(5f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.senja(t: Float) {
    bulat(Color(0xFFFFB347), 62f, 432f + sin(t * 0.8f) * 4f, 52f)
    drawPath(Path().apply {
        moveTo(0f, 430f); lineTo(70f, 392f); lineTo(130f, 438f); lineTo(180f, 456f); lineTo(235f, 442f)
        lineTo(295f, 398f); lineTo(360f, 434f); lineTo(360f, 480f); lineTo(0f, 480f); close()
    }, Color(0xFF3B1E4F))
    listOf(30f to 56f, 78f to 92f, 284f to 44f).forEachIndexed { i, (x, y) ->
        val sayap = 6f + sin(t * 5f + i * 2f) * 7f
        drawPath(Path().apply {
            moveTo(x, y); quadraticTo(x + 11f, y - sayap * 2, x + 22f, y); quadraticTo(x + 33f, y - sayap * 2, x + 44f, y)
        }, Color(0xFFFFE9C7), style = Stroke(5f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.gambarHati(x: Float, y: Float, s: Float, warna: Color) = withTransform({
    translate(x, y)
    scale(s, s, Offset.Zero)
}) {
    drawPath(Path().apply {
        moveTo(0f, 10f); cubicTo(-18f, -2f, -9f, -16f, 0f, -5f); cubicTo(9f, -16f, 18f, -2f, 0f, 10f); close()
    }, warna)
}

private fun DrawScope.hati(t: Float) {
    val tua = Color(0xFFFF8FB1)
    val muda = Color(0xFFFFC2D6)
    listOf(
        Triple(40f, 44f, 2f), Triple(88f, 32f, 1.1f), Triple(34f, 100f, 1f), Triple(132f, 28f, 0.7f),
        Triple(28f, 150f, 0.6f), Triple(320f, 412f, 2.1f), Triple(272f, 430f, 1.2f), Triple(328f, 358f, 1f),
        Triple(232f, 436f, 0.7f), Triple(334f, 310f, 0.6f)
    ).forEachIndexed { i, (x, y, s) ->
        gambarHati(x, y, s * (1f + 0.12f * sin(t * 3f + i)), if (i % 2 == 0) tua else muda)
    }
}

private fun DrawScope.hujan(t: Float) {
    val kuning = Color(0xFFF4C430)
    drawPath(Path().apply {
        moveTo(92f, 66f); quadraticTo(180f, -18f, 268f, 66f)
        quadraticTo(246f, 54f, 224f, 66f); quadraticTo(202f, 54f, 180f, 66f)
        quadraticTo(158f, 54f, 136f, 66f); quadraticTo(114f, 54f, 92f, 66f); close()
    }, kuning)
    garis(kuning, 180f, 66f, 180f, 84f, 7f)
    for (sisi in listOf(28f, 300f)) for (i in 0 until 9) {
        val x = sisi + (i % 2) * 28f
        val y = 70f + (i * 45f + t * 170f) % 390f
        garis(Color(0xFFBFE3F7), x + 8f, y, x, y + 22f, 5f)
    }
}

private fun DrawScope.galaksi(t: Float) {
    drawOval(Color(0x8CE6E9F5), Offset(26f, 36f), Size(308f, 392f), style = Stroke(16f))
    drawArc(Color(0xB3FFFFFF), 195f, 45f, false, Offset(46f, 58f), Size(268f, 348f),
        style = Stroke(7f, cap = StrokeCap.Round))
    bulat(Color(0xFFD17BC0), 322f, 44f, 22f)
    drawOval(Color(0xFFF5C542), Offset(286f, 37f), Size(72f, 18f), style = Stroke(5f))
    listOf(Triple(34f, 38f, 17f), Triple(36f, 412f, 13f), Triple(326f, 404f, 17f), Triple(62f, 86f, 8f))
        .forEachIndexed { i, (x, y, r) -> bintang(x, y, r, kelip(t * (2f * PI.toFloat() / 6f), i)) }
}

/** Tombol jepret bulat seperti di aplikasi kamera. */
@Composable
fun TombolJepret(aktif: Boolean, aksi: () -> Unit) {
    val sumber = remember { MutableInteractionSource() }
    val ditekan by sumber.collectIsPressedAsState()
    val skala by animateFloatAsState(if (ditekan) 0.85f else 1f, spring(dampingRatio = 0.35f), label = "jepret")
    Box(
        Modifier.size(76.dp)
            .graphicsLayer { scaleX = skala; scaleY = skala }
            .alpha(if (aktif) 1f else 0.4f)
            .border(4.dp, Color.White, CircleShape)
            .padding(8.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(sumber, null, enabled = aktif, onClick = aksi)
            .semantics { contentDescription = "Ambil foto" }
    )
}