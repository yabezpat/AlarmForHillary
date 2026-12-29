package com.example.alarmforhillary

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/* ---------- Tema ---------- */

// nama, warna utama, warna latar, warna aksen, latar layar bunyi
val DAFTAR_TEMA = listOf(
    listOf("Natal 🎄", 0xFF8E1B2C, 0xFFFFF6E9, 0xFFC9982E, 0xFF14392B),
    listOf("Biru", 0xFF1D4E89, 0xFFEEF5FD, 0xFF4FA3E3, 0xFF102A4C),
    listOf("Lavender 🦋", 0xFF5B3A8C, 0xFFF5EFFF, 0xFFD17BC0, 0xFF2A1B45),
    listOf("Sakura 🌸", 0xFFC2547A, 0xFFFFF1F5, 0xFFF2A7BD, 0xFF4A2036),
    listOf("Malam Bintang 🌙", 0xFF5C6FD6, 0xFF0F1733, 0xFFF5C542, 0xFF080D20),
    listOf("Matcha 🍵", 0xFF5F7A52, 0xFFF6F3E6, 0xFFA3B585, 0xFF2F3E2A),
    listOf("Senja 🌇", 0xFFC4562F, 0xFFFFF1E4, 0xFFF5A23C, 0xFF3B1E4F),
    listOf("Hati 💖", 0xFFC2185B, 0xFFFFEEF3, 0xFFFF6F91, 0xFF3D0F26),
    listOf("Hujan 🌧️", 0xFF3F5F7A, 0xFFE6EDF3, 0xFF7FA8C9, 0xFF22303F),
    listOf("Galaksi 🌌", 0xFF6A5ACD, 0xFF0B1026, 0xFFF5C542, 0xFF060916),
)

var temaAktif by mutableStateOf(0)

// Malam Bintang dan Galaksi
val temaGelap: Boolean get() = temaAktif == 4 || temaAktif == 9

// efek pasangan tiap tema, urutannya sama dengan DAFTAR_TEMA
private val EFEK_TEMA = listOf(1, 2, 9, 3, 4, 8, 10, 5, 6, 7)

/** Dipakai saat tema dipilih: warna dan efek ikut ganti. Efeknya masih bisa diubah sendiri. */
fun pilihTema(c: Context, i: Int) {
    pakaiTema(c, i)
    pakaiEfek(c, EFEK_TEMA[i])
}

fun pakaiTema(c: Context, i: Int) {
    temaAktif = i
    val t = DAFTAR_TEMA[i]
    Marun = Color(t[1] as Long)
    Krem = Color(t[2] as Long)
    Emas = Color(t[3] as Long)
    Biru = Marun
    Muda = Krem
    Malam = Color(t[4] as Long)
    c.getSharedPreferences("tema", Context.MODE_PRIVATE).edit().putInt("i", i).apply()
}

fun muatTema(c: Context) =
    pakaiTema(c, c.getSharedPreferences("tema", Context.MODE_PRIVATE).getInt("i", 1))

/* ---------- Menu utama ---------- */

@Composable
fun AppRoot() {
    var halaman by remember { mutableStateOf("menu") }
    BackHandler(halaman != "menu") { halaman = "menu" }

    when (halaman) {
        "alarm" -> MainScreen()
        "tema" -> Halaman("Ganti Tema", { halaman = "menu" }) {
            val ctx = LocalContext.current
            DAFTAR_TEMA.forEachIndexed { i, t ->
                val tanda = if (i == temaAktif) "✓ " else ""
                Button(onClick = { pilihTema(ctx, i) }, Modifier.fillMaxWidth()) { Text(tanda + t[0]) }
            }
        }
        "game" -> Halaman("Pop It", { halaman = "menu" }) { PopIt() }
        "karakter" -> Halaman("Dummy Yabes", { halaman = "menu" }) { DummyYabes() }
        else -> Halaman("Hillary App", null) {
            listOf("alarm" to "⏰ Alarm", "tema" to "🎨 Ganti Tema", "game" to "🫧 Game", "karakter" to "💧 Karakter")
                .forEach { (tujuan, judul) ->
                    Card(Modifier.fillMaxWidth().clickable { halaman = tujuan }) {
                        Text(judul, Modifier.padding(24.dp), style = MaterialTheme.typography.titleLarge)
                    }
                }
        }
    }
}

@Composable
fun Halaman(judul: String, onKembali: (() -> Unit)?, isi: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (onKembali != null) TextButton(onClick = onKembali, Modifier.align(Alignment.Start)) { Text("← Menu") }
        Text(judul, style = MaterialTheme.typography.headlineMedium, color = Marun)
        isi()
    }
}

/* ---------- Game Pop It ---------- */

@Composable
fun PopIt() {
    val getar = LocalHapticFeedback.current
    var kempes by remember { mutableStateOf(setOf<Int>()) }
    val warna = listOf(0xFFFF8A80, 0xFFFFD180, 0xFFFFF59D, 0xFFA5D6A7, 0xFF90CAF9, 0xFFCE93D8)

    for (baris in 0 until 6) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (kolom in 0 until 5) {
            val no = baris * 5 + kolom
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(warna[baris]).copy(alpha = if (no in kempes) 0.35f else 1f))
                    .clickable(enabled = no !in kempes) {
                        kempes = kempes + no
                        getar.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
            )
        }
    }
    Button(onClick = { kempes = emptySet() }) { Text("Balik lagi") }
}