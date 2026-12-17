package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.domain.AcademicDomainHelper
import com.example.domain.StudentGradeSummary
import com.example.model.CentroidClusteringEntity
import com.example.model.HasilClusteringEntity
import com.example.model.SesiClusteringEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
    private val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))

    fun formatDateTime(millis: Long): String = dateTimeFormat.format(Date(millis))
    fun formatDate(millis: Long): String = dateFormat.format(Date(millis))
    fun formatScore(value: Double?): String = if (value == null) "-" else String.format(Locale.US, "%.2f", value)
}

object PdfReportGenerator {

    fun generateIndividualRaportPdf(
        context: Context,
        summary: StudentGradeSummary,
        semester: String,
        tahunAjaran: String,
        clusteringResult: HasilClusteringEntity?
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val navyPaint = Paint().apply { color = Color.parseColor("#091A32") }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 11f
        }
        val headerPaint = Paint().apply {
            color = Color.parseColor("#091A32")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
        }
        val boldBodyPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 9.5f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        // Header Banner
        canvas.drawRect(0f, 0f, 595f, 88f, navyPaint)
        BitmapFactory.decodeResource(context.resources, R.drawable.img_logo_sekolah)?.let { logo ->
            canvas.drawBitmap(logo, null, Rect(28, 16, 84, 72), null)
        }
        canvas.drawText("RAPORT DIGITAL SMK MEDIA TEKNOLOGI", 98f, 38f, titlePaint)
        canvas.drawText("Laporan Hasil Belajar Siswa • Tahun Ajaran $tahunAjaran • Semester $semester", 98f, 60f, subtitlePaint)

        var y = 118f
        canvas.drawText("Identitas Peserta Didik", 36f, y, headerPaint)
        y += 18f
        canvas.drawText("Nama Lengkap : ${summary.siswa.nama}", 36f, y, bodyPaint)
        canvas.drawText("Kelas / Tingkat : ${summary.kelas?.namaKelas ?: "-"} (${summary.kelas?.tingkat ?: "-"})", 320f, y, bodyPaint)
        y += 16f
        canvas.drawText("NIS                   : ${summary.siswa.nis}", 36f, y, bodyPaint)
        canvas.drawText("Jurusan            : ${summary.siswa.jurusan}", 320f, y, bodyPaint)
        y += 18f
        canvas.drawLine(36f, y, 559f, y, linePaint)

        // Tabel Nilai
        y += 22f
        canvas.drawText("Capaian Nilai Akademik", 36f, y, headerPaint)
        y += 16f
        canvas.drawRect(36f, y, 559f, y + 22f, Paint().apply { color = Color.parseColor("#EFF6FF") })
        canvas.drawText("No", 44f, y + 15f, boldBodyPaint)
        canvas.drawText("Mata Pelajaran", 76f, y + 15f, boldBodyPaint)
        canvas.drawText("Kelompok", 270f, y + 15f, boldBodyPaint)
        canvas.drawText("Nilai", 370f, y + 15f, boldBodyPaint)
        canvas.drawText("AAS", 425f, y + 15f, boldBodyPaint)
        canvas.drawText("Predikat", 475f, y + 15f, boldBodyPaint)
        y += 26f

        summary.nilaiList.forEachIndexed { idx, item ->
            if (y < 710f) {
                canvas.drawText("${idx + 1}", 44f, y + 12f, bodyPaint)
                canvas.drawText(item.mapelNama.take(28), 76f, y + 12f, bodyPaint)
                canvas.drawText(if (item.mapelKelompok.dbValue == "umum") "Umum" else "Kejuruan", 270f, y + 12f, bodyPaint)
                canvas.drawText(FormatUtils.formatScore(item.nilai.skor), 370f, y + 12f, bodyPaint)
                canvas.drawText(FormatUtils.formatScore(item.nilai.nilaiAsesmen), 425f, y + 12f, bodyPaint)
                canvas.drawText(AcademicDomainHelper.predikat(item.nilai.skor).take(12), 475f, y + 12f, bodyPaint)
                y += 19f
                canvas.drawLine(36f, y, 559f, y, linePaint)
            }
        }

        y += 20f
        canvas.drawText("Ringkasan Rata-Rata Nilai", 36f, y, headerPaint)
        y += 18f
        canvas.drawText("Rata-rata Mapel Umum     : ${FormatUtils.formatScore(summary.rataUmum)}", 36f, y, bodyPaint)
        canvas.drawText("Rata-rata Asesmen Akhir : ${FormatUtils.formatScore(summary.rataAsesmen)}", 310f, y, bodyPaint)
        y += 16f
        canvas.drawText("Rata-rata Mapel Kejuruan : ${FormatUtils.formatScore(summary.rataKejuruan)}", 36f, y, bodyPaint)
        canvas.drawText("Rata-rata Keseluruhan   : ${FormatUtils.formatScore(summary.rataKeseluruhan)}", 310f, y, boldBodyPaint)

        y += 26f
        canvas.drawText("Informasi Pengelompokan K-Means Clustering", 36f, y, headerPaint)
        y += 18f
        if (clusteringResult != null) {
            canvas.drawText("Kategori Pencapaian : Cluster ${clusteringResult.label} (Jarak Centroid: ${FormatUtils.formatScore(clusteringResult.jarakCentroid)})", 36f, y, boldBodyPaint)
        } else {
            canvas.drawText("Kategori Pencapaian : Belum tersedia sesi clustering untuk periode ini.", 36f, y, bodyPaint)
        }
        y += 16f
        canvas.drawText("Catatan: Hasil clustering merupakan informasi pendukung evaluasi dan pembinaan akademik, bukan penentu kelulusan.", 36f, y, mutedPaint)

