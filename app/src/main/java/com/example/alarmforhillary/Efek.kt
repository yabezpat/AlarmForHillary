package com.example.alarmforhillary

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import kotlin.math.sin
import kotlin.random.Random

val DAFTAR_EFEK = listOf("Tanpa efek", "Salju ❄️", "Gelembung 🫧")

// 0 = mati, 1 = salju, 2 = gelembung
var efekAktif by mutableStateOf(2)

fun pakaiEfek(c: Context, i: Int) {
    efekAktif = i
    c.getSharedPreferences("efek", Context.MODE_PRIVATE).edit().putInt("i", i).apply()
}

fun muatEfek(c: Context) {
    efekAktif = c.getSharedPreferences("efek", Context.MODE_PRIVATE).getInt("i", 2)
}

@Composable
fun EfekTema() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { muatEfek(ctx) }
    when (efekAktif) {
        1 -> Salju()
        2 -> Gelembung()
    }
}

@Composable
fun Gelembung() {
    var waktu by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val mulai = withFrameMillis { it }
        while (true) waktu = withFrameMillis { it - mulai }
    }
    // satu gelembung per lajur, supaya kiri dan kanan seimbang
    val daftar = remember {
        val jumlah = 22
        List(jumlah) { i ->
            val lajur = (i * 13) % jumlah
            val x = (lajur + Random.nextFloat()) / jumlah
            val awal = (i + Random.nextFloat()) / jumlah
            Triple(x, awal, Random.nextFloat())
        }
    }

    Canvas(Modifier.fillMaxSize()) {
        val biru = Color(0xFF6FB7FF)
        daftar.forEachIndexed { i, (x, awal, besar) ->
            val r = size.width * (0.012f + 0.045f * besar)
            val lama = 9000f + 7000f * (1f - besar)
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