package com.example.alarmforhillary

import android.Manifest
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
import androidx.compose.material3.TimePicker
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
        setContent {
            NatalTheme {
                Surface(Modifier.fillMaxSize(), color = Krem) {
                    Box {
                        MainScreen()
                        Salju()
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
    val saved = remember { AlarmStore.load(ctx) }
    val timeState = rememberTimePickerState(saved.hour, saved.minute, true)
    var enabled by remember { mutableStateOf(saved.enabled) }
    var message by remember { mutableStateOf("") }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    var lihatKado by remember { mutableStateOf(false) }
    var sekarang by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(15_000); sekarang = System.currentTimeMillis() } }
    // baca ulang setiap 15 detik agar tombol kado muncul setelah misi selesai
    val adaKado = sekarang > 0 && isNatal() && kadoSudahDibuka(ctx)

    fun simpan() {
        AlarmStore.save(ctx, timeState.hour, timeState.minute, enabled)
        if (!enabled) {
            AlarmScheduler.cancel(ctx)
            message = "Alarm dimatikan"
        } else if (AlarmScheduler.schedule(ctx, timeState.hour, timeState.minute)) {
            message = "Alarm diset: %02d:%02d setiap hari".format(timeState.hour, timeState.minute)
        } else {
            message = "Izin alarmnya belum dikasih Queen."
            if (Build.VERSION.SDK_INT >= 31) ctx.startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
            )
        }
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
        if (enabled && message.startsWith("Alarm diset") || saved.enabled && message.isEmpty()) {
            Text(hitungMundur(timeState.hour, timeState.minute, sekarang), color = Marun)
        }
        if (adaKado) Button(onClick = { lihatKado = true }) { Text("🎁 Buka kado lagi") }

        TimePicker(state = timeState)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Alarm aktif  ")
            Switch(checked = enabled, onCheckedChange = { enabled = it; simpan() })
        }

        Button(onClick = { simpan() }) { Text("Simpan") }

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