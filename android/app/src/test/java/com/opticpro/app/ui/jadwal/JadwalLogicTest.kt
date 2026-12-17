package com.opticpro.app.ui.jadwal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JadwalLogicTest {
    @Test fun aksi_admin_untuk_menunggu() {
        assertEquals(listOf(JadwalAction.KONFIRMASI, JadwalAction.TOLAK), adminActionsFor("Menunggu"))
    }

    @Test fun aksi_admin_untuk_dikonfirmasi() {
        assertEquals(listOf(JadwalAction.SELESAI, JadwalAction.BATALKAN), adminActionsFor("Dikonfirmasi"))
    }

    @Test fun tidak_ada_aksi_pada_status_akhir() {
        assertTrue(adminActionsFor("Selesai").isEmpty())
        assertTrue(adminActionsFor("Dibatalkan").isEmpty())
    }

    @Test fun penolakan_dan_pembatalan_wajib_alasan() {
        assertTrue(JadwalAction.TOLAK.needsReason)
        assertTrue(JadwalAction.BATALKAN.needsReason)
        assertFalse(JadwalAction.KONFIRMASI.needsReason)
        assertFalse(JadwalAction.SELESAI.needsReason)
    }

    @Test fun aturan_customer_dan_hapus() {
        assertTrue(jadwalCustomerCanModify("Menunggu"))
        assertFalse(jadwalCustomerCanModify("Dikonfirmasi"))
        assertTrue(jadwalCanDelete("Dibatalkan"))
        assertFalse(jadwalCanDelete("Selesai"))
    }

    @Test fun validasi_tanggal() {
        assertTrue(isValidDate("2026-12-28"))
        assertFalse(isValidDate("2026-02-30"))
        assertFalse(isValidDate("28-12-2026"))
        assertFalse(isValidDate(""))
    }

    @Test fun tanggal_cepat_dihitung_dari_hari_ini() {
        val dates = quickDates(LocalDate.of(2026, 12, 14))
        assertEquals("2026-12-15", dates[0].second)
        assertEquals("2026-12-16", dates[1].second)
        assertEquals("2026-12-21", dates[2].second)
    }
}