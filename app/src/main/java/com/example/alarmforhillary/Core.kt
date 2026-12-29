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
    @Volatile var aktif: AlarmData? = null // alarm yang sedang bunyi

    fun reset() {
        stage.value = Stage.RING
        quizIndex = 0
    }
}

/* ---------- Penyimpanan daftar alarm ---------- */

// days memakai Calendar: 1 = Minggu ... 7 = Sabtu. Kosong = sekali saja.
data class AlarmData(val id: Int, val hour: Int, val minute: Int, val days: Set<Int>, val enabled: Boolean,
                     val nama: String = "Alarm", val santai: Boolean = false, val pelan: Boolean = true)

val SEMUA_HARI = (1..7).toSet()

object AlarmStore {
    private fun prefs(c: Context) = c.getSharedPreferences("alarm_prefs", Context.MODE_PRIVATE)

    fun load(c: Context): List<AlarmData> {
        val sp = prefs(c)
        val teks = sp.getString("list", null)
        if (teks == null) { // pindahkan alarm versi lama
            if (!sp.contains("h")) return emptyList()
            return listOf(AlarmData(1, sp.getInt("h", 6), sp.getInt("m", 0), SEMUA_HARI, sp.getBoolean("on", false)))
        }
        return teks.split(";").filter { it.isNotBlank() }.map {
            val p = it.split(",")
            AlarmData(p[0].toInt(), p[1].toInt(), p[2].toInt(), p[3].map { d -> d.digitToInt() }.toSet(), p[4] == "1",
                p.getOrElse(5) { "Alarm" }, p.getOrNull(6) == "1", p.getOrNull(7) != "0")
        }
    }

    fun save(c: Context, list: List<AlarmData>) {
        val teks = list.joinToString(";") {
            "${it.id},${it.hour},${it.minute},${it.days.joinToString("")},${if (it.enabled) 1 else 0}," +
                    "${it.nama.replace(',', ' ').replace(';', ' ')},${if (it.santai) 1 else 0},${if (it.pelan) 1 else 0}"
        }
        prefs(c).edit().putString("list", teks).apply()
    }
}

/* ---------- Data soal quiz ---------- */

class Quiz(val question: String, answerKeys: String, val wrongText: String) {
    val answers: List<String> = answerKeys.split("|")
}

object QuizData {
    val items = listOf(
        Quiz("Berapa bilangan prima dari 1 sampai 10", "4|empat|Empat|EMPAT", "Eitts salah.. btw '1' bukan bilangan prima, terus '2' itu bilangan prima"),
        Quiz("Apa warna ke-empat dari pelangi", "hijau|Hijau|HIJAU", "Salahhh! (ME-JI-KU-HI-BI-NI-U)"),
        Quiz("Berapa jumlah kaki kucing?", "4|empat|Empat|EMPAT", "Wkwkwk masak segitu"),
        Quiz("Ibukota Jawa Timur adalah...", "surabaya|Surabaya|SURABAYA", "Calon anak uner masak nda tau"),
        Quiz("Nomor atom hidrogen adalah...", "1|satu|Satu|SATU", "Salahhh! Ayok dongs anak kimia"),
        Quiz("Yabes suka? [Ketik: Hillary]", "Hillary|hillary|HILLARY", "Jer Typo wkwkwk... harus sesuai!"),
        Quiz("3 hari setelah hari jumat adalah hari...", "Senin|senin|SENIN", "Sabtu, Minggu, Senin..."),
        Quiz("2, 4, 6, 8...", "10|sepuluh|Sepuluh|SEPULUH", "Salahh dongggs"),
        Quiz("Hewan apa yang mengeong", "Kucing|kucing|KUCING", "Jerr, salahhh!"),
        Quiz("Queen Leri... [Ketik: Cantik Benget]", "Cantik Benget|cantik benget|CANTIK BENGET|Cantik benget|cantik Benget", "Nahloh, typo.. Benget yo, bukan Banget")
    )
}

/* ---------- Penjadwal alarm ---------- */

object AlarmScheduler {

    private fun alarmIntent(c: Context, id: Int) = PendingIntent.getBroadcast(
        c, 100 + id, Intent(c, AlarmReceiver::class.java).putExtra("id", id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun canScheduleExact(c: Context): Boolean {
        val am = c.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
    }

    /** Waktu bunyi berikutnya sesuai hari yang dipilih. */
    fun nextTime(a: AlarmData): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, a.hour)
            set(Calendar.MINUTE, a.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        while (cal.timeInMillis <= System.currentTimeMillis() ||
            (a.days.isNotEmpty() && cal.get(Calendar.DAY_OF_WEEK) !in a.days)
        ) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    /** Mengembalikan false jika izin exact alarm belum ada. */
    fun schedule(c: Context, a: AlarmData): Boolean {
        cancel(c, a.id)
        if (!a.enabled) return true
        if (!canScheduleExact(c)) return false
        val showPi = PendingIntent.getActivity(
            c, 2, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val am = c.getSystemService(AlarmManager::class.java)
        am.setAlarmClock(AlarmManager.AlarmClockInfo(nextTime(a), showPi), alarmIntent(c, a.id))
        return true
    }

    fun cancel(c: Context, id: Int) {
        c.getSystemService(AlarmManager::class.java).cancel(alarmIntent(c, id))
    }

    fun scheduleAll(c: Context) {
        // hapus jadwal versi lama (request code 1)
        PendingIntent.getBroadcast(
            c, 1, Intent(c, AlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )?.let { c.getSystemService(AlarmManager::class.java).cancel(it) }
        AlarmStore.load(c).forEach { schedule(c, it) }
    }
}