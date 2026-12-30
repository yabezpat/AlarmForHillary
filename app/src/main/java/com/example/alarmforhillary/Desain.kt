package com.example.alarmforhillary

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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

/** Tombol yang mengecil saat ditekan lalu membal, plus getar halus. */
@Composable
private fun Tombol(
    teks: String, modifier: Modifier = Modifier.fillMaxWidth(), aktif: Boolean = true,
    tinggi: Dp = 56.dp, aksi: () -> Unit
) {
    val sumber = remember { MutableInteractionSource() }
    val ditekan by sumber.collectIsPressedAsState()
    val skala by animateFloatAsState(if (ditekan) 0.93f else 1f, spring(dampingRatio = 0.35f), label = "tekan")
    val getar = LocalHapticFeedback.current
    Button(
        onClick = { getar.performHapticFeedback(HapticFeedbackType.TextHandleMove); aksi() },
        modifier = modifier.height(tinggi).graphicsLayer { scaleX = skala; scaleY = skala },
        interactionSource = sumber,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (aktif) Biru else Kartu.copy(alpha = 0.85f),
            contentColor = if (aktif) Color.White else Tinta
        )
    ) { Text(teks, fontWeight = FontWeight.ExtraBold) }
}

/** Tombol bulat berisi emoji, mengecil saat ditekan. */
@Composable
private fun TombolBulat(ikon: String, nama: String, aksi: () -> Unit) {
    val sumber = remember { MutableInteractionSource() }
    val ditekan by sumber.collectIsPressedAsState()
    val skala by animateFloatAsState(if (ditekan) 0.88f else 1f, spring(dampingRatio = 0.35f), label = "bulat")
    val getar = LocalHapticFeedback.current
    Box(
        Modifier.size(46.dp).graphicsLayer { scaleX = skala; scaleY = skala }
            .clip(CircleShape).background(Kartu.copy(alpha = 0.85f))
            .clickable(sumber, LocalIndication.current, onClickLabel = nama) {
                getar.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                aksi()
            },
        contentAlignment = Alignment.Center
    ) { Text(ikon, fontSize = 20.sp) }
}

/* ---------- Pindah halaman ---------- */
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

    AnimatedContent(
        targetState = diedit to setelan,
        transitionSpec = {
            (fadeIn(tween(250)) + slideInHorizontally { it / 4 }) togetherWith fadeOut(tween(150))
        },
        contentKey = { (a, s) -> if (a != null) 1 else if (s) 2 else 0 },
        label = "halaman"
    ) { (awal, diSetelan) ->
        if (awal != null) {
            Atur(awal, onBatal = { diedit = null }, onSimpan = { diedit = null; pasang(it) }, onHapus = {
                AlarmScheduler.cancel(ctx, awal.id)
                simpan(alarms.filter { it.id != awal.id })
                diedit = null
            })
        } else if (diSetelan) {
            Pengaturan { setelan = false }
        } else {
            Beranda(alarms, sekarang, onEdit = { diedit = it }, onPasang = { pasang(it) },
                onSetelan = { setelan = true })
        }
    }
}

