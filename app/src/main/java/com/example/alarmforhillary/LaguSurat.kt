package com.example.alarmforhillary

import android.media.AudioManager
import android.media.MediaPlayer
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.math.roundToInt

@Composable
fun LaguSurat() {
    val activity = LocalActivity.current as ComponentActivity
    DisposableEffect(Unit) {
        val id = activity.resources.getIdentifier("lagu_surat", "raw", activity.packageName)
        val player = if (id != 0) MediaPlayer.create(activity, id) else null
        player?.isLooping = true

        // volume media dibuat 30% selama lagu diputar, lalu dikembalikan seperti semula
        val audio = activity.getSystemService(AudioManager::class.java)
        var volumeLama: Int? = null
        fun pelankan() {
            if (player == null || volumeLama != null) return
            volumeLama = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            val baru = (audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) * 0.3f).roundToInt()
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, baru, 0)
        }
        fun kembalikan() {
            volumeLama?.let { audio.setStreamVolume(AudioManager.STREAM_MUSIC, it, 0) }
            volumeLama = null
        }

        // berhenti sebentar kalau keluar dari app, lanjut lagi saat kembali
        val pantau = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) { pelankan(); player?.start() }
            if (event == Lifecycle.Event.ON_STOP) { player?.pause(); kembalikan() }
        }
        activity.lifecycle.addObserver(pantau)

        onDispose {
            activity.lifecycle.removeObserver(pantau)
            player?.release()
            kembalikan()
        }
    }
}