# Rencana Pematangan Sistem Marketplace & Penyempurnaan Desain Mehrava

Rencana revisi ini memfokuskan pengembangan **Mehrava** sepenuhnya pada **pematangan sistem marketplace pernikahan** (mengadaptasi modul transaksi, penawaran kustom, penemuan vendor, ulasan terverifikasi, dan panel bisnis vendor dari panduan *EmizenTech Wedding Planning App Development*) serta **penyelarasan desain visual *Clean White & Champagne Gold*** di seluruh layar yang tersisa—**tanpa modul Wedding Planner**.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> Seluruh komponen *Wedding Planner* (tab Planner, Countdown, Checklist, Budget Tracker, Daftar Tamu & RSVP) telah dihapus sepenuhnya dari rencana ini sesuai arahan Anda.

- **Keputusan Terkonfirmasi — Fokus Penuh pada Marketplace & Tampilan**: Mempertahankan **4 tab ringkas Client** (`Home`, `Jelajah`, `Pesanan`, `Profil`) dan **5 tab Vendor Studio** (`Dashboard`, `Toko`, `Katalog`, `Pesanan`, `Profil`), lalu memaksimalkan kualitas alur jual-beli, negosiasi penawaran, verifikasi transaksi, dan keseragaman visual di setiap layar.
- **Keputusan Terkonfirmasi — Standar Visual & Teknis**: Seluruh pembaruan tetap memakai **XML Material 3** dengan estetika **Minimalis Putih Bersih dan Aksen Emas** (*Clean White & Champagne Gold* pada mode terang, serta *Obsidian & Soft Gold* pada mode gelap).
- **Rekomendasi Pilar Pematangan (Siap Dikonfirmasi Saat Eksekusi)**:
  - *Sistem Penawaran Kustom (Lead & Custom Quotation)*: Mengubah diskusi paket fleksibel dari sekadar chat lepas menjadi permintaan penawaran terstruktur yang bisa langsung dikonversi menjadi pesanan resmi.
  - *Peningkatan Kepercayaan & Transaksi*: Menambahkan filter rating & chip filter aktif di `Jelajah`, dialog nomor referensi saat unggah bukti transfer, alasan penolakan yang jelas, serta *deep-link* langsung dari daftar Notifikasi ke detail transaksi/penawaran terkait.

---

## 1. Overview & Core Concept

### What It Does
Menyempurnakan seluruh siklus transaksi marketplace Mehrava dari hulu ke hilir: calon pengantin lebih cepat menemukan vendor tepercaya lewat filter rating dan indikator promo yang rapi, dapat meminta penawaran paket kustom bila butuh penyesuaian harga, melihat kepastian ketersediaan tanggal sebelum memesan, mengirim bukti transfer lengkap dengan nomor referensi, dan langsung melompat ke transaksi terkait lewat notifikasi. Di sisi mitra, Vendor Studio ditingkatkan menjadi pusat pengelolaan prospek penawaran, verifikasi pembayaran yang transparan, serta ringkasan performa toko yang jernih.

### Target Audience / Persona
- **Calon Pengantin (Client)**: Pengguna yang ingin mencari, membandingkan kredibilitas, menegosiasikan paket fleksibel, dan menyelesaikan pembayaran DP maupun pelunasan dengan rasa aman serta tampilan yang tenang dan tidak membingungkan.
- **Vendor Pernikahan (Store Owner)**: Pemilik satu toko terverifikasi yang membutuhkan manajemen prospek penawaran, kontrol jadwal kosong, verifikasi transfer yang akurat, dan tampilan katalog yang profesional.

### Key Value
Mengubah marketplace dari sekadar daftar katalog statis menjadi **platform transaksi yang matang, terpercaya, dan seragam secara visual**—menghilangkan celah miskomunikasi harga kustom, kebingungan status pembayaran, serta ketidaksesuaian gaya antarmuka antarhalaman.

---

## 2. User Experience & Visual Design

### Key User Flows

```
┌────────────────────────────────────────────────────────────────────────────┐
│                   ALUR MARKETPLACE CLIENT (4 TAB TETAP)                    │
│    [Home] ────────── [Jelajah] ────────── [Pesanan] ────────── [Profil]    │
└──────┬───────────────────┬────────────────────┬────────────────────┬───────┘
       │                   │                    │                    │
       ▼                   ▼                    ▼                    ▼
   Pintasan            Cari & Saring       Filter Status &     Penawaran Saya,
   Tersimpan,          Rating / Harga /    Timeline 5 Tahap    Tersimpan &
   Promo &             Lokasi + Chip       + Referensi Bukti   Kelola Akun
   Notifikasi          Filter Aktif        Transfer & Ulasan   (Client / Vendor)
```

