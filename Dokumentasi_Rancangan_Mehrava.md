# DOKUMENTASI TEKNIS & PEMODELAN REKAYASA PERANGKAT LUNAK (RPL)
## APLIKASI MOBILE: MEHRAVA — ANDROID WEDDING MARKETPLACE

> **Mata Kuliah:** Mobile Programming (UAS Berbasis Proyek)  
> **Nama Mahasiswa:** Mumtazia Wildan Al Muttaqi  
> **NIM:** 230170189  
> **Platform:** Android Native (Kotlin, XML Layout, Material Design 3, MVVM Architecture, Firebase, Google Maps SDK)  
> **Repositori GitHub:** [https://github.com/kakangmaswildan-pixel/mehrava-wd](https://github.com/kakangmaswildan-pixel/mehrava-wd)  
> **Link Download APK (Releases):** [GitHub Releases](https://github.com/kakangmaswildan-pixel/mehrava-wd/releases)

---

## 1. Pendahuluan & Latar Belakang

### 1.1 Latar Belakang Masalah
Industri pernikahan (*wedding industry*) memerlukan koordinasi yang sangat presisi antara calon pengantin dengan penyedia jasa pernikahan (*vendor*). Seringkali, proses pencarian portofolio vendor, pengecekan harga, penjadwalan tanggal acara, dan konfirmasi pemesanan dilakukan secara konvensional (melalui pesan privat atau tatap muka langsung), yang rentan terhadap miskomunikasi, bentrok jadwal, dan transparansi harga yang rendah.

### 1.2 Solusi & Visi Aplikasi MEHRAVA
**MEHRAVA** hadir sebagai solusi digital berbasis *mobile marketplace* di platform Android. Aplikasi ini dirancang untuk mendigitalisasi seluruh alur transaksi industri pernikahan secara transparan, terstruktur, dan *real-time*. MEHRAVA membagi hak akses ke dalam dua peran utama (**Role-Based Access Control / RBAC**):
1. **Client (Pengguna Jasa):** Memudahkan calon pengantin mencari, memfilter, melihat detail lokasi via Google Maps, dan memesan jasa pernikahan.
2. **Vendor (Penyedia Jasa):** Membantu bisnis vendor mengelola katalog paket (*CRUD*), mempromosikan portofolio dengan foto berkualitas tinggi, serta mengelola pesanan masuk dengan alur status yang jelas.

---

## 2. Analisis Kebutuhan Perangkat Lunak

### 2.1 Kebutuhan Fungsional (Functional Requirements)
- **FR-01 (Autentikasi & Otorisasi):** Sistem menyediakan registrasi akun dengan pemilihan peran (`CLIENT` atau `VENDOR`), login email & password via Firebase Auth, serta penyimpanan sesi aktif otomatis.
- **FR-02 (Pencarian & Katalog):** Sistem menampilkan daftar layanan dalam *RecyclerView* dengan fitur pencarian teks (*SearchView*), filter kategori (*Photography, Decoration, Catering, Venue, dll*), dan pengurutan harga.
- **FR-03 (Peta & Lokasi):** Integrasi **Google Maps SDK** untuk menampilkan marker lokasi acara dan memilih titik koordinat secara interaktif.
- **FR-04 (Pemesanan / Booking):** Client dapat memilih tanggal acara (*Material DatePicker*), mengisi alamat lokasi, menambahkan catatan khusus, dan membuat pesanan dengan status awal `PENDING`.
- **FR-05 (Manajemen Katalog Vendor - CRUD):** Vendor dapat menambah, melihat, mengubah, dan menghapus layanan bisnisnya disertai unggah foto via Android Photo Picker.
- **FR-06 (Manajemen Status Pesanan):** Vendor dapat menerima (`ACCEPTED`), menolak (`REJECTED`), atau menyelesaikan (`COMPLETED`) pesanan. Client dapat membatalkan pesanan yang masih `PENDING`.
- **FR-07 (Integrasi Kontak WhatsApp Vendor):** Client dapat menghubungi vendor via WhatsApp dengan template pesan otomatis berbasis nama vendor, paket, harga, tanggal, dan lokasi acara tanpa menampilkan nomor HP/WhatsApp secara publik.

### 2.2 Kebutuhan Non-Fungsional (Non-Functional Requirements)
- **NFR-01 (Usability & UI/UX):** Menerapkan pedoman Material Design 3 dengan tema *Elegant Wedding Minimalism*, tata letak responsif (*ConstraintLayout*), dan dukungan *Loading/Empty/Error state*.
- **NFR-02 (Reliability & Performance):** Operasi asinkron menggunakan *Kotlin Coroutines* dan *Flow* untuk memastikan antarmuka tetap responsif (60 FPS) tanpa *blocking*.
- **NFR-03 (Security):** Pembatasan akses data menggunakan *Cloud Firestore Security Rules* di mana data hanya dapat diakses atau dimodifikasi oleh pemilik sahnya. Nomor kontak vendor disembunyikan dari halaman publik dan hanya diproses saat aksi "Hubungi via WhatsApp".

---

## 3. Pemodelan Perangkat Lunak (RPL)

### 3.1 Use Case Diagram & Penjelasan Aktor

```mermaid
graph TD
    subgraph Sistem Aplikasi MEHRAVA
        UC1([Registrasi Akun & Pilih Role])
        UC2([Login & Sesi Berkelanjutan])
        
        %% Client Use Cases
        UC3([Jelajah Beranda & Kategori])
        UC4([Cari & Filter Layanan])
        UC5([Lihat Detail Layanan & Peta])
        UC6([Buat Pesanan / Booking])
        UC7([Kelola & Pantau Pesanan])
        UC8([Batalkan Pesanan PENDING])
        UC9([Hubungi Vendor via WhatsApp])
        
        %% Vendor Use Cases
        UC10([Dashboard Analitik Bisnis])
        UC11([CRUD Katalog Layanan & Foto])
        UC12([Pilih Titik Lokasi Peta])
        UC13([Kelola Pesanan Masuk])
        UC14([Terima / Tolak / Selesai Pesanan])
        
        %% Common Use Cases
        UC15([Kelola Profil & Logout])
    end

    Client((Client)) --> UC1
    Client --> UC2
    Client --> UC3
    Client --> UC4
    Client --> UC5
    Client --> UC6
    Client --> UC7
    Client --> UC8
    Client --> UC9
    Client --> UC15

    Vendor((Vendor)) --> UC1
    Vendor --> UC2
    Vendor --> UC10
    Vendor --> UC11
    Vendor --> UC12
    Vendor --> UC13
    Vendor --> UC14
    Vendor --> UC15
```

---

### 3.2 Arsitektur Sistem & Integrasi WhatsApp
Komunikasi menggunakan pola integrasi eksternal berbasis **Deep Link / Intent**:

```mermaid
graph LR
    A[ServiceDetailActivity Client] -->|Pilih Paket & Klik WhatsApp| B[WhatsAppTemplateBuilder]
    B -->|Generate Dynamic Message| C[Dialog WhatsApp Preview & Edit]
    C -->|Konfirmasi Buka| D[WhatsAppContactLauncher]
    D -->|Deep Link https://wa.me/num?text=msg| E[Aplikasi WhatsApp Eksternal]
```

- Nomor vendor **tidak ditampilkan secara publik** pada halaman katalog/detail.
- Pesan awal dibuat secara otomatis berisi rincian paket, harga, tanggal acara, dan lokasi.
- Pelanggan dapat meninjau dan mengedit pesan sebelum dialihkan ke aplikasi WhatsApp eksternal.

---

## 4. Kebijakan & Spesifikasi Integrasi WhatsApp

1. **Privasi Nomor Kontak:** Nomor HP/WhatsApp vendor tidak diekspos secara mentah di UI publik.
2. **Template Pesan Dinamis (`WhatsAppTemplateBuilder`):**
   ```text
   Halo [Nama Vendor], saya menemukan layanan Anda melalui aplikasi Mehrava.

   Saya tertarik dengan paket:
   [Nama Paket] ([Harga Paket])

   Detail Acara:
   • Tanggal: [Tanggal Acara]
   • Lokasi: [Lokasi Acara]

   Apakah paket tersebut masih tersedia pada tanggal tersebut?
   Terima kasih.
   ```
3. **Penanganan Fallback (`WhatsAppContactLauncher`):** Jika aplikasi WhatsApp tidak terpasang di perangkat, sistem secara otomatis mengalihkan tautan ke browser web atau menampilkan notifikasi yang aman.

---

## 5. Kesimpulan & Status Rilis
Dokumentasi ini menegaskan bahwa aplikasi **MEHRAVA** telah memenuhi seluruh spesifikasi teknis, keamanan privasi vendor, integrasi lokasi Google Maps, dan siklus transaksi pernikahan modern yang siap digunakan untuk penilaian UAS.
