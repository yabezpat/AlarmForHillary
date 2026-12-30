package com.example.alarmforhillary

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/* ===================== Misi ketik: kucing dan warna huruf ===================== */

/** Huruf kecil, tanpa tanda baca, spasi tidak dobel. */
fun rapikan(s: String) = s.lowercase()
    .filter { it.isLetterOrDigit() || it == ' ' }
    .replace(Regex(" +"), " ")
    .trimStart()

/** Berapa huruf yang sudah benar di tempatnya. */
fun hurufBenar(kalimat: String, ketik: String): Int {
    val asli = rapikan(kalimat)
    val k = rapikan(ketik)
    return asli.indices.count { it < k.length && k[it] == asli[it] }
}

/** Tiap huruf dinilai sendiri: hijau benar, merah salah, abu-abu belum diketik. */
fun warnaKetikan(kalimat: String, ketik: String): AnnotatedString = buildAnnotatedString {
    val k = rapikan(ketik)
    var j = 0 // posisi di kalimat yang sudah dirapikan
    var gaya = SpanStyle(color = Color.Gray)
    for (c in kalimat) {
        if (c.isLetterOrDigit() || c == ' ') {
            val hurufAsli = c.lowercaseChar()
            gaya = when {
                j >= k.length -> SpanStyle(color = Color.Gray)
                k[j] == hurufAsli -> SpanStyle(color = Color(0xFF2E9E5B))
                else -> SpanStyle(color = Color(0xFFE5484D), background = Color(0x33E5484D))
            }
            j++
        }
        withStyle(gaya) { append(c) } // tanda baca ikut warna huruf sebelumnya
    }
}

/** Kucing berjalan di garis progres. Saat selesai, ada serpihan kecil sesuai tema di sekitarnya. */
@Composable
fun KucingJalan(progres: Float, selesai: Boolean) {
    val p by animateFloatAsState(progres, tween(250), label = "kucing")
    val pecah = remember { Animatable(0f) }
    LaunchedEffect(selesai) { if (selesai) pecah.animateTo(1f, tween(1300)) }
    Canvas(Modifier.fillMaxWidth().aspectRatio(300f / 130f)) {
        gambarKucingJalan(p, pecah.value, temaAktif)
    }
}

/* Digambar pada bidang 300 x 130. */
private fun DrawScope.gambarKucingJalan(p: Float, pecah: Float, tema: Int) {
    val k = size.width / 300f
    withTransform({ scale(k, k, Offset.Zero) }) {
        val x = 30f + 240f * p
        garisTebal(Color(0x33888888), 30f, 108f, 270f, 108f, 10f)
        if (p > 0.01f) garisTebal(Color(0xFFE8457A), 30f, 108f, x, 108f, 10f)
        kucingKecil(x, 86f, if (pecah == 0f) sin(p * 90f) * 3f else 0f)
        if (pecah > 0f && pecah < 1f) for (i in 0 until 16) {
            val sudut = i * 0.3927f + (i % 3) * 0.2f
            val jauh = 16f + (20f + i % 4 * 9f) * pecah
            serpihan(tema, i, x + cos(sudut) * jauh, 78f + sin(sudut) * jauh * 0.85f + 14f * pecah * pecah, 1f - pecah)
        }
    }
}

private fun DrawScope.garisTebal(warna: Color, x1: Float, y1: Float, x2: Float, y2: Float, tebal: Float) =
    drawLine(warna, Offset(x1, y1), Offset(x2, y2), tebal, StrokeCap.Round)

private fun DrawScope.titik(warna: Color, x: Float, y: Float, r: Float) = drawCircle(warna, r, Offset(x, y))

