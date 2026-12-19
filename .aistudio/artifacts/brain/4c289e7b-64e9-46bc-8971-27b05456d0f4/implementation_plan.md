# Rencana Master Terpadu — MEHRAVA Wedding Marketplace

**MEHRAVA — *Your Wedding, Beautifully Found***

Rancangan rombak ulang menyeluruh aplikasi **MEHRAVA** yang menyatukan **Master Design Specification (Editorial Hybrid Marketplace)** dengan **seluruh syarat wajib & bonus rubrik proyek Android (3.1–3.8)** — mempertahankan arsitektur **Kotlin + XML + Material Design 3 + ConstraintLayout + MVVM + Firebase** tanpa fitur *wedding planning* yang di luar fokus marketplace.

---

### User Review & Critical Decisions

> [!IMPORTANT]
> Dokumen ini menggabungkan tiga sumber menjadi satu cetak biru terpadu: **(1) Preferensi Anda sebelumnya** (Editorial Wedding Luxury, Light Warm Ivory + Dark Mode kontras tinggi, XML + Material 3), **(2) Syarat Tugas & Rubrik UAS (3.1–3.8 + Bonus)**, serta **(3) Rancangan Master MEHRAVA** (Editorial Hybrid, 5-tab Client & Vendor Studio, Multi-Store, Universal Catalog, Portofolio terpisah, Availability Calendar, dan Direct Bank Transfer DP/Pelunasan).

- **Fokus Produk:** Murni *wedding marketplace* (*discovery + visual inspiration + booking + transaction tracking*) — **tidak** mencakup fitur *wedding planner* (checklist/budgeting acara).
- **Model Pembayaran & Kepercayaan:** *Direct bank transfer* ke rekening vendor dengan verifikasi manual vendor atas bukti transfer. **Status Booking** dan **Status Pembayaran** dipisah secara tegas; MEHRAVA mencatat transaksi dan tidak menampung dana.
- **Arsitektur Navigasi Baru (5 Tab × 2 Mode):**
  - *Client:* **Home • Explore • Saved • Bookings • Profile**
  - *Vendor Studio:* **Home • Stores • Catalog • Orders • Profile**
  - Satu akun autentikasi dapat berpindah dari *Profile* ke *Vendor Studio* (membuka toko vendor tanpa akun terpisah).
- **Multi-Store (Maks. 5 Toko / Akun):** Setiap toko memiliki kategori utama, identitas visual, rekening bank, katalog, portofolio, dan kalender ketersediaan terpisah dengan **Store Selector** di header Vendor Studio.
- **Integrasi Perangkat & Kebijakan Izin:** Menghapus izin penyimpanan luas (`READ_MEDIA_IMAGES`) dan memakai **Android Photo Picker** (zero-permission); izin runtime diterapkan secara aman pada **Lokasi/GPS** (Maps) dan **Notifikasi Lokal** (Android 13+).

> [!WARNING]
> **Dampak Skema & Keamanan Firestore (Wajib Diperhatikan):** Penambahan fitur *Multi-Store*, *Portfolio*, *Saved/Favorites*, *Availability*, dan *Direct Transfer Payments* membutuhkan koleksi & aturan keamanan Firestore baru. Karena proyek ini terhubung ke proyek Firebase eksternal milik Anda (`mehrava-wd`), setiap pembaruan aturan keamanan (`firestore.rules`) dan indeks komposit **wajib di-deploy ulang ke Firebase Console/CLI Anda** sebelum menguji alur baru di perangkat. Untuk pencegahan *double booking* dan validasi batas 5 toko di level produksi penuh, direkomendasikan mengaktifkan *Firebase Cloud Functions* pada tahap lanjutan.

> [!NOTE]
> **Pentahapan Implementasi Realistis:** Seluruh fitur **P0 (Wajib MVP & Rubrik UAS)** serta **P1 Prioritas (Saved/Wishlist, Portfolio foto, Onboarding, Notifikasi Lokal & Dark Mode)** dirancang masuk ke inti implementasi. Fitur **P2 Lanjutan** (chat gambar real-time multi-room, upload video/PDF portofolio berat, ulasan terverifikasi kompleks, dan *Cloud Functions* anti-race condition) dicatat jelas sebagai fase pengembangan berikutnya agar aplikasi tetap stabil, ringan, dan bebas *mock stub*.

