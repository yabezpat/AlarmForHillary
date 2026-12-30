package com.example.alarmforhillary

import androidx.compose.ui.draw.clip
import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random

/* true HANYA untuk tes. Ubah ke false sebelum APK dikirim! */
const val PRATINJAU = false

var Marun by mutableStateOf(Color(0xFF8E1B2C))
var Krem by mutableStateOf(Color(0xFFFFF6E9))
var Emas by mutableStateOf(Color(0xFFC9982E))

@Composable
fun NatalTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = lightColorScheme(
        primary = Marun, onPrimary = Color.White, secondary = Emas,
        background = Krem, surface = Krem, onSurface = Color(0xFF3A1F1F)
    ),
    content = content
)

fun isNatal(): Boolean {
    val t = LocalDate.now()
    return PRATINJAU || (t.monthValue == 12 && t.dayOfMonth in 25..26)
}

private fun prefs(c: Context) = c.getSharedPreferences("kado", Context.MODE_PRIVATE)
// true hanya kalau suratnya sudah terbuka hari ini, dan hari ini memang hari suratnya
fun kadoSudahDibuka(c: Context) = (isNatal() || hariTahunBaru()) &&
        prefs(c).getString("terbuka", "") == LocalDate.now().toString()
private fun tandaiTerbuka(c: Context) = prefs(c).edit().putString("terbuka", LocalDate.now().toString()).apply()

fun sapaan() = when (LocalTime.now().hour) {
    in 4..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..17 -> "Selamat sore"
    else -> "Selamat malam"
}

fun hitungMundur(jam: Int, menit: Int, sekarang: Long): String {
    val n = java.util.Calendar.getInstance().apply { timeInMillis = sekarang }
    val kini = n.get(java.util.Calendar.HOUR_OF_DAY) * 60 + n.get(java.util.Calendar.MINUTE)
    var sisa = (jam * 60 + menit - kini + 1440) % 1440
    if (sisa == 0) sisa = 1440
    return "Alarm bunyi dalam ${sisa / 60} jam ${sisa % 60} menit"
}

@Composable
fun Salju() {
    val serpih = remember { List(45) { Triple(Random.nextFloat(), Random.nextFloat(), 3f + Random.nextFloat() * 6f) } }
    val t by rememberInfiniteTransition(label = "salju").animateFloat(
        0f, 1f, infiniteRepeatable(tween(12000, easing = LinearEasing)), label = "jatuh"
    )
    Canvas(Modifier.fillMaxSize()) {
        serpih.forEach { (x, y, r) ->
            drawCircle(Color(0x99A9C8E8), r, Offset(x * size.width, ((y + t) % 1f) * size.height))
        }
    }
}

@Composable
fun Progres(stage: Stage) {
    val n = stage.ordinal // TYPING = 1 ... VOICE = 4
    Text("Misi $n dari 4", color = Marun, style = MaterialTheme.typography.titleMedium)
    Text("🎁".repeat(n - 1) + "⬜".repeat(5 - n), style = MaterialTheme.typography.headlineSmall)
}

/** Kolom ketik anti-paste. */
@Composable
fun NoPasteField(target: String, onDone: () -> Unit, onKetik: (String) -> Unit = {}) {
    var text by remember { mutableStateOf("") }
    OutlinedTextField(
        value = text,
        onValueChange = {
            if (it.length - text.length <= 1) {
                text = it
                // koma dan tanda baca lain tidak wajib diketik
                fun bersih(s: String) = s.lowercase().filter { c -> c.isLetterOrDigit() || c == ' ' }
                    .split(" ").filter { kata -> kata.isNotEmpty() }.joinToString(" ")
                val ketik = bersih(it)
                val asli = bersih(target)
                onKetik(it)
                if (ketik == asli) onDone()
            }
        },
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Ketik di sini beb...") }
    )
}

/** Muncul setelah 25 detik kalau kamera atau mic bermasalah. */
@Composable
fun Cadangan(onDone: () -> Unit) {
    var tampil by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(25_000); tampil = true }
    if (tampil) {
        Text("Bermasalah? Ketik: SUDAH BANGUN", textAlign = TextAlign.Center)
        NoPasteField("SUDAH BANGUN", onDone)
    }
}

@Composable
fun TombolDarurat(onStop: () -> Unit) {
    var buka by remember { mutableStateOf(false) }
    Button(
        onClick = { buka = true },
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA4243B), contentColor = Color.White)
    ) { Text("DARURAT") }
    if (buka) AlertDialog(
        onDismissRequest = { buka = false },
        title = { Text("Daruratnya bukan karna pen tidur lagi kannn?", textAlign = TextAlign.Center) },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                TombolTahan(onStop)
            }
        },
        confirmButton = { TextButton(onClick = { buka = false }) { Text("Nda jadi") } }
    )
}

