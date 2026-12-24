package com.example.alarmforhillary

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Calendar

/* ---------- Status alarm yang sedang berbunyi (satu proses, cukup object biasa) ---------- */

enum class Stage { RING, TYPING, QUIZ, SCAN, VOICE }

object AlarmState {
    val ringing = MutableStateFlow(false)
    val stage = MutableStateFlow(Stage.RING)
    @Volatile var quizIndex = 0

    fun reset() {
        stage.value = Stage.RING
        quizIndex = 0
    }
}

/* ---------- Penyimpanan pengaturan alarm ---------- */

data class AlarmData(val hour: Int, val minute: Int, val enabled: Boolean)

object AlarmStore {
    private const val PREFS = "alarm_prefs"

    fun load(c: Context): AlarmData {
        val sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return AlarmData(sp.getInt("h", 6), sp.getInt("m", 0), sp.getBoolean("on", false))
    }

    fun save(c: Context, hour: Int, minute: Int, enabled: Boolean) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("h", hour).putInt("m", minute).putBoolean("on", enabled).apply()
    }
}

/* ---------- Data soal quiz ---------- */

class Quiz(val question: String, answerKeys: String, val wrongText: String) {
    val answers: List<String> = answerKeys.split("|")
}

object QuizData {
    val items = listOf(
        Quiz("Berapa bilangan prima dari 1 sampai 10", "4|empat|Empat|EMPAT", "Eitts salah.. btw '1' bukan bilangan prima, terus '2' itu bilangan prima"),
        Quiz("Apa warna pelangi ke empat", "hijau|Hijau|HIJAU", "Salahhh! (ME-JI-KU-HI-BI-NI-U)"),
        Quiz("Berapa jumlah kaki kucing?", "4|empat|Empat|EMPAT", "Wkwkwk masak segitu"),
        Quiz("Ibukota Jawa Timur adalah...", "surabaya|Surabaya|SURABAYA", "Calon anak uner masak nda tau"),
        Quiz("Nomor atom hidrogen adalah...", "1", "Salahhh! Ayok dongs anak kimia"),
        Quiz("Yabes suka? [Ketik: Hillary]", "Hillary", "Jer Typo wkwkwk... harus sesuai!"),
        Quiz("3 hari setelah hari jumat adalah hari...", "Senin|senin|SENIN", "Sabtu, Minggu, Senin..."),
        Quiz("2, 4, 6, 8...", "10|sepuluh|Sepuluh|SEPULUH", "Salahh dongggs"),
        Quiz("Hewan apa yang mengeong", "Kucing|kucing|KUCING", "Jerr, salahhh!"),
        Quiz("Queen Hillary... [Ketik: Super Cantik]", "Super Cantik", "Nahloh, typo.. harus sesuaii semua")
    )
}

/* ---------- Penjadwal alarm ---------- */

object AlarmScheduler {

    private fun alarmIntent(c: Context) = PendingIntent.getBroadcast(
        c, 1, Intent(c, AlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun canScheduleExact(c: Context): Boolean {
        val am = c.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
    }

    /** Menjadwalkan alarm di jam:menit berikutnya. Mengembalikan false jika izin exact alarm belum ada. */
    fun schedule(c: Context, hour: Int, minute: Int): Boolean {
        if (!canScheduleExact(c)) return false
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        val showPi = PendingIntent.getActivity(
            c, 2, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val am = c.getSystemService(AlarmManager::class.java)
        am.setAlarmClock(AlarmManager.AlarmClockInfo(cal.timeInMillis, showPi), alarmIntent(c))
        return true
    }

    fun cancel(c: Context) {
        c.getSystemService(AlarmManager::class.java).cancel(alarmIntent(c))
    }
}