---

### 1. Overview & Core Concept

- **Product Vision:** *MEHRAVA — Your Wedding, Beautifully Found.* Platform digital yang mempertemukan calon pengantin dengan vendor pernikahan terpercaya secara visual, terstruktur, dan transparan.
- **Target Persona:**
  - *Client / Calon Pengantin:* Menemukan inspirasi, menjelajahi & menyimpan vendor favorit, mengecek ketersediaan tanggal, memesan paket, dan melacak DP/pelunasan.
  - *Vendor / Pelaku Usaha Pernikahan:* Mengelola hingga 5 toko berbeda kategori, katalog layanan universal, portofolio karya, kalender ketersediaan, serta verifikasi bukti transfer & pesanan.
  - *Dosen / Penguji UAS:* Menilai kelengkapan CRUD persisten, autentikasi, pencarian/filter, navigasi, integrasi perangkat, UI/UX Material 3, validasi, serta kesiapan distribusi *signed APK*.
- **Key Value (6 Pilar MEHRAVA):**
  1. *Discovery* (pencarian cepat lintas kategori & lokasi)
  2. *Trust* (informasi toko, harga snapshot, & rekening transparan)
  3. *Visual Experience* (pemisahan tegas antara *Inspiration*, *Portfolio*, dan *Catalog*)
  4. *Structured Booking* (alur pemesanan bertahap & validasi ketersediaan)
  5. *Transaction Tracking* (timeline & pemisahan status booking vs pembayaran)
  6. *Vendor Management* (manajemen multi-store, katalog fleksibel, & KPI ringkas)

#### Matriks Kepatuhan Syarat Tugas & Rubrik UAS (3.1–3.8 + Bonus)

| Kode | Syarat Wajib / Bonus | Pemenuhan dalam Rancangan Terpadu MEHRAVA |
| :--- | :--- | :--- |
| **3.1** | Autentikasi (Register, Login, Sesi, Logout, Error) | Splash cek sesi + Onboarding 3 slide (pertama kali) + Login/Register (Firebase Auth, lupa sandi, tampil/sembunyi sandi, sesi persisten, logout terkonfirmasi, pesan error jelas) |
| **3.2** | CRUD Data Utama Persisten (≥ 4 atribut) | CRUD penuh **Stores**, **Services/Catalog**, **Portfolios**, **Availability**, dan **Bookings + Payments** di Cloud Firestore (masing-masing > 6 atribut) dengan dialog konfirmasi hapus |
| **3.3** | Pencarian / Filter / Sort | SearchView di Home/Explore/Catalog/Orders + filter kategori, lokasi, rentang harga, status booking/pembayaran + urutan + toggle tampilan *list/grid* + *Reset Filter* saat kosong |
| **3.4** | Detail & Navigasi (≥ 3 layar, Back & Rotasi aman) | > 15 layar terstruktur di bawah navigasi **5 tab Client** & **5 tab Vendor Studio**, *Top App Bar* tombol kembali di semua layar sekunder, state rotasi terjaga via `ViewModel` & `savedInstanceState` |
| **3.5** | Integrasi Perangkat (≥ 1) | **3 integrasi aktif:** (1) Google Maps + FusedLocation/Geocoder, (2) Android Photo Picker/Galeri (foto toko, katalog, portofolio, & bukti transfer), (3) **Notifikasi Lokal** status booking/pembayaran (`POST_NOTIFICATIONS` aman jika ditolak) |
| **3.6** | UI/UX Material, ConstraintLayout, Loading/Empty/Error, `strings.xml` | *Wedding Editorial Design* Material 3 (Playfair Display + Inter), `ConstraintLayout` responsif satuan `dp`/`sp`, state *Loading / Empty / Error + Coba Lagi / Success*, **0 teks hard-coded** di XML/Kotlin |
| **3.7** | Validasi & Stabilitas | Validasi `TextInputLayout` untuk seluruh form (auth, toko, rekening, layanan, booking, bukti transfer), pencegahan klik ganda & *double booking* di kalender, penanganan offline tanpa force close |
| **3.8** | Deployment Signed APK | Struktur build bersih siap *signed APK/AAB* untuk distribusi via **GitHub Releases** atau **Firebase App Distribution** (tanpa mengubah konfigurasi *keystore* lingkungan) |
| **Bonus** | Dark Mode, Multi-Integrasi, Offline Cache, Notifikasi | **Dark Mode sejati** (*High-Contrast Espresso Obsidian* + sakelar Sistem/Terang/Gelap di Profil), **3 integrasi perangkat**, **Notifikasi Lokal**, dan **Offline Persistence Cache Firestore** |

