# EquipMate – Sistem Peminjaman Peralatan Kampus

**Kelompok 3 – KOM C**  
## 👥 Anggota Kelompok
1. David Morgan Neuron 251402048 
2. Salvario Demenico 251402080 
3. Zerlina Adelide Aqila 251402106 
4. Farah Al Faris Pane 251402130 
5. Deyoan Salsabila 251402133 

---

## 📌 EquipMate

**EquipMate** merupakan aplikasi sistem informasi peminjaman peralatan kampus yang dikembangkan untuk mempermudah proses pengelolaan inventaris dan transaksi peminjaman peralatan di lingkungan kampus.

Sistem ini dirancang untuk mengatasi permasalahan peminjaman peralatan yang sebelumnya dilakukan secara manual, seperti kesulitan mengetahui ketersediaan barang, kesalahan pencatatan, duplikasi data, serta kurang terorganisirnya riwayat peminjaman.

Melalui EquipMate, mahasiswa dapat melihat ketersediaan peralatan dan mengajukan peminjaman, sedangkan Admin (Staff Tata Usaha) dapat mengelola inventaris, memverifikasi pengajuan, memproses pengembalian, serta memantau riwayat peminjaman.

## 🎯 Tujuan Pengembangan

1. Mengelola data inventaris peralatan kampus secara terpusat.
2. Mempermudah mahasiswa dalam mencari dan mengajukan peminjaman peralatan.
3. Membantu Admin dalam memverifikasi pengajuan dan mengelola pengembalian.
4. Meminimalkan kesalahan pencatatan dan duplikasi data.
5. Menerapkan konsep Object-Oriented Programming (OOP) dalam pengembangan aplikasi.

## ⚙️ Fitur Sistem

### 1. Admin (Staff TU)

- Login ke sistem.
- Melihat ringkasan inventaris pada halaman beranda.
- Menambah, melihat, mengubah, dan menghapus data peralatan.
- Mengelola akun mahasiswa.
- Memverifikasi pengajuan peminjaman.
- Menyetujui atau menolak pengajuan disertai alasan penolakan.
- Memproses pengembalian peralatan.
- Melihat riwayat peminjaman.
- Melihat laporan peminjaman.

### 2. Mahasiswa (User)

- Login ke sistem.
- Melihat informasi inventaris dan ketersediaan peralatan.
- Melihat panduan peminjaman.
- Mencari peralatan berdasarkan nama.
- Mengajukan peminjaman peralatan.
- Melihat status pengajuan peminjaman.
- Melakukan pengembalian peralatan.
- Melihat riwayat peminjaman.

---

## 🔄 Alur Kerja Sistem (Flowchart)

EquipMate memiliki dua alur utama berdasarkan hak akses pengguna, yaitu Admin (Staff TU) dan Mahasiswa.

### 1. Flowchart Admin (Staff TU)

Alur Admin menggambarkan proses pengelolaan inventaris hingga pengembalian peralatan.

**Langkah-langkah:**

1. **Mulai:** Admin memulai proses penggunaan sistem.
2. **Login:** Admin memasukkan NIM dan password untuk masuk ke aplikasi.
3. **Validasi Akun:** Sistem memeriksa apakah akun telah terdaftar dan data login sesuai.
4. **Kelola Data Inventaris:** Admin mengelola data peralatan yang tersedia di kampus.
5. **Verifikasi Pengajuan:** Admin memeriksa permohonan peminjaman yang diajukan mahasiswa.
6. **Keputusan Pengajuan:** Sistem memproses keputusan Admin. Jika ditolak, Admin memberikan alasan penolakan. Jika disetujui, proses dilanjutkan.
7. **Proses Peminjaman:** Sistem mencatat transaksi peminjaman peralatan.
8. **Konfirmasi Pengembalian:** Admin mengonfirmasi pengembalian setelah mahasiswa menyerahkan peralatan.
9. **Selesai:** Sistem memperbarui status transaksi dan ketersediaan inventaris.

### 2. Flowchart Mahasiswa (User)

Alur Mahasiswa menggambarkan proses pencarian peralatan, pengajuan peminjaman, hingga pengembalian.

**Langkah-langkah:**

1. **Mulai:** Mahasiswa memulai proses penggunaan aplikasi.
2. **Login:** Mahasiswa memasukkan NIM dan password.
3. **Validasi Akun:** Sistem memeriksa akun dan kecocokan data login.
4. **Melihat Daftar Alat:** Mahasiswa melihat inventaris dan ketersediaan peralatan.
5. **Pengajuan Peminjaman:** Mahasiswa memilih peralatan, menentukan jumlah, tanggal peminjaman, tanggal pengembalian, serta tujuan peminjaman.
6. **Verifikasi Pengajuan:** Admin memeriksa permohonan peminjaman.
7. **Keputusan Pengajuan:** Jika pengajuan ditolak, mahasiswa dapat melihat alasan penolakan. Jika disetujui, mahasiswa dapat melanjutkan proses.
8. **Mengambil dan Menggunakan Alat:** Mahasiswa mengambil peralatan sesuai pengajuan yang telah disetujui.
9. **Mengembalikan Alat:** Mahasiswa menyerahkan peralatan kepada Staff TU.
10. **Melihat Riwayat:** Mahasiswa dapat melihat riwayat peminjaman dan pengajuan.
11. **Selesai:** Proses peminjaman berakhir setelah pengembalian diproses.

---

## 🛠️ Teknologi dan Konsep Pengembangan

EquipMate dikembangkan dengan menerapkan konsep Pemrograman Berorientasi Objek (Object-Oriented Programming).

Konsep OOP yang diterapkan di folder model meliputi:

- **Encapsulation:** Mengatur akses terhadap atribut dan metode dalam kelas (seluruh class yang ada di model).
- **Inheritance:** Memungkinkan suatu kelas mewarisi atribut dan metode dari kelas lain (terdapat di class user sebagai induk untuk class admin dan mahasiswa).
- **Polymorphism:** Memungkinkan penggunaan metode yang sama dengan implementasi berbeda (terdapat di user dan digunakan di admin dan mahasiswa (override getTipeAkun)).
- **Abstraction:** Menyederhanakan kompleksitas sistem dengan menyembunyikan detail implementasi (di implementasikan di user).

**Teknologi pengembangan:**
- Bahasa Pemrograman: Java
- Paradigma: Object-Oriented Programming (OOP)
- Antarmuka: Java Swing
- Database: MariaDB

---

## 📖 Penutup

EquipMate diharapkan dapat menjadi solusi untuk meningkatkan efektivitas pengelolaan inventaris dan peminjaman peralatan kampus. Dengan adanya sistem ini, proses peminjaman dan pengembalian dapat dilakukan secara lebih terstruktur, transparan, dan terdokumentasi dengan baik.

**Developed by KOM C – Kelompok 3**  
**Universitas Sumatera Utara | 2026/2027**
