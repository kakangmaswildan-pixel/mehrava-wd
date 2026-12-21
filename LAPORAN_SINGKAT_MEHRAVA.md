# LAPORAN SINGKAT APLIKASI MEHRAVA
**Repository:** [kakangmaswildan-pixel/mehrava-wd](https://github.com/kakangmaswildan-pixel/mehrava-wd)  
**Platform:** Android Native  
**Bahasa pemrograman:** Kotlin  
**Tanggal pemeriksaan repository:** 21 Desember 2026

## 1. Deskripsi Aplikasi

Mehrava adalah aplikasi *wedding marketplace* Android yang mempertemukan calon pengantin (customer/client) dengan penyedia jasa pernikahan (vendor). Aplikasi membantu pengguna menemukan layanan, melihat profil dan portofolio vendor, mengelola rencana anggaran, serta mengajukan dan memantau pemesanan.

Aplikasi menyediakan dua peran:
- **Customer/Client:** registrasi dan login, menjelajahi kategori dan layanan, melihat detail vendor, menyimpan favorit, mengajukan booking/quotation, mengelola pesanan, melihat informasi pembayaran, dan menggunakan Budget Planner.
- **Vendor:** mengelola profil/toko dan layanan, portofolio, ketersediaan, serta permintaan penawaran dan booking pelanggan.

Integrasi lokasi menggunakan Google Maps/Places. Implementasi autentikasi dan data menggunakan Firebase Authentication dan Cloud Firestore; kode juga memuat layanan Supabase Storage untuk pengelolaan berkas. Kontak WhatsApp digunakan untuk mengarahkan komunikasi eksternal dengan template pesan yang dapat ditinjau pengguna.

## 2. Desain UI (User Interface)

Antarmuka menggunakan pendekatan **Curated Wedding Atelier**: editorial, hangat, elegan, dan kontemporer. Resource warna dan tema terdapat di `app/src/main/res/values/colors.xml`, `themes.xml`, dan direktori `values-night` untuk tema gelap.

### Layar dan navigasi utama

| Area | Layar/komponen | Fungsi |
|---|---|---|
| Customer | Home / Discovery | Banner inspirasi, pencarian, kategori, dan rekomendasi vendor |
| Customer | Explore | Menjelajahi dan memfilter layanan/vendor |
| Customer | Detail layanan/vendor | Informasi toko, paket, harga, portofolio, lokasi, dan ulasan |
| Customer | Saved/Favorites | Menyimpan vendor atau layanan pilihan |
| Customer | Orders / Transaction Detail | Memantau status booking dan informasi pembayaran |
| Customer | Budget Planner | Mengatur target anggaran dan pengeluaran |
| Vendor | Dashboard | Ringkasan aktivitas bisnis |
| Vendor | Services / Stores | Mengelola toko dan katalog layanan |
| Vendor | Orders / Booking Management | Memproses pesanan dan status booking |
| Vendor | Profile | Mengelola informasi akun dan bisnis |

Navigasi customer dan vendor dipisahkan melalui menu bottom navigation masing-masing. Implementasi layout dapat ditelusuri pada direktori `app/src/main/res/layout/`, sedangkan logika layar berada di `app/src/main/java/com/mumtaziawildan/mehrava/ui/`.

## 3. Struktur Data — Cloud Firestore

Berdasarkan `firestore.rules`, aplikasi menggunakan koleksi berikut:

| Koleksi | Kegunaan / data utama |
|---|---|
| `users` | Profil pengguna, UID, email, role CLIENT/VENDOR, dan informasi onboarding vendor |
| `categories` | Master kategori layanan |
| `stores` | Profil toko/vendor, pemilik, kategori, lokasi, kontak, status publikasi, dan rating agregat |
| `services` | Paket/layanan, harga, detail paket, foto, lokasi, dan status aktif |
| `portfolios` | Dokumentasi hasil pekerjaan vendor |
| `availability` | Informasi ketersediaan vendor |
| `favorites` | Relasi pengguna dengan toko/layanan yang disimpan |
| `bookings` | Transaksi pemesanan customer terhadap layanan vendor |
| `payments` | Catatan pembayaran, nominal, bukti, dan status verifikasi |
| `vendorQuotations` | Permintaan dan penawaran harga dari vendor |
| `reviews` | Ulasan customer yang terkait dengan booking selesai |
| `notifications` | Notifikasi untuk pengguna |

### ERD konseptual

Diagram berikut menggambarkan hubungan logis antar-koleksi. Firestore adalah database NoSQL, sehingga relasi ini merupakan referensi konseptual dan sebagian data transaksi disimpan sebagai snapshot/denormalisasi.

```mermaid
erDiagram
    USERS ||--o{ STORES : owns
    CATEGORIES ||--o{ STORES : classifies
    STORES ||--o{ SERVICES : offers
    STORES ||--o{ PORTFOLIOS : showcases
    STORES ||--o{ AVAILABILITY : publishes
    USERS ||--o{ FAVORITES : saves
    STORES ||--o{ FAVORITES : favorited
    SERVICES ||--o{ BOOKINGS : ordered_as
    USERS ||--o{ BOOKINGS : creates_as_client
    STORES ||--o{ BOOKINGS : receives
    BOOKINGS ||--o{ PAYMENTS : has
    USERS ||--o{ VENDOR_QUOTATIONS : requests
    STORES ||--o{ VENDOR_QUOTATIONS : responds
    BOOKINGS ||--o| REVIEWS : reviewed_by
    USERS ||--o{ NOTIFICATIONS : receives

    USERS {
      string uid PK
      string fullName
      string email
      string role
      string phone
    }
    CATEGORIES {
      string categoryId PK
      string name
    }
    STORES {
      string storeId PK
      string ownerId FK
      string categoryId FK
      string name
      string city
      double latitude
      double longitude
      string status
    }
    SERVICES {
      string serviceId PK
      string storeId FK
      string name
      double price
      string status
    }
    PORTFOLIOS {
      string portfolioId PK
      string storeId FK
      string mediaUrl
    }
    AVAILABILITY {
      string availabilityId PK
      string storeId FK
      string date
      string status
    }
    FAVORITES {
      string favoriteId PK
      string userId FK
      string storeId FK
    }
    BOOKINGS {
      string bookingId PK
      string clientId FK
      string vendorId
      string storeId FK
      string serviceId FK
      string eventDate
      double servicePrice
      string status
      string paymentStatus
    }
    PAYMENTS {
      string paymentId PK
      string bookingId FK
      double amount
      string verificationStatus
    }
    VENDOR_QUOTATIONS {
      string quotationId PK
      string clientId FK
      string storeId FK
      double quotedPrice
      string status
    }
    REVIEWS {
      string reviewId PK
      string bookingId FK
      string storeId FK
      int rating
    }
    NOTIFICATIONS {
      string notificationId PK
      string userId FK
      string title
      bool isRead
    }
```

**Catatan:** Nama field pada beberapa koleksi dapat berbeda atau lebih lengkap dari atribut ringkas dalam diagram. Untuk implementasi, model Kotlin di `data/model/` dan aturan akses di `firestore.rules` menjadi acuan. Aturan Firestore menerapkan pembatasan akses berdasarkan autentikasi, pemilik data, serta peran/kapabilitas vendor.

## 4. Screenshot dan Referensi Visual

Repository saat diperiksa belum menyediakan kumpulan screenshot hasil aplikasi yang sedang berjalan (runtime screenshots). Repository menyediakan aset visual yang digunakan oleh UI, antara lain:

- [Hero wedding image](app/src/main/res/drawable/img_hero_wedding.jpg)
- [Onboarding editorial image](app/src/main/res/drawable/img_onboarding_editorial.jpg)
- [Service placeholder](app/src/main/res/drawable/img_service_placeholder.jpg)

Aset tersebut merupakan ilustrasi/asset antarmuka, **bukan tangkapan layar aplikasi**. Untuk memenuhi lampiran screenshot secara penuh, tambahkan screenshot aktual dari emulator/perangkat pada folder `docs/screenshots/`, misalnya:
1. `01-customer-home.png`
2. `02-explore-vendor.png`
3. `03-vendor-detail.png`
4. `04-booking-detail.png`
5. `05-budget-planner.png`
6. `06-vendor-dashboard.png`

## 5. Ringkasan

Mehrava merupakan aplikasi marketplace jasa pernikahan Android dengan dua jenis pengguna, fitur penemuan vendor, katalog layanan, pemesanan, pembayaran, ulasan, lokasi, dan perencanaan anggaran. Struktur data utamanya menggunakan koleksi Cloud Firestore dengan kontrol akses pada Firestore Security Rules. Desain UI dibangun menggunakan resource XML Android dan tema visual Mehrava.

**Catatan verifikasi implementasi:** dokumentasi rancangan menyebut alur komunikasi melalui WhatsApp, namun repository juga masih memiliki model dan komponen chat internal (misalnya `ChatRoom`, `ChatMessage`, dan `ChatRepository`). Pastikan keputusan fitur komunikasi final diselaraskan dengan implementasi sebelum penyerahan.