@Composable
private fun TombolTahan(onStop: () -> Unit) {
    var ditekan by remember { mutableStateOf(false) }
    var progres by remember { mutableStateOf(0f) }

    LaunchedEffect(ditekan) {
        progres = 0f
        if (ditekan) {
            for (i in 1..100) { // 100 x 100 ms = 10 detik
                delay(100)
                progres = i / 100f
            }
            onStop()
        }
    }

    Box(Modifier.padding(16.dp).size(120.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { progres },
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFFA4243B),
            strokeWidth = 8.dp
        )
        Box(
            Modifier
                .size(96.dp)
                .background(Color(0xFFA4243B), androidx.compose.foundation.shape.CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(onPress = {
                        ditekan = true
                        tryAwaitRelease()
                        ditekan = false
                    })
                },
            contentAlignment = Alignment.Center
        ) {
            Text("DARURAT", color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
    }
//    Text("Tahan 10 detik untuk mematikan", color = Color.Gray)
}

/* ---------- Pesan di layar "Misi selesai" ---------- */
/* ---------- Kata-kata penyemangat di halaman akhir ---------- */
private val sapaWaktu: String
    get() = when (AlarmState.aktif?.hour ?: java.time.LocalTime.now().hour) {
        in 4..10 -> "Gudd morningg"
        in 11..14 -> "Siaang"
        in 15..17 -> "Gudd afternoon"
        else -> "Haii"
    }
private val PESAN_PAGI = listOf( // alarm pukul 04.00 sampai 10.59
    "Gudd Morningg  Queen, Semoga harinya lancar! Have a nice day🫰",
    "Nah, udah bangun. Jangan lupa sarapan beb🍜",
    "Jangan lupa sarapan. Perintah ini, bukan saran wkwk",
    "Bangun pagi aja bisa, apalagi yang lain."
)
private val PESAN_SELAIN_PAGI = listOf(
    "Jangan lupa makan. Perintah ini, bukan saran wkwk"
)
private val PESAN_BEBAS: List<String> // jam berapa saja
    get() = listOf(
        "$sapaWaktu, my favorit person gwej💐",
        "Senyum dulu dong beb. Kalau senyum jadi cantik😼",
        "Hai maniez, cemangat cemangat",
        "Semangat-semangat, nda boleh malas-malas",
        "Deh, bangga sekali mii Batman sudah bangun Queen-nya",
        "Kalau capek jangan lupa istirahat. Cerita jugak kalau ada sesuatu😸 Cemangattz!",
        "Breaking News: Hillary sudah bangun🙀 Cemangat-Cemangat",
        "Cemangaatt🫰, Jangan lupa minum bebeh",
        "Sudah makan belum, jangan sampai lupa beb🍚",
        "Semangatt cantikk💐"
    )
private val PESAN_TAHUN_BARU = """
Happy New Year my Queen🎆

What a long journey last year. I still don't get how we managed to find each other when the chances were so small. We'd never even had a conversation, and we only caught glimpses of each other, very rarely. For you, it was the color of my phone that made you notice me. For me, it was that glimpse of you when you came to watch my vocal group perform. Because of your courage to take that first step, we had a reason to get to know each other, and we've come this close.

And for all of that, I'll never stop saying "THANK YOU". Last year was one of my best years, and you're the reason. You're not just someone I like, you've become the the best friend I could ever ask for. I'm proud to have someone who always supports me, reminds me about the good and the bad, and listens to my stories. I'm so happy I know you, and even happier if you're happy knowing me too. I hope how we feel about each other stays the same.

I'm sorry for all my mistakes, including when my teasing, my nonstop talking, and my random unimportant stories bothered you. I want to do better. I'm also sorry I can't give you something better yet. Sometimes I feel like I'm too simple, and this app is the only gift I can give you. But I made it with all my heart.

I'm sorry too if you're confused because we're still not official. I'm not holding back because I have doubts about you. Like I told you before, I want to take this slow because I don't want to rush and break something this precious. I hope everything works out this year and I get the right moment.

Honestly, lately I've been feeling a bit insecure about it. Sometimes I wonder if I'm enough, or if you still see me the way you did when you first noticed me. You don't have to fix that. I just want to be honest with you. But enough about my worries, because this new year, I want to wish good things for you too.

I hope this year you'll be healthy, happy, and grow even more than before, and reach all your goals, especially your biggest dream, getting into Uner. If that's what you really want, go get it. When it gets hard, take a rest, then keep going. Whatever the result, I'll still be proud of you. Uner is waiting for you, and so am I.

If something's bothering you, just tell me. Yabes is here, and I'll keep supporting you, listening to you, and trying to help. Thank you for being my favorite person.

I Love You❤

From the developer of Alarm for Hillary,
Yabes😺
""".trim()

@Composable
fun Penutup(onTutup: () -> Unit) {
    val ctx = LocalContext.current
    if (!isNatal()) {
        val foto = remember {
            listOf("semangat", "semangat1", "semangat2", "semangat3", "semangat4", "semangat5", "semangat6", "semangat7", "semangat8", "semangat9") // nama foto tanpa .jpg
                .map { ctx.resources.getIdentifier(it, "drawable", ctx.packageName) }
                .filter { it != 0 }
                .randomOrNull() ?: 0
        }
        val tahunBaru = hariTahunBaru()
        if (tahunBaru) {
            LaunchedEffect(Unit) { tandaiTerbuka(ctx) }
            LaguSurat()
        }
        val pesan = remember {
            val jam = AlarmState.aktif?.hour ?: java.time.LocalTime.now().hour
            ((if (jam in 4..10) PESAN_PAGI else PESAN_SELAIN_PAGI) + PESAN_BEBAS).random()
        }
        if (!tahunBaru && foto != 0) Image(
            painterResource(foto), null,
            Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(28.dp)),
            contentScale = ContentScale.Crop
        )
        Text(if (tahunBaru) PESAN_TAHUN_BARU else pesan, Modifier.padding(horizontal = 12.dp), textAlign = TextAlign.Center,
            color = if (tahunBaru) Color.White else Color.Unspecified,
            style = if (tahunBaru) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleLarge)
        Button(onClick = onTutup) { Text("Tutup") }
        return
    }
    LaunchedEffect(Unit) { tandaiTerbuka(ctx) }
    LaguSurat()
    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Kartu)) {
        Text(SURAT, Modifier.padding(20.dp))
    }
    Galeri()
    Button(onClick = onTutup) { Text("Tutup") }
}

