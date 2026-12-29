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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        muatTema(this)
        setContent {
            AlarmTheme {
                Box(Modifier.fillMaxSize().background(Muda)) {
                    EfekTema() // pemandangan dan efek di belakang
                    if (modeLihat) { // hanya pemandangan; ketuk layar atau Back untuk kembali
                        BackHandler { modeLihat = false }
                        Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { modeLihat = false } })
                    } else MainScreen()
                    Kejutan() // hanya di beranda, tidak saat misi atau surat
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