---

### 2. User Experience & Visual Design

#### Visual Identity & Design System (Merged Master Palette)

- **Aesthetic Direction:** *Editorial Hybrid Wedding Luxury* — perpaduan majalah pernikahan modern (*Warm Ivory, Mocha Brown, Soft Taupe, Playfair Display*) dan kejernihan marketplace (*Inter, ConstraintLayout, rasio gambar konsisten*).
- **Color Palette (Semantic Material 3 Tokens — Light & High-Contrast Dark Mode):**

| Peran Token | Light Mode (Master Blueprint) | Dark Mode (Obsidian Editorial) | Catatan Kontras |
| :--- | :--- | :--- | :--- |
| Background (`background`) | `#F6F3EF` (Warm Ivory) | `#14100E` (Obsidian Espresso) | Hangat, tenang, bebas silau |
| Surface / Card (`surface`) | `#FFFFFF` (Crisp White) | `#1F1916` (Warm Charcoal) | Elevasi visual bersih |
| Surface Secondary (`surfaceVariant`) | `#EFE8E0` (Light Sand) | `#2D2420` (Deep Umber) | Input, chip, badge netral |
| Primary Accent (`primary`) | `#795C49` (Mocha Brown) | `#DEC094` (Luminous Champagne) | Rasio tombol utama **≥ 5.9:1** |
| On Primary (`onPrimary`) | `#FFFFFF` | `#231A14` | Lolos WCAG AA/AAA |
| Secondary Accent (`secondary`) | `#B59B83` (Soft Taupe) | `#B59B83` (Soft Taupe) | Aksen halus & ikon sekunder |
| Primary Text (`onSurface`) | `#342D28` (Deep Ink) | `#F6F3EF` (Warm Ivory) | Kontras **≥ 12:1** |
| Muted Text (`onSurfaceVariant`) | `#6B6057` *(dipekatkan dr `#887D73` utk AA)* | `#C4B8AD` | Teks sekunder **≥ 4.8:1** |
| Border / Divider (`outlineVariant`) | `#E8DED3` (Champagne) | `#3B312B` (Muted Espresso) | Garis tepi *hairline* elegan |
| Status Success (`success`) | `#54765D` (Sage Green) + bg lembut | `#8EC49B` + bg gelap transparan | Accepted / Confirmed / Fully Paid |
| Status Warning (`warning`) | `#8A6326` *(teks)* / `#B58A4C` *(aksen)* + bg lembut | `#E8C285` + bg gelap transparan | Pending / Menunggu Verifikasi |
| Status Error (`error`) | `#A3443E` *(teks)* / `#B75C55` *(aksen)* + bg lembut | `#F09992` + bg gelap transparan | Rejected / Cancelled / Ditolak |

- **Typography & Hierarchy (Local Bundled Google Fonts di `res/font/`):**
  - **Playfair Display** (Display & Editorial Serif): Logo *MEHRAVA*, Hero Headline (`30–36sp`), Judul Halaman (`24–28sp`), Judul Seksi (`18–20sp`).
  - **Inter** (Clean UI Sans): Navigasi, tombol, nama kartu (`15–17sp`), body (`14sp`, line-spacing lega), harga Rupiah (`15–20sp`), caption (`12sp`), dan label/badge (`11–12sp`).
