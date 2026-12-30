package com.example.alarmforhillary

import android.media.MediaPlayer
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.*

// bagian waktu dari..sampai (detik) menjadi 0..1
private fun maju(t: Float, dari: Float, sampai: Float): Float {
    val p = ((t - dari) / (sampai - dari)).coerceIn(0f, 1f)
    return p * p * (3 - 2 * p)
}

@Composable
fun Pembuka(onSelesai: () -> Unit) {
    var t by remember { mutableFloatStateOf(0f) }
    val selesai by rememberUpdatedState(onSelesai)
    val ukur = rememberTextMeasurer()
    val ctx = LocalContext.current
    val suara = remember { MediaPlayer.create(ctx, R.raw.pembuka) }
    val penguat = remember {
        suara?.let {
            runCatching {
                android.media.audiofx.LoudnessEnhancer(it.audioSessionId).apply {
                    setTargetGain(850)
                    enabled = true
                }
            }.getOrNull()
        }
    }
    // berhenti sebentar kalau keluar dari app, lanjut lagi (suara dan animasi bersamaan) saat kembali
    val activity = LocalActivity.current as ComponentActivity
    var sudahMulai by remember { mutableStateOf(false) }
    var jedaTotal by remember { mutableLongStateOf(0L) } // lama di background (ms)
    DisposableEffect(Unit) {
        var keluarPada = 0L
        val pantau = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                keluarPada = SystemClock.uptimeMillis()
                suara?.pause()
            }
            if (event == Lifecycle.Event.ON_START && keluarPada > 0L) {
                jedaTotal += SystemClock.uptimeMillis() - keluarPada
                keluarPada = 0L
                if (sudahMulai) suara?.start()
            }
        }
        activity.lifecycle.addObserver(pantau)
        onDispose {
            activity.lifecycle.removeObserver(pantau)
            penguat?.release()
            suara?.release()
        }
    }

    BackHandler { selesai() }
    LaunchedEffect(Unit) {
        withFrameMillis { } // tunggu layar pertama siap
        val mulai = withFrameMillis { it }
        suara?.start()
        sudahMulai = true
        while (t < 11.5f && !AlarmState.ringing.value) {
            t = (withFrameMillis { it } - mulai - jedaTotal) / 1000f
        }
        selesai()
    }

    Canvas(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { selesai() } }) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF050814), Malam)))

        alarmFor(t, ukur)
        hillary(t, ukur)

        /* ----- Dummy Yabes membawa jam ----- */
        val lantai = h * 0.76f
        val skala = min(h * 0.24f / 270f, w * 0.36f / 170f)
        val jalan = maju(t, 3f, 4.8f)
        val x = -w * 0.3f + w * 0.54f * jalan
        val berjalan = t > 3f && t < 4.8f
        val lambai = maju(t, 5.3f, 5.7f)
        if (t > 3f) dummyKostum(
            x, lantai, skala,
            ayunan = if (berjalan) sin(t * 11f) * 12f else 0f,
            lambai = lambai,
            goyang = sin(t * 9f) * 0.35f,
            kedip = (t % 2.2f) < 0.12f
        )

        /* ----- Kucing, lalu jam ----- */
        val ukuranJam = w * 0.085f
        val taruh = maju(t, 4.8f, 5.3f)
        val dibawa = Offset(x + 52f * skala, lantai - 70f * skala) // di tangan kanan
        val diLantai = Offset(w * 0.53f, lantai - ukuranJam)
        val posJam = dibawa + (diLantai - dibawa) * taruh
        val pencet = maju(t, 6.4f, 6.7f)
        val bunyi = t > 6.7f && t < 8.4f

        kucing(maju(t, 5.6f, 6.3f), pencet, w, lantai, diLantai, ukuranJam)
        if (t > 3f) jamWeker(posJam, ukuranJam, if (bunyi) sin(t * 55f) * 12f else 0f, bunyi)

        /* ----- Made by Yabes ----- */
        val akhir = maju(t, 8.45f, 8.9f)
        val buatan = ukur.measure(
            "Made by Yabes",
            TextStyle(fontSize = (w * 0.05f).toSp(), fontFamily = FontFamily.Cursive, fontWeight = FontWeight.Bold)
        )
        drawText(
            buatan, color = Color.White, alpha = akhir,
            topLeft = Offset(w - buatan.size.width - w * 0.06f, h * 0.9f - buatan.size.height)
        )
    }
}

/* "Alarm for" miring naik, menyala satu per satu seperti disapu mercusuar */
private fun DrawScope.alarmFor(t: Float, ukur: TextMeasurer) {
    val gaya = TextStyle(fontSize = (size.width * 0.115f).toSp(), fontWeight = FontWeight.ExtraBold)
    val huruf = "Alarm for".map { ukur.measure(it.toString(), gaya) }
    val total = huruf.sumOf { it.size.width }.toFloat()
    var x = (size.width - total) / 2
    val sumber = Offset(0f, size.height * 0.42f)
    huruf.forEachIndexed { i, hasil ->
        val y = size.height * 0.27f - (x - (size.width - total) / 2) / total * size.height * 0.1f
        val nyala = maju(t, 0.2f + i * 0.14f, 0.55f + i * 0.14f)
        val pusat = Offset(x + hasil.size.width / 2f, y + hasil.size.height / 2f)
        // sorot cahaya yang sedang melewati huruf ini
        val sorot = nyala * (1f - maju(t, 0.55f + i * 0.14f, 1.1f + i * 0.14f))
        if (sorot > 0f) {
            drawLine(Kuning.copy(alpha = 0.18f * sorot), sumber, pusat, strokeWidth = size.width * 0.09f, cap = StrokeCap.Round)
            val r = size.width * 0.11f
            drawCircle(Brush.radialGradient(listOf(Kuning.copy(alpha = 0.6f * sorot), Color.Transparent), pusat, r), r, pusat)
        }
        drawText(
            hasil, color = Color.White, topLeft = Offset(x, y), alpha = 0.04f + 0.96f * nyala,
            shadow = Shadow(Kuning.copy(alpha = nyala), Offset.Zero, 24f)
        )
        x += hasil.size.width
    }
}