        // Footer tanda tangan
        canvas.drawText("Dicetak pada ${FormatUtils.formatDate(System.currentTimeMillis())}", 36f, 800f, mutedPaint)
        canvas.drawText("SMK Media Teknologi", 430f, 800f, boldBodyPaint)

        doc.finishPage(page)

        val dir = File(context.cacheDir, "raport_pdfs").apply { mkdirs() }
        val safeNis = summary.siswa.nis.replace(Regex("[^A-Za-z0-9]"), "_")
        val file = File(dir, "Raport_${safeNis}_${semester}_${tahunAjaran.replace("/", "-")}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun generateClusteringSessionPdf(
        context: Context,
        sesi: SesiClusteringEntity,
        centroids: List<CentroidClusteringEntity>,
        hasilList: List<HasilClusteringEntity>
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val navyPaint = Paint().apply { color = Color.parseColor("#091A32") }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 10.5f
        }
        val headerPaint = Paint().apply {
            color = Color.parseColor("#091A32")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
        }
        val boldBodyPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        canvas.drawRect(0f, 0f, 595f, 84f, navyPaint)
        BitmapFactory.decodeResource(context.resources, R.drawable.img_logo_sekolah)?.let { logo ->
            canvas.drawBitmap(logo, null, Rect(28, 14, 84, 70), null)
        }
        canvas.drawText("LAPORAN K-MEANS CLUSTERING AKADEMIK", 98f, 36f, titlePaint)
        canvas.drawText("SMK Media Teknologi • ${sesi.semester} ${sesi.tahunAjaran} • Tingkat ${sesi.tingkat}", 98f, 58f, subtitlePaint)

        var y = 112f
        canvas.drawText("Ringkasan Sesi Analisis", 36f, y, headerPaint)
        y += 16f
        canvas.drawText("Tanggal Proses : ${FormatUtils.formatDateTime(sesi.tanggal)}", 36f, y, bodyPaint)
        canvas.drawText("Jumlah Siswa : ${sesi.jumlahSiswa}   |   Iterasi : ${sesi.jumlahIterasi}", 320f, y, bodyPaint)
        y += 15f
        canvas.drawText("Diproses Oleh  : ${sesi.dibuatOlehNama}", 36f, y, bodyPaint)
        canvas.drawText("SSE : ${FormatUtils.formatScore(sesi.sse)}   |   Silhouette : ${FormatUtils.formatScore(sesi.silhouette)}", 320f, y, bodyPaint)

        y += 24f
        canvas.drawText("Centroid Akhir (K = 3)", 36f, y, headerPaint)
        y += 16f
        centroids.forEach { c ->
            canvas.drawText(
                "Cluster ${c.label} (${c.jumlahAnggota} siswa) — Umum: ${FormatUtils.formatScore(c.centroidUmum)}, Kejuruan: ${FormatUtils.formatScore(c.centroidKejuruan)}, AAS: ${FormatUtils.formatScore(c.centroidAsesmen)}",
                36f,
                y,
                bodyPaint
            )
            y += 15f
        }

        y += 14f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 18f
        canvas.drawText("Daftar Anggota Cluster", 36f, y, headerPaint)
        y += 14f
        canvas.drawText("NIS", 36f, y + 12f, boldBodyPaint)
        canvas.drawText("Nama Siswa", 95f, y + 12f, boldBodyPaint)
        canvas.drawText("Kelas", 240f, y + 12f, boldBodyPaint)
        canvas.drawText("Umum", 315f, y + 12f, boldBodyPaint)
        canvas.drawText("Kejuruan", 365f, y + 12f, boldBodyPaint)
        canvas.drawText("AAS", 425f, y + 12f, boldBodyPaint)
        canvas.drawText("Kategori", 475f, y + 12f, boldBodyPaint)
        y += 20f

        hasilList.take(26).forEach { h ->
            canvas.drawText(h.nis, 36f, y + 11f, bodyPaint)
            canvas.drawText(h.namaSiswa.take(22), 95f, y + 11f, bodyPaint)
            canvas.drawText(h.namaKelas.take(10), 240f, y + 11f, bodyPaint)
            canvas.drawText(FormatUtils.formatScore(h.rataUmum), 315f, y + 11f, bodyPaint)
            canvas.drawText(FormatUtils.formatScore(h.rataKejuruan), 365f, y + 11f, bodyPaint)
            canvas.drawText(FormatUtils.formatScore(h.rataAsesmen), 425f, y + 11f, bodyPaint)
            canvas.drawText(h.label, 475f, y + 11f, boldBodyPaint)
            y += 17f
        }

        canvas.drawText("Hasil clustering hanya pendukung evaluasi & pembinaan akademik, bukan penentu kelulusan.", 36f, 804f, bodyPaint)

        doc.finishPage(page)
        val dir = File(context.cacheDir, "raport_pdfs").apply { mkdirs() }
        val file = File(dir, "Laporan_Clustering_${sesi.sesiId}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun sharePdf(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan / Buka PDF"))
    }
}