- **Component Specs & Accessibility:**
  - Sudut kartu `12–18dp`, tombol utama `12–14dp`, lembar atas/sheet `24dp`, chip & status badge *pill*.
  - Tinggi input `52–56dp` dengan `TextInputLayout` OutlinedBox.
  - Spacing berbasis kelipatan `4dp` dan `8dp`; margin horizontal layar `20dp`.
  - Rasio foto: Kartu Vendor/Layanan `4:5` atau `1:1`; Hero Editorial `16:9`.
  - Ikon *outline* konsisten + **Target Sentuh ≥ 48dp** untuk semua tombol/ikon interaktif + *contentDescription* bermakna.
  - **Adaptive Launcher Icon:** Monogram **M** emas *champagne* di atas latar *deep ink* (`#342D28`), menggantikan ikon robot hijau bawaan Android.
  - **Aset Visual Editorial (≤ 5 gambar):** Hero banner pernikahan hangat, ilustrasi onboarding/empty state bernuansa editorial, serta placeholder foto layanan serasi.

#### Key User Flows & Struktur Layar

##### A. Alur Autentikasi & Masuk (Shared)
- **Splash Screen:** Logo *MEHRAVA* + tagline *"Your Wedding, Beautifully Found"* di latar *Warm Ivory / Obsidian* selama cek sesi (dilengkapi tombol *Coba Lagi* & *Gunakan Akun Lain* jika koneksi gagal).
- **Onboarding (3 Slide — Pertama Kali):** *01 Discover* → *02 Explore* → *03 Book* dengan tombol *Skip*, *Next*, dan *Get Started*.
- **Login & Register:** Validasi email/telepon/kata sandi *inline*, tampil/sembunyi kata sandi, tautan *Lupa Kata Sandi* (48dp), persetujuan S&K, serta *remember session*. Akun Client dapat membuka toko vendor dari menu **Profile → Buka Toko Vendor** tanpa registrasi ulang.

##### B. Pengalaman Client (5 Tab Navigasi Bawah)
1. **Home:** Header (logo, lokasi aktif, ikon notifikasi, avatar profil) → **Hero Editorial** (*"Make Every Wedding Detail Beautiful"* + CTA *Explore Vendors*) → Search bar cepat → Strip **10 Kategori** (Venue, Decoration, Photography & Videography, Makeup & Beauty, Fashion & Attire, Catering & Food, Entertainment, Accessories, Transportation, Wedding Services) → **Featured Vendors** (tombol favorit) → **Trending Inspiration** (portofolio visual) → **Recommended** & **Recently Viewed**.
2. **Explore:** Search bar + *recent searches* + filter kategori, lokasi, rentang harga (*Bottom Sheet*), pengurutan, tombol **List / Grid view**, jumlah hasil, serta *empty state* dengan *Reset Filter*.
3. **Saved / Wishlist:** Bookmark terpisah untuk **Vendor Favorit**, **Layanan Favorit**, dan **Inspirasi Favorit** (dapat dikelompokkan dalam koleksi sederhana seperti *Decoration Ideas*).
4. **Bookings (Riwayat & Detail Transaksi):** Filter status (*All, Pending, Confirmed, In Progress, Completed, Cancelled*). Kartu menampilkan Booking ID, nama toko & layanan, tanggal, total, **dua lencana terpisah** (*Booking Status* & *Payment Status*), dan tombol **Detail Transaksi**.
   - *Transaction Detail:* Timeline progres pemesanan & pembayaran visual (Pengajuan → Keputusan Vendor → Pembayaran DP & Verifikasi → Konfirmasi → Pelunasan & Verifikasi → Selesai).
   - *Payment & Proof Upload:* Menampilkan bank, nama pemilik, nomor rekening (snapshot dari transaksi + **tombol Salin Nomor Rekening**), nominal DP/pelunasan, tenggat waktu, dan unggah bukti transfer via *Android Photo Picker*.
5. **Profile Client:** Avatar monogram/foto, data akun, edit profil, pintasan *Saved* & *Bookings*, **Notifikasi**, **Pengaturan Tema (Sistem / Terang / Gelap)**, Pusat Bantuan/S&K/Privasi, tombol **Buka Toko Vendor**, dan *Logout* dengan dialog konfirmasi.

