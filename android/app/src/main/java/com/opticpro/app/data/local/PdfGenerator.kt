package com.opticpro.app.data.local

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.opticpro.app.data.remote.PesananDto
import com.opticpro.app.data.remote.ResepDto
import com.opticpro.app.ui.common.formatRupiah
import com.opticpro.app.ui.common.formatTanggal
import com.opticpro.app.ui.common.formatTanggalIso
import com.opticpro.app.ui.common.formatUkuran
import java.io.ByteArrayOutputStream
import java.time.LocalDate

// REQ-FIL-05: nama file; file bernama sama diganti saat disimpan ulang
object PdfNames {
    fun kartuResep(id: Int, tanggalIso: String) = "KartuResep_${id}_${tanggalIso.replace("-", "")}.pdf"
    fun nota(kode: String) = "Nota_$kode.pdf"
}

object PdfGenerator {
    private const val PAGE_W = 595 // A4 pada 72 dpi
    private const val PAGE_H = 842
    private const val MARGIN = 40f
    private const val RIGHT = 555f // PAGE_W - MARGIN

    private fun paint(size: Float, bold: Boolean = false, color: Int = Color.BLACK) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            this.color = color
        }

    private val TITLE = paint(22f, bold = true, color = Color.rgb(31, 95, 139))
    private val HEADING = paint(14f, bold = true)
    private val BODY = paint(12f)
    private val BOLD = paint(12f, bold = true)
    private val SMALL = paint(10f, color = Color.DKGRAY)
    private val LINE = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }

    // Kursor vertikal: setiap baris yang digambar menggeser y ke bawah
    private class Sheet(private val canvas: Canvas) {
        var y = MARGIN

        fun text(s: String, p: Paint, after: Float = 6f) {
            y += p.textSize
            canvas.drawText(s, MARGIN, y, p)
            y += after
        }

        fun rule(after: Float = 10f) {
            canvas.drawLine(MARGIN, y, RIGHT, y, LINE)
            y += after
        }

        fun gap(h: Float) {
            y += h
        }

        fun pair(label: String, value: String) {
            y += BODY.textSize
            canvas.drawText(label, MARGIN, y, BODY)
            canvas.drawText(value, MARGIN + 130f, y, BOLD)
            y += 6f
        }

        fun row(cells: List<String>, xs: List<Float>, p: Paint) {
            y += p.textSize
            cells.forEachIndexed { i, c -> canvas.drawText(c, xs[i], y, p) }
            y += 6f
        }

        fun leftRight(left: String, right: String, p: Paint) {
            y += p.textSize
            canvas.drawText(left, MARGIN, y, p)
            canvas.drawText(right, RIGHT - p.measureText(right), y, p)
            y += 6f
        }

        // Teks panjang dipecah per kata agar tidak keluar dari margin kanan
        fun paragraph(s: String, p: Paint) {
            var line = ""
            for (word in s.split(" ")) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (p.measureText(candidate) > RIGHT - MARGIN && line.isNotEmpty()) {
                    text(line, p, 2f)
                    line = word
                } else {
                    line = candidate
                }
            }
            if (line.isNotEmpty()) text(line, p, 2f)
        }
    }

    private fun build(draw: (Sheet) -> Unit): ByteArray {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
        draw(Sheet(page.canvas))
        doc.finishPage(page)
        return ByteArrayOutputStream().also {
            doc.writeTo(it)
            doc.close()
        }.toByteArray()
    }

    // REQ-FIL-01
    fun kartuResep(r: ResepDto): ByteArray = build { s ->
        s.text("OpticPro", TITLE, after = 2f)
        s.text("Kartu Resep Lensa Digital", HEADING, after = 8f)
        s.rule()
        s.pair("Pelanggan", r.namaPelanggan)
        s.pair("Tanggal periksa", formatTanggal(r.tanggalPeriksa))
        s.pair("Diperiksa oleh", r.namaPemeriksa ?: "-")
        s.gap(10f)
        val xs = listOf(MARGIN, MARGIN + 150f, MARGIN + 250f, MARGIN + 350f)
        s.row(listOf("Mata", "SPH", "CYL", "AXIS"), xs, BOLD)
        s.rule(6f)
        s.row(listOf("OD (kanan)", formatUkuran(r.odSph), formatUkuran(r.odCyl), r.odAxis?.toString() ?: "-"), xs, BODY)
        s.row(listOf("OS (kiri)", formatUkuran(r.osSph), formatUkuran(r.osCyl), r.osAxis?.toString() ?: "-"), xs, BODY)
        s.rule(10f)
        s.pair("ADD", r.addValue?.let { formatUkuran(it) } ?: "-")
        s.pair("PD", "${r.pd} mm")
        if (!r.catatan.isNullOrBlank()) {
            s.gap(6f)
            s.text("Catatan", BOLD, after = 2f)
            s.paragraph(r.catatan, BODY)
        }
        s.gap(24f)
        s.text("Dokumen ini dibuat otomatis oleh aplikasi OpticPro pada ${formatTanggal(LocalDate.now().toString())}.", SMALL)
    }

    // REQ-FIL-02
    fun nota(p: PesananDto): ByteArray = build { s ->
        s.text("OpticPro", TITLE, after = 2f)
        s.text("Nota Pesanan Kacamata", HEADING, after = 8f)
        s.rule()
        s.pair("Kode pesanan", p.kodePesanan)
        s.pair("Tanggal", formatTanggalIso(p.createdAt))
        s.pair("Pelanggan", p.namaPelanggan)
        s.pair("Status pesanan", p.statusPengerjaan)
        s.pair("Pembayaran", p.statusPembayaran)
        s.gap(10f)
        s.text("Rincian", HEADING, after = 4f)
        s.rule(6f)
        s.leftRight("${p.frameMerk} ${p.frameNamaModel}", formatRupiah(p.hargaFrame), BODY)
        s.leftRight("Lensa ${p.jenisLensa}, coating ${p.coating}", formatRupiah(p.hargaLensa), BODY)
        s.rule(6f)
        s.leftRight("Total", formatRupiah(p.totalHarga), BOLD)
        s.gap(14f)
        s.text("Resep ${formatTanggal(p.resepTanggal)}", BOLD, after = 2f)
        s.text("OD ${formatUkuran(p.odSph)} / ${formatUkuran(p.odCyl)} / ${p.odAxis ?: "-"}", BODY, after = 2f)
        s.text("OS ${formatUkuran(p.osSph)} / ${formatUkuran(p.osCyl)} / ${p.osAxis ?: "-"}", BODY, after = 2f)
        s.text("PD ${p.pd} mm | ADD ${p.addValue?.let { formatUkuran(it) } ?: "-"}", BODY)
        if (!p.catatan.isNullOrBlank()) {
            s.gap(6f)
            s.text("Catatan", BOLD, after = 2f)
            s.paragraph(p.catatan, BODY)
        }
        s.gap(24f)
        s.text("Nota ini dibuat otomatis oleh aplikasi OpticPro pada ${formatTanggal(LocalDate.now().toString())}.", SMALL)
    }
}