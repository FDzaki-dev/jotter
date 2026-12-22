package com.jotter.notes.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class GuideStep(val title: String, val body: String)

private data class GuideTopic(val title: String, val icon: ImageVector, val steps: List<GuideStep>)

private val CardShape = RoundedCornerShape(16.dp)
private const val NO_TOPIC = -1

private val Topics = listOf(
    GuideTopic(
        "Dasar & navigasi", Icons.Default.TouchApp,
        listOf(
            GuideStep("Pindah tab", "Ketuk Catatan, Kalender, atau Pengaturan. Bisa juga geser jari di sepanjang navbar."),
            GuideStep("Arsip lewat geser", "Geser kartu jauh ke kanan. Geser pendek atau cepat dibatalkan."),
            GuideStep("Hapus lewat geser", "Geser kartu jauh ke kiri. Catatan masuk Sampah dan bisa diurungkan."),
            GuideStep("Pin ke status bar", "Tahan kartu catatan. Tahan lagi untuk melepas."),
            GuideStep("Tips di tab Catatan", "Tombol Tampilan di atas punya pilihan untuk menampilkan atau menyembunyikan tips.")
        )
    ),
    GuideTopic(
        "Menulis catatan", Icons.Default.EditNote,
        listOf(
            GuideStep("Buat", "Ketuk Catatan baru, lalu pilih Teks atau Checklist."),
            GuideStep("Simpan", "Otomatis saat kembali atau saat app ditinggalkan."),
            GuideStep("Ikon di atas", "Bulatan warna, lonceng pengingat, pin, dan gembok."),
            GuideStep("Menu titik tiga", "Kembalikan perubahan, Kirim ke app lain, Arsip, atau Hapus."),
            GuideStep("Label", "Tambahkan label di bawah judul, lalu saring di tab Catatan.")
        )
    ),
    GuideTopic(
        "Checklist", Icons.Default.Checklist,
        listOf(
            GuideStep("Mode lihat", "Ketuk baris untuk mencentang. Urutan tidak berubah."),
            GuideStep("Menu item", "Titik tiga di item: Sunting, Hapus, Sisipkan, Pencarian Web, Salin."),
            GuideStep("Mode sunting", "Ketuk ikon pensil. Tambah Barang di atas atau di bawah daftar."),
            GuideStep("Urutkan", "Seret ikon panah di kiri item."),
            GuideStep("Ubah item", "Ketuk teksnya. Tahan untuk menyisipkan di bawah atau menyalin."),
            GuideStep("Urung dan ulang", "Tombol di bawah daftar. Ketuk ikon centang bila selesai.")
        )
    ),
    GuideTopic(
        "Pengingat & kalender", Icons.Default.Event,
        listOf(
            GuideStep("Pasang pengingat", "Ketuk lonceng di editor, pilih waktu dan pengulangan."),
            GuideStep("Pengulangan", "Sekali, Harian, Mingguan, atau Bulanan."),
            GuideStep("Kalender", "Ketuk tanggal untuk melihat pengingatnya. Tombol Hari Ini kembali ke sekarang."),
            GuideStep("Tambah dari kalender", "Pilih tanggal, lalu tambah pengingat di tanggal itu."),
            GuideStep("Notifikasi", "Izinkan notifikasi Jotter agar pengingat dan pin tampil.")
        )
    ),
    GuideTopic(
        "Cari & rapikan", Icons.Default.FilterList,
        listOf(
            GuideStep("Cari", "Ketik di kolom Cari catatan. Isi catatan terkunci tidak ikut dicari."),
            GuideStep("Saring", "Ketuk chip filter atau #label."),
            GuideStep("Urutkan", "Waktu diubah, waktu dibuat, abjad, atau warna."),
            GuideStep("Tampilan", "Daftar, Detail, Petak, atau Petak Besar."),
            GuideStep("Arsip dan Sampah", "Buka dari Pengaturan untuk memulihkan atau menghapus permanen.")
        )
    ),
    GuideTopic(
        "Kunci & privasi", Icons.Default.Lock,
        listOf(
            GuideStep("Buat PIN", "Pengaturan > Keamanan > Kunci Aplikasi. Biometrik bisa diaktifkan setelahnya."),
            GuideStep("Kunci satu catatan", "Ketuk gembok di editor. Membukanya perlu PIN atau biometrik."),
            GuideStep("Terkunci otomatis", "App meminta kunci lagi bila ditinggalkan sekitar 30 detik."),
            GuideStep("Pratinjau Recents", "Disembunyikan hanya saat catatan terkunci terbuka (Android 13 ke atas)."),
            GuideStep("Offline", "Catatan tersimpan di perangkat ini.")
        )
    ),
    GuideTopic(
        "Cadangan & pindah", Icons.Default.Backup,
        listOf(
            GuideStep("Backup", "Pengaturan > Cadangan. File ada di Documents/Jotter/backup."),
            GuideStep("Backup mingguan", "Aktifkan sakelarnya. Empat file terakhir disimpan."),
            GuideStep("Pulihkan", "Ambil backup terbaru atau pilih file. Catatan ber-ID sama akan ditimpa."),
            GuideStep("Catatan terkunci", "Isinya tidak ikut ke backup maupun ekspor."),
            GuideStep("Impor", "Google Keep, ColorNote, atau file teks dan Markdown."),
            GuideStep("Ekspor", "Ke Markdown (.md) atau Teks (.txt).")
        )
    ),
    GuideTopic(
        "Widget & pintasan", Icons.Default.Widgets,
        listOf(
            GuideStep("Widget", "Tambahkan widget Jotter di layar utama. Ketuk baris untuk membuka catatan."),
            GuideStep("Tombol widget", "Buat catatan atau checklist baru langsung dari widget."),
            GuideStep("Pintasan ikon", "Tahan ikon Jotter: Catatan baru atau Checklist baru."),
            GuideStep("Bagikan ke Jotter", "Dari app lain pilih Bagikan, lalu Jotter. Teks jadi catatan baru."),
            GuideStep("Pembaruan", "Pengaturan > Cek Pembaruan (perlu internet).")
        )
    )
)

/** Hub panduan: ubin per topik, tiap topik dibuka sebagai layar penuh. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(onBack: () -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(NO_TOPIC) }
    val topic = Topics.getOrNull(selected)
    BackHandler(enabled = topic != null) { selected = NO_TOPIC }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(topic?.title ?: "Panduan") },
                navigationIcon = {
                    IconButton(onClick = { if (topic != null) selected = NO_TOPIC else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        if (topic == null) {
            TopicHub(Modifier.padding(padding)) { selected = it }
        } else {
            TopicDetail(topic, Modifier.padding(padding))
        }
    }
}

@Composable
private fun TopicHub(modifier: Modifier, onOpen: (Int) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(Topics, key = { _, item -> item.title }) { index, item ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 112.dp)
                    .clip(CardShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onOpen(index) }
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(item.icon, null, tint = MaterialTheme.colorScheme.primary)
                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TopicDetail(topic: GuideTopic, modifier: Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(topic.steps, key = { it.title }) { step ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(step.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(step.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
