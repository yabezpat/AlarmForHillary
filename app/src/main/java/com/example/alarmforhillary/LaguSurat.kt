package com.example.alarmforhillary

import android.media.MediaPlayer
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

@Composable
fun LaguSurat() {
    val activity = LocalActivity.current as ComponentActivity
    DisposableEffect(Unit) {
        val id = activity.resources.getIdentifier("lagu_surat", "raw", activity.packageName)
        val player = if (id != 0) MediaPlayer.create(activity, id) else null
        player?.isLooping = true

        // berhenti sebentar kalau keluar dari app, lanjut lagi saat kembali
        val pantau = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) player?.start()
            if (event == Lifecycle.Event.ON_STOP) player?.pause()
        }
        activity.lifecycle.addObserver(pantau)

        onDispose {
            activity.lifecycle.removeObserver(pantau)
            player?.release()
        }
    }
}