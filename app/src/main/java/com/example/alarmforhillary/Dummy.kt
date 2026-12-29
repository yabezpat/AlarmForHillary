package com.example.alarmforhillary

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.*
import kotlin.random.Random

private data class V(val x: Float, val y: Float, val z: Float)

private class Sisi(val titik: List<V>, val warna: Color, val normal: V?, val ayun: Int = 0) {
    val layar = FloatArray(8)
    var jauh = 0f
    var tampak = true
}

private fun kotak(
    c: V, a: Float, b: Float, d: Float, warna: Color,
    n: Int = 12, m: Int = 8, ayun: Int = 0, rambut: Boolean = false
): List<Sisi> {
    fun se(v: Float) = sign(v) * abs(v).pow(0.3f)
    fun p(i: Int, j: Int): V {
        val u = (-PI + 2 * PI * i / n).toFloat()
        val v = (-PI / 2 + PI * j / m).toFloat()
        return V(se(cos(v)) * se(cos(u)), se(sin(v)), se(cos(v)) * se(sin(u)))
    }
    val hasil = mutableListOf<Sisi>()
    for (i in 0 until n) for (j in 0 until m) {
        val q = listOf(p(i, j), p(i + 1, j), p(i + 1, j + 1), p(i, j + 1))
        val t = V((q[0].x + q[1].x + q[2].x + q[3].x) / 4,
            (q[0].y + q[1].y + q[2].y + q[3].y) / 4,
            (q[0].z + q[1].z + q[2].z + q[3].z) / 4)
        if (rambut) { // wajah dibiarkan terbuka
            val batas = if (t.z > 0.75f && abs(t.x) < 0.85f) 0.7f
            else if (t.z > 0.6f) 0.1f else if (t.z > -0.5f) -0.45f else -0.65f
            if (t.y < batas) continue
        }
        hasil += Sisi(q.map { V(c.x + it.x * a, c.y + it.y * b, c.z + it.z * d) }, warna, t, ayun)
    }
    return hasil
}

private fun kepala(x: Float, y: Float, z: Float) = V(x, 45f + y, z)

/** Satu helai rambut: pita melengkung yang meruncing di ujung. */
private fun helai(a: V, b: V, c: V, d: V, lebar: Float, warna: Color): List<Sisi> {
    val n = 7
    val titik = (0..n).map {
        val t = it / n.toFloat()
        val u = 1 - t
        fun f(p: Float, q: Float, r: Float, s: Float) =
            u * u * u * p + 3 * u * u * t * q + 3 * u * t * t * r + t * t * t * s
        V(f(a.x, b.x, c.x, d.x), f(a.y, b.y, c.y, d.y), f(a.z, b.z, c.z, d.z))
    }
    val tepi = titik.mapIndexed { i, p ->
        val t = i / n.toFloat()
        val m = titik[maxOf(i - 1, 0)]
        val q = titik[minOf(i + 1, n)]
        val tx = q.x - m.x; val ty = q.y - m.y; val tz = q.z - m.z
        val nx = p.x / 76; val ny = (p.y - 45) / 70; val nz = p.z / 70
        val sx = ty * nz - tz * ny; val sy = tz * nx - tx * nz; val sz = tx * ny - ty * nx
        val h = lebar / 2 * (1 - t.pow(6)) * (0.55f + 0.45f * sin(PI.toFloat() * minOf(1f, t + 0.15f))) /
                sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(0.001f)
        V(p.x + sx * h, p.y + sy * h, p.z + sz * h) to V(p.x - sx * h, p.y - sy * h, p.z - sz * h)
    }
    return (0 until n).map {
        Sisi(listOf(tepi[it].first, tepi[it + 1].first, tepi[it + 1].second, tepi[it].second), warna, null)
    }
}

