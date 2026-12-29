package com.example.alarmforhillary

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import java.util.Calendar

var Biru by mutableStateOf(Color(0xFF1D4E89))
var Muda by mutableStateOf(Color(0xFFEEF5FD))
val Tinta: Color get() = if (temaGelap) Color(0xFFEDF0FF) else Color(0xFF14283F)
val Kartu: Color get() = if (temaGelap) Color(0xFF1D2750) else Color.White
val Kuning = Color(0xFFFFE7A3)
var Malam by mutableStateOf(Color(0xFF102A4C))

@OptIn(ExperimentalTextApi::class)
private fun nunito(w: Int) =
    Font(R.font.nunito, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

private val Nunito = FontFamily(nunito(500), nunito(700), nunito(800))

@Composable
fun AlarmTheme(isi: @Composable () -> Unit) {
    val d = Typography()
    fun TextStyle.n() = copy(fontFamily = Nunito)
    val dasar = if (temaGelap) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = dasar.copy(primary = Biru, onPrimary = Color.White, background = Muda, surface = Kartu,
            onSurface = Tinta, onSurfaceVariant = Tinta, surfaceContainerHigh = Kartu,
            surfaceContainerHighest = Kartu, secondaryContainer = Muda),
        typography = d.copy(bodyLarge = d.bodyLarge.n(), bodyMedium = d.bodyMedium.n(), labelLarge = d.labelLarge.n(),
            titleLarge = d.titleLarge.n(), titleMedium = d.titleMedium.n(),
            headlineSmall = d.headlineSmall.n(), displayLarge = d.displayLarge.n(), headlineMedium = d.headlineMedium.n())
    ) {
        CompositionLocalProvider(LocalContentColor provides Tinta) {
            ProvideTextStyle(MaterialTheme.typography.bodyLarge, isi)
        }
    }
}

private val HARI = listOf(2 to "Sen", 3 to "Sel", 4 to "Rab", 5 to "Kam", 6 to "Jum", 7 to "Sab", 1 to "Min")

private fun namaHari(days: Set<Int>) = when {
    days.isEmpty() -> "Sekali aja"
    days.size == 7 -> "Setiap hari"
    else -> HARI.filter { it.first in days }.joinToString(", ") { it.second }
}

@Composable
private fun Tombol(teks: String, modifier: Modifier = Modifier.fillMaxWidth(), aktif: Boolean = true, aksi: () -> Unit) {
    Button(
        onClick = aksi, modifier = modifier.height(56.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (aktif) Biru else Kartu,
            contentColor = if (aktif) Color.White else Tinta
        )
    ) { Text(teks, fontWeight = FontWeight.ExtraBold) }
}

/* ---------- Beranda ---------- */
@Composable
fun MainScreen() {
    val ctx = LocalContext.current
    var alarms by remember { mutableStateOf(AlarmStore.load(ctx)) }
    var diedit by remember { mutableStateOf<AlarmData?>(null) }
    var setelan by remember { mutableStateOf(false) }
    var sekarang by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { sekarang = System.currentTimeMillis(); alarms = AlarmStore.load(ctx); delay(10_000) }
    }

    fun simpan(baru: List<AlarmData>) {
        alarms = baru.sortedBy { it.hour * 60 + it.minute }
        AlarmStore.save(ctx, alarms)
        sekarang = System.currentTimeMillis()
    }

    fun pasang(a: AlarmData) {
        simpan(alarms.filter { it.id != a.id } + a)
        if (!AlarmScheduler.schedule(ctx, a)) setelan = true // izin belum ada
    }

    val awal = diedit
    if (awal != null) {
        Atur(awal, onBatal = { diedit = null }, onSimpan = { diedit = null; pasang(it) }, onHapus = {
            AlarmScheduler.cancel(ctx, awal.id)
            simpan(alarms.filter { it.id != awal.id })
            diedit = null
        })
        return
    }
    if (setelan) {
        Pengaturan { setelan = false }
        return
    }

    val jam = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val salam = when (jam) { in 4..10 -> "pagi"; in 11..14 -> "siang"; in 15..17 -> "sore"; else -> "malam" }
    val berikut = alarms.filter { it.enabled }.minByOrNull { AlarmScheduler.nextTime(it) }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text("Selamat $salam,", color = Tinta)
            Text(if (temaAktif == 0) "Queen Leri 🎄" else "Queen Leri", fontSize = 34.sp, lineHeight = 42.sp,
                fontWeight = FontWeight.ExtraBold, color = Tinta)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { modeLihat = true }) { Text("Lihat tema") }
                TextButton(onClick = { setelan = true }) { Text("Pengaturan") }
            }
        }
        // hanya ada selama hari suratnya terbuka
        if (sekarang > 0 && kadoSudahDibuka(ctx)) Tombol("💌 Buka surat lagi") { bacaSurat = true }
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Biru).padding(24.dp)) {
            Box(Modifier.align(Alignment.TopEnd).size(48.dp).background(Kuning, CircleShape))
            if (jam !in 6..17) Box(Modifier.align(Alignment.TopEnd).offset(10.dp, (-8).dp).size(42.dp).background(Biru, CircleShape))
            Column {
                Text(if (berikut == null) "Belum ada alarm aktif" else "Alarm berikutnya", color = Color.White)
                if (berikut != null) {
                    val menit = ((AlarmScheduler.nextTime(berikut) - sekarang) / 60_000).coerceAtLeast(0)
                    Text("%02d:%02d".format(berikut.hour, berikut.minute), fontSize = 56.sp,
                        fontWeight = FontWeight.ExtraBold, color = Color.White)
                    val hari = if (menit >= 1440) "${menit / 1440} hari " else ""
                    Text("$hari${menit % 1440 / 60} jam ${menit % 60} menit lagi", color = Color.White)
                }
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(alarms, key = { it.id }) { a ->
                Card(Modifier.fillMaxWidth().clickable { diedit = a }, shape = RoundedCornerShape(24.dp)) {
                    Row(Modifier.padding(20.dp, 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(a.nama, fontWeight = FontWeight.Bold, color = Biru)
                            Text("%02d:%02d".format(a.hour, a.minute), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                            Text(namaHari(a.days), fontSize = 14.sp)
                        }
                        Switch(checked = a.enabled, onCheckedChange = { pasang(a.copy(enabled = it)) })
                    }
                }
            }
        }
        Tombol("+ Tambah alarm") {
            diedit = AlarmData((alarms.maxOfOrNull { it.id } ?: 0) + 1, 6, 0, SEMUA_HARI, true)
        }
    }
}