##### C. Halaman Penemuan & Pemesanan Client
- **Vendor Detail (Profil Toko):** Foto cover & logo toko, kategori, lokasi & Google Maps, tombol Favorit & Bagikan, tab **Overview • Services • Portfolio • Reviews**, jam operasional, dan kontak langsung.
- **Universal Service Detail:** Satu template fleksibel untuk **semua kategori vendor**: galeri foto, nama layanan, toko, kategori, deskripsi, harga & variasi paket, **spesifikasi kondisional berbasis kategori** (mis. Fotografer: durasi/jumlah foto/album; MUA: jumlah orang/touch-up; Catering: porsi/menu; Dekorasi: ukuran/material; Venue: kapasitas/durasi), status ketersediaan, kebijakan pembatalan, dan tombol **Booking** lengket di bawah.
- **Booking Bertahap (4 Langkah Jelas):**
  1. *Pilih Layanan & Paket* (nama toko, layanan, variasi paket/kuantitas, harga).
  2. *Availability Calendar & Detail Acara* (status tanggal: *Available / Unavailable / Pending / Booked / Selected*, pilih lokasi via **Map Picker** atau input manual, catatan khusus, kontak).
  3. *Ringkasan Biaya & Ketentuan* (rincian total, **perhitungan otomatis DP & pelunasan**, kebijakan pembatalan, checkbox persetujuan).
  4. *Kirim Permintaan* (validasi ulang tanggal agar bebas *double booking*, notifikasi lokal konfirmasi).

##### D. Pengalaman Vendor Studio (5 Tab Navigasi Bawah)
1. **Home (Vendor Dashboard):** Sapaan & **Store Selector** (aktif memilih 1 dari maks. 5 toko; seluruh metrik otomatis mengikuti toko aktif), ringkasan **Business Overview** (*Total, Pending, Active, Completed Booking*), **Payment Overview** (*Total Terverifikasi, DP Menunggu Verifikasi, Pelunasan Menunggu Verifikasi* dengan catatan eksplisit sebagai pencatatan transfer langsung), *Quick Actions* (*Tambah Layanan, Tambah Portofolio, Atur Jadwal, Lihat Pesanan*), dan *Aktivitas Terbaru*.
2. **Stores (Multi-Store Management — Maks. 5 Toko):** Daftar toko milik akun dengan indikator kuota (`X / 5 Toko`), form **Buat / Edit Toko** (nama, kategori utama, deskripsi, logo, cover, alamat, pin Google Maps, kontak, jam buka, **info rekening bank**, visibilitas publik/tersembunyi), dan tombol *Pratinjau Toko*.
3. **Catalog (Manajemen Layanan Universal):** CRUD penuh layanan untuk toko aktif (tambah, edit, hapus dengan konfirmasi, *publish/unpublish*), **form spesifikasi dinamis** mengikuti kategori toko, pengaturan harga & persentase DP, foto via *Android Photo Picker*. Tab/pintasan terpisah untuk **Portfolio Management** (foto karya + caption + kategori + urutkan, terpisah tegas dari katalog yang bisa dipesan) & **Availability Management** (tandai tanggal tersedia/tidak tersedia & lihat jadwal booking).
4. **Orders (Pesanan & Verifikasi Pembayaran):** Tab/filter status pesanan & antrean verifikasi pembayaran. Vendor melihat detail pelanggan, tanggal, lokasi, catatan, **bukti transfer**, dan menjalankan aksi bertahap dengan dialog konfirmasi: *Terima / Tolak Pesanan*, *Verifikasi / Tolak DP*, *Perbarui Progres (In Progress)*, *Verifikasi / Tolak Pelunasan*, dan *Tandai Selesai*.
5. **Profile Vendor:** Informasi akun, kelola toko & rekening bank, **Pengaturan Tema (Sistem / Terang / Gelap)**, preferensi notifikasi, Pusat Bantuan/S&K, tombol **Beralih ke Mode Client**, dan *Logout*.

##### E. Standar State & Interaksi (UX Profesional)
- **Loading:** Indikator progres / *shimmer-like* placeholder yang rapi.
- **Empty:** Ilustrasi editorial + judul + pesan singkat + CTA relevan (*Reset Filter*, *Jelajah Vendor*, *Tambah Layanan*, *Buat Toko Pertama*).
- **Error:** Tampilan error *in-screen* dengan ikon, penyebab yang jelas, dan tombol **Coba Lagi** (termasuk saat koneksi terputus).
- **Success & Konfirmasi:** Dialog konfirmasi standar untuk hapus data, batal booking, terima/tolak pesanan, verifikasi pembayaran, dan logout; snackbar/toast singkat untuk simpan data & salin rekening.

