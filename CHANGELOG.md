# Jam - Changelog

## 1.5 (versionCode 6)
- Layout tetap untuk item yang diletakkan di "Dekat stopwatch": satu baris tepat di atas stopwatch, berisi jam digital di atas tanggal (kiri) dan baterai di kanan. Lebar baris sejajar dengan bar stopwatch; kalau panjang bar diatur manual, baris ikut panjang yang sama.
- Ukuran jam digital, tanggal, dan baterai tetap diatur lewat slider yang sudah ada.
- Pilihan letak "Baris bawah" diganti nama menjadi "Dekat stopwatch". Pilihan urutan dan perataan baris dihapus karena layout kini tetap. Pengaturan lama tetap terbaca.
- Panjang bar stopwatch samping tidak lagi dikurangi tinggi baris.
- Pratinjau mini ikut menampilkan baris tersebut.
- Bawaan tetap sama seperti sebelumnya (semua item di dalam jam).
- Diubah: JamWidget.kt, ConfigActivity.kt, widget_jam.xml, CHANGELOG.md, build.gradle.kts.

## 1.4 (versionCode 5)
- Letak jam digital, tanggal, dan baterai bisa dipilih sendiri-sendiri: Dalam jam (bawaan, seperti 1.3), Baris bawah, atau Sembunyi.
- Baris bawah: satu baris selebar widget, di bawah stopwatch dan di bawah bar samping. Urutan item 6 pilihan (bawaan Tanggal, Jam, Baterai, jadi baterai di ujung) dan perataan Tersebar (ruang kosong dibagi rata) atau Rapat di tengah. Ukuran teks memakai slider yang sudah ada. Slider "Posisi teks" hanya berlaku untuk item yang di dalam jam.
- Ring baterai: busur terisi dari jam 12 searah jarum jam sesuai persen. Tampilan: Teks saja (bawaan), Angka di dalam ring, Ring di samping teks, atau Ring saja. Pengaturan: ukuran, ketebalan, ujung bulat/datar, warna terisi (bawaan mengikuti warna baterai), warna jalur kosong, batas dan warna baterai rendah (bawaan 20%, merah), dan warna ring saat mengisi daya (bawaan hijau, dengan petir di mode Ring saja dan di teks samping ring).
- Panjang bar stopwatch samping memperhitungkan tinggi baris bawah, jadi tidak melebihi baris utama.
- Pratinjau mini ikut menampilkan letak item, baris bawah, dan ring baterai.
- "Reset bawaan" mengembalikan semua pengaturan baru. Semua bawaan baru menghasilkan tampilan yang sama seperti 1.3.
- File baru: RingRenderer.kt. Diubah: Prefs.kt, JamWidget.kt, ConfigActivity.kt, widget_jam.xml, CHANGELOG.md, build.gradle.kts.

## 1.3 (versionCode 4)
- Bentuk bar stopwatch kini pilihan tersendiri, terpisah dari posisi: Otomatis (bawah horizontal, samping vertikal), Horizontal, atau Vertikal. Kombinasi bebas, misalnya bar horizontal di samping atau bar vertikal di bawah. Layout stopwatch menjadi 6 salinan (3 posisi x 2 bentuk); hanya satu yang tampil, yang tersembunyi tidak berdetak.
- Slider "Ukuran bar" (50%-200%, bawaan 100%): mengalikan angka stopwatch, teks tombol, dan padding sekaligus. Makin besar, bar makin tebal.
- Pilihan "Panjang bar": Sesuai isi (bawaan, seperti 1.2) atau Atur manual dengan slider 20%-100% dari sisi widget (bar bawah: lebar widget; bar samping: tinggi widget). 100% = sepanjang kotak widget. Dihitung dari ukuran widget lewat padding, jadi jalan di semua versi Android (tanpa setViewLayoutWidth/Height yang hanya ada di Android 12+).
- Slider "Ukuran angka jam analog" (50%-150%, bawaan 100%) untuk angka 1-12 di wajah jam. Angka besar digeser sedikit ke dalam supaya tidak menabrak garis menit.
- Pratinjau di layar pengaturan kini berupa tiruan widget mini: wajah jam dan bar stopwatch sesuai posisi, bentuk, ukuran, dan panjang yang dipilih, ikut berubah saat saklar "Tampilkan stopwatch" dimatikan. Ukurannya mengikuti widget acuan (sekitar 250dp), jadi hanya perkiraan.
- Tombol "Reset bawaan" ikut mengembalikan semua pengaturan baru.
- Kunci pengaturan lama tidak berubah, dan semua bawaan baru menghasilkan tampilan yang sama seperti 1.2, jadi pengaturan 1.2 tetap terbaca.

## 1.2 (versionCode 3)
- Semua elemen kini ikut mengecil dan membesar mengikuti ukuran kotak widget: jam digital, tanggal, baterai, angka stopwatch, teks tombol, padding, tombol, baris stopwatch, dan ikon gerigi. Faktor skala dihitung dari sisi terkecil widget dibanding acuan 250dp (dibatasi 0,05 sampai 1,6).
- Widget digambar ulang ringan saat di-resize (tanpa menggambar ulang wajah jam).
- Batas ukuran minimum widget diturunkan (minResizeWidth/Height 10dp); batas akhir tetap ditentukan launcher.
- minWidth pada angka stopwatch dan tombol Start dihapus agar bisa mengecil.
- Pengaturan baru: saklar "Skala teks ikut ukuran widget", saklar "Tampilkan stopwatch", dan posisi stopwatch (Bawah / Kiri / Kanan).
- Layar pengaturan: pratinjau menempel di atas, bagian pengaturan bisa dibuka/ditutup, grup warna tertutup secara bawaan.
- Tidak ada elemen yang disembunyikan otomatis saat widget kecil.
- Kunci pengaturan lama tidak berubah, jadi pengaturan 1.1 tetap terbaca.

## 1.1 (versionCode 2)
- Jam digital dipindah agak ke bawah dari poros, lebih kecil, font sans-serif-medium (jelas di ukuran kecil).
- Baterai dipindah ke bawah tanggal, di dalam wajah jam.
- Baris stopwatch di bawah dibuat di tengah.
- Pengaturan baru: ukuran jam digital, tanggal, baterai, angka stopwatch, teks tombol, dan posisi teks (naik/turun), dengan pratinjau langsung.
- Tombol "Reset bawaan" kini juga mengembalikan ukuran dan posisi.

## 1.0 (versionCode 1)
- Widget jam analog (jarum jam + menit, irisan menit) dan jam digital dengan detik live.
- Tanggal bahasa Indonesia.
- Persen baterai (merah di bawah 20%, penanda saat mengisi).
- Stopwatch live: Start/Jeda/Lanjut dan Reset.
- Pengaturan warna (wajah, jarum, irisan, teks, baterai) lewat ikon gerigi di widget atau ikon aplikasi.
- Gambar jam diperbarui tiap menit; dijeda saat layar mati.
- Nama APK otomatis: jam-<versionName>.apk