/* ---------- Atur alarm ---------- */
@Composable
private fun Roda(jumlah: Int, awal: Int, onPilih: (Int) -> Unit) {
    val daftar = rememberLazyListState(jumlah * 100 + awal - 1)
    val tengah by remember { derivedStateOf { daftar.firstVisibleItemIndex + 1 } }
    LaunchedEffect(tengah) { onPilih(tengah % jumlah) }
    LazyColumn(Modifier.width(110.dp).height(192.dp), state = daftar, flingBehavior = rememberSnapFlingBehavior(daftar)) {
        items(jumlah * 200) { i ->
            Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
                Text("%02d".format(i % jumlah), fontSize = if (i == tengah) 48.sp else 28.sp,
                    color = if (i == tengah) Tinta else Color.Gray, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun Atur(awal: AlarmData, onBatal: () -> Unit, onSimpan: (AlarmData) -> Unit, onHapus: () -> Unit) {
    var jam by remember { mutableIntStateOf(awal.hour) }
    var menit by remember { mutableIntStateOf(awal.minute) }
    var days by remember { mutableStateOf(awal.days) }
    var nama by remember { mutableStateOf(awal.nama) }
    var santai by remember { mutableStateOf(awal.santai) }
    var pelan by remember { mutableStateOf(awal.pelan) }
    BackHandler(onBack = onBatal)

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBatal) { Text("← Batal") }
        Text("Atur alarm", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Tinta)
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Roda(24, awal.hour) { jam = it }
                Roda(60, awal.minute) { menit = it }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            HARI.forEach { (no, teks) ->
                val on = no in days
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(if (on) Biru else Kartu)
                        .clickable { days = if (on) days - no else days + no },
                    contentAlignment = Alignment.Center
                ) { Text(teks, fontSize = 12.sp, color = if (on) Color.White else Tinta) }
            }
        }
        OutlinedTextField(nama, { nama = it.take(20) }, Modifier.fillMaxWidth(), label = { Text("Nama alarm") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tombol("Santai · 1 misi", Modifier.weight(1f), santai) { santai = true }
            Tombol("Penuh · 4 misi", Modifier.weight(1f), !santai) { santai = false }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Suara naik pelan-pelan", Modifier.weight(1f), color = Tinta)
            Switch(pelan, { pelan = it })
        }
        Tombol("Simpan") {
            onSimpan(AlarmData(awal.id, jam, menit, days, true, nama.ifBlank { "Alarm" }, santai, pelan))
        }
        TextButton(onClick = onHapus, Modifier.align(Alignment.CenterHorizontally)) { Text("Hapus alarm") }
    }
}

/* ---------- Izin dan tes ---------- */
@Composable
private fun Pengaturan(onKembali: () -> Unit) {
    val ctx = LocalContext.current
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
    fun buka(aksi: String) = ctx.startActivity(Intent(aksi, Uri.parse("package:${ctx.packageName}")))
    BackHandler(onBack = onKembali)

    Column(
        Modifier.fillMaxSize().safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onKembali) { Text("← Kembali") }
        Text("Pengaturan", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Tinta)
        Text("Tema", fontWeight = FontWeight.Bold, color = Tinta)
        DAFTAR_TEMA.indices.chunked(2).forEach { baris ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                baris.forEach { i ->
                    Tombol(DAFTAR_TEMA[i][0] as String, Modifier.weight(1f), temaAktif == i) { pilihTema(ctx, i) }
                }
                if (baris.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Text("Efek", fontWeight = FontWeight.Bold, color = Tinta)
        DAFTAR_EFEK.indices.chunked(2).forEach { baris ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                baris.forEach { i ->
                    Tombol(DAFTAR_EFEK[i], Modifier.weight(1f), efekAktif == i) { pakaiEfek(ctx, i) }
                }
                if (baris.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Text("Izin dan tes", fontWeight = FontWeight.Bold, color = Tinta)
        Tombol("Izinkan notifikasi, kamera, mic") {
            val daftar = mutableListOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33) daftar.add(Manifest.permission.POST_NOTIFICATIONS)
            izin.launch(daftar.toTypedArray())
        }
        Tombol("Izinkan alarm tepat waktu") {
            if (Build.VERSION.SDK_INT >= 31) buka(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
        }
        Tombol("Izinkan tampil layar penuh") {
            if (Build.VERSION.SDK_INT >= 34) buka(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
        }
        Tombol("Tes alarm sekarang") {
            AlarmState.aktif = null
            AlarmService.start(ctx)
            AlarmState.reset()
            AlarmState.ringing.value = true // supaya layar alarm tidak langsung menutup
            ctx.startActivity(Intent(ctx, AlarmActivity::class.java))
        }
    }
}