---

### 3. Key Product Decisions & Trade-Offs

- **Menggabungkan Pemisahan `BookingStatus` & `PaymentStatus`:**
  - *Chosen Approach:* Dua field & dua lencana terpisah (`PENDING / ACCEPTED / REJECTED / CONFIRMED / IN_PROGRESS / COMPLETED / CANCELLED` dan `UNPAID / DP_PENDING_VERIFICATION / DP_PAID / REMAINING_DUE / FINAL_PENDING_VERIFICATION / FULLY_PAID / PAYMENT_REJECTED`).
  - *Why:* Menghindari ambiguitas bisnis (misalnya booking sudah diterima tetapi DP belum diverifikasi) dan mencerminkan alur *direct bank transfer* nyata dengan akurat.
- **Memisahkan `Catalog`, `Portfolio`, dan `Inspiration`:**
  - *Chosen Approach:* Entitas layanan (`services`) hanya untuk item yang dapat dipesan lengkap dengan harga/DP; karya visual vendor disimpan di `portfolios` dan tampil sebagai *Trending Inspiration* di Home.
  - *Why:* Menjaga katalog tetap bersih sebagai etalase transaksi, sekaligus memberi sisi visual editorial seperti majalah pernikahan.
- **Satu Template Universal Service Detail & Form Spesifikasi Dinamis:**
  - *Chosen Approach:* Menggunakan map/daftar `specifications` berbasis kategori toko pada satu layout XML `ConstraintLayout`.
  - *Why:* Mendukung 10 kategori wedding (Fotografer, MUA, Catering, Dekorasi, Venue, dll.) tanpa membuat 10 Activity/layout terpisah.
- **Skema Snapshot Harga & Rekening di Transaksi:**
  - *Chosen Approach:* Menyalin `priceSnapshot`, `dpAmount`, `remainingAmount`, dan `bankSnapshot` saat booking dibuat/diterima.
  - *Why:* Perubahan harga paket atau nomor rekening vendor di kemudian hari tidak pernah merusak riwayat transaksi lama.
- **Menjaga Poin Rubrik 3.6–3.7 Tanpa Over-Engineering:**
  - *Chosen Approach:* Tetap memakai XML + Material 3 + ViewBinding + `ConstraintLayout` + Font Lokal (`Playfair Display` + `Inter`) + `sharedPreferences` untuk tema + `NotificationManager` lokal, tanpa menambahkan Hilt atau server push eksternal.
  - *Why:* Kode bersih, mudah dipresentasikan saat tanya jawab UAS, kompilasi cepat, dan 0 *hard-coded string*.

---

### 4. Technical Architecture & Data Strategy *(Technical Reference)*

#### Arsitektur Aplikasi & Aliran Data

