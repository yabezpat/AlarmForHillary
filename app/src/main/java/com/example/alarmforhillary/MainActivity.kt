package com.example.alarmforhillary

import android.Manifest
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        muatTema(this)
        setContent {
            NatalTheme {
                Surface(Modifier.fillMaxSize(), color = Krem) {
                    Box {
                        AppRoot()
                        if (temaAktif == 0) Salju()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val ctx = LocalContext.current
    var alarms by remember { mutableStateOf(AlarmStore.load(ctx)) }
    var diedit by remember { mutableStateOf<AlarmData?>(null) }
    var message by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { AlarmScheduler.scheduleAll(ctx) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    var lihatKado by remember { mutableStateOf(false) }
    var sekarang by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { delay(15_000); sekarang = System.currentTimeMillis(); alarms = AlarmStore.load(ctx) }
    }
    // baca ulang setiap 15 detik agar tombol kado muncul setelah misi selesai
    val adaKado = sekarang > 0 && isNatal() && kadoSudahDibuka(ctx)

    fun simpan(baru: List<AlarmData>) {
        alarms = baru.sortedBy { it.hour * 60 + it.minute }
        AlarmStore.save(ctx, alarms)
        message = ""
    }

    fun pasang(a: AlarmData) {
        simpan(alarms.filter { it.id != a.id } + a)
        if (!AlarmScheduler.schedule(ctx, a)) {
            message = "Izin alarmnya belum dikasih Queen."
            if (Build.VERSION.SDK_INT >= 31) ctx.startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
            )
        }
    }

    diedit?.let { awal ->
        EditAlarm(awal, onBatal = { diedit = null }, onSimpan = { pasang(it); diedit = null })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (lihatKado) {
            Penutup { lihatKado = false }
            return@Column
        }
        Text("🎄 Alarm for Hillary", style = MaterialTheme.typography.headlineMedium, color = Marun)
        Text(sapaan() + ", Queen!", style = MaterialTheme.typography.titleMedium)
        alarms.filter { it.enabled }.minOfOrNull { AlarmScheduler.nextTime(it) }?.let {
            val menit = ((it - sekarang) / 60_000).coerceAtLeast(0)
            Text("Alarm bunyi dalam ${menit / 1440} hari ${menit % 1440 / 60} jam ${menit % 60} menit", color = Marun)
        }
        if (adaKado) Button(onClick = { lihatKado = true }) { Text("🎁 Buka kado lagi") }

        alarms.forEach { al ->
            Card(Modifier.fillMaxWidth().clickable { diedit = al }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("%02d:%02d".format(al.hour, al.minute), style = MaterialTheme.typography.headlineMedium)
                        Text(namaHari(al.days))
                    }
                    Switch(checked = al.enabled, onCheckedChange = { pasang(al.copy(enabled = it)) })
                    TextButton(onClick = {
                        AlarmScheduler.cancel(ctx, al.id)
                        simpan(alarms.filter { it.id != al.id })
                    }) { Text("Hapus") }
                }
            }
        }

        Button(onClick = {
            val id = (alarms.maxOfOrNull { it.id } ?: 0) + 1
            diedit = AlarmData(id, 6, 0, SEMUA_HARI, true)
        }) { Text("+ Tambah alarm") }

        OutlinedButton(onClick = {
            val perms = mutableListOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33) perms += Manifest.permission.POST_NOTIFICATIONS
            permLauncher.launch(perms.toTypedArray())
        }) { Text("Kasih izin: Kamera, Mic, Notifikasi") }

        if (Build.VERSION.SDK_INT >= 34) {
            OutlinedButton(onClick = {
                val nm = ctx.getSystemService(NotificationManager::class.java)
                if (!nm.canUseFullScreenIntent()) {
                    ctx.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                            Uri.parse("package:${ctx.packageName}")
                        )
                    )
                } else {
                    message = "Izin layar penuh sudah aktif"
                }
            }) { Text("Izin tampil layar penuh") }
        }

        OutlinedButton(onClick = { AlarmService.start(ctx) }) { Text("Tes Alarmnya di sini") }

        if (message.isNotEmpty()) Text(message)
    }
}

private val HARI = listOf(2 to "Sen", 3 to "Sel", 4 to "Rab", 5 to "Kam", 6 to "Jum", 7 to "Sab", 1 to "Min")

fun namaHari(days: Set<Int>) = when {
    days.isEmpty() -> "Sekali saja"
    days.size == 7 -> "Setiap hari"
    else -> HARI.filter { it.first in days }.joinToString(", ") { it.second }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditAlarm(awal: AlarmData, onBatal: () -> Unit, onSimpan: (AlarmData) -> Unit) {
    val waktu = rememberTimePickerState(awal.hour, awal.minute, true)
    var days by remember { mutableStateOf(awal.days) }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text("Atur alarm") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TimeInput(state = waktu)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HARI.forEach { (no, nama) ->
                        FilterChip(
                            selected = no in days,
                            onClick = { days = if (no in days) days - no else days + no },
                            label = { Text(nama) }
                        )
                    }
                }
                Text(namaHari(days))
            }
        },
        confirmButton = {
            Button(onClick = {
                onSimpan(awal.copy(hour = waktu.hour, minute = waktu.minute, days = days, enabled = true))
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onBatal) { Text("Batal") } }
    )
}