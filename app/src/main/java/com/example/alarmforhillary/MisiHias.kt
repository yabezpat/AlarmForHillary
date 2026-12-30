package com.example.alarmforhillary

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/** Api yang membesar seiring ketikan yang benar. progres: 0..1 */
@Composable
fun ApiSemangat(progres: Float) {
    val besar by animateFloatAsState(0.25f + 0.75f * progres, tween(300), label = "api")
    var waktu by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) { while (true) waktu = withFrameMillis { it } }
    Canvas(Modifier.size(110.dp)) {
        val goyang = sin(waktu / 110.0).toFloat()
        val t = size.height * besar * (1f + 0.04f * sin(waktu / 73.0).toFloat())
        lidah(Color(0xFFE8501E), t, goyang)
        lidah(Color(0xFFFF9D1F), t * 0.72f, -goyang)
        lidah(Color(0xFFFFE066), t * 0.42f, goyang)
    }
}

private fun DrawScope.lidah(warna: Color, tinggi: Float, goyang: Float) {
    val x = size.width / 2
    val y = size.height
    val l = tinggi * 0.45f
    drawPath(Path().apply {
        moveTo(x, y)
        cubicTo(x - l, y, x - l * 0.9f, y - tinggi * 0.45f, x + goyang * l * 0.2f, y - tinggi)
        cubicTo(x + l * 0.9f, y - tinggi * 0.45f, x + l, y, x, y)
        close()
    }, warna)
}

/** Kartu pertanyaan yang berbalik jadi centang kalau jawabannya benar. */
@Composable
fun KartuBalik(pertanyaan: String, benar: Boolean) {
    val putar by animateFloatAsState(if (benar) 180f else 0f, tween(700), label = "balik")
    val belakang = putar > 90f
    Card(
        Modifier.fillMaxWidth().heightIn(min = 150.dp).graphicsLayer {
            rotationY = putar
            cameraDistance = 12f * density
        }
    ) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = 150.dp).padding(20.dp)
                .graphicsLayer { if (belakang) rotationY = 180f }, // supaya tulisannya tidak terbalik
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (belakang) "✓ Benar!" else pertanyaan,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
        }
    }
}
