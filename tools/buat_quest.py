import json
F='app/src/main/assets/quests.json'
# konteks: akhiran kalimat ; 8 aksi per tujuan ; 4 durasi
UMUM=["","setelah bangun","di pagi hari","sebelum tidur","tanpa membuka notifikasi","sambil bernapas pelan"]
KERJA=["","di pagi hari","di malam hari","dengan HP di ruangan lain","dengan timer","lalu catat hasilnya"]
ORANG=["","di pagi hari","di malam hari","tanpa memegang HP","dengan penuh perhatian","lalu catat perasaanmu"]
G={
'umum':('disiplin',UMUM,"Rapikan sekitar tempatmu|Baca buku|Tulis jurnal|Peregangan ringan|Susun rencana hari|Duduk tenang|Bereskan file atau foto|Siapkan keperluan berikutnya"),
'fit':('kesehatan',UMUM,"Jalan kaki|Peregangan bahu dan leher|Peregangan kaki|Latihan keseimbangan dekat dinding|Latihan postur|Bergerak mengikuti musik|Naik turun tangga dengan santai|Peregangan punggung"),
'fokus':('fokus',KERJA,"Kerjakan satu tugas tanpa pindah aplikasi|Belajar satu topik|Baca artikel panjang|Tulis ringkasan materi|Rapikan meja kerja|Latih ingatan dari catatan|Selesaikan tugas yang tertunda|Susun daftar prioritas"),
'pede':('percaya diri',KERJA,"Latihan bicara di depan cermin|Rekam dirimu memperkenalkan diri|Tulis hal yang kamu kuasai|Latih postur tegak|Pelajari cara membuka obrolan|Tulis pencapaian kecil|Latihan membaca dengan suara lantang|Siapkan satu pendapat untuk disampaikan"),
'disiplin':('disiplin',KERJA,"Rapikan satu sudut ruangan|Cuci atau bereskan barang|Susun jadwal besok|Kerjakan hal yang paling malas dilakukan|Bersihkan kotak masuk|Evaluasi rutinitasmu|Siapkan pakaian dan tas|Catat kebiasaan hari ini"),
'mental':('kesehatan',ORANG,"Napas pelan|Tulis hal yang disyukuri|Dengarkan musik yang menenangkan|Duduk di dekat jendela|Gambar bebas|Amati alam sekitar|Tulis isi pikiran|Nikmati minuman hangat"),
'hemat':('disiplin',KERJA,"Catat pengeluaran|Cek langganan yang tak terpakai|Rencanakan menu dari bahan yang ada|Buat daftar belanja|Pelajari dasar mengatur uang|Tinjau pengeluaran minggu ini|Siapkan bekal|Tunda dan pikirkan ulang satu keinginan"),
'sosial':('percaya diri',ORANG,"Hubungi teman lama|Balas pesan yang tertunda|Dengarkan cerita seseorang|Obrolkan hal ringan|Tulis ucapan terima kasih|Tanyakan kabar orang terdekat|Bantu seseorang|Rencanakan temu dengan teman"),
'digital':('fokus',KERJA,"Jauhkan HP|Baca buku fisik|Matikan notifikasi|Hapus aplikasi atau file tak perlu|Lakukan hobi tanpa layar|Berjalan tanpa melihat HP|Makan tanpa layar|Rapikan layar utama HP"),
'skill':('fokus',KERJA,"Latihan keterampilan pilihanmu|Ikuti tutorial|Latih kosakata bahasa asing|Buat karya kecil|Latihan mengetik|Latih menggambar|Pelajari satu fitur aplikasi|Ulangi latihan yang sulit"),
'keluarga':('percaya diri',ORANG,"Ngobrol dengan keluarga|Bantu pekerjaan rumah|Makan bersama keluarga|Telepon anggota keluarga|Main bersama di rumah|Lihat foto lama bersama|Masak bersama|Dengarkan pendapat keluarga"),
}
ENERGI={3:1,5:1,10:2,15:3}
bank=[q for q in json.load(open(F)) if not q.get('kategori')]
n0=len(bank)
for t,(stat,konteks,aksi) in G.items():
    for i,a in enumerate(aksi.split('|')):
        for d,e in ENERGI.items():
            for k in konteks:
                bank.append(dict(tujuan=t,judul=f"{a} {d} menit {k}".strip(),stat=stat,poin=5 if d<10 else 10,kategori=f"{t}{i}",energi=e))
json.dump(bank,open(F,'w'),ensure_ascii=False,separators=(',',':'))
print(n0,len(bank)-n0,len({q['judul'] for q in bank}))
