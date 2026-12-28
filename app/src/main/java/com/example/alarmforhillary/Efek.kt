package com.example.alarmforhillary

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.sin
import kotlin.random.Random

/** Efek hiasan sesuai tema. Tidak menghalangi sentuhan. */
@Composable
fun EfekTema() {
    when (temaAktif) {
        0 -> Salju()
        1 -> Gelembung()
    }
}

@Composable
fun Gelembung() {
    var waktu by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val mulai = withFrameMillis { it }
        while (true) waktu = withFrameMillis { it - mulai }
    }
    // posisi x, posisi awal, ukuran (0..1)
    val daftar = remember { List(22) { Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat()) } }

    Canvas(Modifier.fillMaxSize()) {
        val biru = Color(0xFF6FB7FF)
        daftar.forEachIndexed { i, (x, awal, besar) ->
            val r = size.width * (0.012f + 0.045f * besar)
            val lama = 9000f + 7000f * (1f - besar) // yang besar naik lebih cepat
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