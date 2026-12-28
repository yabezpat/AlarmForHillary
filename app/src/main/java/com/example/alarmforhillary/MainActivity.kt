package com.example.alarmforhillary

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        muatTema(this)
        setContent {
            AlarmTheme {
                Box {
                    MainScreen()
                    if (temaAktif == 0) Salju()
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