1. **Penemuan Vendor & Katalog Lebih Cerdas (`Home` & `Jelajah`)**:
   - Di halaman **Jelajah**, pengguna dapat memfilter berdasarkan **Rating Minimum** (*Semua*, *4.0+*, *4.5+*) serta mengurutkan berdasarkan **Rating Tertinggi** di samping harga, terbaru, dan nama.
   - Tepat di bawah kotak pencarian, muncul **deretan chip filter aktif** (*Kategori*, *Lokasi*, *Rentang Harga*, *Rating*) dengan tombol silang agar filter bisa dilepas dalam satu ketukan tanpa membuka ulang sheet filter.
   - Kartu layanan dan kartu vendor menampilkan **lencana rating bintang, jumlah ulasan, kota, dan badge promo** secara proporsional tanpa memadati judul paket.

2. **Alur Penawaran Kustom (*Lead & Custom Quotation*)**:
   - Pada halaman **Detail Vendor** dan **Detail Katalog**, klien melihat opsi **"Minta Penawaran Kustom"** (*Request Quote*) selain tombol pesan standar dan WhatsApp CS.
   - Klien mengisi tanggal acara, lokasi, estimasi jumlah tamu, rentang anggaran, dan catatan kebutuhan.
   - Permintaan masuk ke **Vendor Studio** (kartu ringkasan Prospek di Dashboard & layar kelola Penawaran). Vendor meninjau kebutuhan dan jadwal, lalu mengirim **Penawaran Resmi** (nominal harga sepakat, persentase DP, serta catatan paket).
   - Klien mendapat notifikasi; setelah menyetujui penawaran, tombol **"Lanjut Pesan dengan Harga Ini"** membuka halaman Booking dengan harga negosiasi, persentase DP, tanggal, dan lokasi terisi otomatis.

3. **Pemesanan Aman, Bukti Transfer Terstruktur & Deep-Link Notifikasi**:
   - Pada alur **Booking**, pemilihan tanggal langsung memeriksa tanggal terblokir/terisi milik vendor dan menampilkan umpan balik instan sebelum klien menekan kirim pesanan.
   - Pada **Detail Transaksi**, saat klien mengunggah bukti transfer DP atau pelunasan, muncul *bottom sheet* konfirmasi berisi **pratinjau foto bukti**, kolom opsional **Nomor Referensi / Bank Pengirim**, dan **Catatan Transfer** agar vendor lebih mudah memverifikasi mutasi rekening.
   - Saat vendor menolak pesanan atau bukti transfer, muncul dialog alasan penolakan terstruktur yang langsung terlihat rapi di kartu status milik klien.
   - Mengetuk item di halaman **Notifikasi** langsung mengarahkan pengguna ke layar tujuan (*Detail Transaksi*, *Daftar/Detail Penawaran*, atau *Detail Vendor*), bukan sekadar menandai dibaca.

4. **Penguatan Vendor Studio (`Dashboard`, `Toko`, `Katalog`, `Pesanan`)**:
   - **Dashboard Vendor Studio** menampilkan ringkasan metrik yang seimbang: *Prospek Menunggu*, *Pesanan Perlu Tindakan*, *Pesanan Aktif*, *Pesanan Selesai*, dan *Total Pembayaran Terverifikasi*, disertai pintasan cepat ke kelola katalog, galeri, jadwal, dan penawaran masuk.
   - Seluruh pengisian profil toko (aturan 1 akun = 1 toko vendor + 1 profil client tetap terjaga), form katalog, dan galeri portofolio tetap tersinkron penuh ke tampilan sisi client.

### Visual Identity & Theme
- **Aesthetic Direction**: Menyeragamkan seluruh layar marketplace dengan identitas **Minimalis Putih Bersih dan Aksen Emas** (*Clean White & Champagne Gold*) di mode terang serta *Obsidian & Soft Gold* di mode gelap memakai komponen **XML Material 3**.
- **Color Tokens & Contrast**:
  - Latar utama `#FAF9F6`, permukaan kartu `#FFFFFF` dengan garis tepi tipis `1dp` (`#EAE4DA`), area penunjang lembut `#F4F1EA`, dan aksen utama *Champagne Gold* `#B08D46` (mode gelap: `#121110`, `#1B1917`, `#2D2924`, `#DEC088`).
  - Penyeragaman warna status (*Menunggu*, *Diterima/Terverifikasi*, *Diproses*, *Ditolak/Batal*) di kartu pesanan, chip filter status, dan banner peringatan dengan rasio kontras teks yang nyaman dibaca pada mode terang maupun gelap.
