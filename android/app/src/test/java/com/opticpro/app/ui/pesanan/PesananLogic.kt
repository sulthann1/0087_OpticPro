package com.opticpro.app.ui.pesanan

import com.opticpro.app.data.remote.HargaLensaDto
import com.opticpro.app.ui.common.formatTanggalIso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PesananLogicTest {
    private val harga = HargaLensaDto(
        jenisLensa = mapOf("Single Vision" to 150000, "Bifocal" to 350000, "Progresif" to 750000),
        coating = mapOf("Tanpa" to 0, "Anti-Radiasi" to 100000, "Photochromic" to 250000),
    )

    @Test fun alur_status_normal() {
        assertEquals("Diproses", nextStatus("Menunggu Konfirmasi"))
        assertEquals("Siap Diambil", nextStatus("Diproses"))
        assertEquals("Selesai", nextStatus("Siap Diambil"))
    }

    @Test fun status_akhir_tidak_punya_langkah_berikutnya() {
        assertNull(nextStatus("Selesai"))
        assertNull(nextStatus("Dibatalkan"))
    }

    @Test fun aturan_batal_dan_hapus() {
        assertTrue(adminCanCancel("Diproses"))
        assertFalse(adminCanCancel("Siap Diambil"))
        assertTrue(customerCanModify("Menunggu Konfirmasi"))
        assertFalse(customerCanModify("Diproses"))
        assertTrue(canDelete("Dibatalkan"))
        assertFalse(canDelete("Selesai"))
    }

    @Test fun perkiraan_harga_menjumlahkan_frame_lensa_dan_coating() {
        assertEquals(1450000 + 750000 + 100000, hitungPerkiraan(1450000, "Progresif", "Anti-Radiasi", harga))
    }

    @Test fun perkiraan_null_bila_data_belum_lengkap() {
        assertNull(hitungPerkiraan(null, "Single Vision", "Tanpa", harga))
        assertNull(hitungPerkiraan(500000, "Single Vision", "Tanpa", null))
        assertNull(hitungPerkiraan(500000, "Kaca", "Tanpa", harga))
    }

    @Test fun waktu_utc_dikonversi_ke_tanggal_jakarta() {
        assertEquals("7 Desember 2026", formatTanggalIso("2026-12-06T20:00:00.000Z"))
    }
}