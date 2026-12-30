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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import kotlin.math.floor
import kotlin.math.sin

/** Posisi wajah dalam ukuran gambar analisis kamera (sudah diputar tegak). */
data class Wajah(
    val lebarGambar: Float, val tinggiGambar: Float,
    val tengahX: Float, val atas: Float, val lebar: Float,
    val hidungX: Float, val hidungY: Float,
    val miring: Float = 0f // derajat kepala ditelengkan
)

/* Semua gambar memakai bidang 324 x 452 (sama dengan desain), mulai dari titik (18, 18). */
const val RASIO_BINGKAI = 324f / 452f

/** Efek wajah, urutannya sama dengan bingkai tema tapi bisa dipilih terpisah. */
val NAMA_FILTER = listOf(
    "Reindeer", "Snorkel", "Crown", "Bunny", "Nightcap",
    "Barista", "Sun Hat", "Headband", "Raincoat", "Helmet"
)

@Composable
fun BingkaiTema(
    wajah: Wajah?,
    modifier: Modifier,
    indeksBingkai: Int = temaAktif, // -1 = tanpa bingkai
    efek: Int = temaAktif,          // -1 = tanpa efek wajah
    onWaktu: (Float) -> Unit = {}
) {
    var t by remember { mutableFloatStateOf(0f) }
    var halus by remember { mutableStateOf<Wajah?>(null) } // posisi wajah yang diperhalus
    val terbaru by rememberUpdatedState(wajah)
    val catatWaktu by rememberUpdatedState(onWaktu)
    LaunchedEffect(Unit) {
        val mulai = withFrameMillis { it }
        while (true) {
            t = withFrameMillis {
                val baru = terbaru
                val lama = halus
                halus = if (baru == null || lama == null) baru else {
                    fun geser(a: Float, b: Float) = a + (b - a) * 0.35f
                    baru.copy(
                        tengahX = geser(lama.tengahX, baru.tengahX), lebar = geser(lama.lebar, baru.lebar),
                        hidungX = geser(lama.hidungX, baru.hidungX), hidungY = geser(lama.hidungY, baru.hidungY),
                        miring = geser(lama.miring, baru.miring)
                    )
                }
                (it - mulai) / 1000f
            }
            catatWaktu(t)
        }
    }
    Canvas(modifier) {
        gambarHiasan(t, halus, indeksBingkai, efek)
    }
}

fun DrawScope.gambarHiasan(
    t: Float,
    wajah: Wajah?,
    indeksBingkai: Int,
    efek: Int
) {
    val k = size.width / 324f
    withTransform({
        scale(k, k, Offset.Zero)
        translate(-18f, -18f)
    }) {
        when (indeksBingkai) {
            0 -> bingkaiNatal(t)
            1 -> bingkaiLaut(t)
            2 -> bingkaiLavender(t)
            3 -> bingkaiSakura(t)
            4 -> bingkaiMalam(t)
            5 -> bingkaiMatcha(t)
            6 -> bingkaiSenja(t)
            7 -> bingkaiHati(t)
            8 -> bingkaiHujan(t)
            9 -> bingkaiGalaksi(t)
        }
        if (efek >= 0 && wajah != null) diWajah(efek, wajah, t, k, size.width, size.height, indeksBingkai != 5)
    }
}

/* ===================== Alat gambar ===================== */

private fun w(hex: Long) = Color(hex)
private fun Color.a(alfa: Float) = copy(alpha = alfa.coerceIn(0f, 1f))

private fun jalur(isi: Path.() -> Unit) = Path().apply(isi)

private fun warnaWarni(a: Color, b: Color, c: Color?, d: Color?) = listOfNotNull(a, b, c, d)

/** Gradasi dari atas ke bawah. */
private fun tegak(y1: Float, y2: Float, a: Color, b: Color, c: Color? = null, d: Color? = null) =
    Brush.verticalGradient(warnaWarni(a, b, c, d), y1, y2)

/** Gradasi miring dari satu titik ke titik lain. */
private fun serong(x1: Float, y1: Float, x2: Float, y2: Float, a: Color, b: Color, c: Color? = null, d: Color? = null) =
    Brush.linearGradient(warnaWarni(a, b, c, d), Offset(x1, y1), Offset(x2, y2))

private fun pusar(x: Float, y: Float, r: Float, a: Color, b: Color, c: Color? = null, d: Color? = null) =
    Brush.radialGradient(warnaWarni(a, b, c, d), Offset(x, y), r)

private fun DrawScope.bulat(warna: Color, x: Float, y: Float, r: Float) = drawCircle(warna, r, Offset(x, y))

private fun DrawScope.garis(warna: Color, x1: Float, y1: Float, x2: Float, y2: Float, tebal: Float) =
    drawLine(warna, Offset(x1, y1), Offset(x2, y2), tebal, StrokeCap.Round)

private fun DrawScope.lengkung(warna: Color, tebal: Float, isi: Path.() -> Unit) =
    drawPath(jalur(isi), warna, style = Stroke(tebal, cap = StrokeCap.Round))

private fun DrawScope.lonjong(warna: Color, x: Float, y: Float, lebar: Float, tinggi: Float) =
    drawOval(warna, Offset(x - lebar / 2, y - tinggi / 2), Size(lebar, tinggi))

private fun DrawScope.lonjong(kuas: Brush, x: Float, y: Float, lebar: Float, tinggi: Float) =
    drawOval(kuas, Offset(x - lebar / 2, y - tinggi / 2), Size(lebar, tinggi))

/** Cahaya lembut yang memudar ke luar. */
private fun DrawScope.pendar(warna: Color, x: Float, y: Float, r: Float, kuat: Float = 0.7f) =
    drawCircle(pusar(x, y, r, warna.a(kuat), warna.a(kuat * 0.35f), warna.a(0f)), r, Offset(x, y))

/** Bola mengilap: terang di kiri atas, gelap di tepi. */
private fun DrawScope.bola(x: Float, y: Float, r: Float, terang: Color, dasar: Color, gelap: Color) {
    drawCircle(pusar(x - r * 0.35f, y - r * 0.4f, r * 1.7f, terang, dasar, gelap), r, Offset(x, y))
    lonjong(Color.White.a(0.55f), x - r * 0.36f, y - r * 0.42f, r * 0.45f, r * 0.3f)
}

private fun DrawScope.putar(sudut: Float, x: Float, y: Float, s: Float = 1f, isi: DrawScope.() -> Unit) =
    withTransform({
        translate(x, y)
        rotate(sudut, Offset.Zero)
        scale(s, s, Offset.Zero)
    }) { isi() }

private fun DrawScope.kilau(x: Float, y: Float, r: Float, warna: Color, terang: Float) {
    pendar(warna, x, y, r * 1.5f, terang * 0.6f)
    val i = r * 0.18f
    drawPath(jalur {
        moveTo(x, y - r); quadraticTo(x + i, y - i, x + r, y); quadraticTo(x + i, y + i, x, y + r)
        quadraticTo(x - i, y + i, x - r, y); quadraticTo(x - i, y - i, x, y - r); close()
    }, warna.a(terang))
}

private fun kelip(t: Float, i: Int) = 0.3f + 0.7f * abs(sin(t * 1.8f + i * 1.7f))