```
┌─────────────────────────────────────────────────────────────────────────┐
│               MEHRAVA EDITORIAL DESIGN SYSTEM (Material 3)              │
│   Warm Ivory (#F6F3EF) ↔ Dark Obsidian (#14100E) • Mocha (#795C49)     │
│   Playfair Display + Inter (Local res/font) • ConstraintLayout (dp/sp)  │
│   ColorStateLists • Tinted Dual-Status Badges • 100% strings.xml        │
└────────────────────────────────────┬────────────────────────────────────┘
                                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                     PRESENTATION LAYER (XML + ViewModel)                │
│                                                                         │
│   Auth & Entry:  Splash → Onboarding (3 slide) → Login / Register       │
│                                                                         │
│  ┌────────────────────────────────┐  ┌───────────────────────────────┐  │
│  │     CLIENT MODULE (5 Tabs)     │  │   VENDOR STUDIO (5 Tabs)      │  │
│  │ • Home (Hero + Insp. + Cat.)   │  │ • Home (KPI + Store Selector) │  │
│  │ • Explore (Filter/Sort/View)   │  │ • Stores (Multi-Store ≤ 5)    │  │
│  │ • Saved (Vendor/Service/Insp.) │  │ • Catalog (+ Portfolio & Cal) │  │
│  │ • Bookings (History & Track)   │  │ • Orders (+ Verify Payment)   │  │
│  │ • Profile (+ Theme & Vendor)   │  │ • Profile (+ Bank & Switch)   │  │
│  └───────────────┬────────────────┘  └───────────────┬───────────────┘  │
│                  └─────────────────┬─────────────────┘                  │
│                                    ▼                                    │
│       Shared Flows: Vendor Detail • Universal Service Detail •          │
│       Stepped Booking & Calendar • Map Picker • Payment Proof •         │
│       Notification Center • Reusable Loading / Empty / Error Views      │
└────────────────────────────────────┬────────────────────────────────────┘
                                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                 DOMAIN RULES, VALIDATORS & DEVICE SERVICES              │
│  Booking & DP Calculator • Availability Double-Book Guard •             │
│  Dual Status State Machine • Store Quota Rule (≤ 5) •                   │
│  Form Validators (Auth/Store/Service/Booking/Payment) •                 │
│  ThemePreferenceManager • LocalNotificationHelper • ImageCompressor     │
└────────────────────────────────────┬────────────────────────────────────┘
                                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                   DATA & EXTERNAL INTEGRATIONS LAYER                    │
│  Repositories (Auth / Store / Service / Portfolio / Availability /      │
│                Favorite / Booking / Payment / Notification)             │
│   ├── Firebase Auth (Session Persisten & Reset Password)                │
│   ├── Cloud Firestore (Data Utama + Offline Persistence Cache)          │
│   ├── Image Storage Abstraction (Upload Foto & Bukti Transfer)          │
│   ├── Android Photo Picker (Zero-Permission)                            │
│   └── Google Maps SDK + FusedLocationProvider + Geocoder                │
└─────────────────────────────────────────────────────────────────────────┘
```

#### Skema Koleksi Cloud Firestore (Terpadu)

- **`users/{uid}`:** `uid`, `fullName`, `email`, `phone`, `photoUrl`, `role`, `hasVendorAccess`, `createdAt`.
- **`stores/{storeId}`:** `storeId`, `ownerId`, `name`, `category`, `description`, `logoUrl`, `coverUrl`, `address`, `latitude`, `longitude`, `contactPhone`, `operatingHours`, `bankName`, `bankAccountNumber`, `bankAccountHolder`, `isPublished`, `createdAt`, `updatedAt`.
- **`services/{serviceId}`:** `serviceId`, `storeId`, `vendorId`, `vendorName`, `name`, `category`, `price`, `pricingType`, `dpPercent`, `description`, `packages`, `specifications` (map dinamis per kategori), `imageUrl`, `location`, `capacity`, `cancellationPolicy`, `isActive`, `createdAt`, `updatedAt`.
- **`portfolios/{portfolioId}`:** `portfolioId`, `storeId`, `vendorId`, `category`, `mediaUrl`, `caption`, `sortOrder`, `createdAt`.
- **`availability/{availabilityId}`:** `availabilityId`, `storeId`, `serviceId`, `date` (`YYYY-MM-DD`), `status` (`AVAILABLE`/`UNAVAILABLE`/`PENDING`/`BOOKED`), `capacity`, `bookingId`.
- **`favorites/{favoriteId}`:** `favoriteId`, `userId`, `targetType` (`STORE`/`SERVICE`/`PORTFOLIO`), `targetId`, `collectionName`, `createdAt`.
- **`bookings/{bookingId}`:** `bookingId`, `clientId`, `clientName`, `vendorId`, `storeId`, `storeName`, `serviceId`, `serviceName`, `eventDate`, `eventLocation`, `note`, `priceSnapshot`, `dpAmount`, `remainingAmount`, `bankSnapshot`, `bookingStatus`, `paymentStatus`, `createdAt`, `updatedAt`.
- **`payments/{paymentId}`:** `paymentId`, `bookingId`, `clientId`, `vendorId`, `paymentType` (`DP`/`FINAL`), `amount`, `proofUrl`, `verificationStatus` (`PENDING`/`VERIFIED`/`REJECTED`), `note`, `submittedAt`, `verifiedAt`.
- **`notifications/{notificationId}`:** `notificationId`, `userId`, `category` (`BOOKING`/`PAYMENT`/`TRANSACTION`/`STORE`/`SYSTEM`), `title`, `body`, `targetId`, `isRead`, `createdAt`.

