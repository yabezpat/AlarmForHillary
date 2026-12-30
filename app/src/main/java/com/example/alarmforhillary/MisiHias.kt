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

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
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
import androidx.compose.ui.text.style.TextOverflow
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
/** Amplop bersegel sesuai tema aktif. Saat [buka], segel pecah dan kertas kecil keluar. */
@Composable
fun Amplop(buka: Boolean, kalimat: String, tema: Int = temaAktif) {
    val n = tema.coerceIn(0, PALET_AMPLOP.lastIndex)
    val palet = PALET_AMPLOP[n]
    val p by animateFloatAsState(if (buka) 1f else 0f, tween(1400), label = "amplop")
    val naik = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
    var ukuranKalimat by remember(kalimat) { mutableStateOf(11.5f) }

    Box(Modifier.size(240.dp, 260.dp)) {
        Canvas(Modifier.fillMaxSize()) { amplopBelakang(p, n, palet) }
        if (naik > 0f) Column(
            Modifier
                .offset(x = 20.dp, y = (108 - 104 * naik).dp)
                .size(200.dp, 140.dp)
                .background(Color(0xFFFFFDF6), RoundedCornerShape(8.dp))
                .padding(start = 7.dp, end = 7.dp, top = 6.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            Text(
                "NAIZ COCOKS",
                color = Color(0xFF2E9E5B),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                maxLines = 1
            )
            Text(
                kalimat,
                modifier = Modifier.weight(1f, fill = false),
                color = Color(0xFF3A2418),
                fontSize = ukuranKalimat.sp,
                lineHeight = (ukuranKalimat * 1.25f).sp,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { hasil ->
                    if (hasil.didOverflowHeight && ukuranKalimat > 8f) {
                        ukuranKalimat -= 0.5f
                    }
                }
            )
            Text(
                "- Yabes",
                color = palet.segel,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                maxLines = 1
            )
        }
        Canvas(Modifier.fillMaxSize()) { amplopDepan(p, n, palet) }
    }
}

private data class TemaAmplop(
    val belakang: Color,
    val tutup: Color,
    val samping: Color,
    val bawah: Color,
    val garis: Color,
    val segel: Color,
    val cincin: Color,
    val motif: Color,
    val kilau: Color,
    val ikonSegel: Color = Color.White
)

// Urutan persis sama dengan DAFTAR_TEMA di Menu_3.kt:
// 0 Natal, 1 Biru, 2 Lavender, 3 Sakura, 4 Malam, 5 Matcha, 6 Senja, 7 Pink, 8 Hujan, 9 Galaksi
private val PALET_AMPLOP = listOf(
    TemaAmplop( // 0 Natal
        belakang = Color(0xFFCE9A98), tutup = Color(0xFFDDB1AE),
        samping = Color(0xFFF6E3DA), bawah = Color(0xFFECD1C8),
        garis = Color(0xFF8E1B2C), segel = Color(0xFF8E1B2C),
        cincin = Color(0xFFB87076), motif = Color(0xFF2E7D4F), kilau = Color(0xFF9AC9A8)
    ),
    TemaAmplop( // 1 Biru
        belakang = Color(0xFF9EB9D9), tutup = Color(0xFFB2CCE8),
        samping = Color(0xFFDAE7F5), bawah = Color(0xFFC8DAEE),
        garis = Color(0xFF1D4E89), segel = Color(0xFF1D4E89),
        cincin = Color(0xFF6C91BB), motif = Color(0xFF4FA3E3), kilau = Color(0xFF9CD4F7)
    ),
    TemaAmplop( // 2 Lavender
        belakang = Color(0xFFB4A3D4), tutup = Color(0xFFC5B4E3),
        samping = Color(0xFFE4DCF5), bawah = Color(0xFFD5C8EB),
        garis = Color(0xFF5B3A8C), segel = Color(0xFF5B3A8C),
        cincin = Color(0xFF9580BA), motif = Color(0xFF8E67C8), kilau = Color(0xFFD1C0F0)
    ),
    TemaAmplop( // 3 Sakura
        belakang = Color(0xFFE0A4B8), tutup = Color(0xFFECB8C9),
        samping = Color(0xFFFCE3EB), bawah = Color(0xFFF5CCD9),
        garis = Color(0xFFC2547A), segel = Color(0xFFC2547A),
        cincin = Color(0xFFD98FA8), motif = Color(0xFFF595B5), kilau = Color(0xFFFAC7D7)
    ),
    TemaAmplop( // 4 Malam
        belakang = Color(0xFF524D47), tutup = Color(0xFF69635B),
        samping = Color(0xFF34436D), bawah = Color(0xFF424A61),
        garis = Color(0xFFF5C542), segel = Color(0xFFF5C542),
        cincin = Color(0xFFD3B45A), motif = Color(0xFFF5C542), kilau = Color(0xFFFFE184),
        ikonSegel = Color(0xFF101C3D)
    ),
    TemaAmplop( // 5 Matcha
        belakang = Color(0xFFB8C0AA), tutup = Color(0xFFC5CCB6),
        samping = Color(0xFFE8E7DA), bawah = Color(0xFFD9DBCA),
        garis = Color(0xFF5F7A52), segel = Color(0xFF5F7A52),
        cincin = Color(0xFF93A688), motif = Color(0xFF83A55C), kilau = Color(0xFFBBD19B)
    ),
    TemaAmplop( // 6 Senja
        belakang = Color(0xFFE0B496), tutup = Color(0xFFEBC3A8),
        samping = Color(0xFFFAE4D1), bawah = Color(0xFFF5D4B8),
        garis = Color(0xFFC4562F), segel = Color(0xFFC4562F),
        cincin = Color(0xFFD99076), motif = Color(0xFFF29C38), kilau = Color(0xFFFBC887)
    ),
    TemaAmplop( // 7 Pink
        belakang = Color(0xFFDF9EB5), tutup = Color(0xFFECACC3),
        samping = Color(0xFFFCE0EB), bawah = Color(0xFFF4C5D6),
        garis = Color(0xFFC2185B), segel = Color(0xFFC2185B),
        cincin = Color(0xFFD96E97), motif = Color(0xFFFF6F91), kilau = Color(0xFFFFA8BF)
    ),
    TemaAmplop( // 8 Hujan
        belakang = Color(0xFFAABCCA), tutup = Color(0xFFBACAD7),
        samping = Color(0xFFD7E1E9), bawah = Color(0xFFC7D4DF),
        garis = Color(0xFF3F5F7A), segel = Color(0xFF3F5F7A),
        cincin = Color(0xFF7D94A8), motif = Color(0xFF7EA7C8), kilau = Color(0xFFB8D6EC)
    ),
    TemaAmplop( // 9 Galaksi
        belakang = Color(0xFF3B3175), tutup = Color(0xFF5043A1),
        samping = Color(0xFF3E357A), bawah = Color(0xFF332A66),
        garis = Color(0xFF6A5ACD), segel = Color(0xFF6A5ACD),
        cincin = Color(0xFFA69BE6), motif = Color(0xFFB572F2), kilau = Color(0xFFD3AEFA)
    )
)

/* Amplop digambar pada bidang 240 x 260, badan amplop dari y = 100 sampai 250. */
private fun bentukBadan() = Path().apply {
    addRoundRect(RoundRect(10f, 100f, 230f, 250f, CornerRadius(10f)))
}

private fun puncakTutup(p: Float) = 180f - 155f * (p / 0.5f).coerceIn(0f, 1f)

private fun DrawScope.amplopBelakang(p: Float, tema: Int, palet: TemaAmplop) {
    val k = size.width / 240f
    val naik = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
    val alfaKilau = 1f - 0.5f * naik
    withTransform({ scale(k, k, Offset.Zero) }) {
        // 5 bintang kilau di atas amplop
        val kilau = palet.kilau.copy(alpha = alfaKilau)
        bintangKilau(24f, 44f, 10f, kilau)
        bintangKilau(54f, 76f, 6f, kilau)
        bintangKilau(120f, 42f, 8.5f, kilau)
        bintangKilau(188f, 26f, 6f, kilau)
        bintangKilau(216f, 62f, 12f, kilau)

        drawPath(bentukBadan(), palet.belakang)

        // Tutup saat sudah terbuka ke atas (di belakang kertas)
        val ujung = puncakTutup(p)
        if (ujung < 100f) tutup(ujung, tema, palet, terbuka = true)
    }
}

private fun DrawScope.tutup(ujung: Float, tema: Int, palet: TemaAmplop, terbuka: Boolean) {
    val bidangTutup = Path().apply {
        moveTo(10f, 100f)
        lineTo(120f, ujung)
        lineTo(230f, 100f)
        close()
    }
    drawPath(bidangTutup, if (terbuka) palet.belakang else palet.tutup)

    // 2 motif kecil di sisi kiri & kanan tutup saat masih menutup
    if (!terbuka) {
        val skalaY = ((ujung - 100f) / 80f).coerceIn(0f, 1f)
        if (skalaY > 0.15f) {
            val yMotif = 100f + 20f * skalaY
            for (xMotif in listOf(74f, 166f)) withTransform({
                translate(xMotif, yMotif)
                scale(1f, skalaY, Offset.Zero)
            }) {
                gambarMotif(tema, 7.5f, palet, sisiKiri = xMotif < 120f)
            }
        }
    }

    // Garis V tebal di dua sisi diagonal tutup
    val garisV = Path().apply {
        moveTo(10f, 100f)
        lineTo(120f, ujung)
        lineTo(230f, 100f)
    }
    drawPath(garisV, palet.garis, style = Stroke(3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.amplopDepan(p: Float, tema: Int, palet: TemaAmplop) {
    val k = size.width / 240f
    withTransform({ scale(k, k, Offset.Zero) }) {
        val badan = bentukBadan()
        clipPath(badan) {
            // Lipatan kiri & kanan (warna paling terang)
            val saku = Path().apply {
                moveTo(10f, 100f)
                lineTo(120f, 182f)
                lineTo(230f, 100f)
                lineTo(230f, 250f)
                lineTo(10f, 250f)
                close()
            }
            drawPath(saku, palet.samping)

            // Lipatan segitiga bawah (sedikit lebih gelap agar efek lipatan jelas)
            val bawah = Path().apply {
                moveTo(10f, 250f)
                lineTo(120f, 174f)
                lineTo(230f, 250f)
                close()
            }
            drawPath(bawah, palet.bawah)

            // 4 motif simetris: 2 kecil di tengah samping, 2 besar di sudut bawah
            val posisiMotif = listOf(
                Triple(33f, 182f, 7f),
                Triple(207f, 182f, 7f),
                Triple(40f, 224f, 13f),
                Triple(200f, 224f, 13f)
            )
            for ((mx, my, ms) in posisiMotif) withTransform({ translate(mx, my) }) {
                gambarMotif(tema, ms, palet, sisiKiri = mx < 120f)
            }

            val ujung = puncakTutup(p)
            if (ujung >= 100f) tutup(ujung, tema, palet, terbuka = false)
        }

        // Segel lilin dua lapis + ikon tema; terbelah dua lalu jatuh saat dibuka
        val pecah = (p / 0.45f).coerceIn(0f, 1f)
        val alfa = 1f - ((p - 0.45f) / 0.35f).coerceIn(0f, 1f)
        if (alfa > 0f) {
            if (pecah <= 0.001f) {
                // Saat tertutup penuh, gambar utuh tanpa clipRect agar tidak ada garis sambungan
                withTransform({ translate(120f, 180f) }) {
                    drawCircle(palet.cincin.copy(alpha = alfa), 28f, Offset.Zero)
                    drawCircle(palet.segel.copy(alpha = alfa), 23f, Offset.Zero)
                    gambarIkonSegel(tema, 13.5f, palet, alfa)
                }
            } else for (sisi in listOf(-1f, 1f)) withTransform({
                translate(120f + sisi * 30f * pecah, 180f + 45f * pecah * pecah)
                rotate(sisi * 35f * pecah, Offset.Zero)
            }) {
                clipRect(
                    left = if (sisi < 0) -36f else 0f,
                    top = -36f,
                    right = if (sisi < 0) 0f else 36f,
                    bottom = 36f
                ) {
                    drawCircle(palet.cincin.copy(alpha = alfa), 28f, Offset.Zero)
                    drawCircle(palet.segel.copy(alpha = alfa), 23f, Offset.Zero)
                    gambarIkonSegel(tema, 13.5f, palet, alfa)
                }
            }
        }
    }
}

/* ---------- Bintang kilau & 10 ikon tema ---------- */

private fun DrawScope.bintangKilau(x: Float, y: Float, r: Float, warna: Color) {
    val d = r * 0.24f
    val jalur = Path().apply {
        moveTo(x, y - r)
        quadraticTo(x + d, y - d, x + r, y)
        quadraticTo(x + d, y + d, x, y + r)
        quadraticTo(x - d, y + d, x - r, y)
        quadraticTo(x - d, y - d, x, y - r)
        close()
    }
    drawPath(jalur, warna)
}

private fun DrawScope.gambarMotif(tema: Int, s: Float, palet: TemaAmplop, sisiKiri: Boolean) {
    when (tema) {
        0 -> ikonPohon(s, palet.motif, Color(0xFF6B4423), Color(0xFFF5C542))
        1 -> ikonIkan(s, palet.motif, Color.White, menghadapKanan = !sisiKiri)
        2 -> ikonKupu(s, palet.motif, palet.segel, denganAntena = true)
        3 -> ikonBunga(s, palet.motif, Color(0xFFF5C542))
        4 -> ikonBulan(s, palet.motif)
        5 -> ikonDaun(s, palet.motif, palet.samping)
        6 -> ikonMatahari(s, palet.motif)
        7 -> ikonHati(s, palet.motif)
        8 -> ikonPayung(s, palet.motif)
        else -> ikonPlanet(s, palet.motif, Color(0xFFF5C542))
    }
}

private fun DrawScope.gambarIkonSegel(tema: Int, s: Float, palet: TemaAmplop, alfa: Float) {
    val utama = palet.ikonSegel.copy(alpha = alfa)
    val kuning = Color(0xFFF5C542).copy(alpha = alfa)
    val dalamSegel = palet.segel.copy(alpha = alfa)
    when (tema) {
        0 -> ikonPohon(s, utama, utama, kuning)
        1 -> ikonIkan(s, utama, dalamSegel, menghadapKanan = false)
        2 -> ikonKupu(s, utama, dalamSegel, denganAntena = false)
        3 -> ikonBunga(s, utama, kuning)
        4 -> withTransform({ translate(0.12f * s, 0f) }) { ikonBulan(s, utama) }
        5 -> ikonDaun(s, utama, dalamSegel)
        6 -> ikonMatahari(s, utama)
        7 -> ikonHati(s, utama)
        8 -> ikonPayung(s, utama)
        else -> ikonPlanet(s, utama, kuning)
    }
}

private fun DrawScope.ikonPohon(s: Float, warnaDaun: Color, warnaBatang: Color, warnaBintang: Color) {
    drawRect(warnaBatang, Offset(-0.18f * s, 0.58f * s), Size(0.36f * s, 0.36f * s))
    val susun = listOf(
        Triple(-0.82f, -0.18f, 0.44f),
        Triple(-0.42f, 0.22f, 0.62f),
        Triple(-0.02f, 0.62f, 0.80f)
    )
    for ((atas, bawah, lebar) in susun) {
        drawPath(Path().apply {
            moveTo(0f, atas * s)
            lineTo(-lebar * s, bawah * s)
            lineTo(lebar * s, bawah * s)
            close()
        }, warnaDaun)
    }
    drawCircle(warnaBintang, 0.15f * s, Offset(0f, -0.88f * s))
}

private fun DrawScope.ikonIkan(s: Float, warna: Color, warnaMata: Color, menghadapKanan: Boolean) {
    withTransform({ if (menghadapKanan) scale(-1f, 1f, Offset.Zero) }) {
        drawPath(Path().apply {
            moveTo(0.26f * s, 0f)
            lineTo(0.88f * s, -0.38f * s)
            lineTo(0.88f * s, 0.38f * s)
            close()
        }, warna)
        drawOval(warna, Offset(-0.78f * s, -0.40f * s), Size(1.20f * s, 0.80f * s))
        drawCircle(warnaMata, 0.105f * s, Offset(-0.44f * s, -0.08f * s))
    }
}

private fun DrawScope.ikonKupu(s: Float, warnaSayap: Color, warnaBadan: Color, denganAntena: Boolean) {
    for (sisi in listOf(-1f, 1f)) {
        withTransform({
            translate(sisi * 0.40f * s, -0.20f * s)
            rotate(sisi * -15f, Offset.Zero)
        }) {
            drawOval(warnaSayap, Offset(-0.33f * s, -0.44f * s), Size(0.66f * s, 0.88f * s))
        }
        withTransform({
            translate(sisi * 0.34f * s, 0.36f * s)
            rotate(sisi * 18f, Offset.Zero)
        }) {
            drawOval(warnaSayap, Offset(-0.26f * s, -0.32f * s), Size(0.52f * s, 0.64f * s))
        }
        if (denganAntena) {
            drawLine(
                warnaBadan,
                Offset(0f, -0.46f * s),
                Offset(sisi * 0.22f * s, -0.78f * s),
                0.07f * s,
                StrokeCap.Round
            )
        }
    }
    drawLine(warnaBadan, Offset(0f, -0.48f * s), Offset(0f, 0.56f * s), 0.15f * s, StrokeCap.Round)
}

private fun DrawScope.ikonBunga(s: Float, warnaKelopak: Color, warnaTengah: Color) {
    for (i in 0 until 5) {
        val rad = (-90f + i * 72f) * 0.017453292f
        drawCircle(warnaKelopak, 0.40f * s, Offset(cos(rad) * 0.42f * s, sin(rad) * 0.42f * s))
    }
    drawCircle(warnaTengah, 0.24f * s, Offset.Zero)
}

private fun DrawScope.ikonBulan(s: Float, warna: Color) {
    val jalur = Path().apply {
        arcTo(Rect(-s, -s, s, s), -60f, -240f, true)
        arcTo(Rect(-0.4943f * s, -0.8743f * s, 1.2543f * s, 0.8743f * s), 82.11f, 195.78f, false)
        close()
    }
    drawPath(jalur, warna)
}

private fun DrawScope.ikonDaun(s: Float, warnaDaun: Color, warnaTulang: Color) {
    val jalur = Path().apply {
        moveTo(0f, 0.72f * s)
        lineTo(-0.78f * s, 0.08f * s)
        lineTo(-0.62f * s, -0.54f * s)
        lineTo(-0.16f * s, -0.28f * s)
        lineTo(0f, -0.12f * s)
        lineTo(0.16f * s, -0.28f * s)
        lineTo(0.62f * s, -0.54f * s)
        lineTo(0.78f * s, 0.08f * s)
        close()
    }
    drawPath(jalur, warnaDaun)
    drawLine(warnaTulang, Offset(0f, 0.74f * s), Offset(0f, -0.14f * s), 0.11f * s, StrokeCap.Round)
    drawLine(warnaTulang, Offset(0f, 0.36f * s), Offset(-0.42f * s, -0.20f * s), 0.09f * s, StrokeCap.Round)
    drawLine(warnaTulang, Offset(0f, 0.36f * s), Offset(0.42f * s, -0.20f * s), 0.09f * s, StrokeCap.Round)
}

private fun DrawScope.ikonMatahari(s: Float, warna: Color) {
    drawCircle(warna, 0.46f * s, Offset.Zero)
    for (i in 0 until 8) {
        val rad = i * 45f * 0.017453292f
        val c = cos(rad)
        val n = sin(rad)
        drawLine(
            warna,
            Offset(c * 0.66f * s, n * 0.66f * s),
            Offset(c * 0.94f * s, n * 0.94f * s),
            0.15f * s,
            StrokeCap.Round
        )
    }
}

private fun DrawScope.ikonHati(s: Float, warna: Color) {
    val jalur = Path().apply {
        moveTo(0f, 0.78f * s)
        cubicTo(-1.08f * s, 0.14f * s, -0.96f * s, -0.78f * s, -0.36f * s, -0.78f * s)
        cubicTo(-0.08f * s, -0.78f * s, 0f, -0.52f * s, 0f, -0.36f * s)
        cubicTo(0f, -0.52f * s, 0.08f * s, -0.78f * s, 0.36f * s, -0.78f * s)
        cubicTo(0.96f * s, -0.78f * s, 1.08f * s, 0.14f * s, 0f, 0.78f * s)
        close()
    }
    drawPath(jalur, warna)
}

private fun DrawScope.ikonPayung(s: Float, warna: Color) {
    drawArc(warna, 180f, 180f, true, Offset(-0.88f * s, -0.76f * s), Size(1.76f * s, 1.50f * s))
    drawLine(warna, Offset(0f, -0.76f * s), Offset(0f, -0.92f * s), 0.11f * s, StrokeCap.Round)
    drawLine(warna, Offset(0f, -0.02f * s), Offset(0f, 0.62f * s), 0.11f * s, StrokeCap.Round)
    drawArc(
        warna, 0f, 180f, false,
        Offset(0f, 0.42f * s), Size(0.38f * s, 0.38f * s),
        style = Stroke(0.11f * s, cap = StrokeCap.Round)
    )
}

private fun DrawScope.ikonPlanet(s: Float, warnaPlanet: Color, warnaCincin: Color) {
    val kiri = Offset(-1.04f * s, -0.24f * s)
    val ukuran = Size(2.08f * s, 0.48f * s)
    val gaya = Stroke(0.14f * s, cap = StrokeCap.Round)
    // Bagian belakang cincin, lalu bola planet, lalu bagian depan cincin
    drawArc(warnaCincin, 180f, 180f, false, kiri, ukuran, style = gaya)
    drawCircle(warnaPlanet, 0.52f * s, Offset.Zero)
    drawArc(warnaCincin, 0f, 180f, false, kiri, ukuran, style = gaya)
}