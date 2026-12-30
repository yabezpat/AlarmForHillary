package com.example.alarmforhillary

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.remember

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        muatTema(this)
        val baruDibuka = savedInstanceState == null
        setContent {
            AlarmTheme {
                Box(Modifier.fillMaxSize().background(Muda)) {
                    EfekTema() // pemandangan dan efek di belakang
                    if (modeLihat) { // hanya pemandangan; ketuk layar atau Back untuk kembali
                        BackHandler { modeLihat = false }
                        Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { modeLihat = false } })
                    } else if (bacaSurat) LayarSurat { bacaSurat = false }
                    else if (bukaKamera) LayarKamera { bukaKamera = false }
                    else MainScreen()
                    if (!bacaSurat && !bukaKamera) Kejutan() // hanya di beranda, tidak saat misi, surat, atau kamera // hanya di beranda, tidak saat misi atau surat
                    var pembuka by remember { mutableStateOf(baruDibuka && !AlarmState.ringing.value) }
                    if (pembuka) Pembuka { pembuka = false }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AlarmScheduler.scheduleAll(this)
        if (AlarmState.ringing.value) startActivity(Intent(this, AlarmActivity::class.java))
    }
}

// true = sedang membaca ulang surat dari beranda
var bacaSurat by mutableStateOf(false)
var bukaKamera by mutableStateOf(false)

@Composable
private fun LayarSurat(onTutup: () -> Unit) {
    val tahunBaru = !isNatal() && hariTahunBaru()
    BackHandler(onBack = onTutup)
    Box(Modifier.fillMaxSize().background(if (tahunBaru) Malam else Muda)) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) { Penutup(onTutup) }
        if (tahunBaru) KembangApi()
    }
}