private fun buatBadan(): MutableList<Sisi> {
    val kulit = Color(0xFFB2B2B6)
    val gelap = Color(0xFF1E1B1E)
    val warna = listOf(gelap, Color(0xFF2C282A), Color(0xFF161417), Color(0xFF453E38))
    val s = mutableListOf<Sisi>()
    s += kotak(kepala(0f, 0f, 0f), 70f, 62f, 62f, kulit, 20, 14)
    s += kotak(kepala(0f, 2f, -2f), 73f, 66f, 66f, gelap, 20, 14, rambut = true)
    for (k in listOf(-1f, 1f)) {
        fun h(x: Float, y: Float, z: Float) = kepala(k * x, y, z)
        // poni belah tengah
        s += helai(h(2f, 62f, 62f), h(22f, 84f, 74f), h(56f, 58f, 76f), h(66f, 6f, 68f), 24f, warna[0])
        s += helai(h(2f, 68f, 52f), h(34f, 92f, 70f), h(76f, 54f, 70f), h(80f, -14f, 58f), 28f, warna[1])
        s += helai(h(2f, 70f, 40f), h(44f, 96f, 58f), h(90f, 50f, 52f), h(80f, -34f, 40f), 30f, warna[2])
        s += helai(h(3f, 66f, 60f), h(18f, 76f, 72f), h(40f, 62f, 74f), h(50f, 34f, 70f), 13f, warna[3])
        // samping sampai belakang
        for (i in 0..10) {
            val sudut = Math.toRadians(50.0 + 13 * i).toFloat()
            val ex = 78 * sin(sudut)
            val ez = 68 * cos(sudut)
            val y = -36f - 8 * (i % 2)
            s += helai(h(2f, 70f, 44 * cos(sudut)), h(ex * 0.55f, 94f, ez * 0.8f),
                h(ex * 1.16f, 46f, ez * 1.14f), h(ex * 1.04f + 4 * (i % 2), y, ez * 0.96f), 40f, warna[i % 3])
            if (i % 2 == 0) s += helai(h(3f, 71f, 44 * cos(sudut)), h(ex * 0.6f, 97f, ez * 0.85f),
                h(ex * 1.2f, 50f, ez * 1.18f), h(ex * 1.14f, y + 14, ez * 1.02f), 9f, warna[3])
        }
    }
    s += kotak(V(0f, -50f, 0f), 34f, 34f, 22f, Color(0xFF282A34))
    for (k in listOf(-1, 1)) {
        s += kotak(V(k * 44f, -50f, 0f), 10f, 30f, 11f, kulit, 10, 6, k)
        s += kotak(V(k * 16f, -100f, 0f), 14f, 22f, 15f, Color(0xFF1C1C22), 10, 6, -k)
    }
    return s
}

/* ---------- Proyeksi isometrik: x ke kanan-depan, z ke kiri-depan ---------- */
private const val CP = 0.866f
private const val SP = 0.5f
private const val R2 = 0.7071f

private fun DrawScope.iso(x: Float, y: Float, z: Float): Offset {
    val s = size.width / 590f
    return Offset(size.width / 2 + (x - z) * R2 * s, size.height * 0.58f + ((x + z) * R2 * SP - y * CP) * s)
}

private fun jalur(a: Offset, b: Offset, c: Offset, d: Offset, e: Offset = d, f: Offset = e) = Path().apply {
    moveTo(a.x, a.y)
    for (o in listOf(b, c, d, e, f)) lineTo(o.x, o.y)
    close()
}

/** Balok dengan sisi atas terang dan sisi kanan gelap. */
private fun DrawScope.balok(x0: Float, x1: Float, y0: Float, y1: Float, z0: Float, z1: Float, warna: Color) {
    drawPath(jalur(iso(x0, y1, z0), iso(x1, y1, z0), iso(x1, y1, z1), iso(x0, y1, z1)), lerp(warna, Color.White, 0.2f))
    drawPath(jalur(iso(x0, y0, z1), iso(x1, y0, z1), iso(x1, y1, z1), iso(x0, y1, z1)), warna)
    drawPath(jalur(iso(x1, y0, z0), iso(x1, y0, z1), iso(x1, y1, z1), iso(x1, y1, z0)), lerp(warna, Color.Black, 0.25f))
}

private fun DrawScope.lantaiRata(x0: Float, x1: Float, z0: Float, z1: Float, warna: Color) =
    drawPath(jalur(iso(x0, 0f, z0), iso(x1, 0f, z0), iso(x1, 0f, z1), iso(x0, 0f, z1)), warna)

private fun DrawScope.selimut(tinggi: Float, z0: Float) =
    balok(-197f, -82f, 30f, tinggi, z0, 92f, Color(0xFF5B8FD0))

