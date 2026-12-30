package com.example.alarmforhillary

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Surat Tahun Baru hanya muncul pada 1 Januari 2027. */
fun hariTahunBaru(): Boolean {
    val hari = java.time.LocalDate.now()
    return PRATINJAU || (hari.year == 2027 && hari.monthValue == 1 && hari.dayOfMonth == 1)
}

@Composable
fun KembangApi() {
    var waktu by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val mulai = withFrameMillis { it }
        while (true) waktu = withFrameMillis { it - mulai }
    }
    val warna = listOf(Color(0xFFFFD166), Color(0xFFFF6B8B), Color(0xFF6EE7FF), Color(0xFFB794F6), Color(0xFF8CE99A))

    Canvas(Modifier.fillMaxSize()) {
        for (k in 0 until 5) { // 5 ledakan bergantian
            val umur = waktu + k * 420L
            val t = (umur % 2100) / 2100f
            val acak = Random(umur / 2100 * 31 + k) // posisi dan warna baru tiap putaran
            val pusat = Offset(
                size.width * (0.15f + 0.7f * acak.nextFloat()),
                size.height * (0.08f + 0.5f * acak.nextFloat())
            )
            val c = warna[acak.nextInt(warna.size)].copy(alpha = 1f - t)
            val radius = size.width * 0.28f * (1f - (1f - t) * (1f - t) * (1f - t))
            val jatuh = Offset(0f, size.height * 0.06f * t * t)
            for (i in 0 until 32) {
                val sudut = (i * 2 * Math.PI / 32).toFloat()
                val arah = Offset(cos(sudut), sin(sudut))
                drawLine(c, pusat + arah * (radius * 0.82f) + jatuh, pusat + arah * radius + jatuh, 5f, StrokeCap.Round)
                if (i % 2 == 0) drawCircle(c, 4f, pusat + arah * (radius * 0.55f) + jatuh)
            }
        }
    }
}