/** Membaca foto1..foto6 dari res/drawable. Foto yang belum ada dilewati. */
@Composable
fun Galeri() {
    val ctx = LocalContext.current
    val foto = remember {
        (1..6).map { ctx.resources.getIdentifier("foto$it", "drawable", ctx.packageName) }.filter { it != 0 }
    }
    if (foto.isEmpty()) return
    val pager = rememberPagerState { foto.size }
    HorizontalPager(pager, Modifier.fillMaxWidth().height(420.dp)) { i ->
        Image(painterResource(foto[i]), null, Modifier.fillMaxSize().padding(8.dp), contentScale = ContentScale.Fit)
    }
    Text("← geser →  ${pager.currentPage + 1}/${foto.size}", color = Emas, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    Text("Btw, cuma dikit foto foto ta' jer wkwkwk.. tahun depan banyakin dehh", textAlign = TextAlign.Center)
}

val SURAT = """
Selamat Natal, Queen Hillary 🎄

-- First, sebelum mu baca, kalau misal lagi nda sempat ko baca i karna sibuk atau buru-buru ke gereja, nanti pi mu baca, ada ji di halaman utama alarmnya, tapi eksklusif hari ini ji bisa mu baca. Jadi kalau belum siap baca, baca nanti ajaa --

Ehehe Sorry pagi-pagi sudah disuruh ngetik, jawab quiz, selfie, sampai teriak-teriak..

Nah btw akhirnya sudah selesai alarmnya. Bebas sih mau mu pake lagi atau nda, soalnya terlalu ribet alarmnya hehe.
Selain buat ribet ko setiap pagi wkwkw, ini aplikasi kubikin karnaa -- ceritanya ku bantu bangunkann ko setiap pagi gitulaa awikwok, tapi Yabes versi aplikasi gitu anjas... ya selain itu, karna mubilang juga kalau sulit koo bangun.. nda kutau sebenarnya bisa ji kah na bantu betul ko ini alarm, karna ya namanya juga alarm, yang bikin ki bangun suaranya, bukan fitur nya akwokawo.. tapi ya gitulahh, biar lebih cepat ko segarr kalo bangunnn...

Batewe, Tengkiuu sekalii sudah support na selaluu, bantu sesuatu, temani main, temani kerja tugas, telponann, dengar bualan/omongan nda jelasku dan yaa banyak lagii dehh. Tengkiuu sudah selalu bikin na semangat.. biasa betmut dan malas bang mo lakukan sesuatu itu tapi selalu na semangatt kalau chattingg ki lagi hehe wkwkwk.  -- Kuingat oji warna hp ku yang bikin ko liat na wkwkwk, dan kek beryukur na karna ini warna hp bisa bawa ko ke saya aowkoaw,, hal paling kusyukuri tahun inii.

Maaf sekalii kalau ada kesalahan-kesalahanku, kata-kataku yang bikin ko tersinggung, sesuatu yang bikin risih koo, mungkin pernah na bikin ko cemburuu, atau kesalahan-kesalahan lain baik yang kecil maupun yang besar. Maaf sekali, tidak pernah na berniat buat bikin perasaanmu jadi jelek, always try to make you feel good and more.. Kalau ada kesalahanku, mungkin bisa langsung bilang aja, atau ada apa yang mu rasakan, bilang aja, cerita aja, bakal ku respon jii, nda usah malu beb...

Ending, -- Semoga Natal ini membawa damai dan sukacita buat Hileri, Jeje, dan Papa. Semoga sehat selalu,  dilancarkan selalu yang dikerjakan, SEMOGA DITERIMA DI UNER, dannn semoga masih bisa na kasih ko hadiah di Natal-Natal selanjutnyaa hehe...

Maaf kalau terkesan lebayy hehe...
Itu aja, makasihh banyakk atas semuanyaaa🫰

Lovv
Yabes😺
""".trim()
//oke