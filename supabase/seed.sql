-- =====================================================================
-- MiauMate — Seed data contoh: hewan adopsi + artikel Pet Care
--
-- URUTAN: jalankan schema.sql → rbac.sql → jadikan satu akun admin → file ini.
-- Data dimiliki oleh akun ADMIN pertama (owner_id / author_id), jadi akun member
-- bisa langsung mengajukan adopsi. Tidak membuat user apa pun.
--
-- Aman dijalankan ulang: hewan/artikel dengan nama/judul yang sama milik admin
-- tersebut tidak akan diduplikasi. Foto dibiarkan kosong (aplikasi menampilkan
-- ilustrasi); admin bisa menambah foto lewat menu Edit.
--
-- Menghapus data contoh ini nanti:
--   delete from public.pets where description like '%[contoh]%';
--   delete from public.care_articles where content like '%[contoh]%';
-- =====================================================================

do $$
declare
    v_admin uuid;
begin
    select p.id into v_admin
    from public.profiles p
    where p.role = 'admin'
    order by p.created_at
    limit 1;

    if v_admin is null then
        raise exception 'Belum ada akun admin. Jadikan satu akun admin dulu (lihat akhir rbac.sql).';
    end if;

    -- ------------------------------------------------------------------
    -- Hewan adopsi (umur dalam BULAN)
    -- ------------------------------------------------------------------
    insert into public.pets (owner_id, name, species, breed, age, gender, description, location, status, created_at)
    select v_admin, v.name, v.species, v.breed, v.age, v.gender, v.description, v.location, v.status, v.created_at
    from (values
        ('Mochi', 'Kucing', 'Domestik', 8, 'Betina',
         'Mochi kucing betina yang manja dan suka dielus. Sudah steril, vaksin lengkap, dan terbiasa memakai litter box. Cocok untuk keluarga yang tinggal di apartemen. [contoh]',
         'Jakarta Selatan', 'Tersedia', now() - interval '1 day'),
        ('Oyen', 'Kucing', 'Domestik Oranye', 14, 'Jantan',
         'Oyen aktif, suka bermain bola dan tongkat bulu. Ramah dengan kucing lain. Sudah vaksin dan obat cacing rutin. [contoh]',
         'Bandung', 'Tersedia', now() - interval '2 days'),
        ('Luna', 'Kucing', 'Persia', 24, 'Betina',
         'Luna kucing persia yang tenang dan anggun. Butuh disisir rutin karena bulunya panjang. Sehat dan sudah steril. [contoh]',
         'Surabaya', 'Tersedia', now() - interval '3 days'),
        ('Simba', 'Kucing', 'Maine Coon', 30, 'Jantan',
         'Simba bertubuh besar tetapi sangat lembut. Senang mengikuti pemiliknya ke mana-mana. Vaksin lengkap. [contoh]',
         'Yogyakarta', 'Tersedia', now() - interval '4 days'),
        ('Kiko', 'Kucing', 'Anggora', 5, 'Jantan',
         'Kiko anak kucing anggora yang penasaran dan lincah. Sudah bisa makan dry food dan memakai litter box. [contoh]',
         'Depok', 'Tersedia', now() - interval '5 days'),
        ('Nala', 'Kucing', 'British Shorthair', 18, 'Betina',
         'Nala santai dan tidak banyak bersuara. Suka tidur di dekat jendela. Sudah steril dan vaksin. [contoh]',
         'Tangerang', 'Tersedia', now() - interval '6 days'),
        ('Belang', 'Kucing', 'Domestik Calico', 36, 'Betina',
         'Belang diselamatkan dari jalanan dan kini sudah sehat. Awalnya pemalu, tetapi sangat sayang setelah kenal. [contoh]',
         'Semarang', 'Tersedia', now() - interval '8 days'),
        ('Tofu', 'Kucing', 'Scottish Fold', 12, 'Jantan',
         'Tofu kucing kalem dengan telinga terlipat yang khas. Rutin diperiksa ke dokter hewan. [contoh]',
         'Bekasi', 'Tersedia', now() - interval '9 days'),
        ('Bruno', 'Anjing', 'Golden Retriever', 20, 'Jantan',
         'Bruno ramah, pintar, dan sangat cocok untuk keluarga dengan anak. Sudah paham perintah dasar duduk dan diam. [contoh]',
         'Jakarta Barat', 'Tersedia', now() - interval '1 day'),
        ('Coco', 'Anjing', 'Pomeranian', 15, 'Betina',
         'Coco kecil, ceria, dan senang diajak jalan sore. Bulunya perlu disisir beberapa kali seminggu. [contoh]',
         'Bogor', 'Tersedia', now() - interval '3 days'),
        ('Max', 'Anjing', 'Siberian Husky', 26, 'Jantan',
         'Max energik dan butuh olahraga setiap hari. Cocok untuk pemilik aktif yang punya halaman. Vaksin lengkap. [contoh]',
         'Malang', 'Tersedia', now() - interval '5 days'),
        ('Lucky', 'Anjing', 'Kampung', 10, 'Jantan',
         'Lucky anjing kampung yang setia dan cepat belajar. Sudah steril dan vaksin rabies. [contoh]',
         'Denpasar', 'Tersedia', now() - interval '7 days'),
        ('Bella', 'Anjing', 'Beagle', 32, 'Betina',
         'Bella penciumannya tajam dan suka menjelajah. Ramah dengan orang baru dan hewan lain. [contoh]',
         'Medan', 'Tersedia', now() - interval '10 days'),
        ('Rocky', 'Anjing', 'Shih Tzu', 48, 'Jantan',
         'Rocky tenang dan cocok untuk lansia atau penghuni apartemen. Sudah terlatih buang air di luar. [contoh]',
         'Makassar', 'Tersedia', now() - interval '20 days'),
        ('Snowy', 'Lainnya', 'Kelinci Holland Lop', 6, 'Betina',
         'Snowy kelinci telinga turun yang jinak. Butuh kandang luas, rumput kering, dan sayuran segar setiap hari. [contoh]',
         'Jakarta Timur', 'Tersedia', now() - interval '2 days'),
        ('Ciko', 'Lainnya', 'Hamster Syrian', 4, 'Jantan',
         'Ciko hamster aktif di malam hari. Sudah termasuk saran kandang dan roda putar yang sesuai. [contoh]',
         'Bandung', 'Tersedia', now() - interval '4 days')
    ) as v(name, species, breed, age, gender, description, location, status, created_at)
    where not exists (
        select 1 from public.pets p where p.owner_id = v_admin and p.name = v.name
    );

    -- ------------------------------------------------------------------
    -- Artikel Pet Care
    -- ------------------------------------------------------------------
    insert into public.care_articles (author_id, title, content, category, created_at)
    select v_admin, v.title, v.content, v.category, v.created_at
    from (values
        ('Panduan Memberi Makan Anak Kucing',
         E'Anak kucing tumbuh sangat cepat sehingga butuh makanan khusus kitten yang tinggi protein dan kalori.\n\nBerikan makan 3–4 kali sehari dalam porsi kecil sampai usia 6 bulan, lalu kurangi menjadi 2–3 kali sehari. Pastikan air bersih selalu tersedia.\n\nHindari memberi susu sapi karena banyak kucing tidak dapat mencerna laktosa dengan baik dan bisa mengalami diare. [contoh]',
         'Nutrisi', now() - interval '1 day'),
        ('Makanan Manusia yang Berbahaya bagi Anjing',
         E'Beberapa makanan yang aman untuk manusia justru beracun bagi anjing, misalnya cokelat, anggur dan kismis, bawang merah, bawang putih, xylitol (pemanis buatan), serta alkohol.\n\nSimpan makanan tersebut di tempat yang tidak terjangkau. Jika anjing tidak sengaja memakannya, segera hubungi dokter hewan meskipun belum muncul gejala. [contoh]',
         'Nutrisi', now() - interval '3 days'),
        ('Jadwal Vaksinasi Kucing dan Anjing',
         E'Vaksinasi melindungi hewan dari penyakit menular yang berbahaya.\n\nUmumnya vaksin pertama diberikan pada usia 8–9 minggu, diulang beberapa minggu kemudian, lalu booster setiap tahun. Anjing juga perlu vaksin rabies.\n\nJadwal tepat bisa berbeda untuk tiap hewan, jadi konsultasikan dengan dokter hewan dan simpan buku vaksinnya dengan baik. [contoh]',
         'Kesehatan', now() - interval '2 days'),
        ('Tanda Hewan Peliharaan Sedang Sakit',
         E'Hewan sering menyembunyikan rasa sakit. Waspadai perubahan seperti nafsu makan turun, lemas, muntah atau diare berulang, sulit buang air, bersembunyi terus-menerus, atau napas yang terlihat berat.\n\nCatat sejak kapan gejala muncul dan bawa hewan ke dokter hewan. Penanganan lebih awal biasanya lebih mudah dan murah. [contoh]',
         'Kesehatan', now() - interval '6 days'),
        ('Pentingnya Obat Cacing Rutin',
         E'Cacing usus dapat membuat hewan kurus, perut buncit, dan bulu kusam. Anak kucing dan anak anjing biasanya diberi obat cacing setiap 2 minggu sampai usia 3 bulan, lalu rutin setiap 3 bulan.\n\nGunakan obat sesuai berat badan dan anjuran dokter hewan, serta jaga kebersihan kandang dan tempat makan. [contoh]',
         'Kesehatan', now() - interval '9 days'),
        ('Cara Memandikan Kucing Tanpa Stres',
         E'Kebanyakan kucing tidak perlu sering dimandikan karena mereka merawat bulunya sendiri. Mandikan hanya bila benar-benar kotor.\n\nSiapkan air hangat, sampo khusus kucing, dan handuk sebelum mulai. Hindari air masuk ke telinga dan mata, bilas sampai bersih, lalu keringkan di ruangan yang hangat. Beri pujian dan camilan setelahnya. [contoh]',
         'Perawatan', now() - interval '4 days'),
        ('Merawat Bulu Panjang agar Tidak Kusut',
         E'Ras berbulu panjang seperti persia, anggora, dan pomeranian butuh disisir beberapa kali seminggu.\n\nGunakan sisir bergigi lebar terlebih dahulu, lalu sisir halus. Bulu yang sudah menggumpal sebaiknya dipotong hati-hati atau dibawa ke groomer agar kulit tidak teriritasi. [contoh]',
         'Perawatan', now() - interval '7 days'),
        ('Memotong Kuku Anjing dengan Aman',
         E'Kuku yang terlalu panjang bisa membuat anjing sulit berjalan. Gunakan gunting kuku khusus hewan dan potong sedikit demi sedikit.\n\nHindari bagian merah muda di dalam kuku (quick) karena berisi pembuluh darah. Jika ragu, minta dokter hewan atau groomer menunjukkan caranya. [contoh]',
         'Perawatan', now() - interval '11 days'),
        ('Membantu Hewan Adopsi Beradaptasi di Rumah Baru',
         E'Hari-hari pertama di rumah baru bisa membuat hewan cemas. Siapkan satu ruangan tenang lengkap dengan tempat tidur, makanan, air, dan litter box.\n\nBiarkan hewan mendekat dengan sendirinya, jaga rutinitas makan yang sama, dan kenalkan anggota keluarga serta hewan lain secara bertahap. Kesabaran adalah kunci. [contoh]',
         'Perilaku', now() - interval '5 days'),
        ('Mengatasi Kucing yang Suka Mencakar Perabot',
         E'Mencakar adalah perilaku alami kucing untuk merawat kuku dan menandai wilayah.\n\nSediakan tiang garukan yang kokoh di dekat tempat favoritnya, beri camilan saat ia memakainya, dan tutup sementara perabot yang sering dicakar. Jangan menghukum kucing karena justru membuatnya takut. [contoh]',
         'Perilaku', now() - interval '8 days'),
        ('Perlengkapan Wajib Sebelum Mengadopsi',
         E'Sebelum membawa pulang hewan adopsi, siapkan tempat makan dan minum, makanan sesuai usia, kandang atau tas pembawa, tempat tidur, mainan, serta litter box untuk kucing atau tali dan kalung untuk anjing.\n\nCari juga dokter hewan terdekat untuk pemeriksaan pertama. [contoh]',
         'Lainnya', now() - interval '10 days')
    ) as v(title, content, category, created_at)
    where not exists (
        select 1 from public.care_articles a where a.author_id = v_admin and a.title = v.title
    );
end $$;
