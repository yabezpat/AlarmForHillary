package com.example.alarmforhillary

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.cos
import kotlin.math.sin

private fun c(v: Long) = Color(v)
private fun DrawScope.kotak(a: Float, b: Float, x: Float, y: Float, w: Color, r: Float = 8f) =
    drawRoundRect(w, Offset(a, b), Size(x - a, y - b), CornerRadius(r))
private fun DrawScope.bulat(x: Float, y: Float, r: Float, w: Color) = drawCircle(w, r, Offset(x, y))
private fun DrawScope.garis(a: Float, b: Float, x: Float, y: Float, w: Color, t: Float) =
    drawLine(w, Offset(a, b), Offset(x, y), t, StrokeCap.Round)
private fun DrawScope.bidang(w: Color, vararg p: Float) {
    val jalur = Path()
    jalur.moveTo(p[0], p[1])
    for (i in 2 until p.size step 2) jalur.lineTo(p[i], p[i + 1])
    jalur.close()
    drawPath(jalur, w)
}
private fun DrawScope.bintang(x: Float, y: Float, r: Float) {
    val p = FloatArray(20)
    for (i in 0..9) {
        val rr = if (i % 2 == 0) r else r * 0.45f
        p[i * 2] = x + rr * sin(i * 0.6283f)
        p[i * 2 + 1] = y - rr * cos(i * 0.6283f)
    }
    bidang(c(0xFFF5C542), *p)
}

// urutan sesuai DAFTAR_TEMA: baju, celana, sepatu
private val WARNA = listOf(
    Triple(0xFFC62B3A, 0xFF2B2D3E, 0xFF5A3A2C), Triple(0xFF4FA3E3, 0xFF2C3E66, 0xFFF2F2F2),
    Triple(0xFFA985D6, 0xFF4B3A68, 0xFFF2F2F2), Triple(0xFFDA86A0, 0xFF5C2442, 0xFFF2F2F2),
    Triple(0xFF27336B, 0xFF27336B, 0xFF8E9BD6), Triple(0xFFF6F2E6, 0xFF4A3D34, 0xFF7A4E3A),
    Triple(0xFFC4562F, 0xFFD8B98C, 0xFF7A4E3A), Triple(0xFFB0184E, 0xFF3A2530, 0xFF14131A),
    Triple(0xFFF4C430, 0xFF3F5F7A, 0xFFC0392B), Triple(0xFFE4E6F2, 0xFFD5D8E8, 0xFF9A8CFF)
)