private fun DrawScope.kamar(malam: Boolean) {
    val atas = 230f
    // dinding bergradasi dan lantai kayu
    drawPath(jalur(iso(-200f, 0f, 200f), iso(-200f, atas, 200f), iso(-200f, atas, -200f), iso(-200f, 0f, -200f)),
        Brush.verticalGradient(listOf(Color(0xFFF3E4EE), Color(0xFFCFB3C9))))
    drawPath(jalur(iso(-200f, 0f, -200f), iso(-200f, atas, -200f), iso(200f, atas, -200f), iso(200f, 0f, -200f)),
        Brush.verticalGradient(listOf(Color(0xFFE6F0FB), Color(0xFFB7CBE3))))
    lantaiRata(-200f, 200f, -200f, 200f, Color(0xFFCB9C6E))
    for (i in -4..4) drawLine(Color(0x33603A1E), iso(-200f, 0f, i * 40f), iso(200f, 0f, i * 40f), 2f)
    // jendela
    fun dinding(x0: Float, x1: Float, y0: Float, y1: Float, warna: Color) =
        drawPath(jalur(iso(x0, y0, -199f), iso(x1, y0, -199f), iso(x1, y1, -199f), iso(x0, y1, -199f)), warna)
    dinding(-55f, 65f, 105f, 200f, Color.White)
    dinding(-47f, 57f, 113f, 192f, if (malam) Color(0xFF1F2A52) else Color(0xFF9BD4F5))
    drawCircle(if (malam) Color(0xFFFFF2B0) else Color(0xFFFFD54F), size.width / 45, iso(25f, 165f, -199f))
    dinding(3f, 7f, 113f, 192f, Color.White)
    // bingkai di dinding kiri
    drawPath(jalur(iso(-199f, 125f, 110f), iso(-199f, 125f, 30f), iso(-199f, 185f, 30f), iso(-199f, 185f, 110f)), Color(0xFF7A5236))
    drawPath(jalur(iso(-199f, 133f, 102f), iso(-199f, 133f, 38f), iso(-199f, 177f, 38f), iso(-199f, 177f, 102f)), Color(0xFFF7D9D9))
    // karpet dan bayangan
    lantaiRata(-35f, 140f, -30f, 145f, Color(0xFFB9556A))
    lantaiRata(-20f, 125f, -15f, 130f, Color(0xFFD9808F))
    lantaiRata(-80f, -55f, -125f, 105f, Color(0x33000000))
    lantaiRata(90f, 200f, -150f, -125f, Color(0x33000000))
    // meja, buku, lampu
    val kayu = Color(0xFF8B5E3C)
    balok(-70f, -62f, 0f, 68f, -153f, -145f, kayu)
    balok(62f, 70f, 0f, 68f, -153f, -145f, kayu)
    balok(-75f, 75f, 68f, 78f, -198f, -145f, kayu)
    balok(-55f, -15f, 78f, 87f, -185f, -160f, Color(0xFFD1495B))
    balok(43f, 47f, 78f, 108f, -175f, -171f, Color(0xFF555555))
    balok(28f, 62f, 106f, 130f, -190f, -156f, Color(0xFFFFD166))
    // lemari
    balok(95f, 190f, 0f, 170f, -198f, -150f, kayu)
    drawLine(Color(0xFF4E321F), iso(142f, 8f, -150f), iso(142f, 162f, -150f), 4f)
    for (x in listOf(132f, 152f)) drawCircle(Color(0xFFEBC46A), size.width / 130, iso(x, 90f, -149f))
    // kasur
    balok(-198f, -80f, 0f, 90f, -138f, -122f, Color(0xFF6E472C))
    balok(-198f, -80f, 0f, 26f, -122f, 92f, Color(0xFF6E472C))
    balok(-195f, -84f, 26f, 44f, -118f, 90f, Color(0xFFF2F2F2))
    balok(-178f, -102f, 44f, 57f, -112f, -66f, Color.White)
    selimut(47f, -35f)
    // tanaman
    balok(-190f, -158f, 0f, 32f, 145f, 177f, Color(0xFFC06A45))
    balok(-198f, -150f, 32f, 68f, 138f, 184f, Color(0xFF4E9A62))
    balok(-186f, -162f, 68f, 94f, 150f, 172f, Color(0xFF66B377))
    // suasana malam dan cahaya lampu
    if (malam) drawPath(jalur(iso(-200f, atas, 200f), iso(-200f, atas, -200f), iso(200f, atas, -200f),
        iso(200f, 0f, -200f), iso(200f, 0f, 200f), iso(-200f, 0f, 200f)), Color(0x77101840))
    val lampu = iso(45f, 112f, -165f)
    val radius = size.width * if (malam) 0.38f else 0.18f
    drawCircle(Brush.radialGradient(listOf(Color(0x77FFCF70), Color.Transparent), lampu, radius), radius, lampu)
}

