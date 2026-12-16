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
**MEHRAVA** hadir sebagai solusi digital berbasis *mobile marketplace* di platform Android dengan konsep **Curated Wedding Atelier** (editorial, warm, confident, premium, dan kontemporer). Aplikasi ini membagi hak akses ke dalam dua peran utama (**Role-Based Access Control / RBAC**):
1. **Client (Pengguna Jasa):** Memudahkan calon pengantin mencari, memfilter, melihat detail lokasi via Google Maps, merencanakan anggaran (*Budget Planner*), dan memesan jasa pernikahan.
2. **Vendor (Penyedia Jasa):** Membantu bisnis vendor mengelola katalog paket (*CRUD*), mempromosikan portofolio dengan foto berkualitas tinggi, serta mengelola pesanan masuk (*Booking Management*) dan pelanggan (CRM).

---

## 2. Analisis Kebutuhan Perangkat Lunak

### 2.1 Kebutuhan Fungsional (Functional Requirements)
- **FR-01 (Autentikasi & Otorisasi):** Registrasi akun dengan pemilihan peran (`CLIENT` atau `VENDOR`), login email & password via Firebase Auth, serta penyimpanan sesi aktif otomatis.
- **FR-02 (Pencarian & Katalog):** Katalog layanan dalam *RecyclerView* dengan fitur pencarian teks (*SearchView*), filter kategori (*Photography, Decoration, Catering, Venue, dll*), dan pengurutan harga.
- **FR-03 (Peta & Lokasi):** Integrasi **Google Maps SDK** untuk menampilkan marker lokasi acara dan memilih titik koordinat secara interaktif.
- **FR-04 (Pemesanan / Booking):** Client dapat memilih tanggal acara (*Material DatePicker*), mengisi alamat lokasi, menambahkan catatan khusus, dan membuat pesanan berstatus `PENDING`.
- **FR-05 (Manajemen Katalog Vendor - CRUD):** Vendor dapat menambah, melihat, mengubah, dan menghapus layanan bisnisnya disertai unggah foto via Android Photo Picker.
- **FR-06 (Manajemen Status Pesanan):** Vendor dapat menerima (`ACCEPTED`), menolak (`REJECTED`), atau menyelesaikan (`COMPLETED`) pesanan. Client dapat membatalkan pesanan yang masih `PENDING`.
- **FR-07 (Integrasi Kontak WhatsApp Vendor):** Client dapat menghubungi vendor via WhatsApp dengan template pesan otomatis berbasis nama vendor, paket, harga, tanggal, dan lokasi acara tanpa menampilkan nomor HP/WhatsApp secara publik.
- **FR-08 (Standalone Budget Planner):** Fitur independen untuk menghitung total target anggaran, alokasi pengeluaran aktual per kategori, serta persentase alokasi.

---

## 3. Spesifikasi 7 Layar Utama & Resource Layout

### **1. C-01 — Customer Home / Discovery**
- **Struktur Layout:** Header logo Mehrava & ikon notifikasi ➔ Hero banner wedding photo "Find Your Perfect Wedding Inspiration" ➔ Search bar ➔ Kategori layanan horizontal (`ic_category_camera`, `ic_category_flower`, `ic_category_catering`, `ic_category_makeup`) ➔ Rekomendasi vendor ➔ Customer 5-destination bottom navigation.
- **Resource:** `fragment_client_home.xml`, `colors.xml` (`plum_800`, `ivory_50`), `menu_client_bottom_nav.xml`.

### **2. C-02 — Vendor Detail**
- **Struktur Layout:** Hero image vendor ➔ Tombol back, favorite & share ➔ Verification badge (`ic_verified_badge.xml`) ➔ Nama vendor & rating bintang (⭐ 4.9) ➔ Tab Tentang, Paket, Portofolio, Ulasan ➔ Sticky CTA "Hubungi via WhatsApp".
- **Resource:** `activity_service_detail.xml`, `bg_status_badge.xml`.

### **3. C-03 — WhatsApp Message Preview**
- **Struktur Layout:** Header Pesan ke Vendor ➔ Penjelasan template ➔ Ringkasan vendor & paket ➔ Tanggal & lokasi acara ➔ Text editor pesan ➔ Tombol Buka WhatsApp.
- **Resource:** `dialog_whatsapp_preview.xml`, `WhatsAppTemplateBuilder.kt`.

### **4. V-01 — Vendor Dashboard**
- **Struktur Layout:** Header plum (`bg_vendor_header_plum.xml`) ➔ Logo & identitas bisnis ➔ Status verifikasi ➔ KPI total booking ➔ Quick action Bisnis, Booking, Pelanggan, Analitik ➔ Grafik performa ➔ Vendor 5-destination bottom navigation.
- **Resource:** `fragment_vendor_dashboard.xml`, `menu_vendor_bottom_nav.xml`.

### **5. V-02 — Booking Management**
- **Struktur Layout:** Header Booking Management ➔ Ringkasan status ➔ Filter tab (Semua, Menunggu, Dikonfirmasi, Selesai) ➔ Search & filter ➔ List booking kartu pelanggan & status pill.
- **Resource:** `fragment_vendor_orders.xml`, `item_order_card.xml`.

### **6. C-04 — Budget Planner**
- **Struktur Layout:** Header Budget Planner ➔ Summary card total anggaran vs pengeluaran aktual ➔ Indicator persentase ➔ Rincian kategori pengeluaran ➔ Tombol "Atur Anggaran".
- **Resource:** `fragment_budget_planner.xml`, `BudgetViewModel.kt`.

### **7. C-05 — WhatsApp Handoff Result**
- **Struktur Layout:** Background plum ➔ Ikon verifikasi/link ➔ Judul "Lanjutkan di WhatsApp" ➔ Penjelasan petunjuk percakapan ➔ Tombol "Kembali ke Vendor".
- **Resource:** `dialog_whatsapp_handoff.xml`, `WhatsAppContactLauncher.kt`.

---

## 4. Pemodelan Rekayasa Perangkat Lunak (RPL)

### 4.1 Use Case Diagram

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
        UC10([Budget Planner Anggaran])
        
        %% Vendor Use Cases
        UC11([Dashboard Analitik Bisnis])
        UC12([CRUD Katalog Layanan & Foto])
        UC13([Pilih Titik Lokasi Peta])
        UC14([Kelola Booking Management])
        UC15([Terima / Tolak / Selesai Pesanan])
        
        %% Common Use Cases
        UC16([Kelola Profil & Logout])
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
    Client --> UC10
    Client --> UC16

    Vendor((Vendor)) --> UC1
    Vendor --> UC2
    Vendor --> UC11
    Vendor --> UC12
    Vendor --> UC13
    Vendor --> UC14
    Vendor --> UC15
    Vendor --> UC16
```

---

## 5. Kesimpulan & Status Build Final

Seluruh 7 layar spesifikasi visual, resource layout XML, sistem warna Mehrava Atelier (`plum_800`, `ivory_50`, `paper_0`), 5-destination bottom navigation, dan integrasi WhatsApp telah selesai dibangun dan teruji 100% bebas dari error.
