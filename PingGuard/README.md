# PingGuard

Pemantau latensi real-time dengan penstabil lonjakan untuk Android (Kotlin + Jetpack Compose, minSdk 29).

## Yang dilakukan aplikasi (nyata)
| Komponen | Fungsi |
|---|---|
| `LatencyPredictor` | EWMA + deviasi ala Jacobson/Karels + tren median -> skor risiko lonjakan 0..100 dan latensi "stabil" yang laju perubahannya dibatasi 10%/sampel |
| `SignalTracker` | RSSI dihaluskan, kemiringan dB/10 dtk, histeresis; pulih selalu lewat RECOVERING |
| `StabilityController` | STEADY -> WATCH -> PROTECT -> RECOVERING -> STEADY; naik cepat, turun lambat; interval probe dikembalikan linear |
| `WifiLowLatencyBoost` | Menahan WifiLock `FULL_LOW_LATENCY` selama tahap bukan STEADY (dilepas hanya setelah pemulihan selesai) |
| `NetworkAdvisor` / `AlertPolicy` | Saran + notifikasi (cooldown 90 dtk) yang membuka panel jaringan sistem sekali ketuk |
| `TcpProber` | RTT = TCP handshake ke 1.1.1.1:443 lewat soket yang terikat per-jaringan (Wi-Fi & seluler diukur bersamaan) |

## Batasan jujur
- Aplikasi tidak menguatkan sinyal radio dan tidak memangkas latensi paket game secara langsung.
- Angka "latensi stabil" adalah angka yang diperhalus untuk tampilan dan keputusan; ping mentah tetap ditampilkan.
- Mode Wi-Fi latensi rendah hanya berpengaruh saat layar menyala dan aplikasi di depan (aturan Android).
- Trafik latar hanya terdeteksi lewat heuristik (throughput perangkat tinggi + risiko lonjakan tinggi).

## Menjalankan
Buka folder ini di Android Studio (Koala atau lebih baru), tunggu Gradle sync, lalu Run.
Tes domain: `./gradlew :app:testDebugUnitTest`.