private fun DrawScope.kucingKecil(x: Float, y: Float, lompat: Float) = withTransform({ translate(x, y - kotlin.math.abs(lompat)) }) {
    val oren = Color(0xFFF2A65A)
    val tua = Color(0xFFE08F3F)
    val gelap = Color(0xFF3A2418)
    drawPath(Path().apply { moveTo(-16f, 4f); cubicTo(-34f, 2f, -32f, -14f, -26f, -20f) }, oren,
        style = Stroke(6f, cap = StrokeCap.Round))
    drawOval(oren, Offset(-20f, -6f), Size(38f, 22f))
    garisTebal(tua, -9f + lompat, 13f, -9f + lompat, 19f, 6f)
    garisTebal(tua, 9f - lompat, 13f, 9f - lompat, 19f, 6f)
    for (sisi in listOf(-1f, 1f)) drawPath(Path().apply {
        moveTo(12f + sisi * 14f, -13f); lineTo(12f + sisi * 13f, -34f); lineTo(12f + sisi * 2f, -25f); close()
    }, oren)
    titik(oren, 12f, -13f, 15f)
    titik(gelap, 7f, -15f, 2.3f); titik(gelap, 18f, -15f, 2.3f)
    titik(Color(0xFFE5737F), 12.5f, -9f, 2.2f)
    for (sisi in listOf(-1f, 1f)) {
        garisTebal(gelap, 12f + sisi * 7f, -8f, 12f + sisi * 19f, -10f, 0.8f)
        garisTebal(gelap, 12f + sisi * 7f, -6f, 12f + sisi * 19f, -4f, 0.8f)
    }
}

/** Satu serpihan kecil. Bentuknya mengikuti tema. */
private fun DrawScope.serpihan(tema: Int, i: Int, x: Float, y: Float, sisa: Float) {
    val a = (sisa * 2f).coerceIn(0f, 1f)
    fun warna(hex: Long) = Color(hex).copy(alpha = a)
    withTransform({
        translate(x, y)
        rotate(i * 37f + sisa * 120f, Offset.Zero)
    }) {
        when (tema) {
            0 -> for (j in 0 until 3) withTransform({ rotate(j * 60f, Offset.Zero) }) { // salju
                garisTebal(warna(0xFF7FB6E8), -5f, 0f, 5f, 0f, 1.6f)
            }
            1 -> drawCircle(warna(0xFF4FA3E3), 3f + i % 3, Offset.Zero, style = Stroke(1.5f)) // gelembung
            2 -> { // kupu-kupu
                drawOval(warna(0xFFB28DF5), Offset(-7f, -5f), Size(7f, 9f))
                drawOval(warna(0xFFD17BC0), Offset(0f, -5f), Size(7f, 9f))
                garisTebal(warna(0xFF4A2F55), 0f, -5f, 0f, 5f, 1.5f)
            }
            3 -> drawOval(warna(if (i % 2 == 0) 0xFFFF8DB5 else 0xFFFFC2D6), Offset(-3f, -5f), Size(6f, 10f)) // kelopak
            4 -> drawPath(Path().apply { // bintang
                moveTo(0f, -7f); lineTo(2f, -2f); lineTo(7f, 0f); lineTo(2f, 2f)
                lineTo(0f, 7f); lineTo(-2f, 2f); lineTo(-7f, 0f); lineTo(-2f, -2f); close()
            }, warna(0xFFF5B82E))
            5 -> drawPath(Path().apply { // daun
                moveTo(-7f, 0f); quadraticTo(0f, -7f, 7f, 0f); quadraticTo(0f, 7f, -7f, 0f); close()
            }, warna(if (i % 2 == 0) 0xFF7BA845 else 0xFFB5DA80))
            6 -> { // butiran cahaya
                titik(warna(0xFFFFB347).copy(alpha = a * 0.35f), 0f, 0f, 7f)
                titik(warna(0xFFFF8A45), 0f, 0f, 3f)
            }
            7 -> drawPath(Path().apply { // hati
                moveTo(0f, 6f); cubicTo(-11f, -1f, -6f, -9f, 0f, -3f); cubicTo(6f, -9f, 11f, -1f, 0f, 6f); close()
            }, warna(if (i % 2 == 0) 0xFFFF5C8A else 0xFFFF9BB5))
            8 -> drawPath(Path().apply { // tetesan warna pelangi
                moveTo(0f, -7f); cubicTo(7f, 1f, 4f, 5f, 0f, 5f); cubicTo(-4f, 5f, -7f, 1f, 0f, -7f); close()
            }, warna(listOf(0xFF7CC8FF, 0xFFFF7B8A, 0xFFFFD23F, 0xFF8EE6A0)[i % 4]))
            else -> { // bintang jatuh
                garisTebal(warna(0xFF8A5CF6).copy(alpha = a * 0.5f), -11f, 0f, 0f, 0f, 2f)
                titik(warna(0xFFF5C542), 0f, 0f, 3f)
            }
        }
    }
}

/* ===================== Misi terakhir: amplop ===================== */