- **Typography & Hierarchy**:
  - Mempertahankan pasangan **Playfair Display** untuk tajuk halaman, nama toko, judul seksi editorial, dan nominal harga utama, bersama **Inter** untuk label metadata, chip filter, formulir, rincian pembayaran, dan tombol aksi.
- **Component Styling & Layout**:
  - **Audit & Harmonisasi Seluruh Layar Tersisa**:
    - *Kartu Pesanan & Daftar Pesanan*: Merapikan tata letak kode transaksi, nama paket, jadwal acara, sepasang lencana status booking & pembayaran, serta bar tombol aksi agar tetap lega di layar sempit, ditambah deretan *quick filter chips* status di atas daftar pesanan.
    - *Detail Transaksi & Form Booking*: Memperjelas stepper progres 5 langkah, menyempurnakan kartu salin rekening bank vendor dengan jarak baris yang lapang, dan menata kartu ringkasan biaya secara rata kiri-kanan (*tabular clarity*).
    - *Vendor Studio & Form Input*: Menyeragamkan seluruh kartu KPI di Dashboard agar konsisten memakai gaya *flat hairline* (`1dp` border halus tanpa ketimpangan stroke), serta memperhalus kartu login/registrasi dan form toko/katalog agar bersih, terstruktur, dan mudah dipindai.
    - *Target Sentuh & Insets*: Seluruh chip filter, tombol ikon header, tombol salin rekening, dan aksi cepat memenuhi batas minimal `48dp` serta menghormati area aman *edge-to-edge* perangkat.

### Interactive Feedback & Motion
- Transisi halus saat chip filter aktif ditambah/dilepas atau saat tab status pesanan berganti.
- Pratinjau gambar langsung pada pengunggahan bukti transfer dan indikator pemuatan yang jelas saat mengonfirmasi aksi transaksi.
- *Empty State* dan *Error State* dengan ilustrasi/ikon bersih serta tombol aksi pemulihan (*Reset Filter*, *Coba Lagi*, *Buat Penawaran*) di seluruh daftar marketplace.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1 — Menjaga 4 Tab Client & Menghilangkan Tab Tambahan**
  - *Chosen Approach*: Mempertahankan 4 tab navigasi bawah (`Home`, `Jelajah`, `Pesanan`, `Profil`); akses **Penawaran Kustom Saya** diletakkan strategis di halaman `Profil` (bersama `Tersimpan`) dan sebagai tautan/kartu kontekstual di `Detail Vendor`.
  - *Why*: Menjaga navigasi bawah tetap sangat ringan, sederhana, dan fokus pada penemuan vendor hingga pelacakan pesanan tanpa menambah beban kognitif.
  - *Alternatives Considered*: Menambah tab ke-5 khusus Penawaran atau Planner dilewati agar pengalaman pengguna tetap minimalis.

- **Decision 2 — Negosiasi Lewat Penawaran Terstruktur + WhatsApp CS (Tanpa Server Chat Real-Time Terpisah)**
  - *Chosen Approach*: Mengombinasikan alur **Custom Quotation** terstruktur di dalam aplikasi dengan tombol langsung ke **WhatsApp CS Vendor** yang sudah terintegrasi.
  - *Why*: Memberikan rekam jejak harga sepakat, DP%, dan tanggal acara yang aman di dalam database untuk dikonversi ke pesanan resmi, sambil tetap memanfaatkan WhatsApp untuk komunikasi instan sehari-hari yang akrab bagi pengantin dan vendor di Indonesia.
  - *Alternatives Considered*: Membangun sistem chat bebas pesan teks internal penuh membutuhkan pemeliharaan notifikasi *real-time* ganda dan berisiko memecah percakapan vendor yang umumnya aktif di WhatsApp.

- **Decision 3 — Mempertajam Audit Verifikasi Transfer Langsung**
  - *Chosen Approach*: Memperkuat alur transfer rekening langsung milik vendor melalui dialog **Nomor Referensi & Catatan Transfer** di sisi client serta **Alasan Penolakan** terstruktur di sisi vendor.
  - *Why*: Mengurangi kesalahan verifikasi manual ketika beberapa pesanan masuk berdekatan sekaligus menjaga prinsip pembayaran langsung ke rekening vendor tanpa biaya perantara tambahan.
  - *Alternatives Considered*: Integrasi *payment gateway* pihak ketiga dilewati pada tahap ini karena membutuhkan perjanjian *merchant settlement* dan komisi platform.