@Composable
fun DummyYabes() {
    val badan = remember { buatBadan() }
    val path = remember { Path() }
    var sudut by remember { mutableFloatStateOf(0.785f) } // 0.785 = menghadap kita
    var px by remember { mutableFloatStateOf(50f) }
    var pz by remember { mutableFloatStateOf(50f) }
    var langkah by remember { mutableFloatStateOf(0f) }
    var waktu by remember { mutableIntStateOf(0) }
    var duduk by remember { mutableStateOf(false) }
    var dipegang by remember { mutableStateOf(false) }
    var tidur by remember { mutableStateOf(java.time.LocalTime.now().hour.let { it >= 21 || it < 6 }) }

    LaunchedEffect(Unit) { while (true) { delay(33); waktu++ } }

    LaunchedEffect(tidur, dipegang) {
        langkah = 0f
        if (tidur || dipegang) return@LaunchedEffect
        suspend fun jalanKe(tx: Float, tz: Float) {
            while (hypot(tx - px, tz - pz) > 4f) {
                val dx = tx - px
                val dz = tz - pz
                val jarak = hypot(dx, dz)
                val beda = atan2(dx, dz) - sudut
                sudut += atan2(sin(beda), cos(beda)) * 0.25f
                px += dx / jarak * 3.5f
                pz += dz / jarak * 3.5f
                langkah += 0.4f
                delay(33)
            }
            langkah = 0f
        }
        delay(1500)
        while (true) {
            if (Random.nextInt(4) == 0) { // duduk di tepi kasur
                jalanKe(-45f, 30f)
                px = -80f
                sudut = 1.571f
                duduk = true
                delay(6000)
                duduk = false
                px = -45f
            } else {
                jalanKe(Random.nextInt(-20, 140).toFloat(), Random.nextInt(-40, 140).toFloat())
                sudut = 0.785f
                delay(Random.nextLong(1500, 4000))
            }
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(420.dp)
            .pointerInput(Unit) {
                detectTapGestures {
                    tidur = !tidur
                    duduk = false
                    px = -30f
                    pz = 30f
                    sudut = 0.785f
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { dipegang = true },
                    onDragEnd = { dipegang = false },
                    onDragCancel = { dipegang = false }
                ) { perubahan, geser ->
                    perubahan.consume()
                    sudut += geser.x * 0.012f
                }
            }
    ) {
        Canvas(Modifier.matchParentSize()) { kamar(tidur) }
        Canvas(Modifier.matchParentSize()) {
            val c = cos(sudut)
            val s = sin(sudut)
            val skala = 0.7f
            val bx = if (tidur) -140f else px
            val by = if (tidur) 80f else if (duduk) 108f else 86f
            val bz = if (tidur) -35f else pz
            val ayunan = sin(langkah) * 10f
            val napas = sin(waktu * 0.08f) * 1.8f
            var total = 0f

            fun proyeksi(x: Float, y: Float, z: Float): Offset {
                val wx = bx + (if (tidur) x else x * c + z * s) * skala
                val wy = by + (if (tidur) z else y) * skala
                val wz = bz + (if (tidur) -y else -x * s + z * c) * skala
                total += wy * SP + (wx + wz) * R2 * CP
                return iso(wx, wy, wz)
            }

            if (!tidur && !duduk) {
                val o = iso(px, 0f, pz)
                val l = size.width * 0.16f
                drawOval(Color(0x44000000), Offset(o.x - l / 2, o.y - l / 4), Size(l, l / 2))
            }

            for (q in badan) {
                q.normal?.let { n ->
                    val nx = if (tidur) n.x else n.x * c + n.z * s
                    val ny = if (tidur) n.z else n.y
                    val nz = if (tidur) -n.y else -n.x * s + n.z * c
                    q.tampak = ny * SP + (nx + nz) * R2 * CP > -0.05f
                }
                total = 0f
                q.titik.forEachIndexed { i, v ->
                    var y = v.y
                    var z = v.z + q.ayun * ayunan
                    if (duduk && q.ayun != 0 && abs(v.x) < 31f) { // kaki lurus ke depan
                        val r = y + 78f
                        y = -78f + z
                        z = -r
                    } else if (y > -80f) y += napas
                    val o = proyeksi(v.x, y, z)
                    q.layar[i * 2] = o.x
                    q.layar[i * 2 + 1] = o.y
                }
                q.jauh = total
            }
            badan.sortWith { a, b -> a.jauh.compareTo(b.jauh) }

            for (q in badan) {
                if (!q.tampak) continue
                var terang = 1f
                q.normal?.let { n ->
                    val nx = if (tidur) n.x else n.x * c + n.z * s
                    val ny = if (tidur) n.z else n.y
                    val nz = if (tidur) -n.y else -n.x * s + n.z * c
                    val depan = (nx + nz) * R2
                    terang = (0.66f + 0.36f * max(0f, (ny * SP + depan * CP) * 0.7f +
                            (ny * CP - depan * SP) * 0.5f - (nx - nz) * R2 * 0.3f)).coerceAtMost(1f)
                }
                if (tidur) terang *= 0.75f
                path.reset()
                path.moveTo(q.layar[0], q.layar[1])
                for (i in 1..3) path.lineTo(q.layar[i * 2], q.layar[i * 2 + 1])
                path.close()
                drawPath(path, lerp(Color.Black, q.warna, terang))
            }

            if (tidur || (s + c) * R2 > 0.35f) { // wajah, mata berkedip
                fun garis(x1: Float, y1: Float, x2: Float, y2: Float, tebal: Float) = drawLine(
                    Color(0xFF100E10), proyeksi(x1, 45 + y1, 63f), proyeksi(x2, 45 + y2, 63f),
                    tebal * size.width / 800f, StrokeCap.Round
                )
                val mata = if (tidur || waktu % 120 < 5) 3f else 9f
                garis(-42f, 4f, -20f, 1f, mata)
                garis(42f, 4f, 20f, 1f, mata)
                garis(-7f, -30f, 7f, -30f, 4f)
            }

            if (tidur) {
                selimut(94f, -16f)
                for (i in 0..2) { // zzz
                    val o = iso(-150f + i * 18, 160f + i * 28 + napas * 3, -110f)
                    val d = size.width * (0.018f + i * 0.006f)
                    val z = Path().apply {
                        moveTo(o.x, o.y); lineTo(o.x + d, o.y); lineTo(o.x, o.y + d); lineTo(o.x + d, o.y + d)
                    }
                    drawPath(z, Color.White, style = Stroke(4f))
                }
            }
        }
    }
    Text("Geser untuk memutar, ketuk untuk tidur atau bangun")
}

/** Dummy Yabes untuk animasi pembuka. */
class BonekaPembuka {
    private val badan = buatBadan()
    private val path = Path()

    fun gambar(
        d: DrawScope, x: Float, kaki: Float, skala: Float, sudut: Float,
        ayunan: Float, lambai: Float, goyang: Float, kedip: Boolean
    ) = with(d) {
        val c = cos(sudut)
        val s = sin(sudut)
        val putar = (2.4f + goyang) * lambai // lengan diangkat
        var jauh = 0f

        fun proyeksi(vx: Float, vy: Float, vz: Float): Offset {
            val dalam = -vx * s + vz * c
            jauh += dalam + vy * 0.15f
            return Offset(x + (vx * c + vz * s) * skala, kaki - (vy + 122f) * skala + dalam * 0.15f * skala)
        }

        for (q in badan) {
            jauh = 0f
            var lengan = false
            q.titik.forEachIndexed { i, v ->
                var px = v.x
                var py = v.y
                var pz = v.z + q.ayun * ayunan
                if (q.ayun != 0 && v.x > 30f && lambai > 0f) {
                    lengan = true
                    val dx = v.x - 44f
                    val dy = v.y + 20f
                    px = 44f + dx * cos(putar) - dy * sin(putar)
                    py = -20f + dx * sin(putar) + dy * cos(putar)
                    pz += 60f * lambai
                }
                val o = proyeksi(px, py, pz)
                q.layar[i * 2] = o.x
                q.layar[i * 2 + 1] = o.y
            }
            q.jauh = jauh
            q.tampak = lengan || q.normal?.let { -it.x * s + it.z * c + it.y * 0.15f > -0.1f } ?: true
        }
        badan.sortWith { a, b -> a.jauh.compareTo(b.jauh) }

        for (q in badan) {
            if (!q.tampak) continue
            val terang = q.normal?.let {
                (0.7f + 0.3f * max(0f, it.y * 0.5f - it.x * s + it.z * c)).coerceAtMost(1f)
            } ?: 1f
            path.reset()
            path.moveTo(q.layar[0], q.layar[1])
            for (i in 1..3) path.lineTo(q.layar[i * 2], q.layar[i * 2 + 1])
            path.close()
            drawPath(path, lerp(Color.Black, q.warna, terang))
        }

        if (c > 0.6f) { // wajah
            fun garis(x1: Float, y1: Float, x2: Float, y2: Float, tebal: Float) = drawLine(
                Color(0xFF100E10), proyeksi(x1, 45 + y1, 63f), proyeksi(x2, 45 + y2, 63f),
                tebal * skala, StrokeCap.Round
            )
            val mata = if (kedip) 3f else 9f
            garis(-42f, 4f, -20f, 1f, mata)
            garis(42f, 4f, 20f, 1f, mata)
            garis(-7f, -30f, 7f, -30f, 4f)
        }
    }
}