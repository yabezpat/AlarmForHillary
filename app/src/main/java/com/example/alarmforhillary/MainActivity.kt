package com.example.alarmforhillary

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pakaiTema(this, 1) // warna biru
        setContent { AlarmTheme { MainScreen() } }
    }

    override fun onResume() {
        super.onResume()
        AlarmScheduler.scheduleAll(this)
        if (AlarmState.ringing.value) startActivity(Intent(this, AlarmActivity::class.java))
    }
}