- **Decision 4 — Penyeragaman Visual Bertahap pada XML Material 3**
  - *Chosen Approach*: Mengaudit dan menyelaraskan seluruh layout XML yang ada (Pesanan, Transaksi, Booking, Filter, Auth, Vendor Studio) ke satu standar token warna, radius, border `1dp`, dan spasi yang seragam.
  - *Why*: Menghadirkan tampilan premium yang konsisten dari layar pembuka hingga transaksi selesai tanpa risiko regresi migrasi arsitektur ke framework UI lain.
  - *Alternatives Considered*: Penulisan ulang parsial ke Jetpack Compose tidak dipilih sesuai kesepakatan mempertahankan XML Material 3 penuh.

---

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

### Architecture & Component Diagram

```
┌────────────────────────────────────────────────────────────────────────────┐
│                        PRESENTATION LAYER (MVVM + XML M3)                  │
│                                                                            │
│  ┌──────────────────────────────────┐  ┌────────────────────────────────┐  │
│  │        CLIENT (4 BOTTOM TABS)    │  │       VENDOR STUDIO (5 TABS)   │  │
│  │ Home │ Jelajah │ Pesanan │ Profil│  │ Dashboard│Toko│Katalog│Pesanan │  │
│  └────────────┬───────────────┬─────┘  └──────────┬─────────────────────┘  │
│               │               │                   │                        │
│  ┌────────────▼───────┐  ┌────▼────────────┐  ┌───▼──────────────────────┐ │
│  │ Discovery & Detail │  │ Transaksi & Quote│  │ Leads, Katalog & Verif  │ │
│  │ - Filter Rating &  │  │ - Request Quote  │  │ - Daftar Prospek Masuk  │ │
│  │   Active Chips     │  │ - Pre-filled     │  │ - Kirim Harga & DP%     │ │
│  │ - Store & Service  │  │   Booking        │  │ - Dialog Alasan Tolak   │ │
│  │   Cards + Promo    │  │ - Dialog Bukti   │  │ - Notif Deep-Link       │ │
│  └────────────┬───────┘  │   Transfer + Ref │  └───┬──────────────────────┘ │
│               │          └────────┬────────┘      │                        │
│               ▼                   ▼               ▼                        │
│     MarketplaceViewModel   BookingViewModel   QuotationViewModel           │
└───────────────┬───────────────────┬───────────────┬────────────────────────┘
                │                   │               │
┌───────────────▼───────────────────▼───────────────▼────────────────────────┐
│                          DATA & SECURITY LAYER                             │
│                                                                            │
│  MarketplaceRepository     BookingRepository       QuotationRepository     │
│  (Filter Rating & Query)  (Proof Ref & Reject)   (Lead -> Booking Flow)    │
│               │                   │                       │                │
│               └───────────────────┼───────────────────────┘                │
│                                   ▼                                        │
│            Cloud Firestore (Database: mehrava-wd + Auth Gate)              │
│  ┌────────────────┬────────────────────┬───────────────┬────────────────┐  │
│  │vendorQuotations│ bookings & payments│ notifications │ stores/services│  │
│  │ (clientId &    │ (+ proofRef / note │ (+ targetType │ (+ ratingAvg & │  │
│  │  vendorId)     │  & rejectReason)   │  & targetId)  │  availability) │  │
│  └────────────────┴────────────────────┴───────────────┴────────────────┘  │
└────────────────────────────────────────────────────────────────────────────┘
```

### Data Model & State
Seluruh entitas memakai model Kotlin aman-null (`@Keep`, `@IgnoreExtraProperties`, nilai default lengkap, serta timestamp server/konsisten) dengan aturan keamanan ketat di Cloud Firestore:

1. **VendorQuotation** (koleksi baru `vendorQuotations`)
   - Menyimpan: `quotationId`, `storeId`, `storeName`, `serviceId` (opsional bila tanya ke toko umum), `serviceName`, `clientId`, `clientName`, `vendorId`, `eventDate`, `eventLocation`, `guestEstimate`, `budgetEstimate`, `clientRequirements`, `quotedPrice`, `quotedDpPercent`, `vendorNotes`, `status` (`REQUESTED`, `QUOTED`, `ACCEPTED`, `DECLINED`, `CONVERTED`), `convertedBookingId`, `createdAt`, `updatedAt`.
   - Aturan akses: Hanya `clientId` atau `vendorId` yang terhubung yang boleh membaca; klien hanya membuat (`REQUESTED`) dan merespons (`ACCEPTED`/`DECLINED`/`CONVERTED`), sementara vendor hanya memberi penawaran (`QUOTED`/`DECLINED`) dengan validasi nominal serta persentase DP `0..100`.