#### Interactive Component & State Mapping

| Flow / Kontrol | Aksi Pengguna | Respons UI, Validasi & State |
| :--- | :--- | :--- |
| Role Switcher (Profile) | Ketuk *Buka Toko Vendor* / *Mode Client* | Arahkan ke *Vendor Studio* (otomatis minta buat toko pertama bila belum punya) atau kembali ke *Client Home* |
| Store Selector (Vendor Home/Catalog) | Pilih 1 dari maks. 5 toko | Memperbarui `activeStoreId` di `ViewModel` → menyaring KPI, layanan, portofolio, kalender, & pesanan sesuai toko aktif |
| Create Store Form | Submit form toko baru | Validasi kuota `stores.size < 5`, kelengkapan rekening bank, & pin lokasi → simpan ke Firestore |
| Booking Calendar & DP | Pilih tanggal & kuantitas/paket | Cek bentrok di `availability` (blok tanggal *Unavailable/Booked*), hitung otomatis **DP** & **Pelunasan** |
| Upload Bukti Transfer | Pilih foto bukti & kirim | *Android Photo Picker* → kompresi → simpan URL ke `payments` → ubah `paymentStatus` ke *Pending Verification* (bukan *Paid*) |
| Verifikasi Pembayaran (Vendor) | Ketuk *Verifikasi* / *Tolak* | Dialog konfirmasi wajib → perbarui `payments`, `bookings.paymentStatus`, `bookings.bookingStatus` (*Confirmed* saat DP terverifikasi), & kirim notifikasi |
| List / Grid & Filter (Explore) | Ubah pencarian / filter / layout | `ServiceFilterUtils` memfilter seketika tanpa kehilangan posisi; tampilkan jumlah hasil atau *Empty State + Reset Filter* |
| Sakelar Tema (Profile) | Pilih *Sistem / Terang / Gelap* | Simpan ke preferensi lokal & terapkan `AppCompatDelegate.setDefaultNightMode` seketika |

#### Tahapan Implementasi (Bertahap & Teruji)

1. **Phase 1 — Foundation, Design System & Core Rules:** Pemasangan font lokal **Playfair Display** & **Inter**, aset visual editorial & ikon adaptif **MEHRAVA**, palet Light/Dark kontras tinggi, `strings.xml` terpusat, helper *ThemePreference* & *LocalNotification*, penghapusan `READ_MEDIA_IMAGES`, pembaruan `firestore.rules` (dengan panduan deploy ke proyek Firebase Anda).
2. **Phase 2 — Auth, Onboarding & Dual 5-Tab Navigation:** Splash cek sesi, Onboarding 3 slide (pertama kali), Login/Register modern, kerangka navigasi **5 tab Client** & **5 tab Vendor Studio** dengan `enableEdgeToEdge()` dan `WindowInsets`.
3. **Phase 3 — Client Marketplace & Discovery:** Home (Hero + 10 kategori + Featured + Trending Inspiration), Explore (filter/sort/list-grid toggle), Saved/Wishlist, Vendor Detail (tab *Overview/Services/Portfolio*), dan Universal Service Detail (spesifikasi dinamis + *sticky booking bar*).
4. **Phase 4 — Vendor Studio (Multi-Store, Catalog, Portfolio & Availability):** Vendor Home dengan *Store Selector* & KPI, manajemen Multi-Store (maks. 5 toko + rekening bank), CRUD Catalog dengan spesifikasi dinamis, manajemen Portfolio terpisah, dan manajemen Availability Calendar.
5. **Phase 5 — Stepped Booking, Direct Transfer & Dual-Status Tracking:** Alur Booking bertahap dengan kalkulasi DP/pelunasan & pencegahan *double booking*, unggah bukti transfer via *Photo Picker*, antrean verifikasi pembayaran Vendor, *Transaction Detail* dengan timeline visual, serta *Notification Center* + notifikasi lokal.
6. **Phase 6 — Hardening, Rotation Safety & Build Verification:** Pemeriksaan seluruh state *Loading/Empty/Error + Coba Lagi*, ketahanan rotasi layar, pengujian logika unit validator/kalkulator DP/filter, serta verifikasi kompilasi bersih melalui `compile_applet` agar siap rilis *signed APK*.