/** Bintang lima sudut. */
private fun DrawScope.bintang(x: Float, y: Float, r: Float, terang: Color, gelap: Color) {
    drawPath(jalur {
        for (i in 0 until 10) {
            val sudut = -PI.toFloat() / 2 + i * PI.toFloat() / 5
            val jari = if (i % 2 == 0) r else r * 0.48f
            val px = x + cos(sudut) * jari
            val py = y + sin(sudut) * jari
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }, serong(x - r, y - r, x + r, y + r, terang, gelap))
}

private fun DrawScope.hatiBentuk(x: Float, y: Float, r: Float, terang: Color, gelap: Color, kilap: Boolean = true) {
    drawPath(jalur {
        moveTo(x, y + r)
        cubicTo(x - r * 1.7f, y - r * 0.1f, x - r * 0.9f, y - r * 1.4f, x, y - r * 0.45f)
        cubicTo(x + r * 0.9f, y - r * 1.4f, x + r * 1.7f, y - r * 0.1f, x, y + r)
        close()
    }, serong(x - r, y - r, x + r * 0.7f, y + r, terang, gelap))
    if (kilap) putar(-35f, x - r * 0.55f, y - r * 0.45f) {
        lonjong(Color.White.a(0.65f), 0f, 0f, r * 0.42f, r * 0.24f)
    }
}

/** Bunga lima kelopak bertakik (sakura, aprikot, dan sejenisnya). */
private fun DrawScope.bunga(
    x: Float, y: Float, r: Float, terang: Color, tua: Color,
    sudut: Float = 0f, inti: Color = Color(0xFFFFD54F)
) = putar(sudut, x, y) {
    for (i in 0 until 5) withTransform({ rotate(i * 72f, Offset.Zero) }) {
        drawPath(jalur {
            moveTo(0f, 0f)
            cubicTo(-r * 0.8f, -r * 0.35f, -r * 0.65f, -r * 1.15f, -r * 0.18f, -r)
            lineTo(0f, -r * 0.82f); lineTo(r * 0.18f, -r)
            cubicTo(r * 0.65f, -r * 1.15f, r * 0.8f, -r * 0.35f, 0f, 0f)
            close()
        }, pusar(0f, 0f, r * 1.1f, tua, terang, Color.White))
    }
    bulat(inti, 0f, 0f, r * 0.2f)
    for (i in 0 until 5) bulat(Color(0xFFE08A2E), r * 0.3f * cos(i * 1.2566f), r * 0.3f * sin(i * 1.2566f), r * 0.06f)
}

private fun DrawScope.daun(x: Float, y: Float, sudut: Float, panjang: Float, terang: Color, gelap: Color) =
    putar(sudut, x, y) {
        val p = panjang
        drawPath(jalur {
            moveTo(0f, 0f); quadraticTo(p * 0.45f, -p * 0.42f, p, 0f); quadraticTo(p * 0.45f, p * 0.42f, 0f, 0f); close()
        }, tegak(-p * 0.2f, p * 0.2f, terang, gelap))
        garis(Color.White.a(0.35f), p * 0.1f, 0f, p * 0.75f, 0f, 1.3f)
    }

private fun DrawScope.kupu(x: Float, y: Float, s: Float, kepak: Float, terang: Color, tua: Color, sudut: Float = 0f) =
    putar(sudut, x, y, s) {
        for (sisi in listOf(-1f, 1f)) withTransform({ scale(sisi * kepak, 1f, Offset.Zero) }) {
            drawPath(jalur {
                moveTo(0f, -2f); cubicTo(10f, -28f, 38f, -26f, 30f, -6f); cubicTo(26f, 4f, 10f, 3f, 0f, 2f); close()
            }, pusar(0f, 0f, 36f, Color.White, terang, tua))
            drawPath(jalur {
                moveTo(0f, 2f); cubicTo(22f, 2f, 28f, 16f, 18f, 22f); cubicTo(10f, 26f, 2f, 14f, 0f, 4f); close()
            }, pusar(0f, 2f, 28f, Color.White, terang, tua))
            bulat(Color.White.a(0.85f), 22f, -12f, 3f)
            bulat(Color.White.a(0.85f), 15f, 14f, 2f)
        }
        garis(Color(0xFF4A2F55), 0f, -12f, 0f, 14f, 4.5f)
        lengkung(Color(0xFF4A2F55), 1.6f) { moveTo(0f, -12f); quadraticTo(-4f, -22f, -10f, -23f) }
        lengkung(Color(0xFF4A2F55), 1.6f) { moveTo(0f, -12f); quadraticTo(4f, -22f, 10f, -23f) }
    }

private fun DrawScope.awan(x: Float, y: Float, s: Float, atas: Color, bawah: Color) = putar(0f, x, y, s) {
    val kuas = tegak(-28f, 18f, atas, bawah)
    drawCircle(kuas, 20f, Offset(-24f, 2f))
    drawCircle(kuas, 28f, Offset(0f, -8f))
    drawCircle(kuas, 22f, Offset(26f, 0f))
    drawRoundRect(kuas, Offset(-46f, 0f), Size(94f, 22f), CornerRadius(11f, 11f))
}

/** Warna lembut di tepi layar dan garis bingkai bergradasi; bagian tengah tetap bersih. */
private fun DrawScope.tepi(tepian: Color, a: Color, b: Color, c: Color) {
    drawRect(
        pusar(180f, 230f, 300f, tepian.a(0f), tepian.a(0f), tepian.a(0.28f), tepian.a(0.75f)),
        Offset(18f, 18f), Size(324f, 452f)
    )
    val kuas = serong(18f, 18f, 342f, 470f, a, b, c, a)
    // isi empat sudut luar supaya tidak tampak gelap/kosong
    drawPath(jalur {
        moveTo(18f, 18f); lineTo(342f, 18f); lineTo(342f, 470f); lineTo(18f, 470f); close()
        moveTo(23f, 49f); lineTo(23f, 439f); quadraticTo(23f, 465f, 49f, 465f)
        lineTo(311f, 465f); quadraticTo(337f, 465f, 337f, 439f); lineTo(337f, 49f)
        quadraticTo(337f, 23f, 311f, 23f); lineTo(49f, 23f); quadraticTo(23f, 23f, 23f, 49f); close()
    }, kuas)
    drawRoundRect(kuas, Offset(23f, 23f), Size(314f, 442f), CornerRadius(26f, 26f), style = Stroke(10f))
    drawRoundRect(Color.White.a(0.75f), Offset(30f, 30f), Size(300f, 428f), CornerRadius(20f, 20f), style = Stroke(1.6f))
}

/* ===================== 0. Natal ===================== */

private fun DrawScope.kepingSalju(x: Float, y: Float, r: Float, sudut: Float, alfa: Float) = putar(sudut, x, y) {
    val warna = Color.White.a(alfa)
    for (i in 0 until 3) withTransform({ rotate(i * 60f, Offset.Zero) }) {
        garis(warna, -r, 0f, r, 0f, r * 0.16f)
        for (s in listOf(-1f, 1f)) {
            garis(warna, s * r * 0.55f, 0f, s * r * 0.85f, -r * 0.28f, r * 0.12f)
            garis(warna, s * r * 0.55f, 0f, s * r * 0.85f, r * 0.28f, r * 0.12f)
        }
    }
}

private fun DrawScope.holly(x: Float, y: Float, s: Float) = putar(0f, x, y, s) {
    daun(0f, 0f, 195f, 30f, w(0xFF57B46A), w(0xFF14532D))
    daun(0f, 0f, -15f, 30f, w(0xFF57B46A), w(0xFF14532D))
    bola(-5f, 2f, 6f, w(0xFFFF9A8B), w(0xFFE02D3C), w(0xFF8E0E22))
    bola(6f, 1f, 6f, w(0xFFFF9A8B), w(0xFFE02D3C), w(0xFF8E0E22))
    bola(0f, -7f, 6f, w(0xFFFF9A8B), w(0xFFE02D3C), w(0xFF8E0E22))
}

private fun DrawScope.bolaNatal(x: Float, panjang: Float, r: Float, t: Float, i: Int, terang: Color, dasar: Color, gelap: Color) {
    putar(sin(t * 1.4f + i) * 6f, x, 30f) {
        garis(w(0xFFF6D57A), 0f, 0f, 0f, panjang, 2f)
        drawRect(tegak(panjang, panjang + 7f, w(0xFFFFF0B8), w(0xFFB8860B)), Offset(-5f, panjang), Size(10f, 8f))
        bola(0f, panjang + 7f + r, r, terang, dasar, gelap)
        lengkung(w(0xCCFFE9A8), 2.4f) {
            moveTo(-r * 0.92f, panjang + 7f + r); quadraticTo(0f, panjang + 7f + r * 1.5f, r * 0.92f, panjang + 7f + r)
        }
    }
}

private fun DrawScope.kado(x: Float, y: Float, lebar: Float, tinggi: Float, terang: Color, gelap: Color, pita: Color) {
    drawRoundRect(serong(x, y, x + lebar, y + tinggi, terang, gelap), Offset(x, y), Size(lebar, tinggi), CornerRadius(5f, 5f))
    drawRoundRect(tegak(y - 9f, y + 3f, terang, gelap), Offset(x - 3f, y - 9f), Size(lebar + 6f, 13f), CornerRadius(4f, 4f))
    drawRect(pita, Offset(x + lebar / 2 - 4f, y - 9f), Size(8f, tinggi + 9f))
    for (s in listOf(-1f, 1f)) drawPath(jalur {
        moveTo(x + lebar / 2, y - 9f)
        cubicTo(x + lebar / 2 + s * 22f, y - 30f, x + lebar / 2 + s * 24f, y - 8f, x + lebar / 2, y - 9f)
        close()
    }, pita)
}

private fun DrawScope.permen(x: Float, y: Float, sudut: Float, cermin: Float) = putar(sudut, x, y) {
    val bentuk = jalur {
        moveTo(0f, 62f); lineTo(0f, 0f); cubicTo(0f, -26f, cermin * 30f, -26f, cermin * 30f, -2f)
    }
    drawPath(bentuk, w(0xFFFFFFFF), style = Stroke(12f, cap = StrokeCap.Round))
    for (i in 0 until 5) garis(w(0xFFE02D3C), -5f, 56f - i * 14f, 5f, 48f - i * 14f, 5.5f)
    garis(w(0xFFE02D3C), cermin * 7f, -21f, cermin * 14f, -14f, 5.5f)
    garis(w(0xFFE02D3C), cermin * 24f, -18f, cermin * 34f, -12f, 5.5f)
}

private fun DrawScope.bingkaiNatal(t: Float) {
    tepi(w(0xFF0B1F3A), w(0xFFC8102E), w(0xFFF6D57A), w(0xFF9B0E26))

    // tumpukan salju di bawah
    drawPath(jalur {
        moveTo(18f, 428f); cubicTo(70f, 398f, 112f, 448f, 180f, 444f)
        cubicTo(250f, 440f, 282f, 394f, 342f, 422f); lineTo(342f, 470f); lineTo(18f, 470f); close()
    }, tegak(398f, 470f, w(0xFFFFFFFF), w(0xFFCFE6FF), w(0xFF93BDF0)))

    // kado, permen tongkat, holly
    permen(34f, 366f, -14f, 1f)
    permen(326f, 366f, 14f, -1f)
    kado(38f, 420f, 40f, 34f, w(0xFFF2545B), w(0xFF9B1022), w(0xFFF9DC7A))
    kado(74f, 436f, 28f, 24f, w(0xFF45C08A), w(0xFF0F6B4A), w(0xFFFFFFFF))
    kado(280f, 418f, 42f, 36f, w(0xFF4FA8F0), w(0xFF1C3F99), w(0xFFFF9AAE))
    kado(254f, 438f, 28f, 22f, w(0xFFF9C74F), w(0xFFC77B12), w(0xFFC8102E))

    // rangkaian cemara di atas
    for (i in 0..36) {
        val x = 18f + i * 9f
        val jauh = abs(x - 180f) / 162f
        val y = 24f + (1f - jauh * jauh) * 20f
        for (j in -4..4) putar(90f + j * 19f + (i % 3) * 7f, x, y - 4f) {
            val warna = when ((i + j + 8) % 3) { 0 -> w(0xFF2E8B57); 1 -> w(0xFF17603F); else -> w(0xFF0B3F2A) }
            garis(warna, 0f, 0f, 19f + (i * 5 + j * j * 3) % 10, 0f, 2.2f)
        }
        if (i % 3 == 1) garis(w(0xFF5FBF82), x, y, x + 7f, y + 14f, 2f)
    }
    // hiasan gantung
    bolaNatal(52f, 58f, 15f, t, 0, w(0xFFFFB3A8), w(0xFFE02D3C), w(0xFF7C0A1F))
    bolaNatal(86f, 40f, 11f, t, 1, w(0xFFFFF2B8), w(0xFFF2B33D), w(0xFF9A6212))
    bolaNatal(276f, 40f, 11f, t, 2, w(0xFFBFF0FF), w(0xFF3E9BE0), w(0xFF14387A))
    bolaNatal(310f, 60f, 15f, t, 3, w(0xFFC9F7D8), w(0xFF2FA866), w(0xFF0B4F32))

    // lampu warna-warni mengikuti rangkaian
    val lampu = listOf(w(0xFFFF4D5E), w(0xFFFFD23F), w(0xFF45E3A0), w(0xFF54B8FF), w(0xFFFF7BE5))
    for (i in 0..14) {
        val x = 30f + i * 21.4f
        val jauh = abs(x - 180f) / 162f
        val y = 34f + (1f - jauh * jauh) * 24f
        val warna = lampu[i % lampu.size]
        pendar(warna, x, y + 4f, 17f, kelip(t * 1.4f, i))
        lonjong(pusar(x - 1f, y + 1f, 9f, Color.White, warna), x, y + 4f, 8f, 12f)
    }
    holly(180f, 46f, 1.15f)

    // bintang emas
    pendar(w(0xFFFFE27A), 180f, 72f, 30f, 0.5f + 0.4f * abs(sin(t * 2f)))
    bintang(180f, 72f, 16f, w(0xFFFFF6C2), w(0xFFE9A522))

    holly(40f, 462f, 1f)
    holly(322f, 462f, 1f)

    for (i in 0 until 16) { // kepingan salju turun di pinggir
        val x = if (i % 2 == 0) 26f + (i * 17) % 56 else 280f + (i * 13) % 54
        val y = 18f + (i * 67f + t * (22f + i % 4 * 8f)) % 452f
        kepingSalju(x + sin(t + i) * 6f, y, 4f + (i % 4) * 2f, t * 25f + i * 30f, 0.9f)
    }
}

/* ===================== 1. Biru (bawah laut) ===================== */

private fun DrawScope.ikan(x: Float, y: Float, s: Float, arah: Float, terang: Color, gelap: Color, garisPutih: Boolean) =
    withTransform({
        translate(x, y)
        scale(arah * s, s, Offset.Zero)
    }) {
        drawPath(jalur { moveTo(-18f, 0f); lineTo(-34f, -13f); quadraticTo(-28f, 0f, -34f, 13f); close() }, gelap)
        lonjong(tegak(-14f, 14f, terang, gelap), 0f, 0f, 44f, 28f)
        if (garisPutih) {
            lengkung(Color.White, 5f) { moveTo(5f, -12f); quadraticTo(-1f, 0f, 5f, 12f) }
            lengkung(Color.White, 4f) { moveTo(-10f, -10f); quadraticTo(-14f, 0f, -10f, 10f) }
        }
        bulat(Color.White, 13f, -4f, 4.5f)
        bulat(w(0xFF0D1B2A), 14f, -4f, 2.6f)
        drawPath(jalur { moveTo(-4f, -13f); quadraticTo(2f, -24f, 10f, -12f); close() }, gelap)
    }

private fun DrawScope.karang(x: Float, y: Float, s: Float, terang: Color, gelap: Color) = putar(0f, x, y, s) {
    val kuas = tegak(-70f, 0f, terang, gelap)
    fun cabang(x1: Float, y1: Float, x2: Float, y2: Float, tebal: Float) =
        drawLine(kuas, Offset(x1, y1), Offset(x2, y2), tebal, StrokeCap.Round)
    cabang(0f, 0f, 0f, -52f, 12f)
    cabang(0f, -20f, -22f, -40f, 9f); cabang(-22f, -40f, -24f, -62f, 8f)
    cabang(0f, -30f, 20f, -46f, 9f); cabang(20f, -46f, 22f, -68f, 8f)
    for ((px, py) in listOf(0f to -54f, -24f to -63f, 22f to -69f)) bulat(Color.White.a(0.45f), px, py, 3f)
}

private fun DrawScope.bintangLaut(x: Float, y: Float, r: Float, sudut: Float) = putar(sudut, x, y) {
    bintang(0f, 0f, r, w(0xFFFFC46B), w(0xFFE4572E))
    for (i in 0 until 5) bulat(Color.White.a(0.7f), cos(i * 1.2566f - 1.5708f) * r * 0.45f, sin(i * 1.2566f - 1.5708f) * r * 0.45f, r * 0.08f)
}

private fun DrawScope.gelembung(x: Float, y: Float, r: Float) {
    drawCircle(pusar(x, y, r, w(0x00BFF3FF), w(0x22BFF3FF), w(0xAAE6FCFF)), r, Offset(x, y))
    drawCircle(w(0xCCFFFFFF), r, Offset(x, y), style = Stroke(1.5f))
    lonjong(Color.White, x - r * 0.4f, y - r * 0.42f, r * 0.45f, r * 0.3f)
}

private fun DrawScope.bingkaiLaut(t: Float) {
    tepi(w(0xFF063A66), w(0xFF00C2D1), w(0xFF7B8CFF), w(0xFF00E6A8))

    // sinar matahari menembus air
    for (i in 0 until 4) {
        val x = 50f + i * 85f + sin(t * 0.6f + i) * 14f
        for (j in 0 until 4) { // beberapa lapis tipis supaya tepinya lembut
            val l = j * 5f
            drawPath(jalur { moveTo(x + l, 18f); lineTo(x + 30f - l, 18f); lineTo(x - 14f - l, 230f); lineTo(x - 70f + l, 230f); close() },
                tegak(18f, 230f, w(0x18CFFBFF), w(0x00CFFBFF)))
        }
    }

    // rumput laut bergoyang
    for ((i, x) in listOf(32f, 50f, 68f, 292f, 312f, 330f).withIndex()) {
        val goyang = sin(t * 1.6f + i) * 13f
        val tinggi = 80f + (i * 23) % 60
        drawPath(jalur {
            moveTo(x, 470f)
            cubicTo(x - goyang, 470f - tinggi * 0.35f, x + goyang * 1.4f, 470f - tinggi * 0.65f, x + goyang, 470f - tinggi)
        }, tegak(470f - tinggi, 470f, w(0xFF8CF5B0), w(0xFF0E6B5C)), style = Stroke(9f, cap = StrokeCap.Round))
    }

    // ombak berlapis
    val lapis = listOf(
        Triple(428f, w(0x994FD1FF), w(0x992A6FD6)),
        Triple(440f, w(0xBB35B6E8), w(0xBB1E4FB0)),
        Triple(454f, w(0xFFF8E3B0), w(0xFFD9A760)) // pasir
    )
    lapis.forEachIndexed { i, (y, atas, bawah) ->
        val geser = if (i < 2) sin(t * (1.4f + i * 0.5f) + i) * 24f else 0f
        drawPath(jalur {
            var x = -90f + geser
            moveTo(x, y)
            repeat(5) {
                quadraticTo(x + 28f, y - 16f, x + 56f, y)
                quadraticTo(x + 84f, y + 16f, x + 112f, y)
                x += 112f
            }
            lineTo(x, 480f); lineTo(-90f + geser, 480f); close()
        }, tegak(y - 10f, 470f, atas, bawah))
    }

    karang(48f, 462f, 1.05f, w(0xFFFF9BB3), w(0xFFC2306B))
    karang(86f, 466f, 0.65f, w(0xFFFFC27A), w(0xFFE0522B))
    karang(318f, 460f, 1f, w(0xFFD9A8FF), w(0xFF6A36C9))
    karang(280f, 468f, 0.6f, w(0xFFFF9D7A), w(0xFFD63A4A))
    bintangLaut(118f, 456f, 14f, 12f)
    bintangLaut(250f, 460f, 10f, -20f)

    ikan(58f + sin(t * 0.7f) * 10f, 84f + sin(t * 1.3f) * 5f, 1f, 1f, w(0xFFFFB03A), w(0xFFE4501B), true)
    ikan(306f + sin(t * 0.6f + 2f) * 10f, 128f + cos(t * 1.1f) * 6f, 0.85f, -1f, w(0xFFFFF07A), w(0xFFF2A900), false)
    ikan(298f + sin(t * 0.9f) * 12f, 58f, 0.65f, -1f, w(0xFF8AF0FF), w(0xFF2F6BE0), false)
    ikan(44f + sin(t * 0.8f + 1f) * 8f, 310f + sin(t) * 8f, 0.6f, 1f, w(0xFFFF9EC7), w(0xFFB8308F), false)

    for (i in 0 until 12) {
        val x = if (i % 2 == 0) 34f + (i * 11) % 40 else 292f + (i * 7) % 36
        val y = 440f - (i * 71f + t * (24f + i % 5 * 7f)) % 420f
        gelembung(x + sin(t * 1.5f + i) * 6f, y, 4f + (i * 3) % 10)
    }
}

/* ===================== 2. Lavender ===================== */

private fun DrawScope.tangkaiLavender(x: Float, y: Float, tinggi: Float, miring: Float, t: Float, i: Int) =
    putar(miring + sin(t * 1.3f + i) * 3f, x, y) {
        lengkung(w(0xFF5E8C55), 3f) { moveTo(0f, 0f); quadraticTo(5f, -tinggi * 0.5f, 0f, -tinggi) }
        daun(1f, -tinggi * 0.18f, -55f, 26f, w(0xFFA9CF8E), w(0xFF4F7A48))
        daun(1f, -tinggi * 0.3f, -125f, 22f, w(0xFFA9CF8E), w(0xFF4F7A48))
        for (j in 0 until 8) {
            val py = -tinggi - 8f + j * 9f
            val lebar = 3.5f + j * 0.65f
            val atas = if (j < 3) w(0xFFF0D9FF) else w(0xFFD3AEF5)
            val bawah = if (j < 3) w(0xFFB58AE0) else w(0xFF7D55C0)
            for (s in listOf(-1f, 1f)) putar(s * 35f, s * lebar * 0.8f, py) {
                lonjong(tegak(-7f, 7f, atas, bawah), 0f, 0f, lebar + 3f, 13f)
            }
        }
    }

private fun DrawScope.aster(x: Float, y: Float, r: Float, ujung: Color) {
    for (i in 0 until 10) putar(i * 36f, x, y) {
        lonjong(tegak(-r, 0f, ujung, Color.White), 0f, -r * 0.55f, r * 0.42f, r * 0.95f)
    }
    bola(x, y, r * 0.34f, w(0xFFFFF3A6), w(0xFFF7B538), w(0xFFCE7B12))
}

private fun DrawScope.bingkaiLavender(t: Float) {
    tepi(w(0xFF5B3A8E), w(0xFFB28DF5), w(0xFFFFB3D9), w(0xFFFFD6A5))
    pendar(w(0xFFFFC9E5), 34f, 30f, 110f, 0.55f)
    pendar(w(0xFFC9B6FF), 334f, 440f, 130f, 0.55f)

    // sulur di atas
    lengkung(w(0xFF6C9A5C), 3.5f) { moveTo(18f, 58f); cubicTo(80f, 22f, 130f, 62f, 180f, 36f) }
    lengkung(w(0xFF6C9A5C), 3.5f) { moveTo(342f, 58f); cubicTo(280f, 22f, 230f, 62f, 180f, 36f) }
    for (i in 0..11) {
        val x = 34f + i * 26.5f
        val y = 42f + sin(i * 1.4f) * 9f
        daun(x, y, if (i % 2 == 0) 115f else 60f, 19f, w(0xFFB7DB98), w(0xFF55844C))
        if (i % 2 == 0) for (j in 0 until 4)
            bola(x + (j % 2) * 5f - 2f, y + 8f + j * 8f, 5.5f - j * 0.7f, w(0xFFF3DEFF), w(0xFFB88BE8), w(0xFF7449B5))
    }

    for (i in 0 until 5) {
        tangkaiLavender(30f + i * 12f, 478f, 74f - i * 9f + (i * 37) % 18, -16f + i * 9f, t, i)
        tangkaiLavender(330f - i * 12f, 478f, 74f - i * 9f + (i * 29) % 20, 16f - i * 9f, t, i + 5)
    }
    // pita pengikat
    for (x in listOf(58f, 302f)) {
        for (s in listOf(-1f, 1f)) drawPath(jalur {
            moveTo(x, 448f); cubicTo(x + s * 30f, 428f, x + s * 34f, 462f, x, 448f); close()
        }, serong(x - 24f, 434f, x + 24f, 462f, w(0xFFFFC2E2), w(0xFFC55A9E)))
        bola(x, 448f, 6f, w(0xFFFFE0F0), w(0xFFE57EBB), w(0xFFA83C80))
    }

    aster(46f, 62f, 19f, w(0xFFE9C6FF))
    aster(312f, 56f, 23f, w(0xFFFFC4E1))
    aster(328f, 90f, 12f, w(0xFFC8D4FF))

    val terbang = listOf(Triple(52f, 150f, 0.85f), Triple(314f, 182f, 0.7f), Triple(42f, 302f, 0.6f), Triple(320f, 312f, 0.9f))
    terbang.forEachIndexed { i, (x, y, s) ->
        val genap = i % 2 == 0
        kupu(
            x + sin(t * 0.9f + i * 2f) * 9f, y + cos(t * 1.2f + i) * 10f, s,
            0.35f + 0.65f * abs(sin(t * 5f + i)),
            if (genap) w(0xFFC9A6FF) else w(0xFFFF9FCB), if (genap) w(0xFF6A46C7) else w(0xFFC2367A),
            if (genap) 14f else -14f
        )
    }
    for (i in 0 until 14) {
        val x = if (i % 2 == 0) 34f + (i * 19) % 52 else 278f + (i * 23) % 52
        kilau(x, 40f + (i * 61f) % 370f, 4f + i % 3 * 2f, w(0xFFFFF4FF), kelip(t, i))
    }
}

/* ===================== 3. Sakura ===================== */

private fun DrawScope.lampion(x: Float, t: Float, i: Int) = putar(sin(t * 1.5f + i * 2f) * 7f, x, 26f) {
    garis(w(0xFF7A4A42), 0f, 0f, 0f, 56f, 2f)
    pendar(w(0xFFFFC46B), 0f, 82f, 46f, 0.45f + 0.2f * abs(sin(t * 2f + i)))
    drawRoundRect(w(0xFF5A2A2A), Offset(-13f, 55f), Size(26f, 8f), CornerRadius(3f, 3f))
    lonjong(pusar(-4f, 76f, 34f, w(0xFFFFE9B0), w(0xFFFF7A6B), w(0xFFC4294F)), 0f, 82f, 42f, 42f)
    for (s in listOf(-1f, 1f)) lengkung(w(0x66FFE9B0), 1.6f) {
        moveTo(0f, 62f); cubicTo(s * 18f, 70f, s * 18f, 94f, 0f, 102f)
    }
    drawRoundRect(w(0xFF5A2A2A), Offset(-13f, 101f), Size(26f, 8f), CornerRadius(3f, 3f))
    for (j in -1..1) garis(w(0xFFF6C453), j * 4f, 109f, j * 6f, 128f, 2.2f)
}

private fun DrawScope.bingkaiSakura(t: Float) {
    tepi(w(0xFF9C3D66), w(0xFFFF8FB8), w(0xFFFFD9A0), w(0xFFD6A2F0))
    pendar(w(0xFFFFD3E4), 330f, 34f, 130f, 0.65f)
    pendar(w(0xFFFFE6C2), 30f, 440f, 120f, 0.6f)

    // bukit lembut di bawah
    drawPath(jalur {
        moveTo(18f, 434f); cubicTo(80f, 406f, 130f, 454f, 190f, 452f); cubicTo(260f, 448f, 290f, 412f, 342f, 426f)
        lineTo(342f, 470f); lineTo(18f, 470f); close()
    }, tegak(406f, 470f, w(0xFFFFD6E6), w(0xFFF28CB4), w(0xFFC65A93)))

    val kayu = serong(342f, 20f, 190f, 90f, w(0xFF4E2B2E), w(0xFF9A6257))
    drawPath(jalur { moveTo(350f, 24f); cubicTo(304f, 50f, 268f, 26f, 214f, 46f) }, kayu, style = Stroke(9f, cap = StrokeCap.Round))
    drawPath(jalur { moveTo(318f, 38f); cubicTo(306f, 76f, 336f, 104f, 322f, 150f) }, kayu, style = Stroke(7f, cap = StrokeCap.Round))
    val kayuBawah = serong(18f, 420f, 110f, 430f, w(0xFF4E2B2E), w(0xFF9A6257))
    drawPath(jalur { moveTo(8f, 408f); cubicTo(46f, 396f, 60f, 434f, 114f, 428f) }, kayuBawah, style = Stroke(9f, cap = StrokeCap.Round))
    drawPath(jalur { moveTo(36f, 406f); cubicTo(44f, 380f, 26f, 366f, 36f, 340f) }, kayuBawah, style = Stroke(6f, cap = StrokeCap.Round))

    lampion(62f, t, 0)

    val muda = w(0xFFFFD3E3)
    val tua = w(0xFFFF6F9F)
    val putih = w(0xFFFFEEF5)
    bunga(316f, 40f, 24f, muda, tua, 10f); bunga(282f, 30f, 17f, putih, w(0xFFFF9DBE), 40f)
    bunga(250f, 46f, 14f, muda, tua, -20f); bunga(218f, 40f, 11f, putih, w(0xFFFF9DBE))
    bunga(334f, 76f, 16f, putih, tua, 25f); bunga(312f, 104f, 18f, muda, tua, -35f)
    bunga(328f, 146f, 13f, muda, tua, 15f); bunga(36f, 34f, 17f, muda, tua, 30f); bunga(64f, 28f, 10f, putih, tua)
    bunga(32f, 406f, 23f, muda, tua, -10f); bunga(66f, 430f, 17f, putih, w(0xFFFF9DBE), 35f)
    bunga(110f, 432f, 13f, muda, tua, 5f); bunga(36f, 346f, 14f, putih, tua, 20f); bunga(48f, 378f, 9f, muda, tua)
    bunga(322f, 438f, 20f, muda, tua, 50f); bunga(292f, 456f, 13f, putih, tua); bunga(336f, 408f, 11f, putih, tua, 20f)
    for ((x, y, d) in listOf(Triple(58f, 414f, -40f), Triple(96f, 428f, 25f), Triple(300f, 444f, 210f), Triple(330f, 424f, 250f), Triple(24f, 372f, -70f)))
        daun(x, y, d, 24f, w(0xFFC8E6A8), w(0xFF6E9E5A))
    bunga(90f, 452f, 19f, muda, tua, 15f); bunga(140f, 458f, 11f, putih, tua, 40f); bunga(26f, 446f, 15f, putih, tua, -25f)
    bunga(262f, 460f, 16f, muda, tua, -5f); bunga(226f, 462f, 9f, putih, tua, 30f); bunga(338f, 456f, 14f, muda, tua)
    bunga(310f, 414f, 10f, muda, tua, 60f); bunga(46f, 410f, 14f, muda, tua, 45f)
    for ((x, y) in listOf(300f to 66f, 232f to 58f, 90f to 414f, 22f to 366f)) bola(x, y, 5f, muda, tua, w(0xFFB83C6E))

    for (i in 0 until 14) { // kelopak gugur
        val x = if (i % 2 == 0) 28f + (i * 23) % 64 else 274f + (i * 17) % 60
        val y = 20f + (i * 97f + t * (28f + i % 3 * 10f)) % 445f
        putar(t * 70f + i * 47f, x + sin(t * 1.4f + i) * 10f, y, 0.7f + (i % 3) * 0.2f) {
            drawPath(jalur {
                moveTo(0f, 9f); cubicTo(-12f, 2f, -8f, -12f, -2f, -8f); lineTo(0f, -5f); lineTo(2f, -8f)
                cubicTo(8f, -12f, 12f, 2f, 0f, 9f); close()
            }, tegak(-9f, 9f, Color.White, w(0xFFFF8DB5)))
        }
    }
}

/* ===================== 4. Malam Bintang ===================== */

private fun DrawScope.bingkaiMalam(t: Float) {
    tepi(w(0xFF0E0B3A), w(0xFF5B5BEA), w(0xFFFFD97A), w(0xFFB46BE8))
    drawRect(tegak(18f, 190f, w(0xAA16104D), w(0x0016104D)), Offset(18f, 18f), Size(324f, 172f))

    // aurora lembut: beberapa lapis tipis bertumpuk
    for (i in 0 until 2) {
        val g = sin(t * 0.7f + i * 2f) * 12f
        for ((tebal, pekat) in listOf(44f to 0x1C, 30f to 0x22, 18f to 0x28, 7f to 0x30)) drawPath(jalur {
            moveTo(18f, 78f + i * 22f); cubicTo(100f, 34f + g + i * 22f, 210f, 100f - g + i * 22f, 342f, 50f + i * 22f)
        }, serong(18f, 0f, 342f, 0f, w(0x0059F0C8), if (i == 0) w(0x59F0C8).copy(alpha = pekat / 255f) else w(0xB57BFF).copy(alpha = pekat / 255f), w(0x0059F0C8)),
            style = Stroke(tebal, cap = StrokeCap.Round))
    }

    // bulan sabit
    pendar(w(0xFFFFE9A3), 62f, 74f, 76f, 0.6f)
    drawPath(jalur {
        moveTo(66f, 34f); cubicTo(36f, 42f, 28f, 76f, 42f, 98f)
        cubicTo(56f, 118f, 88f, 120f, 102f, 98f); cubicTo(60f, 102f, 46f, 64f, 66f, 34f); close()
    }, serong(36f, 40f, 96f, 110f, w(0xFFFFFBE0), w(0xFFFFD45C), w(0xFFF0A83A)))
    bulat(w(0x55D98E2B), 50f, 76f, 4.5f); bulat(w(0x55D98E2B), 64f, 98f, 3f)

    // bintang gantung
    listOf(Triple(236f, 30f, 11f), Triple(286f, 70f, 19f), Triple(322f, 42f, 12f)).forEachIndexed { i, (x, panjang, r) ->
        putar(sin(t * 1.2f + i * 2f) * 6f, x, 26f) {
            garis(w(0x99FFE9A3), 0f, 0f, 0f, panjang, 1.4f)
            pendar(w(0xFFFFD97A), 0f, panjang + r, r * 2.4f, 0.55f)
            bintang(0f, panjang + r, r, w(0xFFFFF8CE), w(0xFFEFA92E))
        }
    }

    // bintang jatuh
    val p = (t % 4f) / 1.2f
    if (p < 1f) {
        val x = 330f - p * 190f
        val y = 130f + p * 60f
        drawLine(serong(x, y, x + 66f, y - 21f, Color.White.a(1f - p * 0.6f), w(0x00B9C6FF)),
            Offset(x, y), Offset(x + 66f, y - 21f), 3.5f, StrokeCap.Round)
        kilau(x, y, 8f, Color.White, 1f - p * 0.5f)
    }

    for (i in 0 until 24) {
        val x = if (i % 2 == 0) 28f + (i * 29) % 62 else 270f + (i * 31) % 66
        val y = 112f + (i * 53f) % 320f
        kilau(x, y, 3f + i % 4 * 1.8f, if (i % 3 == 0) w(0xFFBFD4FF) else w(0xFFFFEBAA), kelip(t, i))
    }

    // lautan awan
    val g = sin(t * 0.8f) * 7f
    awan(40f + g, 446f, 1.15f, w(0xFFB9A6F2), w(0xFF4B3B9B))
    awan(320f - g, 442f, 1.2f, w(0xFFF2B6E0), w(0xFF66409E))
    awan(108f - g, 466f, 1f, w(0xFFD8CCFF), w(0xFF6A58BD))
    awan(254f + g, 468f, 1f, w(0xFFC4DAFF), w(0xFF4C5CB0))
    awan(180f, 484f, 1.1f, w(0xFFE9D9FF), w(0xFF7A62C4))
    kilau(64f, 420f, 9f, w(0xFFFFF4BF), kelip(t, 3)); kilau(300f, 412f, 7f, w(0xFFFFF4BF), kelip(t, 6))
}

/* ===================== 5. Matcha ===================== */

private fun DrawScope.gelasMatcha(x: Float, y: Float, t: Float) = putar(-4f, x, y) {
    garis(w(0xFF2F8F5B), 8f, -30f, 22f, -84f, 7f)
    garis(w(0xFFB8F0C8), 9f, -34f, 21f, -80f, 2f)
    drawPath(jalur { moveTo(-28f, -42f); lineTo(28f, -42f); lineTo(21f, 24f); quadraticTo(0f, 33f, -21f, 24f); close() },
        tegak(-42f, 28f, w(0xFFF6FBEA), w(0xFFC7E09A), w(0xFF83AE52)))
    lengkung(w(0x99FFFFFF), 3f) { moveTo(-20f, -32f); quadraticTo(-17f, -4f, -15f, 18f) }
    drawRoundRect(tegak(-52f, -40f, w(0xFFFFFFFF), w(0xFFD5E6C0)), Offset(-32f, -52f), Size(64f, 12f), CornerRadius(5f, 5f))
    // muka imut
    bulat(w(0xFF33451F), -9f, -8f, 2.8f); bulat(w(0xFF33451F), 9f, -8f, 2.8f)
    lengkung(w(0xFF33451F), 2f) { moveTo(-5f, -2f); quadraticTo(0f, 4f, 5f, -2f) }
    lonjong(w(0x88FF8FA8), -16f, -2f, 9f, 6f); lonjong(w(0x88FF8FA8), 16f, -2f, 9f, 6f)
    for (i in 0 until 2) {
        val p = (t * 0.45f + i * 0.5f) % 1f
        kilau(-24f + i * 48f, -58f - p * 26f, 6f, w(0xFFFFFDE8), 1f - p)
    }
}

private fun DrawScope.dango(x: Float, y: Float, sudut: Float) = putar(sudut, x, y) {
    garis(w(0xFFB07D42), 0f, -58f, 0f, 62f, 5f)
    bola(0f, -32f, 16f, w(0xFFFFE3EC), w(0xFFFF9DBA), w(0xFFD9537F))
    bola(0f, -2f, 16f, w(0xFFFFFFFF), w(0xFFFFF3DC), w(0xFFD9C08F))
    bola(0f, 28f, 16f, w(0xFFE3F5C2), w(0xFF9CC766), w(0xFF5D8A35))
}

private fun DrawScope.bingkaiMatcha(t: Float) {
    tepi(w(0xFF2F4A1F), w(0xFF9CCB6B), w(0xFFFFF0C2), w(0xFF4FA07A))
    pendar(w(0xFFF3FFD0), 30f, 30f, 120f, 0.55f)
    pendar(w(0xFFFFEBC4), 330f, 450f, 120f, 0.55f)

    val goyang = sin(t * 1.4f) * 5f
    // sulur di kedua sisi
    for (s in listOf(-1f, 1f)) {
        val tepiX = 180f + s * 156f
        lengkung(w(0xFF5C8540), 4f) {
            moveTo(tepiX, 24f); cubicTo(tepiX - s * 30f, 90f, tepiX + s * 6f, 150f, tepiX - s * 12f, 232f)
        }
        for (i in 0 until 9) {
            val y = 34f + i * 23f
            val x = tepiX - s * (10f + sin(i * 1.1f) * 8f)
            val arah = if (s < 0) 0f else 180f
            daun(x, y, arah + s * (if (i % 2 == 0) -30f else 40f) + goyang, 34f - i * 1.6f,
                if (i % 3 == 0) w(0xFFE0F2A8) else w(0xFFB5DA80), if (i % 3 == 0) w(0xFF7BA845) else w(0xFF3F7034))
        }
    }
    for (i in 0 until 7) daun(74f + i * 36f, 26f, 90f + sin(t * 1.6f + i) * 14f, 24f + (i % 3) * 6f, w(0xFFCBE995), w(0xFF4E8038))

    for ((x, y, r) in listOf(Triple(62f, 56f, 17f), Triple(304f, 50f, 20f), Triple(330f, 84f, 11f))) aster(x, y, r, w(0xFFFFF6C9))

    // alas
    drawPath(jalur {
        moveTo(18f, 440f); cubicTo(90f, 420f, 130f, 458f, 200f, 452f); cubicTo(270f, 446f, 300f, 426f, 342f, 436f)
        lineTo(342f, 470f); lineTo(18f, 470f); close()
    }, tegak(424f, 470f, w(0xFFD9EDB0), w(0xFF8FB861), w(0xFF567F3B)))
    gelasMatcha(304f, 434f, t)
    lonjong(tegak(440f, 466f, w(0xFFFFFFFF), w(0xFFCFE0B4)), 76f, 452f, 108f, 24f) // piring
    putar(0f, 48f, 414f, 0.8f) { dango(0f, 0f, -13f + goyang * 0.3f) }
    putar(0f, 98f, 416f, 0.8f) { dango(0f, 0f, 13f - goyang * 0.3f) }
    aster(150f, 460f, 9f, w(0xFFFFE1E8)); aster(250f, 460f, 9f, w(0xFFFFF6C9))

    for (i in 0 until 9) {
        val x = if (i % 2 == 0) 40f + (i * 13) % 44 else 282f + (i * 19) % 44
        val y = 40f + (i * 89f + t * 24f) % 380f
        daun(x + sin(t + i) * 9f, y, t * 45f + i * 40f, 13f, w(0xFFE9F7B8), w(0xFF86B152))
    }
}

/* ===================== 6. Senja ===================== */

private fun DrawScope.palem(x: Float, y: Float, s: Float, cermin: Float, t: Float) =
    withTransform({
        translate(x, y)
        scale(cermin * s, s, Offset.Zero)
    }) {
        val batang = serong(0f, 0f, 30f, -130f, w(0xFF2A1238), w(0xFF5A2455))
        drawPath(jalur { moveTo(0f, 20f); quadraticTo(2f, -70f, 32f, -126f) }, batang, style = Stroke(11f, cap = StrokeCap.Round))
        val g = sin(t * 1.3f) * 4f
        for ((dx, dy) in listOf(-44f to -6f, -34f to -34f, 6f to -44f, 42f to -20f, 46f to 14f)) {
            drawPath(jalur {
                moveTo(32f, -126f)
                quadraticTo(32f + dx * 0.6f, -126f + dy - 16f + g, 32f + dx * 1.25f, -126f + dy + 8f + g)
                quadraticTo(32f + dx * 0.55f, -126f + dy + 2f, 32f, -126f)
                close()
            }, serong(32f, -126f, 32f + dx, -126f + dy, w(0xFF5E2660), w(0xFF2A1238)))
        }
        bulat(w(0xFF3A1740), 28f, -120f, 6f); bulat(w(0xFF3A1740), 40f, -119f, 6f)
    }

private fun DrawScope.bingkaiSenja(t: Float) {
    tepi(w(0xFF5A1E55), w(0xFFFF7A45), w(0xFFFFD166), w(0xFFB5449A))
    drawRect(tegak(18f, 180f, w(0xCCFF6B6B), w(0x66FF9E5E), w(0x00FFD27A)), Offset(18f, 18f), Size(324f, 162f))

    awan(66f + sin(t * 0.5f) * 9f, 58f, 0.95f, w(0xFFFFE3C4), w(0xFFFF8FA3))
    awan(296f - sin(t * 0.5f) * 9f, 80f, 0.8f, w(0xFFFFD1DC), w(0xFFC86BB5))

    listOf(Triple(118f, 50f, 1f), Triple(160f, 36f, 0.65f), Triple(236f, 56f, 0.8f)).forEachIndexed { i, (x, y, s) ->
        val sayap = 5f + sin(t * 5f + i * 2f) * 6f
        putar(0f, x + sin(t * 0.6f + i) * 8f, y, s) {
            lengkung(w(0xFF4A1C4F), 3.5f) {
                moveTo(-20f, 0f); quadraticTo(-10f, -sayap * 1.7f, 0f, 0f); quadraticTo(10f, -sayap * 1.7f, 20f, 0f)
            }
        }
    }

    // matahari tenggelam di balik laut
    pendar(w(0xFFFFB347), 180f, 458f, 150f, 0.8f)
    drawCircle(tegak(394f, 462f, w(0xFFFFF3A8), w(0xFFFFA63D), w(0xFFFF5E62)), 56f, Offset(180f, 448f))
    drawRect(tegak(432f, 470f, w(0xFFE8588A), w(0xFF7B2F86), w(0xFF33155C)), Offset(18f, 432f), Size(324f, 38f))
    for (i in 0 until 6) { // pantulan di air
        val y = 437f + i * 6f
        val lebar = 86f - i * 11f + sin(t * 2.5f + i) * 9f
        garis(w(0xFFFFD88A).a(0.95f - i * 0.12f), 180f - lebar / 2, y, 180f + lebar / 2, y, 3f)
    }
    // bukit berlapis
    drawPath(jalur { moveTo(18f, 396f); quadraticTo(62f, 376f, 100f, 420f); quadraticTo(120f, 440f, 138f, 436f); lineTo(18f, 450f); close() },
        tegak(376f, 450f, w(0xFFB5478F), w(0xFF57206A)))
    drawPath(jalur { moveTo(342f, 390f); quadraticTo(296f, 380f, 262f, 420f); quadraticTo(240f, 442f, 222f, 436f); lineTo(342f, 450f); close() },
        tegak(380f, 450f, w(0xFFB5478F), w(0xFF57206A)))
    drawPath(jalur { moveTo(18f, 434f); quadraticTo(70f, 420f, 128f, 470f); lineTo(18f, 470f); close() }, w(0xFF2A1238))
    drawPath(jalur { moveTo(342f, 430f); quadraticTo(284f, 420f, 232f, 470f); lineTo(342f, 470f); close() }, w(0xFF2A1238))

    palem(34f, 454f, 0.7f, 1f, t)
    palem(328f, 452f, 0.62f, -1f, t + 1.5f)

    for (i in 0 until 10) { // butiran cahaya
        val x = if (i % 2 == 0) 34f + (i * 17) % 50 else 280f + (i * 29) % 52
        val y = 300f - (i * 67f + t * 14f) % 260f
        pendar(w(0xFFFFE29A), x + sin(t + i) * 7f, y, 8f + i % 3 * 3f, kelip(t, i))
    }
}

/* ===================== 7. Hati ===================== */

private fun DrawScope.balon(x: Float, y: Float, r: Float, t: Float, i: Int, terang: Color, gelap: Color) {
    val gx = x + sin(t * 1.1f + i) * 5f
    val gy = y + cos(t * 1.4f + i) * 6f
    lengkung(w(0xCCFFFFFF), 1.5f) {
        moveTo(gx, gy + r); cubicTo(gx - 12f, gy + r + 22f, gx + 12f, gy + r + 40f, gx - 3f, gy + r + 66f)
    }
    hatiBentuk(gx, gy, r, terang, gelap)
    drawPath(jalur { moveTo(gx, gy + r - 2f); lineTo(gx - 5f, gy + r + 7f); lineTo(gx + 5f, gy + r + 7f); close() }, gelap)
}

private fun DrawScope.pitaSimpul(x: Float, y: Float, s: Float) = putar(0f, x, y, s) {
    for (sisi in listOf(-1f, 1f)) {
        drawPath(jalur { moveTo(0f, 0f); quadraticTo(sisi * 12f, 24f, sisi * 30f, 38f); lineTo(sisi * 14f, 36f); lineTo(sisi * 10f, 46f); quadraticTo(sisi * 2f, 22f, 0f, 0f); close() },
            tegak(0f, 46f, w(0xFFFF6B9A), w(0xFFB01E5A)))
        drawPath(jalur { moveTo(0f, 0f); cubicTo(sisi * 24f, -30f, sisi * 58f, -18f, sisi * 44f, 4f); cubicTo(sisi * 36f, 18f, sisi * 12f, 6f, 0f, 0f); close() },
            serong(0f, -22f, sisi * 46f, 12f, w(0xFFFFB0C8), w(0xFFE0457E), w(0xFFA81B55)))
    }
    bola(0f, 0f, 9f, w(0xFFFFD0DE), w(0xFFF0628F), w(0xFFA81B55))
}

private fun DrawScope.bingkaiHati(t: Float) {
    tepi(w(0xFF8E1B4A), w(0xFFFF5C8A), w(0xFFFFC2A1), w(0xFFE05CC8))
    pendar(w(0xFFFFC2D6), 30f, 30f, 120f, 0.65f)
    pendar(w(0xFFFFD1F0), 330f, 440f, 130f, 0.65f)

    // untaian hati di atas
    lengkung(w(0xFFFFE3EC), 2f) { moveTo(22f, 32f); quadraticTo(100f, 74f, 180f, 36f); quadraticTo(260f, 74f, 338f, 32f) }
    for (i in 0 until 11) {
        if (i == 5) continue
        val x = 42f + i * 27.6f
        val p = if (x < 180f) (x - 22f) / 158f else (x - 180f) / 158f
        val y = (if (x < 180f) 32f + 4f * p else 36f - 4f * p) + 76f * p * (1f - p)
        val (a, b) = listOf(w(0xFFFFB3C8) to w(0xFFE83E6F), w(0xFFFFE0D0) to w(0xFFFF8A65), w(0xFFF3C4FF) to w(0xFFB24BD1))[i % 3]
        putar(sin(t * 2f + i) * 9f, x, y) {
            garis(w(0xFFFFE3EC), 0f, 0f, 0f, 8f, 1.4f)
            hatiBentuk(0f, 18f, 10f, a, b)
        }
    }
    pitaSimpul(180f, 40f, 0.95f)

    balon(54f, 356f, 23f, t, 0, w(0xFFFF9BB5), w(0xFFC9184A))
    balon(40f, 300f, 16f, t, 1, w(0xFFFFD6A5), w(0xFFF2703F))
    balon(82f, 400f, 15f, t, 2, w(0xFFF0B8FF), w(0xFF8E3BC0))
    balon(308f, 346f, 25f, t, 3, w(0xFFFFC2E2), w(0xFFD63384))
    balon(324f, 290f, 14f, t, 4, w(0xFFFF9BB5), w(0xFFC9184A))
    balon(276f, 404f, 14f, t, 5, w(0xFFFFE3A8), w(0xFFF59E0B))

    // tumpukan hati di bawah
    for (i in 0 until 17) {
        val x = 24f + i * 19.5f
        val tengah = abs(x - 180f) / 162f
        val y = 470f - tengah * tengah * 22f
        val (a, b) = listOf(w(0xFFFFA6BF) to w(0xFFD81B60), w(0xFFFFCCD9) to w(0xFFFF5C8A), w(0xFFE9B6FF) to w(0xFF9C3DB8))[i % 3]
        putar(sin(i * 2.3f) * 24f, x, y) { hatiBentuk(0f, 0f, 14f + (i * 5) % 9, a, b) }
    }

    for (i in 0 until 11) { // hati kecil naik
        val x = if (i % 2 == 0) 34f + (i * 19) % 50 else 280f + (i * 13) % 50
        val y = 420f - (i * 83f + t * (20f + i % 3 * 9f)) % 370f
        hatiBentuk(x + sin(t * 1.6f + i) * 8f, y, 4f + i % 4 * 1.7f, w(0xFFFFE3EC), w(0xFFFF6F9F), false)
    }
    for (i in 0 until 8) kilau(if (i % 2 == 0) 48f else 312f, 74f + i * 34f, 4f + i % 3 * 2f, w(0xFFFFF0F5), kelip(t, i))
}

/* ===================== 8. Hujan ===================== */

private fun DrawScope.tetes(x: Float, y: Float, s: Float) = putar(12f, x, y, s) {
    drawPath(jalur { moveTo(0f, -12f); cubicTo(2f, -4f, 7f, 0f, 7f, 5f); cubicTo(7f, 14f, -7f, 14f, -7f, 5f); cubicTo(-7f, 0f, -2f, -4f, 0f, -12f); close() },
        tegak(-12f, 12f, w(0xEEF1FBFF), w(0xEE5AA9E6)))
    bulat(Color.White, -2.5f, 4f, 1.8f)
}

private fun DrawScope.bebek(x: Float, y: Float, cermin: Float) = withTransform({
    translate(x, y)
    scale(cermin, 1f, Offset.Zero)
}) {
    lonjong(pusar(-6f, -8f, 40f, w(0xFFFFF7B0), w(0xFFFFD43B), w(0xFFE8A200)), 0f, 0f, 48f, 32f)
    bola(14f, -18f, 14f, w(0xFFFFF7B0), w(0xFFFFD43B), w(0xFFE8A200))
    drawPath(jalur { moveTo(25f, -19f); quadraticTo(40f, -16f, 26f, -10f); close() }, w(0xFFFF8A33))
    bulat(w(0xFF2B2B2B), 18f, -21f, 2.4f)
    lengkung(w(0xFFE8A200), 3f) { moveTo(-14f, -2f); quadraticTo(-2f, 10f, 10f, -1f) }
    lonjong(w(0x88FF8A80), 13f, -13f, 7f, 5f)
}

/** Angka 0..1 yang tetap untuk tiap nomor, dipakai sebagai "acak". */
private fun acak(n: Int): Float {
    val v = sin(n * 12.9898f) * 43758.547f
    return v - floor(v)
}

private fun DrawScope.bingkaiHujan(t: Float) {
    tepi(w(0xFF1F3A5F), w(0xFF6FA8DC), w(0xFFF9D66B), w(0xFF8E9BFF))
    drawRect(tegak(18f, 150f, w(0xAA6C83A8), w(0x006C83A8)), Offset(18f, 18f), Size(324f, 132f))

    // pelangi pastel
    val pelangi = listOf(w(0xFFFF7B8A), w(0xFFFFB36B), w(0xFFFFE57A), w(0xFF8EE6A0), w(0xFF7CC8FF), w(0xFFB79CFF))
    pelangi.forEachIndexed { i, c ->
        val r = 100f - i * 7f
        drawArc(tegak(50f, 168f, c.a(0.8f), c.a(0.6f), c.a(0f)), 270f, 90f, false,
            Offset(244f - r, 168f - r), Size(r * 2, r * 2), style = Stroke(7.4f))
    }

    for (i in 0 until 40) { // rintik hujan acak di kedua sisi
        val x = (if (i % 2 == 0) 28f else 268f) + acak(i) * 64f
        val y = 56f + (acak(i + 100) * 376f + t * (170f + acak(i + 200) * 150f)) % 376f
        val panjang = 8f + acak(i + 300) * 12f
        val alfa = 0.35f + acak(i + 400) * 0.5f
        drawLine(tegak(y, y + panjang, w(0x00D6EEFF), w(0xFFD6EEFF).a(alfa)),
            Offset(x + panjang * 0.18f, y), Offset(x, y + panjang), 1.4f + acak(i + 500) * 1.4f, StrokeCap.Round)
    }
    for (i in 0 until 8) {
        val x = (if (i % 2 == 0) 34f else 290f) + acak(i + 600) * 38f
        val y = 90f + (acak(i + 700) * 320f + t * (60f + acak(i + 800) * 60f)) % 320f
        tetes(x, y, 0.55f + acak(i + 900) * 0.5f)
    }

    val g = sin(t * 0.9f) * 6f
    awan(62f + g, 64f, 1.2f, w(0xFFF4F8FF), w(0xFF93A6C9))
    awan(122f - g, 46f, 0.8f, w(0xFFDCE6F7), w(0xFF7B8DB4))
    awan(298f - g, 66f, 1.15f, w(0xFFFFFFFF), w(0xFFA2B4D6))
    awan(238f + g, 46f, 0.75f, w(0xFFE4ECFA), w(0xFF8497BD))
    // muka awan
    val ax = 62f + g
    bulat(w(0xFF3C4A6B), ax - 11f, 60f, 2.8f); bulat(w(0xFF3C4A6B), ax + 11f, 60f, 2.8f)
    lengkung(w(0xFF3C4A6B), 2.2f) { moveTo(ax - 6f, 68f); quadraticTo(ax, 74f, ax + 6f, 68f) }
    lonjong(w(0x99FF9AB0), ax - 20f, 68f, 10f, 7f); lonjong(w(0x99FF9AB0), ax + 20f, 68f, 10f, 7f)

    // genangan dan riak
    drawPath(jalur {
        moveTo(18f, 436f); cubicTo(90f, 420f, 140f, 450f, 200f, 444f); cubicTo(270f, 436f, 310f, 424f, 342f, 432f)
        lineTo(342f, 470f); lineTo(18f, 470f); close()
    }, tegak(420f, 470f, w(0xDDBFE6FF), w(0xDD5C93D6), w(0xEE33508F)))
    for ((i, x) in listOf(120f, 196f, 244f, 160f).withIndex()) {
        val p = (t * 0.8f + i * 0.27f) % 1f
        drawOval(Color.White.a(1f - p), Offset(x - 26f * p, 456f - 7f * p - (i % 2) * 8f), Size(52f * p, 14f * p), style = Stroke(2f))
    }
    bebek(60f, 436f + sin(t * 2f) * 2.5f, 1f)
    bebek(302f, 438f + cos(t * 2f) * 2.5f, -1f)
    daun(20f, 420f, -30f, 40f, w(0xFFA8E08A), w(0xFF2F7D55))
    daun(340f, 416f, 212f, 44f, w(0xFFA8E08A), w(0xFF2F7D55))
}

/* ===================== 9. Galaksi ===================== */

private fun DrawScope.planetCincin(x: Float, y: Float, r: Float, terang: Color, dasar: Color, gelap: Color, sudut: Float) =
    putar(sudut, x, y) {
        val cincin = serong(-r * 1.8f, 0f, r * 1.8f, 0f, w(0xFFFFE29A), w(0xFFFF9FCB), w(0xFF9BE7FF))
        val kotak = Size(r * 3.6f, r * 1.1f)
        val awal = Offset(-r * 1.8f, -r * 0.55f)
        drawArc(cincin, 180f, 180f, false, awal, kotak, style = Stroke(r * 0.2f, cap = StrokeCap.Round))
        bola(0f, 0f, r, terang, dasar, gelap)
        lengkung(w(0x55FFFFFF), r * 0.14f) { moveTo(-r * 0.85f, r * 0.3f); quadraticTo(0f, r * 0.75f, r * 0.9f, r * 0.1f) }
        drawArc(cincin, 0f, 180f, false, awal, kotak, style = Stroke(r * 0.2f, cap = StrokeCap.Round))
    }

private fun DrawScope.roket(x: Float, y: Float, sudut: Float, t: Float) = putar(sudut, x, y) {
    val p = 0.8f + 0.2f * sin(t * 18f)
    pendar(w(0xFFFF9A3C), 0f, 36f, 24f, 0.7f)
    drawPath(jalur { moveTo(-9f, 24f); quadraticTo(0f, 24f + 34f * p, 9f, 24f); close() }, tegak(24f, 54f, w(0xFFFFF3A0), w(0xFFFF7A2F), w(0x00FF3D6E)))
    for (s in listOf(-1f, 1f)) drawPath(jalur { moveTo(s * 12f, 4f); quadraticTo(s * 30f, 14f, s * 24f, 32f); lineTo(s * 10f, 22f); close() },
        tegak(4f, 32f, w(0xFFFF7BA5), w(0xFFB0245F)))
    drawPath(jalur { moveTo(0f, -34f); cubicTo(20f, -16f, 16f, 12f, 10f, 26f); lineTo(-10f, 26f); cubicTo(-16f, 12f, -20f, -16f, 0f, -34f); close() },
        serong(-14f, 0f, 14f, 0f, w(0xFFFFFFFF), w(0xFFDDE2FF), w(0xFF9AA3D6)))
    drawPath(jalur { moveTo(0f, -34f); quadraticTo(11f, -24f, 13f, -16f); lineTo(-13f, -16f); quadraticTo(-11f, -24f, 0f, -34f); close() }, w(0xFFE0457E))
    bulat(w(0xFF5A63A8), 0f, -2f, 9f)
    bola(0f, -2f, 6.5f, w(0xFFE0FBFF), w(0xFF5FD0F5), w(0xFF1D6FB8))
}

private fun DrawScope.bingkaiGalaksi(t: Float) {
    tepi(w(0xFF12062E), w(0xFF8A5CF6), w(0xFF22D3EE), w(0xFFF25CC1))
    // nebula
    pendar(w(0xFFE03FD8), 34f, 56f, 130f, 0.62f)
    pendar(w(0xFF27C9F5), 334f, 110f, 110f, 0.5f)
    pendar(w(0xFF6A4BFF), 36f, 410f, 130f, 0.6f)
    pendar(w(0xFFFF6FA8), 330f, 430f, 120f, 0.55f)

    for (i in 0 until 34) {
        val x = if (i % 2 == 0) 26f + (i * 29) % 70 else 264f + (i * 31) % 72
        val y = 30f + (i * 47f) % 424f
        if (i % 4 == 0) kilau(x, y, 4f + i % 3 * 2.5f, if (i % 8 == 0) w(0xFFBDF4FF) else w(0xFFFFF0B8), kelip(t, i))
        else bulat(Color.White.a(kelip(t, i)), x, y, 0.9f + i % 3 * 0.6f)
    }
    // rasi bintang
    val rasi = listOf(96f to 46f, 122f to 34f, 150f to 58f, 190f to 40f, 214f to 56f)
    for (i in 0 until rasi.size - 1) garis(w(0x77CFE3FF), rasi[i].first, rasi[i].second, rasi[i + 1].first, rasi[i + 1].second, 1.3f)
    rasi.forEachIndexed { i, (x, y) -> kilau(x, y, 6f, Color.White, kelip(t, i)) }

    planetCincin(302f, 66f, 25f, w(0xFFFFE0F4), w(0xFFD965D0), w(0xFF5B1F8C), -18f)
    bola(48f, 92f + sin(t) * 4f, 17f, w(0xFFCFFCF4), w(0xFF2EC4D6), w(0xFF14407A))
    bulat(w(0x8857D68D), 43f, 88f + sin(t) * 4f, 6f); bulat(w(0x8857D68D), 55f, 99f + sin(t) * 4f, 4f)

    // permukaan planet di bawah
    pendar(w(0xFFB98CFF), 180f, 462f, 120f, 0.55f)
    drawCircle(tegak(434f, 480f, w(0xFFE7B6FF), w(0xFF8B5CF6), w(0xFF3B1F86), w(0xFF1A0F45)), 330f, Offset(180f, 764f))
    drawCircle(w(0x99E9D5FF), 330f, Offset(180f, 764f), style = Stroke(3f))
    for ((x, y, r) in listOf(Triple(72f, 462f, 13f), Triple(146f, 448f, 8f), Triple(232f, 452f, 11f), Triple(296f, 466f, 9f))) {
        lonjong(w(0x66361A70), x, y, r * 2.4f, r)
        lengkung(w(0x88F3E8FF), 1.6f) { moveTo(x - r, y); quadraticTo(x, y + r * 0.8f, x + r, y) }
    }

    roket(58f + sin(t * 1.2f) * 5f, 388f + sin(t * 2f) * 7f, 28f, t)
    // UFO
    putar(sin(t * 1.7f) * 7f, 308f + sin(t * 0.8f) * 9f, 384f) {
        drawPath(jalur { moveTo(-13f, 8f); lineTo(13f, 8f); lineTo(26f, 56f); lineTo(-26f, 56f); close() }, tegak(8f, 56f, w(0x99C8FFF0), w(0x00C8FFF0)))
        lonjong(pusar(-4f, -12f, 24f, w(0xFFF0FFFF), w(0xFF7FE3F0), w(0xFF3A7BC8)), 0f, -7f, 28f, 26f)
        lonjong(tegak(-6f, 12f, w(0xFFF4F0FF), w(0xFF8C7BD6), w(0xFF4B3A8F)), 0f, 3f, 62f, 18f)
        for (i in -2..2) bulat(if ((t * 4f).toInt() % 2 == (i + 2) % 2) w(0xFFFFE066) else w(0xFFFF7BA5), i * 11f, 4f, 2.8f)
    }
}

/* ===================== Efek yang menempel di wajah =====================
   Digambar pada wajah acuan: pusat x = 180, mata y = 182, hidung (180, 205),
   mulut y = 232, lebar 168. Lalu digeser, diputar, dan diperbesar mengikuti wajah. */

private fun DrawScope.diWajah(efek: Int, muka: Wajah, t: Float, k: Float, lebar: Float, tinggi: Float, gelas: Boolean) {
    // koordinat analisis ke layar (FILL_CENTER), dicerminkan seperti preview kamera depan
    val skala = maxOf(lebar / muka.lebarGambar, tinggi / muka.tinggiGambar)
    val geserX = (muka.lebarGambar * skala - lebar) / 2f
    val geserY = (muka.tinggiGambar * skala - tinggi) / 2f
    val x = (lebar - (muka.hidungX * skala - geserX)) / k + 18f
    val y = (muka.hidungY * skala - geserY) / k + 18f
    val s = muka.lebar * skala / k / 168f

    withTransform({
        translate(x, y)
        rotate(muka.miring, Offset.Zero)
        scale(s, s, Offset.Zero)
        translate(-180f, -205f)
    }) {
        when (efek) {
            0 -> rusa(t)
            1 -> penyelam(t)
            2 -> mahkota(t)
            3 -> kelinci(t)
            4 -> topiTidur(t)
            5 -> barista(t, gelas)
            6 -> pantai(t)
            7 -> bandoHati(t)
            8 -> jasHujan(t)
            9 -> astronot(t)
        }
    }
}

private fun DrawScope.rona(warna: Color, y: Float = 214f) {
    for (x in listOf(141f, 219f)) withTransform({ translate(x, y); scale(1.25f, 0.75f, Offset.Zero) }) {
        pendar(warna, 0f, 0f, 19f, 0.6f)
    }
}

private fun DrawScope.rusa(t: Float) {
    lengkung(w(0xFF6B3F1D), 11f) { moveTo(102f, 136f); quadraticTo(180f, 74f, 258f, 136f) }
    lengkung(w(0xFFB87838), 5f) { moveTo(104f, 133f); quadraticTo(180f, 73f, 256f, 133f) }
    for (sisi in listOf(-1f, 1f)) {
        fun px(v: Float) = 180f + sisi * v
        // tanduk
        val kayu = tegak(20f, 124f, w(0xFFF0C98C), w(0xFFB87838), w(0xFF6B3F1D))
        drawPath(jalur { moveTo(px(50f), 118f); cubicTo(px(74f), 92f, px(108f), 92f, px(104f), 28f) }, kayu, style = Stroke(14f, cap = StrokeCap.Round))
        drawPath(jalur { moveTo(px(88f), 88f); quadraticTo(px(118f), 92f, px(138f), 62f) }, kayu, style = Stroke(11f, cap = StrokeCap.Round))
        drawPath(jalur { moveTo(px(103f), 58f); quadraticTo(px(84f), 52f, px(76f), 30f) }, kayu, style = Stroke(10f, cap = StrokeCap.Round))
        // telinga
        putar(sisi * (58f + sin(t * 2.5f) * 4f), px(78f), 128f) {
            lonjong(tegak(-28f, 24f, w(0xFFC98B52), w(0xFF83511F)), 0f, -4f, 28f, 56f)
            lonjong(tegak(-20f, 18f, w(0xFFFFD6DE), w(0xFFF093A8)), 0f, -3f, 14f, 36f)
        }
    }
    holly(112f, 118f, 0.95f)
    kilau(76f, 34f, 8f, w(0xFFFFF1B8), kelip(t, 0)); kilau(284f, 46f, 7f, w(0xFFFFF1B8), kelip(t, 2))
    rona(w(0xFFFF7F95))
    pendar(w(0xFFFF4D5E), 180f, 205f, 28f, 0.55f + 0.3f * abs(sin(t * 2.4f)))
    bola(180f, 205f, 14f, w(0xFFFF9E94), w(0xFFE5202F), w(0xFF8C0A18))
}

private fun DrawScope.penyelam(t: Float) {
    withTransform({ translate(12f, 0f); scale(0.76f, 0.76f, Offset(303f, 408f)) }) {
        // tabung oksigen di belakang bahu
        drawRoundRect(serong(280f, 0f, 326f, 0f, w(0xFFFFE08A), w(0xFFF59E0B), w(0xFFA75B06)), Offset(280f, 268f), Size(46f, 140f), CornerRadius(22f, 22f))
        garis(w(0x99FFFFFF), 290f, 290f, 290f, 380f, 5f)
        drawRect(tegak(250f, 270f, w(0xFFC7D2E0), w(0xFF55606E)), Offset(292f, 250f), Size(22f, 20f))
        bola(303f, 246f, 9f, w(0xFFFFB0B0), w(0xFFE5384A), w(0xFF8E0E22))
        garis(w(0xFF3A4454), 281f, 320f, 325f, 320f, 9f)
    }
    lengkung(w(0xFF222B3A), 10f) { moveTo(315f, 282f); cubicTo(300f, 232f, 262f, 306f, 196f, 254f) }
    lengkung(w(0x88A9B8CF), 2.5f) { moveTo(314f, 280f); cubicTo(299f, 230f, 261f, 302f, 196f, 251f) }
    // tali dan masker kaca
    garis(w(0xFF1D5F8C), 112f, 180f, 86f, 168f, 10f)
    garis(w(0xFF1D5F8C), 248f, 180f, 274f, 168f, 10f)
    val kaca = serong(112f, 154f, 248f, 218f, w(0x665CF2FF), w(0x118FE3FF), w(0x558A7BFF))
    drawRoundRect(kaca, Offset(112f, 152f), Size(136f, 64f), CornerRadius(28f, 28f))
    drawRoundRect(serong(112f, 152f, 248f, 216f, w(0xFF7CF7E4), w(0xFF1798C9), w(0xFF5B4BD8)),
        Offset(112f, 152f), Size(136f, 64f), CornerRadius(28f, 28f), style = Stroke(10f))
    garis(w(0xBBFFFFFF), 126f, 176f, 146f, 162f, 5f)
    garis(w(0x88FFFFFF), 130f, 190f, 137f, 185f, 4f)
    // corong napas
    lonjong(tegak(235f, 267f, w(0xFF4A5874), w(0xFF151C2B)), 180f, 251f, 48f, 32f)
    bola(180f, 251f, 10f, w(0xFFCFFAFF), w(0xFF35C2DA), w(0xFF0E6B8C))
    bintangLaut(246f, 130f, 20f, 14f)
    for (i in 0 until 7) {
        val p = (t * 0.55f + i / 7f) % 1f
        gelembung(112f - 44f * p + sin(t * 3f + i) * 8f, 230f - 184f * p, 4f + 11f * p)
    }
}

private fun DrawScope.mahkota(t: Float) {
    lengkung(w(0xFF6F9C58), 7f) { moveTo(96f, 132f); quadraticTo(180f, 64f, 264f, 132f) }
    fun titik(p: Float) = Offset(96f + 168f * p, 132f - 136f * p * (1f - p))
    for (i in 0..10) {
        val pt = titik(i / 10f)
        daun(pt.x, pt.y, -160f + i * 34f, 26f, w(0xFFC2E3A0), w(0xFF4C7A45))
    }
    for (i in listOf(1, 3, 7, 9)) {
        val pt = titik(i / 10f)
        garis(w(0xFF6F9C58), pt.x, pt.y, pt.x, pt.y - 34f, 2.5f)
        for (j in 0 until 5) for (sisi in listOf(-1f, 1f))
            putar(sisi * 32f, pt.x + sisi * (4.5f - j * 0.6f), pt.y - 6f - j * 7f) {
                lonjong(tegak(-7f, 7f, w(0xFFEBD6FF), w(0xFF8258C4)), 0f, 0f, 8f - j * 0.8f, 12f - j)
            }
        lonjong(w(0xFFD3AEF5), pt.x, pt.y - 41f, 4f, 9f)
    }
    for ((p, r, warna) in listOf(Triple(0.5f, 22f, w(0xFFFFC4E1)), Triple(0.22f, 16f, w(0xFFE9C6FF)), Triple(0.78f, 16f, w(0xFFC8D4FF)))) {
        val pt = titik(p)
        aster(pt.x, pt.y - 4f, r, warna)
    }
    rona(w(0xFFD98BE0))
    kupu(180f, 204f, 0.62f, 0.4f + 0.6f * abs(sin(t * 3f)), w(0xFFFFA6D5), w(0xFF9B3FB5))
    for (i in 0 until 5) kilau(100f + i * 40f, 62f + (i % 2) * 18f, 6f, w(0xFFFFF4FF), kelip(t, i))
}

private fun DrawScope.kelinci(t: Float) {
    for (sisi in listOf(-1f, 1f)) putar(sisi * (13f + sin(t * 2.2f + sisi) * 4f), 180f + sisi * 42f, 116f) {
        lonjong(tegak(-126f, 6f, w(0xFFFFFFFF), w(0xFFFFEFF5), w(0xFFF3CBDC)), 0f, -62f, 46f, 132f)
        lonjong(tegak(-108f, -12f, w(0xFFFFD1E0), w(0xFFFF8FB5), w(0xFFE9689A)), 0f, -60f, 22f, 96f)
    }
    lengkung(w(0xFFFF8FB5), 8f) { moveTo(104f, 140f); quadraticTo(180f, 78f, 256f, 140f) }
    bunga(232f, 112f, 20f, w(0xFFFFD3E3), w(0xFFFF6F9F), 15f)
    bunga(254f, 134f, 12f, w(0xFFFFEEF5), w(0xFFFF9DBE), -10f)
    daun(212f, 112f, 190f, 22f, w(0xFFC2E3A0), w(0xFF4C7A45))
    rona(w(0xFFFF7FA5))
    for (x in listOf(133f, 215f)) for (j in 0 until 3) garis(w(0xAAFFFFFF), x + j * 7f, 210f, x + j * 7f - 4f, 219f, 2f)
    hatiBentuk(180f, 204f, 9f, w(0xFFFFB3C8), w(0xFFE8457A))
    for (s in listOf(-1f, 1f)) for (j in -1..1)
        garis(w(0xCCFFFFFF), 180f + s * 20f, 212f + j * 6f, 180f + s * 54f, 208f + j * 12f, 1.8f)
}

private fun DrawScope.topiTidur(t: Float) {
    val goyang = sin(t * 2f) * 6f
    drawPath(jalur {
        moveTo(104f, 126f); cubicTo(116f, 22f, 244f, 12f, 300f + goyang, 134f)
        quadraticTo(264f, 90f, 256f, 126f); close()
    }, serong(110f, 40f, 290f, 130f, w(0xFF8C9BFF), w(0xFF4C46C2), w(0xFF2A1F75)))
    for ((x, y, r) in listOf(Triple(146f, 84f, 8f), Triple(190f, 58f, 11f), Triple(232f, 86f, 7f), Triple(174f, 104f, 6f)))
        bintang(x, y, r, w(0xFFFFF8CE), w(0xFFF0B03A))
    lengkung(w(0x30000000), 22f) { moveTo(112f, 142f); quadraticTo(180f, 120f, 248f, 142f) }
    lengkung(w(0xFFC9CEF5), 30f) { moveTo(110f, 133f); quadraticTo(180f, 106f, 250f, 133f) }
    lengkung(w(0xFFFFFFFF), 23f) { moveTo(110f, 130f); quadraticTo(180f, 103f, 250f, 130f) }
    pendar(w(0xFFFFE08A), 300f + goyang, 146f, 34f, 0.6f)
    bintang(300f + goyang, 146f, 23f, w(0xFFFFF8CE), w(0xFFEFA92E))
    rona(w(0xFFFF9AB8))
    bintang(139f, 214f, 9f, w(0xFFFFF8CE), w(0xFFEFA92E))
    bintang(221f, 214f, 9f, w(0xFFFFF8CE), w(0xFFEFA92E))
    kilau(250f, 194f, 7f, w(0xFFFFF4BF), kelip(t, 1)); kilau(110f, 196f, 6f, w(0xFFFFF4BF), kelip(t, 3))
}

private fun DrawScope.barista(t: Float, gelas: Boolean) {
    val atas = w(0xFFCFE3A4)
    val dasar = w(0xFF8FAE5C)
    val bawah = w(0xFF52703A)
    // baret matcha agak miring
    lengkung(w(0x30000000), 14f) { moveTo(116f, 143f); quadraticTo(180f, 124f, 246f, 141f) }
    drawPath(jalur {
        moveTo(112f, 132f); cubicTo(68f, 104f, 112f, 62f, 176f, 68f)
        cubicTo(250f, 62f, 292f, 108f, 250f, 130f); quadraticTo(180f, 114f, 112f, 132f); close()
    }, pusar(146f, 84f, 120f, atas, dasar, bawah))
    lengkung(bawah, 13f) { moveTo(114f, 133f); quadraticTo(180f, 114f, 248f, 131f) }
    lengkung(bawah, 8f) { moveTo(166f, 78f); quadraticTo(168f, 66f, 178f, 63f) }
    // pin katak kecil di baret
    bola(222f, 96f, 13f, w(0xFFE4F7B8), w(0xFF83B94F), w(0xFF4C7F31))
    for (sisi in listOf(-1f, 1f)) {
        bulat(Color.White, 222f + sisi * 7f, 86f, 5f)
        bulat(w(0xFF17230F), 222f + sisi * 7f, 86f, 2.5f)
    }
    lengkung(w(0xFF1D2A14), 1.5f) { moveTo(217f, 98f); quadraticTo(222f, 103f, 227f, 98f) }
    rona(w(0xFFFF8FA8))
    // sisa busa matcha latte: satu lapisan tipis, tepinya tidak rata
    drawPath(jalur {
        moveTo(160f, 244f)
        cubicTo(163f, 238f, 170f, 236f, 175f, 238f)
        quadraticTo(180f, 241f, 185f, 238f)
        cubicTo(191f, 236f, 198f, 239f, 201f, 244f)
        quadraticTo(196f, 246f, 192f, 243f)
        quadraticTo(187f, 246f, 180f, 244f)
        quadraticTo(174f, 247f, 169f, 243f)
        quadraticTo(165f, 246f, 160f, 244f)
        close()
    }, w(0xB8EEF6D8))
    if (gelas) {
        // gelas matcha latte dengan latte art hati
        val x = 296f
        val y = 306f
        lengkung(w(0xFFF4F1E4), 9f) { moveTo(x + 30f, y + 8f); cubicTo(x + 56f, y + 8f, x + 52f, y + 42f, x + 24f, y + 40f) }
        drawPath(jalur {
            moveTo(x - 34f, y); lineTo(x + 34f, y)
            cubicTo(x + 32f, y + 64f, x - 32f, y + 64f, x - 34f, y)
            close()
        }, w(0xFFF8F6EC))
        lonjong(w(0xFFF8F6EC), x, y, 68f, 22f)
        lonjong(dasar, x, y, 58f, 16f)
        drawPath(jalur {
            moveTo(x, y + 6f)
            cubicTo(x - 20f, y - 3f, x - 7f, y - 9f, x, y - 2f)
            cubicTo(x + 7f, y - 9f, x + 20f, y - 3f, x, y + 6f)
            close()
        }, w(0xFFF4F8E2))
        // uap bergoyang
        for (i in -1..1) {
            val u = sin(t * 2f + i) * 5f
            lengkung(w(0x99FFFFFF), 3f) {
                moveTo(x + i * 16f, y - 16f)
                cubicTo(x + i * 16f + u, y - 30f, x + i * 16f - u, y - 40f, x + i * 16f + u, y - 54f)
            }
        }
    }
    // daun teh melayang
    daun(70f, 140f + sin(t * 1.6f) * 8f, 30f, 34f, atas, bawah)
    daun(300f, 168f + sin(t * 1.9f) * 8f, 150f, 30f, atas, bawah)
}

private fun DrawScope.pantai(t: Float) {
    // topi jerami
    lonjong(pusar(150f, 98f, 150f, w(0xFFFFEDB8), w(0xFFE9C272), w(0xFFB98733)), 180f, 116f, 248f, 46f)
    drawPath(jalur { moveTo(116f, 112f); cubicTo(116f, 30f, 244f, 30f, 244f, 112f); close() },
        serong(130f, 40f, 236f, 112f, w(0xFFFFF0C2), w(0xFFEDC97A), w(0xFFC49240)))
    for (i in 0 until 3) lengkung(w(0x55A0702A), 1.5f) { moveTo(150f - i * 9f, 66f + i * 9f); quadraticTo(180f, 58f + i * 9f, 210f + i * 9f, 66f + i * 9f) }
    drawRect(serong(118f, 0f, 242f, 0f, w(0xFFFF7A45), w(0xFFE8457A), w(0xFF8E3BC0)), Offset(118f, 92f), Size(124f, 17f))
    bunga(232f, 100f, 21f, w(0xFFFF9A6B), w(0xFFD62F5C), t * 6f)
    daun(214f, 102f, 195f, 26f, w(0xFFA8D878), w(0xFF2F6B45))
    // kacamata bening bergradasi, mata tetap kelihatan
    val lensa = tegak(162f, 206f, w(0x99B5449A), w(0x66FF7A45), w(0x22FFE29A))
    val bingkaiKaca = serong(120f, 160f, 240f, 204f, w(0xFFFF9A45), w(0xFFC4337A), w(0xFF4A1C7A))
    for (kiri in listOf(118f, 190f)) {
        drawRoundRect(lensa, Offset(kiri, 162f), Size(52f, 42f), CornerRadius(20f, 20f))
        drawRoundRect(bingkaiKaca, Offset(kiri, 162f), Size(52f, 42f), CornerRadius(20f, 20f), style = Stroke(6f))
        garis(w(0xAAFFFFFF), kiri + 10f, 176f, kiri + 18f, 169f, 3.5f)
    }
    lengkung(w(0xFFC4337A), 5f) { moveTo(170f, 176f); quadraticTo(180f, 167f, 190f, 176f) }
    garis(w(0xFFFF9A45), 118f, 174f, 96f, 167f, 5f)
    garis(w(0xFF4A1C7A), 242f, 174f, 264f, 167f, 5f)
    rona(w(0xFFFF8A65), 220f)
    kilau(98f, 108f, 9f, w(0xFFFFF4BF), kelip(t, 0)); kilau(268f, 134f, 7f, w(0xFFFFF4BF), kelip(t, 2))
}

private fun DrawScope.bandoHati(t: Float) {
    lengkung(w(0xFF8E1B4A), 10f) { moveTo(98f, 144f); quadraticTo(180f, 60f, 262f, 144f) }
    lengkung(w(0xFFFF7BA5), 3.5f) { moveTo(102f, 138f); quadraticTo(180f, 60f, 258f, 138f) }
    for (sisi in listOf(-1f, 1f)) {
        val ayun = sin(t * 5f + sisi) * 9f
        val ux = 180f + sisi * 56f + ayun
        val uy = 42f + abs(ayun) * 0.5f
        lengkung(w(0xFFE4E4F0), 4f) { moveTo(180f + sisi * 40f, 106f); quadraticTo(180f + sisi * 66f, 80f, ux, uy + 16f) }
        pendar(w(0xFFFF6F9F), ux, uy, 42f, 0.55f)
        hatiBentuk(ux, uy, 24f, w(0xFFFFB3C8), w(0xFFD1155C))
        hatiBentuk(180f + sisi * 40f, 215f, 9f, w(0xFFFFC2D6), w(0xFFFF5C8A))
    }
    rona(w(0xFFFF7FA5), 218f)
    for (i in 0 until 6) {
        val p = (t * 0.4f + i / 6f) % 1f
        val x = if (i % 2 == 0) 96f else 266f
        hatiBentuk(x + sin(t * 2f + i) * 10f, 210f - p * 140f, 4f + 6f * (1f - p), w(0xFFFFE3EC), w(0xFFFF6F9F), false)
    }
}

private fun DrawScope.jasHujan(t: Float) {
    withTransform({
        translate(0f, -28f)
        scale(0.87f, 0.9f, Offset(180f, 213f))
    }) { // tudung dinaikkan dan dikecilkan
        // tudung jas hujan bentuk katak kuning
        drawPath(jalur {
            moveTo(62f, 296f); cubicTo(30f, 30f, 330f, 30f, 298f, 296f)
            quadraticTo(280f, 320f, 266f, 292f); cubicTo(292f, 74f, 68f, 74f, 94f, 292f); quadraticTo(80f, 320f, 62f, 296f); close()
        }, serong(70f, 70f, 290f, 290f, w(0xFFFFF29A), w(0xFFFFC928), w(0xFFE08F00)))
        lengkung(w(0xFFFFF6C4), 4f) { moveTo(95f, 286f); cubicTo(70f, 78f, 290f, 78f, 265f, 286f) }
        for (sisi in listOf(-1f, 1f)) {
            bola(180f + sisi * 52f, 92f, 27f, w(0xFFFFF29A), w(0xFFFFC928), w(0xFFD98600))
            bulat(Color.White, 180f + sisi * 52f, 90f, 16f)
            bola(180f + sisi * 52f, 91f, 9f, w(0xFF5A5A66), w(0xFF1D1D24), w(0xFF0A0A0E))
        }
        bulat(w(0xFFD98600), 170f, 108f, 2.6f); bulat(w(0xFFD98600), 190f, 108f, 2.6f)
        // tali tudung
        for (sisi in listOf(-1f, 1f)) {
            val ux = 180f + sisi * 70f + sin(t * 2f + sisi) * 5f
            lengkung(w(0xFFE8457A), 3f) { moveTo(180f + sisi * 84f, 286f); quadraticTo(180f + sisi * 66f, 310f, ux, 334f) }
            bola(ux, 338f, 8f, w(0xFFFFC2D6), w(0xFFFF5C8A), w(0xFFB01E5A))
        }
        for (i in 0 until 6) {
            val p = (t * 0.45f + i * 0.17f) % 1f
            val x = if (i % 2 == 0) 72f + i else 288f - i
            tetes(x, 150f + 130f * p, 0.7f)
        }
    }
    rona(w(0xFFFF8FA8))
}

private fun DrawScope.astronot(t: Float) {
    // kaca helm
    drawCircle(pusar(180f, 188f, 136f, w(0x008FD0FF), w(0x008FD0FF), w(0x118A7BFF), w(0x665CE0FF)), 136f, Offset(180f, 188f))
    drawCircle(serong(70f, 80f, 290f, 300f, w(0xFFFFFFFF), w(0xFFC9D2F0), w(0xFF8B93C4)), 136f, Offset(180f, 188f), style = Stroke(14f))
    drawCircle(w(0x995CE0FF), 127f, Offset(180f, 188f), style = Stroke(2.5f))
    drawArc(w(0xCCFFFFFF), 195f, 55f, false, Offset(62f, 70f), Size(236f, 236f), style = Stroke(9f, cap = StrokeCap.Round))
    drawArc(w(0x88FF9FE0), 20f, 40f, false, Offset(62f, 70f), Size(236f, 236f), style = Stroke(6f, cap = StrokeCap.Round))
    // leher baju
    lengkung(w(0xFF9AA3CE), 36f) { moveTo(96f, 300f); quadraticTo(180f, 346f, 264f, 300f) }
    lengkung(w(0xFFF4F6FF), 26f) { moveTo(96f, 297f); quadraticTo(180f, 343f, 264f, 297f) }
    bola(150f, 316f, 7f, w(0xFFFFB0B0), w(0xFFFF4D6D), w(0xFF9B0E35))
    bola(180f, 320f, 7f, w(0xFFFFF3A6), w(0xFFFFC933), w(0xFFB97A00))
    bola(210f, 316f, 7f, w(0xFFC8FFF0), w(0xFF2ED6B0), w(0xFF0B7C66))
    for (sisi in listOf(-1f, 1f)) drawRoundRect(tegak(166f, 214f, w(0xFFF4F6FF), w(0xFF8B93C4)),
        Offset(180f + sisi * 138f - 11f, 164f), Size(22f, 52f), CornerRadius(11f, 11f))
    // antena planet
    val ayun = sin(t * 3f) * 7f
    garis(w(0xFFE6E9F5), 242f, 82f, 272f + ayun, 40f, 5f)
    pendar(w(0xFFE879F9), 272f + ayun, 40f, 34f, 0.6f)
    bola(272f + ayun, 40f, 13f, w(0xFFFFE0F4), w(0xFFD965D0), w(0xFF5B1F8C))
    bintang(141f, 215f, 9f, w(0xFFFFF8CE), w(0xFFEFA92E))
    bintang(219f, 215f, 9f, w(0xFFFFF8CE), w(0xFFEFA92E))
    rona(w(0xFFB57BFF), 218f)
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
//oke