// Pantun di amplop, dipilih acak tiap alarm
val KALIMAT_MANIS: List<String>
    get() {
        val pagi = (AlarmState.aktif?.hour ?: java.time.LocalTime.now().hour) in 4..10
        return listOfNotNull(
            if (pagi) "Buah nangka, buah duku,\nSelamat pagi, sayangku. (maap alay)" else null,
            if (pagi) "Ikan lele makan roti,\nJangan lupa sarapan pagi.." else null,
            "Beli tahu di pinggir kali,\nBangun dulu, jangan tidur lagi.",
            "Dinosaurus main layangan,\nJauh begini, tetap kepikiran. (maap alay)",
            "Nasi goreng pakai sosis,\nBaru bangun aja udah manis.",
            "Alien mendarat cari martabak,\nKamu melek, dunia langsung semarak.",
            "Peta dilipat jadi perahu,\nSejauh apa pun, hatiku ke kamu. (maap alay)",
            "Gula aren masuk ke kopi,\nKalah manis sama kamu, nih."
        )
    }

/** Amplop bersegel. Saat [buka], segel pecah dan kertas kecil keluar. */
@Composable
fun Amplop(buka: Boolean, kalimat: String) {
    val p by animateFloatAsState(if (buka) 1f else 0f, tween(1400), label = "amplop")
    val naik = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
    Box(Modifier.size(240.dp, 260.dp)) {
        Canvas(Modifier.fillMaxSize()) { amplopBelakang(p) }
        if (naik > 0f) Column(
            Modifier.offset(x = 24.dp, y = (108 - 100 * naik).dp).size(192.dp, 140.dp)
                .background(Color(0xFFFFFDF6), RoundedCornerShape(8.dp)).padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("NAIZ COCOKS", color = Color(0xFF2E9E5B), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            Text(kalimat, color = Color(0xFF3A2418), fontSize = 13.sp, lineHeight = 17.sp, textAlign = TextAlign.Center, maxLines = 5)
            Text("- Yabes", color = Color(0xFFC2185B), fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Canvas(Modifier.fillMaxSize()) { amplopDepan(p) }
    }
}

/* Amplop digambar pada bidang 240 x 260, badan amplop dari y = 100 sampai 250. */
private fun DrawScope.amplopBelakang(p: Float) {
    val k = size.width / 240f
    withTransform({ scale(k, k, Offset.Zero) }) {
        drawRect(Color(0xFFD9A477), Offset(10f, 100f), Size(220f, 150f))
        val ujung = puncakTutup(p)
        if (ujung < 100f) tutup(ujung)
    }
}

private fun puncakTutup(p: Float) = 180f - 155f * (p / 0.5f).coerceIn(0f, 1f)

private fun DrawScope.tutup(ujung: Float) {
    val bentuk = Path().apply { moveTo(10f, 100f); lineTo(120f, ujung); lineTo(230f, 100f); close() }
    drawPath(bentuk, Color(0xFFE9B68C))
    drawPath(bentuk, Color(0xFFC98B52), style = Stroke(2f))
}

private fun DrawScope.amplopDepan(p: Float) {
    val k = size.width / 240f
    withTransform({ scale(k, k, Offset.Zero) }) {
        val saku = Path().apply {
            moveTo(10f, 100f); lineTo(120f, 182f); lineTo(230f, 100f); lineTo(230f, 250f); lineTo(10f, 250f); close()
        }
        drawPath(saku, Color(0xFFF3C9A2))
        drawPath(saku, Color(0xFFC98B52), style = Stroke(2f))
        val ujung = puncakTutup(p)
        if (ujung >= 100f) tutup(ujung)

        // segel lilin terbelah dua lalu jatuh
        val pecah = (p / 0.45f).coerceIn(0f, 1f)
        val alfa = 1f - ((p - 0.45f) / 0.35f).coerceIn(0f, 1f)
        if (alfa > 0f) for (sisi in listOf(-1f, 1f)) withTransform({
            translate(120f + sisi * 30f * pecah, 180f + 45f * pecah * pecah)
            rotate(sisi * 35f * pecah, Offset.Zero)
        }) {
            drawArc(Color(0xFFB3202F).copy(alpha = alfa), if (sisi < 0) 90f else 270f, 180f, true,
                Offset(-24f, -24f), Size(48f, 48f))
            drawPath(Path().apply {
                moveTo(0f, 11f); cubicTo(sisi * 17f, 0f, sisi * 9f, -13f, 0f, -4f); close()
            }, Color(0xFFFFD9DF).copy(alpha = alfa))
        }
    }
}