/* ---------- Beranda ---------- */
@Composable
private fun Beranda(
    alarms: List<AlarmData>, sekarang: Long,
    onEdit: (AlarmData) -> Unit, onPasang: (AlarmData) -> Unit, onSetelan: () -> Unit
) {
    val ctx = LocalContext.current
    val jam = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val salam = when (jam) { in 4..10 -> "pagi"; in 11..14 -> "siang"; in 15..17 -> "sore"; else -> "malam" }
    val berikut = alarms.filter { it.enabled }.minByOrNull { AlarmScheduler.nextTime(it) }
    val naikTurun by rememberInfiniteTransition(label = "langit").animateFloat(
        -5f, 5f, infiniteRepeatable(tween(3000), RepeatMode.Reverse), label = "benda"
    )

    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Selamat $salam,", color = Tinta)
                    Text("Queen Leri", fontSize = 30.sp, lineHeight = 38.sp,
                        fontWeight = FontWeight.ExtraBold, color = Tinta)
                }
                TombolBulat("📷", "Kamera") { bukaKamera = true }
                TombolBulat("🖼️", "Lihat tema") { modeLihat = true }
                TombolBulat("⚙️", "Pengaturan", onSetelan)
            }
            // surat cadangan: di hari Tahun Baru tetap bisa dibuka mulai jam 9 walau alarm terlewat
            if (sekarang > 0 && (kadoSudahDibuka(ctx) || (hariTahunBaru() && jam >= 9)))
                Tombol("💌 Buka surat") { bacaSurat = true }
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(Biru, lerp(Biru, Malam, 0.65f)))).padding(24.dp)
            ) {
                Box(Modifier.align(Alignment.TopEnd).offset(y = naikTurun.dp)) {
                    Text(if (jam in 6..17) "☀️" else "🌙", fontSize = 40.sp)
                }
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
            LazyColumn(
                Modifier.weight(1f), contentPadding = PaddingValues(bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(alarms, key = { it.id }) { a ->
                    Card(
                        Modifier.fillMaxWidth().alpha(if (a.enabled) 1f else 0.55f).clickable { onEdit(a) },
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Kartu.copy(alpha = 0.85f))
                    ) {
                        Row(Modifier.padding(20.dp, 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(a.nama, fontWeight = FontWeight.Bold, color = Biru)
                                Text("%02d:%02d".format(a.hour, a.minute), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                                Text(namaHari(a.days), fontSize = 14.sp)
                            }
                            Switch(checked = a.enabled, onCheckedChange = { onPasang(a.copy(enabled = it)) })
                        }
                    }
                }
            }
        }
        Tombol("＋", Modifier.align(Alignment.BottomEnd).width(72.dp), tinggi = 72.dp) {
            onEdit(AlarmData((alarms.maxOfOrNull { it.id } ?: 0) + 1, 6, 0, SEMUA_HARI, true))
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

/* ---------- Tema, efek, izin ---------- */
@Composable
private fun KartuTema(i: Int, modifier: Modifier) {
    val ctx = LocalContext.current
    val t = DAFTAR_TEMA[i]
    val dipilih = temaAktif == i
    Card(
        modifier.clickable { pilihTema(ctx, i) },
        shape = RoundedCornerShape(20.dp),
        border = if (dipilih) BorderStroke(3.dp, Biru) else null,
        colors = CardDefaults.cardColors(containerColor = Kartu.copy(alpha = 0.9f))
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (n in 1..4) Box(Modifier.size(22.dp).clip(CircleShape).background(Color(t[n] as Long)))
            }
            Text((if (dipilih) "✓ " else "") + t[0], fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PengaturanTema(onKembali: () -> Unit) {
    val ctx = LocalContext.current
    BackHandler(onBack = onKembali)
    Column(
        Modifier.fillMaxSize().safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onKembali) { Text("← Kembali") }
        Text("Tema", fontWeight = FontWeight.Bold, color = Tinta)
        DAFTAR_TEMA.indices.chunked(2).forEach { baris ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                baris.forEach { KartuTema(it, Modifier.weight(1f)) }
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
    }
}

@Composable
private fun Pengaturan(onKembali: () -> Unit) {
    val ctx = LocalContext.current
    var bukaTema by remember { mutableStateOf(false) }
    if (bukaTema) {
        PengaturanTema { bukaTema = false }
        return
    }
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
    fun buka(aksi: String) = ctx.startActivity(Intent(aksi, Uri.parse("package:${ctx.packageName}")))
    BackHandler(onBack = onKembali)

    // cek izin tiap detik, supaya ✓ muncul setelah balik dari pengaturan HP
    var cek by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1000); cek++ } }
    fun boleh(p: String) = androidx.core.content.ContextCompat.checkSelfPermission(ctx, p) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    val izinDasar = remember(cek) {
        boleh(Manifest.permission.CAMERA) && boleh(Manifest.permission.RECORD_AUDIO) &&
                (Build.VERSION.SDK_INT < 33 || boleh(Manifest.permission.POST_NOTIFICATIONS))
    }
    val izinAlarm = remember(cek) {
        Build.VERSION.SDK_INT < 31 ||
                ctx.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()
    }
    val izinLayar = remember(cek) {
        Build.VERSION.SDK_INT < 34 ||
                ctx.getSystemService(android.app.NotificationManager::class.java).canUseFullScreenIntent()
    }

    val izinBaterai = remember(cek) {
        ctx.getSystemService(android.os.PowerManager::class.java)
            .isIgnoringBatteryOptimizations(ctx.packageName)
    }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onKembali) { Text("← Kembali") }
        Text("Pengaturan", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Tinta)
        Tombol("🎨 Tema dan efek") { bukaTema = true }
        Text("Izin dan tes", fontWeight = FontWeight.Bold, color = Tinta)
        Tombol((if (izinDasar) "✓ " else "") + "Izinkan notifikasi, kamera, mic") {
            val daftar = mutableListOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33) daftar.add(Manifest.permission.POST_NOTIFICATIONS)
            izin.launch(daftar.toTypedArray())
        }
        Tombol((if (izinAlarm) "✓ " else "") + "Izinkan alarm tepat waktu") {
            if (Build.VERSION.SDK_INT >= 31) buka(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
        }
        Tombol((if (izinLayar) "✓ " else "") + "Izinkan tampil layar penuh") {
            if (Build.VERSION.SDK_INT >= 34) buka(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
        }
        Tombol((if (izinBaterai) "✓ " else "") + "Matikan penghemat baterai") {
            try {
                if (izinBaterai) ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                else buka(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            } catch (_: Exception) {
                buka(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            }
        }
        // khusus Redmi/Xiaomi: statusnya tidak bisa dicek, jadi tanpa tanda ✓
        if (Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)) {
            Tombol("Aktifkan autostart") {
                val autostart = Intent().setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
                runCatching { ctx.startActivity(autostart) }
                    .onFailure { buka(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
            }
            Tombol("Izinkan muncul di layar kunci") {
                val lain = Intent("miui.intent.action.APP_PERM_EDITOR")
                    .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                    .putExtra("extra_pkgname", ctx.packageName)
                runCatching { ctx.startActivity(lain) }
                    .onFailure { buka(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
            }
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