/* "Hillary" seperti ditulis tangan dari kiri ke kanan */
private fun DrawScope.hillary(t: Float, ukur: TextMeasurer) {
    val p = maju(t, 1.6f, 3f)
    if (p <= 0f) return
    val hasil = ukur.measure(
        "Hillary",
        TextStyle(fontSize = (size.width * 0.23f).toSp(), fontFamily = FontFamily.Cursive, fontWeight = FontWeight.Bold)
    )
    val kiri = (size.width - hasil.size.width) / 2
    val atas = size.height * 0.29f
    val ujung = kiri - 30f + (hasil.size.width + 60f) * p
    clipRect(left = 0f, top = 0f, right = ujung, bottom = size.height) {
        drawText(hasil, color = Color.White, topLeft = Offset(kiri, atas), shadow = Shadow(Color(0xCC000000), Offset(0f, 4f), 18f))
    }
    if (p < 1f) drawCircle(Kuning, size.width * 0.012f, Offset(ujung, atas + hasil.size.height * (0.55f + 0.15f * sin(t * 25f))))
}

private fun DrawScope.jamWeker(c: Offset, r: Float, miring: Float, bunyi: Boolean) {
    rotate(miring, c) {
        val merah = Color(0xFFE5484D)
        for (k in listOf(-1f, 1f)) {
            drawCircle(merah, r * 0.38f, c + Offset(k * r * 0.68f, -r * 0.78f))
            drawLine(merah, c + Offset(k * r * 0.5f, r * 0.7f), c + Offset(k * r * 0.75f, r), r * 0.18f, StrokeCap.Round)
        }
        drawRoundRect(merah, c + Offset(-r * 0.15f, -r * 1.25f), Size(r * 0.3f, r * 0.3f), CornerRadius(r * 0.1f))
        drawCircle(merah, r, c)
        drawCircle(Color.White, r * 0.76f, c)
        drawLine(Color(0xFF222222), c, c + Offset(0f, -r * 0.5f), r * 0.1f, StrokeCap.Round)
        drawLine(Color(0xFF222222), c, c + Offset(r * 0.35f, r * 0.15f), r * 0.1f, StrokeCap.Round)
    }
    if (bunyi) for (k in listOf(-1f, 1f)) for (j in -1..1) { // garis bunyi
        val arah = Offset(k * cos(j * 0.55f), sin(j * 0.55f) - 0.4f)
        drawLine(Kuning, c + arah * (r * 1.4f), c + arah * (r * 1.9f), r * 0.12f, StrokeCap.Round)
    }
}

private fun DrawScope.kucing(masuk: Float, pencet: Float, w: Float, lantai: Float, jam: Offset, r: Float) {
    if (masuk <= 0f) return
    val oren = Color(0xFFF2A65A)
    val gelap = Color(0xFF3A2418)
    val s = w * 0.11f
    val c = Offset(w * 1.2f - w * 0.42f * masuk, lantai - s)
    // badan, telinga, kepala
    drawOval(oren, c + Offset(-s * 0.6f, s * 0.2f), Size(s * 1.8f, s * 0.85f))
    for (k in listOf(-1f, 1f)) drawPath(Path().apply {
        moveTo(c.x + k * s * 0.85f, c.y - s * 0.2f)
        lineTo(c.x + k * s * 0.7f, c.y - s * 1.15f)
        lineTo(c.x + k * s * 0.15f, c.y - s * 0.75f)
        close()
    }, oren)
    drawCircle(oren, s * 0.9f, c)
    for (k in listOf(-1f, 1f)) {
        drawCircle(gelap, s * 0.11f, c + Offset(k * s * 0.35f - s * 0.08f, -s * 0.1f))
        for (j in listOf(-1f, 1f)) drawLine(
            gelap, c + Offset(k * s * 0.4f, s * 0.2f), c + Offset(k * s * 1.15f, s * (0.2f + j * 0.14f)), s * 0.035f
        )
    }
    drawCircle(Color(0xFFE5737F), s * 0.09f, c + Offset(0f, s * 0.18f))
    // kaki depan terulur memencet jam
    if (pencet > 0f) {
        val pangkal = c + Offset(-s * 0.55f, s * 0.55f)
        val tujuan = jam + Offset(r * 0.15f, -r * 1.2f)
        val ujung = pangkal + (tujuan - pangkal) * pencet
        drawLine(oren, pangkal, ujung, s * 0.34f, StrokeCap.Round)
        drawCircle(Color(0xFFFFE0C0), s * 0.2f, ujung)
    }
}