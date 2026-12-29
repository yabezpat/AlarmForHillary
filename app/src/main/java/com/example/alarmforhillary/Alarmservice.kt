package com.example.alarmforhillary

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/* ---------- Dipanggil AlarmManager saat waktunya tiba ---------- */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val list = AlarmStore.load(context)
        // jadwal versi lama tidak punya id, anggap alarm nomor 1
        val d = list.find { it.id == intent.getIntExtra("id", 1) } ?: return
        if (!d.enabled) return
        if (d.days.isEmpty()) { // alarm sekali: matikan setelah bunyi
            AlarmStore.save(context, list.map { if (it.id == d.id) it.copy(enabled = false) else it })
        } else {
            AlarmStore.save(context, list)
            AlarmScheduler.schedule(context, d)
        }
        if (!AlarmState.ringing.value) AlarmState.aktif = d
        AlarmService.start(context)
    }
}

/* ---------- Jadwalkan ulang setelah HP restart atau jam/zona waktu diubah ---------- */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_TIME_CHANGED &&
            intent.action != Intent.ACTION_TIMEZONE_CHANGED
        ) return
        AlarmScheduler.scheduleAll(context)
    }
}

/* ---------- Service yang memutar lagu + getar + batas 5 menit ---------- */
class AlarmService : Service() {

    companion object {
        private const val CHANNEL_ID = "hillary_alarm"
        private const val NOTIF_ID = 77
        private const val ACTION_SONG = "song"
        private const val ACTION_STOP = "stop"
        private const val EXTRA_SONG = "song_no"
        private const val EXTRA_DUCK = "duck"
        private const val MAX_RING_MS = 5 * 60 * 1000L

        fun start(c: Context) =
            ContextCompat.startForegroundService(c, Intent(c, AlarmService::class.java))

        fun sendSong(c: Context, songNo: Int, duck: Boolean = false) {
            c.startService(
                Intent(c, AlarmService::class.java).setAction(ACTION_SONG)
                    .putExtra(EXTRA_SONG, songNo).putExtra(EXTRA_DUCK, duck)
            )
        }

        fun sendStop(c: Context) {
            c.startService(Intent(c, AlarmService::class.java).setAction(ACTION_STOP))
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var currentSong = -1
    private var started = false
    private var volume = 1f
    private var duck = false
    private var volumeAwal = -1
    private val berhenti = Runnable { stopAlarm() }

    private val keepVolumeMax = object : Runnable {
        override fun run() {
            val am = getSystemService(AudioManager::class.java)
            am.setStreamVolume(
                AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0
            )
            if (volume < 1f) { // naik pelan selama 30 detik
                volume = minOf(1f, volume + 0.06f)
                aturVolume()
            }
            handler.postDelayed(this, 2000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAlarm()
                return START_NOT_STICKY
            }
            ACTION_SONG -> {
                if (started) playSong(
                    intent.getIntExtra(EXTRA_SONG, 1),
                    intent.getBooleanExtra(EXTRA_DUCK, false)
                )
                return START_STICKY
            }
        }
        if (!started) {
            started = true
            startAlarm()
        } else { // alarm lain menyusul: ulang hitungan 5 menit
            handler.removeCallbacks(berhenti)
            handler.postDelayed(berhenti, MAX_RING_MS)
        }
        return START_STICKY
    }

    private fun startAlarm() {
        volumeAwal = getSystemService(AudioManager::class.java).getStreamVolume(AudioManager.STREAM_ALARM)
        AlarmState.reset()
        AlarmState.ringing.value = true

        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Alarm for Hillary", NotificationManager.IMPORTANCE_HIGH)
                .apply { setSound(null, null) }
        )
        val pi = PendingIntent.getActivity(
            this, 3,
            Intent(this, AlarmActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Alarm for Hillary")
            .setContentText("Yok Cemangat Leri! Ketuk untuk mulai misi")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .build()
        ServiceCompat.startForeground(
            this, NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )

        volume = if (AlarmState.aktif?.pelan == false) 1f else 0.1f
        playSong(1, false)
        startVibration()
        handler.post(keepVolumeMax)
        handler.postDelayed(berhenti, MAX_RING_MS) // berhenti otomatis setelah 5 menit
    }

    private fun playSong(songNo: Int, duck: Boolean) {
        if (songNo != currentSong) {
            val res = when (songNo) {
                1 -> R.raw.lagu1
                2 -> R.raw.lagu2
                else -> R.raw.lagu3
            }
            player?.release()
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            player = MediaPlayer.create(this, res, attrs, AudioManager.AUDIO_SESSION_ID_GENERATE)?.apply {
                isLooping = true
                start()
            }
            currentSong = songNo
        }
        this.duck = duck // lagu dikecilkan saat misi bicara
        aturVolume()
    }

    private fun aturVolume() {
        val v = if (duck) 0.15f else volume
        player?.setVolume(v, v)
    }

    private fun startVibration() {
        val vib = getSystemService(Vibrator::class.java)
        vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 600), 0),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
    }

    private fun stopAlarm() {
        handler.removeCallbacksAndMessages(null)
        if (volumeAwal >= 0) getSystemService(AudioManager::class.java)
            .setStreamVolume(AudioManager.STREAM_ALARM, volumeAwal, 0)
        player?.release()
        player = null
        getSystemService(Vibrator::class.java)?.cancel()
        AlarmState.ringing.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        player?.release()
        super.onDestroy()
    }
}