2. **Pembaruan Model Transaksi & Bukti Pembayaran (`Booking` & `PaymentRecord`)**
   - Melengkapi unggahan bukti transfer agar kolom `referenceNumber` dan `note` benar-benar terisi dari dialog konfirmasi, serta memastikan `statusReason` / alasan penolakan dari vendor tampil konsisten di detail pesanan.
3. **Pembaruan Routing Notifikasi (`AppNotification`)**
   - Memanfaatkan/menstandardisasi metadata `referenceId` + `category` (transaksi, penawaran, toko) sehingga layar Notifikasi dapat memetakan setiap klik ke halaman tujuan yang akurat.
4. **Filter & Utilitas Discovery (`ExploreFilterState`)**
   - Menambahkan parameter `minRating` (`0.0`, `4.0`, `4.5`) serta opsi urut `RATING_HIGH` pada utilitas penyaringan layanan & toko yang dapat diuji lewat unit test lokal.

### Interactive Component & State Mapping
- **Bar Pencarian & Filter `Jelajah`**: Perubahan teks pencarian, chip mode (*Layanan* / *Vendor*), pilihan sheet filter (*Urutkan*, *Kategori*, *Lokasi*, *Harga*, *Rating Minimum*), dan klik silang pada chip filter aktif memicu pembaruan hasil seketika serta menyinkronkan angka lencana filter.
- **Formulir Permintaan Penawaran & Respon Vendor**: Validasi tanggal acara (minimal hari ini/mengikuti *lead time* vendor), lokasi, dan deskripsi kebutuhan sebelum menulis `REQUESTED`; ketika vendor mengirim nominal & DP% (`QUOTED`), notifikasi otomatis dikirim ke klien.
- **Konversi Penawaran ke Booking**: Saat klien menekan **"Lanjut ke Pemesanan"** pada penawaran berstatus `QUOTED`/`ACCEPTED`, layar Booking menerima parameter penawaran (*quotedPrice*, *dpPercent*, *eventDate*, *eventLocation*, *quotationId*), lalu setelah booking berhasil dibuat, status penawaran ditandai `CONVERTED` beserta `convertedBookingId`.
- **Dialog Bukti Transfer & Penolakan Vendor**: Pemilihan foto bukti transfer melalui Android Photo Picker membuka dialog ringkas berpratinjau untuk memasukkan nomor referensi & catatan sebelum unggah; di pihak vendor, tombol tolak membuka dialog isian alasan wajib sebelum mengubah status menjadi ditolak.
- **Deep-Link Notifikasi**: Ketukan item menandai notifikasi terbaca secara optimistik lalu menavigasi sesuai tipe referensi (*Booking* -> Detail Transaksi, *Quotation* -> Daftar/Detail Penawaran, *Store* -> Detail Vendor).

### Key Sequences & Integrations

```
[Client: Detail Vendor/Katalog] ──(Minta Penawaran Kustom)──▶ [vendorQuotations: REQUESTED]
                                                                       │
[Vendor Studio: Dashboard/Prospek] ◀──(Badge + Notifikasi)─────────────┘
         │
         ├──(Kirim Nominal & DP%)──▶ [vendorQuotations: QUOTED + Notif Client]
                                              │
[Client: Notif / Penawaran Saya] ◀────────────┘
         │
         ├──(Setujui & Pesan)──▶ [BookingActivity (Pre-filled + Cek Jadwal)]
                                              │
                                              ▼
                       [bookings + payments (Ref Transfer & Verifikasi)]
```

- **Keamanan Aturan Firestore & Pengujian**: Setiap perubahan pada `firestore.rules` dipasangkan dengan skrip uji rules lokal menggunakan emulator Firestore serta audit kesesuaian field 1:1 antara kode Kotlin dan aturan keamanan sebelum aturan disebar (*deploy*).
- **Verifikasi Kualitas**: Seluruh komponen UI menjaga kompatibilitas Mode Terang/Gelap, standar `48dp` target sentuh, string di `strings.xml`, serta lolos kompilasi dan pengujian unit lokal (`ServiceFilterUtils`, validasi transaksi/penawaran) pada akhir implementasi.