/** Dummy Yabes versi kostum. Koordinat desain: tengah x=150, telapak kaki y=458. */
fun DrawScope.dummyKostum(
    x: Float, lantai: Float, skala: Float, ayunan: Float, lambai: Float, goyang: Float, kedip: Boolean
) {
    val n = temaAktif.coerceIn(0, WARNA.lastIndex)
    val (b, cl, sp) = WARNA[n]
    val baju = c(b)
    val kulit = c(0xFFFFD9AC)
    val gelap = c(0xFF17141A)
    val k = skala * 270f / 370f
    withTransform({
        translate(x - 150f * k, lantai - 458f * k)
        scale(k, k, Offset.Zero)
    }) {
        drawOval(c(0x66000000), Offset(70f, 449f), Size(160f, 18f))
        if (n == 8) kotak(36f, 92f, 264f, 330f, c(0xFFE3B21F), 95f)
        // kaki bergantian terangkat saat berjalan
        val ki = maxOf(0f, ayunan); val ka = maxOf(0f, -ayunan)
        kotak(112f, 395f, 144f, 445f - ki, c(cl)); kotak(156f, 395f, 188f, 445f - ka, c(cl))
        kotak(104f, 436f - ki, 146f, 458f - ki, c(sp), 9f); kotak(154f, 436f - ka, 196f, 458f - ka, c(sp), 9f)
        kotak(68f, 318f, 100f, 392f, baju, 13f); bulat(84f, 393f, 15f, kulit)
        kotak(94f, 305f, 206f, 408f, baju, 16f)

        // kepala, rambut belah tengah berantakan, wajah
        kotak(52f, 135f, 248f, 315f, kulit, 48f)
        bidang(c(0xFF211E22), 50f,218f, 40f,196f, 48f,176f, 40f,152f, 58f,130f, 54f,116f, 82f,108f, 94f,90f, 120f,98f, 138f,86f,
            150f,108f, 164f,86f, 182f,97f, 208f,90f, 218f,110f, 244f,114f, 240f,132f, 260f,156f, 250f,174f, 262f,200f,
            246f,196f, 248f,226f, 232f,206f, 226f,186f, 220f,208f, 206f,184f, 200f,200f, 188f,172f, 178f,188f, 170f,158f,
            160f,166f, 152f,136f, 148f,136f, 138f,168f, 128f,160f, 122f,190f, 110f,172f, 100f,202f, 92f,184f, 78f,208f,
            74f,188f, 66f,214f, 62f,196f)
        for (s in listOf(-1f, 1f)) {
            val urai = c(0xFF4A403C)
            garis(150f + s * 6, 112f, 150f + s * 30, 156f, urai, 3f); garis(150f + s * 20, 100f, 150f + s * 56, 176f, urai, 3f)
            garis(150f + s * 48, 100f, 150f + s * 90, 182f, urai, 3f)
        }
        for (mx in listOf(105f, 195f)) {
            if (!kedip) {
                drawArc(gelap, 0f, 180f, true, Offset(mx - 19, 207f), Size(38f, 34f))
                bulat(mx + 7, 230f, 4f, Color.White)
            }
            garis(mx - 21, 224f, mx + 21, 224f, gelap, 5f)
        }
        bulat(80f, 258f, 10f, c(0xFFF7B0A0)); bulat(220f, 258f, 10f, c(0xFFF7B0A0))
        drawArc(gelap, 25f, 130f, false, Offset(136f, 250f), Size(28f, 26f), style = Stroke(4f))

        // tangan kanan beserta barang yang dipegang, bisa melambai
        withTransform({ rotate(-lambai * (140f + goyang * 40f), Offset(212f, 328f)) }) {
            kotak(200f, 318f, 232f, 392f, baju, 13f)
            if (n == 5) {
                garis(230f, 350f, 220f, 392f, c(0xFF2F4A28), 5f)
                kotak(204f, 368f, 236f, 418f, c(0xFFF4F1E0), 5f); kotak(208f, 384f, 232f, 414f, c(0xFF8FAF55), 3f)
            }
            if (n == 7) {
                garis(222f, 405f, 214f, 340f, c(0xFF3D8B4F), 5f); bulat(213f, 330f, 18f, c(0xFFD8213F))
            }
            if (n == 8) {
                garis(218f, 370f, 218f, 386f, c(0xFF2F4358), 6f)
                bidang(c(0xFF7FA8C9), 206f,388f, 232f,388f, 219f,450f)
            }
            bulat(216f, 393f, 15f, kulit)
        }

        when (n) {
            0 -> {
                for ((a, d) in listOf(110f to 345f, 135f to 385f, 185f to 335f, 170f to 395f)) bulat(a, d, 4f, Color.White)
                kotak(92f, 302f, 208f, 325f, c(0xFF2E7D4F), 11f); kotak(168f, 318f, 190f, 375f, c(0xFF2E7D4F), 5f)
                bidang(c(0xFFC62B3A), 62f,140f, 90f,82f, 160f,55f, 225f,85f, 268f,165f, 240f,170f, 215f,125f, 238f,140f)
                kotak(48f, 120f, 252f, 150f, Color.White, 15f); bulat(262f, 172f, 19f, Color.White)
            }
            1 -> {
                bidang(c(0xFF1D4E89), 62f,135f, 78f,90f, 120f,72f, 180f,72f, 222f,90f, 238f,135f)
                kotak(48f, 122f, 252f, 142f, c(0xFF4FA3E3), 10f); kotak(118f, 362f, 182f, 392f, c(0xFF2F6FA8), 10f)
                drawArc(c(0xFF222B3A), 0f, 180f, false, Offset(100f, 285f), Size(100f, 50f), style = Stroke(9f))
                for (a in listOf(100f, 200f)) { bulat(a, 310f, 16f, c(0xFF222B3A)); bulat(a, 310f, 8f, c(0xFF7FD0FF)) }
            }
            2 -> {
                bidang(c(0xFFF6EEFF), 122f,306f, 150f,352f, 178f,306f)
                for (a in listOf(105f, 195f)) drawCircle(c(0xFF8A6A3C), 31f, Offset(a, 226f), style = Stroke(5f))
                garis(136f, 222f, 164f, 222f, c(0xFF8A6A3C), 5f)
                for ((a, d) in listOf(110f to 343f, 124f to 343f, 111f to 358f, 123f to 358f)) bulat(a, d, 8f, c(0xFFFFB5E0))
            }
            3 -> {
                garis(122f, 307f, 170f, 366f, c(0xFF5C2442), 9f); garis(178f, 307f, 150f, 345f, c(0xFF5C2442), 9f)
                kotak(92f, 362f, 208f, 386f, c(0xFF3C1F31), 4f)
                bidang(c(0xFF5C2442), 108f,396f, 192f,396f, 205f,442f, 95f,442f)
                for ((a, d) in listOf(112f to 332f, 190f to 345f, 130f to 398f)) { bulat(a, d, 10f, c(0xFFFFD6E3)); bulat(a, d, 3f, c(0xFFFFD54F)) }
                kotak(50f, 140f, 250f, 160f, c(0xFFF4F1EA), 6f); bulat(150f, 150f, 9f, c(0xFFC2314E))
            }
            4 -> {
                for ((a, d) in listOf(112f to 345f, 185f to 335f, 125f to 385f, 180f to 388f, 172f to 418f)) bintang(a, d, 9f)
                bidang(c(0xFF27336B), 60f,145f, 82f,95f, 140f,62f, 215f,75f, 262f,130f, 272f,215f, 248f,220f, 238f,150f, 232f,145f)
                kotak(48f, 122f, 248f, 148f, c(0xFFECEFFB), 13f); bintang(260f, 225f, 18f)
            }
            5 -> {
                kotak(110f, 335f, 190f, 410f, c(0xFF5F7A52)); kotak(125f, 375f, 175f, 400f, c(0xFF4A6340), 6f)
                drawOval(c(0xFF3F5434), Offset(40f, 81f), Size(212f, 70f))
                kotak(60f, 128f, 236f, 148f, c(0xFF33442A), 10f)
            }
            6 -> {
                for ((a, d) in listOf(195f to 385f, 110f to 355f, 135f to 350f)) bulat(a, d, 10f, c(0xFFFFD166))
                for (a in listOf(105f, 195f)) kotak(a - 32, 208f, a + 32, 248f, c(0xFF2B1D33), 14f)
                garis(135f, 218f, 165f, 218f, c(0xFF2B1D33), 5f)
            }
            7 -> {
                bidang(c(0xFFFFF0F3), 120f,305f, 150f,370f, 180f,305f)
                bidang(c(0xFF3D0F26), 128f,307f, 150f,318f, 128f,330f); bidang(c(0xFF3D0F26), 172f,307f, 150f,318f, 172f,330f)
                bidang(c(0xFFFF8FAB), 105f,351f, 130f,351f, 117f,366f)
            }
            8 -> {
                drawArc(c(0xFFF4C430), 170f, 200f, false, Offset(57f, 101f), Size(186f, 182f), style = Stroke(34f))
                for (d in listOf(335f, 360f, 385f)) bulat(164f, d, 6f, c(0xFF3F5F7A))
            }
            else -> {
                kotak(118f, 340f, 182f, 388f, c(0xFF8E93B5), 9f)
                bulat(132f, 358f, 6f, c(0xFFFF5A6A)); bulat(150f, 358f, 6f, c(0xFF55E088)); bulat(168f, 358f, 6f, c(0xFF5AB8FF))
                drawOval(c(0xFFC9CDE4), Offset(15f, 80f), Size(270f, 256f), style = Stroke(7f))
            }
        }
    }
}